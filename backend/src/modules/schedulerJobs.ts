import { FieldValue } from "firebase-admin/firestore";
import { getNamedFirestore, loadConfig } from "../config";
import { runServerDailyBriefing, runServerProductResearch } from "./geminiServer";

export interface DailyJobRunSummary {
  userId: string;
  executedTasks: number;
  awaitingApprovalTasks: number;
  dailyReportCreated: boolean;
  notes: string[];
}

/**
 * Scheduler-ready daily job runner invoked by Cloud Scheduler via POST /api/v1/scheduler/daily-run.
 * Strictly enforces:
 *  - Zero autonomous spending
 *  - Zero unapproved external publishing
 *  - Only verified REAL orders counted in reports
 *  - Immutable job_runs audit record for every processed task
 */
export async function executeDailyJobsForUser(
  uid: string,
  language: "HI" | "EN" = "HI"
): Promise<DailyJobRunSummary> {
  const db = getNamedFirestore();
  const userDoc = db.collection("users").doc(uid);
  const cfg = loadConfig();

  const [tasksSnap, ordersSnap, productsSnap, approvalsSnap] = await Promise.all([
    userDoc.collection("scheduled_tasks").where("enabled", "==", true).get(),
    userDoc.collection("orders").where("dataSource", "==", "REAL").get(),
    userDoc.collection("products").where("dataSource", "==", "REAL").get(),
    userDoc.collection("approvals").where("status", "==", "PENDING").get(),
  ]);

  let executedTasks = 0;
  let awaitingApprovalTasks = 0;
  const notes: string[] = [];

  for (const taskDoc of tasksSnap.docs) {
    const task = taskDoc.data();
    const taskTitle = String(task.title || "Scheduled Task");
    const moduleType = String(task.moduleType || "RESEARCH");

    if (task.requiresApproval === true) {
      awaitingApprovalTasks += 1;
      await userDoc.collection("approvals").add({
        userId: uid,
        title: `Scheduled Job Authorization: ${taskTitle}`,
        moduleType: "AUTOMATION",
        summary: `Cloud Scheduler paused '${taskTitle}' (${moduleType}) at your authorization gate. Zero spend or publish occurred.`,
        payloadPreview: `Cadence: ${task.cadence} @ ${task.scheduledTime}`,
        status: "PENDING",
        createdAt: FieldValue.serverTimestamp(),
        updatedAt: FieldValue.serverTimestamp(),
      });
      await userDoc.collection("job_runs").add({
        userId: uid,
        taskId: taskDoc.id,
        taskTitle,
        moduleType,
        triggerSource: "CLOUD_SCHEDULER",
        status: "AWAITING_AUTHORIZATION",
        resultSummary: "Paused cleanly at human authorization gate.",
        createdAt: FieldValue.serverTimestamp(),
      });
      notes.push(`Paused for approval: ${taskTitle}`);
      continue;
    }

    if (moduleType === "RESEARCH" && cfg.geminiApiKey) {
      const research = await runServerProductResearch(taskTitle, "STICKERS", language);
      const count = Array.isArray(research.ideas) ? research.ideas.length : 0;
      executedTasks += 1;
      await userDoc.collection("job_runs").add({
        userId: uid,
        taskId: taskDoc.id,
        taskTitle,
        moduleType,
        triggerSource: "CLOUD_SCHEDULER",
        status: "COMPLETED",
        resultSummary: `Generated ${count} original digital product research ideas on server.`,
        createdAt: FieldValue.serverTimestamp(),
      });
      notes.push(`Completed research task: ${taskTitle} (${count} ideas)`);
    } else if (!cfg.geminiApiKey) {
      await userDoc.collection("job_runs").add({
        userId: uid,
        taskId: taskDoc.id,
        taskTitle,
        moduleType,
        triggerSource: "CLOUD_SCHEDULER",
        status: "FAILED",
        resultSummary: "GEMINI_API_KEY missing on backend server.",
        createdAt: FieldValue.serverTimestamp(),
      });
      notes.push(`Failed (missing GEMINI_API_KEY): ${taskTitle}`);
    }
  }

  // Synthesize verified REAL-only Daily Executive Report
  const activeRealOrders = ordersSnap.docs
    .map((d) => d.data())
    .filter((o) => o.status === "PAID" || o.status === "DELIVERED");
  const realRevenueInr = activeRealOrders.reduce((sum, o) => sum + Number(o.grossAmountInr || 0), 0);
  const realProfitInr = activeRealOrders.reduce((sum, o) => sum + Number(o.netProfitInr || 0), 0);

  let dailyReportCreated = false;
  if (cfg.geminiApiKey) {
    const briefing = await runServerDailyBriefing(
      {
        realRevenueInr,
        realProfitInr,
        realOrdersCount: ordersSnap.size,
        realProductsCount: productsSnap.size,
        pendingApprovalsCount: approvalsSnap.size + awaitingApprovalTasks,
      },
      language
    );

    const todayIso = new Date().toISOString().slice(0, 10);
    await userDoc.collection("daily_reports").add({
      userId: uid,
      reportDate: todayIso,
      language,
      headline: String(briefing.headline || "Daily Executive Report").slice(0, 240),
      executiveSummary: String(briefing.executiveSummary || "").slice(0, 4000),
      realRevenueInr,
      realOrdersCount: ordersSnap.size,
      pendingApprovalsCount: approvalsSnap.size + awaitingApprovalTasks,
      actionItems: Array.isArray(briefing.actionItems) ? briefing.actionItems.slice(0, 10) : [],
      createdAt: FieldValue.serverTimestamp(),
    });
    dailyReportCreated = true;
    notes.push("Verified real-only daily report saved to Firestore.");
  }

  return {
    userId: uid,
    executedTasks,
    awaitingApprovalTasks,
    dailyReportCreated,
    notes,
  };
}
