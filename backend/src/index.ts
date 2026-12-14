import express, { Request, Response } from "express";
import { FieldValue } from "firebase-admin/firestore";
import {
  AuthenticatedRequest,
  requireFirebaseAuth,
  requireSchedulerSecret,
  verifyHmacSha256Hex,
} from "./authMiddleware";
import { getNamedFirestore, getSetupReadiness, loadConfig } from "./config";
import {
  runServerDailyBriefing,
  runServerMarketingDraft,
  runServerProductCreator,
  runServerProductResearch,
  runServerQualityAudit,
  runServerSupportDraft,
} from "./modules/geminiServer";
import { publishAuthorizedListing, testGumroadConnection } from "./modules/gumroadCommerce";
import { executeDailyJobsForUser } from "./modules/schedulerJobs";
import { dispatchDigitalDelivery, testStorageBucketConnection } from "./modules/storageAndDelivery";

const app = express();

// Capture raw body for HMAC webhook verification while capping payload size
app.use(
  express.json({
    limit: "256kb",
    verify: (req, _res, buf) => {
      (req as Request & { rawBody?: Buffer }).rawBody = buf;
    },
  })
);

// Explicit allowlisted CORS only when ALLOWED_ORIGIN is configured (never wildcard with auth)
app.use((req, res, next) => {
  const allowedOrigin = loadConfig().allowedOrigin;
  if (allowedOrigin && req.headers.origin === allowedOrigin) {
    res.setHeader("Access-Control-Allow-Origin", allowedOrigin);
    res.setHeader("Vary", "Origin");
    res.setHeader("Access-Control-Allow-Headers", "Authorization, Content-Type");
    res.setHeader("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
  }
  if (req.method === "OPTIONS") {
    res.status(204).end();
    return;
  }
  next();
});

// 1. Public health endpoint (exposes zero secrets)
app.get("/api/v1/health", (_req: Request, res: Response) => {
  res.json({
    service: "ai-digital-ceo-backend",
    status: "ok",
    timestamp: new Date().toISOString(),
  });
});

// 2. Live Integration Connection Test (Authenticated with Firebase ID Token)
app.post("/api/v1/integrations/test", requireFirebaseAuth, async (req: AuthenticatedRequest, res: Response) => {
  try {
    const storeProvider = String(req.body?.storeProvider || "NONE").toUpperCase();
    const paymentProvider = String(req.body?.paymentProvider || "NONE").toUpperCase();
    const storageProvider = String(req.body?.storageProvider || "NONE").toUpperCase();
    const storageBucketName = String(req.body?.storageBucketName || "").trim();

    const readiness = getSetupReadiness(
      storeProvider,
      paymentProvider,
      storageProvider,
      storageBucketName
    );

    const gumroadTest =
      storeProvider === "GUMROAD"
        ? await testGumroadConnection()
        : {
            connected: false,
            status: storeProvider === "NONE" ? "NOT_CONFIGURED" : "CONFIGURED_UNTESTED",
            message:
              storeProvider === "NONE"
                ? "No store provider selected."
                : `${storeProvider} live adapter requires server credentials.`,
          };

    const storageTest =
      storageProvider === "FIREBASE_STORAGE"
        ? await testStorageBucketConnection(storageBucketName)
        : {
            connected: false,
            status: storageProvider === "NONE" ? "NOT_CONFIGURED" : "CONFIGURED_UNTESTED",
            message:
              storageProvider === "NONE"
                ? "No storage provider selected."
                : `${storageProvider} bucket configured — verify server credentials.`,
          };

    const paymentStatus =
      paymentProvider === "NONE"
        ? "NOT_CONFIGURED"
        : readiness.paymentWebhookConfigured
          ? "VERIFIED"
          : "NOT_CONFIGURED";

    const schedulerStatus = readiness.schedulerConfigured ? "VERIFIED" : "NOT_CONFIGURED";

    const verifiedCount = [
      "VERIFIED", // backend itself responded cleanly with verified Firebase token
      gumroadTest.status,
      paymentStatus,
      storageTest.status,
      schedulerStatus,
    ].filter((s) => s === "VERIFIED").length;

    res.json({
      backendStatus: "VERIFIED",
      storeStatus: gumroadTest.status,
      paymentStatus,
      storageStatus: storageTest.status,
      schedulerStatus,
      geminiConfigured: readiness.geminiConfigured,
      missingCredentials: readiness.missingCredentials,
      summary: `Live test complete: ${verifiedCount}/5 modules verified. ${
        readiness.missingCredentials.length === 0
          ? "All server credentials configured."
          : `${readiness.missingCredentials.length} server credential(s) still missing.`
      }`,
    });
  } catch (err) {
    res.status(500).json({ error: `Integration test error: ${(err as Error).message}` });
  }
});

// 3. Server-Side Gemini AI Modules (Authenticated; GEMINI_API_KEY stays strictly on server)
app.post("/api/v1/research", requireFirebaseAuth, async (req: AuthenticatedRequest, res: Response) => {
  try {
    const lang = req.body?.language === "EN" ? "EN" : "HI";
    const result = await runServerProductResearch(
      String(req.body?.niche || ""),
      String(req.body?.category || "STICKERS"),
      lang
    );
    res.json(result);
  } catch (err) {
    res.status(503).json({ error: (err as Error).message });
  }
});

app.post("/api/v1/creator", requireFirebaseAuth, async (req: AuthenticatedRequest, res: Response) => {
  try {
    const concept = String(req.body?.concept || "").trim();
    if (concept.length < 3) {
      res.status(400).json({ error: "Product concept must be at least 3 characters." });
      return;
    }
    const lang = req.body?.language === "EN" ? "EN" : "HI";
    const result = await runServerProductCreator(concept, String(req.body?.category || "STICKERS"), lang);
    res.json(result);
  } catch (err) {
    res.status(503).json({ error: (err as Error).message });
  }
});

app.post("/api/v1/qa-review", requireFirebaseAuth, async (req: AuthenticatedRequest, res: Response) => {
  try {
    const lang = req.body?.language === "EN" ? "EN" : "HI";
    const result = await runServerQualityAudit(
      {
        title: String(req.body?.title || ""),
        category: String(req.body?.category || "STICKERS"),
        description: String(req.body?.description || ""),
        outline: String(req.body?.outline || ""),
        priceInr: Number(req.body?.priceInr || 0),
      },
      lang
    );
    res.json(result);
  } catch (err) {
    res.status(503).json({ error: (err as Error).message });
  }
});

app.post("/api/v1/listing-publish", requireFirebaseAuth, async (req: AuthenticatedRequest, res: Response) => {
  try {
    const productId = String(req.body?.productId || "").trim();
    const approvalId = String(req.body?.approvalId || "").trim();
    if (!productId || !approvalId) {
      res.status(400).json({ error: "productId and approved approvalId are required." });
      return;
    }
    const result = await publishAuthorizedListing(req.uid!, productId, approvalId);
    res.status(result.published ? 200 : 403).json(result);
  } catch (err) {
    res.status(500).json({ error: (err as Error).message });
  }
});

app.post("/api/v1/marketing", requireFirebaseAuth, async (req: AuthenticatedRequest, res: Response) => {
  try {
    const lang = req.body?.language === "EN" ? "EN" : "HI";
    const result = await runServerMarketingDraft(
      String(req.body?.productTitle || ""),
      String(req.body?.category || "STICKERS"),
      String(req.body?.offerNote || ""),
      lang
    );
    res.json(result);
  } catch (err) {
    res.status(503).json({ error: (err as Error).message });
  }
});

app.post("/api/v1/support", requireFirebaseAuth, async (req: AuthenticatedRequest, res: Response) => {
  try {
    const lang = req.body?.language === "EN" ? "EN" : "HI";
    const result = await runServerSupportDraft(
      String(req.body?.customerMessage || ""),
      String(req.body?.productContext || ""),
      lang
    );
    res.json(result);
  } catch (err) {
    res.status(503).json({ error: (err as Error).message });
  }
});

app.post("/api/v1/deliver", requireFirebaseAuth, async (req: AuthenticatedRequest, res: Response) => {
  try {
    const orderId = String(req.body?.orderId || "").trim();
    if (!orderId) {
      res.status(400).json({ error: "orderId is required." });
      return;
    }
    const result = await dispatchDigitalDelivery(req.uid!, orderId);
    res.json(result);
  } catch (err) {
    res.status(500).json({ error: (err as Error).message });
  }
});

app.post("/api/v1/reports/daily", requireFirebaseAuth, async (req: AuthenticatedRequest, res: Response) => {
  try {
    const lang = req.body?.language === "EN" ? "EN" : "HI";
    const result = await runServerDailyBriefing(
      {
        realRevenueInr: Number(req.body?.realRevenueInr || 0),
        realProfitInr: Number(req.body?.realProfitInr || 0),
        realOrdersCount: Number(req.body?.realOrdersCount || 0),
        realProductsCount: Number(req.body?.realProductsCount || 0),
        pendingApprovalsCount: Number(req.body?.pendingApprovalsCount || 0),
      },
      lang
    );
    res.json(result);
  } catch (err) {
    res.status(503).json({ error: (err as Error).message });
  }
});

// 4. Verified Payment Webhook (Razorpay HMAC-SHA256 verified -> records REAL order -> triggers digital delivery)
app.post("/api/v1/webhooks/payment", async (req: Request, res: Response) => {
  const cfg = loadConfig();
  const signature = String(req.headers["x-razorpay-signature"] || "");
  const rawBody = (req as Request & { rawBody?: Buffer }).rawBody;

  if (!cfg.razorpayWebhookSecret) {
    res.status(503).json({ error: "RAZORPAY_WEBHOOK_SECRET is not configured on the server." });
    return;
  }
  if (!rawBody || !verifyHmacSha256Hex(rawBody, cfg.razorpayWebhookSecret, signature)) {
    res.status(401).json({ error: "Invalid payment webhook signature." });
    return;
  }

  try {
    const event = req.body;
    const payment = event?.payload?.payment?.entity;
    const targetUserId = String(payment?.notes?.userId || "").trim();
    if (!payment || !targetUserId) {
      res.status(400).json({ error: "Missing payment entity or notes.userId." });
      return;
    }

    const grossInr = Number(payment.amount || 0) / 100;
    const feeInr = Number(payment.fee || 0) / 100;
    const db = getNamedFirestore();
    const orderRef = await db.collection("users").doc(targetUserId).collection("orders").add({
      userId: targetUserId,
      orderNumber: String(payment.order_id || payment.id).slice(0, 64),
      productId: String(payment.notes?.productId || "webhook_order").slice(0, 128),
      productTitle: String(payment.notes?.productTitle || "Digital Download").slice(0, 140),
      category: String(payment.notes?.category || "STICKERS"),
      buyerName: String(payment.email || "Verified Buyer").slice(0, 120),
      grossAmountInr: grossInr,
      platformFeeInr: feeInr,
      netProfitInr: grossInr - feeInr,
      status: "PAID",
      dataSource: "REAL",
      channel: "DIRECT_UPI",
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });

    const delivery = await dispatchDigitalDelivery(targetUserId, orderRef.id);
    res.json({ received: true, orderId: orderRef.id, deliveryStatus: delivery.status });
  } catch (err) {
    res.status(500).json({ error: (err as Error).message });
  }
});

// 5. Cloud Scheduler Daily Job Endpoint (Constant-time secret protected)
app.post("/api/v1/scheduler/daily-run", requireSchedulerSecret, async (req: Request, res: Response) => {
  try {
    const targetUid = String(req.body?.userId || "").trim();
    const lang = req.body?.language === "EN" ? "EN" : "HI";
    if (!targetUid) {
      res.status(400).json({ error: "userId is required in Cloud Scheduler payload." });
      return;
    }
    const summary = await executeDailyJobsForUser(targetUid, lang);
    res.json(summary);
  } catch (err) {
    res.status(500).json({ error: (err as Error).message });
  }
});

const cfg = loadConfig();
app.listen(cfg.port, () => {
  console.log(`AI Digital CEO backend listening on port ${cfg.port}`);
});
