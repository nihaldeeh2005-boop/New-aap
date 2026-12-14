const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_ceo_123";
const BOB_UID = "bob_other_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

const pastDate = (offsetMs = 5000) => new Date(Date.now() - offsetMs);
const futureDate = () => new Date(Date.now() + 120000);

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("products").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("products")
      .doc("prod_1")
      .set({
        userId: ALICE_UID,
        title: "Unauthorized Sticker Pack",
        category: "STICKERS",
        description: "Test",
        outline: "Outline",
        priceInr: 199,
        estimatedCostInr: 20,
        status: "DRAFT",
        dataSource: "REAL",
        seoTags: ["stickers"],
        createdAt: pastDate(),
        updatedAt: pastDate(),
      })
  );
});

test("Products: owner create, partial status update, query list, and security bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  const prodRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("products")
    .doc("prod_1");

  // Valid Kotlin-mirrored create payload (NO `id` field, optional externalUrl omitted)
  await assertSucceeds(
    prodRef.set({
      userId: ALICE_UID,
      title: "Cute Red Panda Sticker Pack",
      category: "STICKERS",
      description: "40 hand-drawn cute animal stickers",
      outline: "40 PNGs + PDF sheet",
      priceInr: 249,
      estimatedCostInr: 25,
      status: "DRAFT",
      dataSource: "REAL",
      seoTags: ["cute stickers", "red panda"],
      createdAt: created,
      updatedAt: created,
    })
  );

  // List query matching Kotlin observeProducts
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("products")
      .orderBy("createdAt", "desc")
      .limit(100)
      .get()
  );

  // Partial update matching Kotlin updateProductStatus
  await assertSucceeds(
    prodRef.update({
      status: "AWAITING_APPROVAL",
      updatedAt: pastDate(1000),
    })
  );

  // Reject mutating immutable dataSource (cannot fake DEMO into REAL)
  await assertFails(
    prodRef.update({
      dataSource: "DEMO",
      updatedAt: pastDate(500),
    })
  );

  // Reject shadow/ghost field injection
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("products")
      .doc("prod_ghost")
      .set({
        userId: ALICE_UID,
        title: "Ghost Field Product",
        category: "EBOOKS",
        description: "Desc",
        outline: "Outline",
        priceInr: 199,
        estimatedCostInr: 10,
        status: "DRAFT",
        dataSource: "REAL",
        seoTags: [],
        isVerified: true,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject tampered future timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("products")
      .doc("prod_future")
      .set({
        userId: ALICE_UID,
        title: "Future Product",
        category: "PLANNERS",
        description: "Desc",
        outline: "Outline",
        priceInr: 299,
        estimatedCostInr: 20,
        status: "DRAFT",
        dataSource: "REAL",
        seoTags: [],
        createdAt: futureDate(),
        updatedAt: futureDate(),
      })
  );

  // Cross-user isolation
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("products")
      .doc("prod_1")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("products")
      .get()
  );
});

test("Orders: owner create, status update, terminal REFUNDED lock, and dataSource immutability", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);
  const orderRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("orders")
    .doc("ord_1");

  await assertSucceeds(
    orderRef.set({
      userId: ALICE_UID,
      orderNumber: "ORD-2026-01",
      productId: "prod_1",
      productTitle: "Cute Red Panda Sticker Pack",
      category: "STICKERS",
      buyerName: "Aarav Verma",
      grossAmountInr: 249,
      platformFeeInr: 24,
      netProfitInr: 225,
      status: "PAID",
      dataSource: "REAL",
      channel: "DIRECT_UPI",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    orderRef.update({
      status: "REFUNDED",
      updatedAt: pastDate(2000),
    })
  );

  // Terminal state lock: REFUNDED order cannot be mutated back
  await assertFails(
    orderRef.update({
      status: "PAID",
      updatedAt: pastDate(1000),
    })
  );
});

test("Approvals: owner create PENDING, single transition to APPROVED, then locked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);
  const appRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("approvals")
    .doc("appr_1");

  // Cannot create directly as APPROVED
  await assertFails(
    appRef.set({
      userId: ALICE_UID,
      title: "Bypass Approval",
      moduleType: "STORE",
      summary: "Attempt direct approval",
      payloadPreview: "{}",
      status: "APPROVED",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    appRef.set({
      userId: ALICE_UID,
      title: "Publish Sticker Pack Listing",
      moduleType: "STORE",
      summary: "Ready for human review before external store publish",
      payloadPreview: "Title + SEO tags",
      status: "PENDING",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    appRef.update({
      status: "APPROVED",
      decisionNote: "Approved by CEO",
      updatedAt: pastDate(2000),
    })
  );

  // Terminal lock prevents re-mutating an APPROVED decision
  await assertFails(
    appRef.update({
      status: "REJECTED",
      decisionNote: "Changed mind",
      updatedAt: pastDate(1000),
    })
  );
});

test("ScheduledTasks, ActivityLogs, DailyReports, and IntegrationSettings CRUD & constraints", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  // ScheduledTask
  const taskRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("scheduled_tasks")
    .doc("task_1");
  await assertSucceeds(
    taskRef.set({
      userId: ALICE_UID,
      title: "Daily Niche Research",
      moduleType: "RESEARCH",
      cadence: "DAILY",
      scheduledTime: "09:00 IST",
      enabled: true,
      requiresApproval: true,
      status: "SCHEDULED",
      lastRunNote: "Awaiting backend webhook trigger",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    taskRef.update({
      enabled: false,
      status: "PAUSED",
      updatedAt: pastDate(1000),
    })
  );

  // ActivityLog (immutable update)
  const logRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("activity_logs")
    .doc("log_1");
  await assertSucceeds(
    logRef.set({
      userId: ALICE_UID,
      moduleType: "SALES",
      actionTitle: "Recorded Verified Order",
      detail: "ORD-2026-01 recorded",
      severity: "SUCCESS",
      dataSource: "REAL",
      createdAt: created,
    })
  );
  await assertFails(logRef.update({ actionTitle: "Tampered Log" }));

  // DailyReport (immutable update)
  const repRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("daily_reports")
    .doc("rep_1");
  await assertSucceeds(
    repRef.set({
      userId: ALICE_UID,
      reportDate: "2026-11-23",
      language: "HI",
      headline: "आज की बिजनेस रिपोर्ट",
      executiveSummary: "कोई फेक सेल नहीं; 1 वेरिफाइड ऑर्डर रिकॉर्ड किया गया।",
      realRevenueInr: 249,
      realOrdersCount: 1,
      pendingApprovalsCount: 0,
      actionItems: ["नए स्टिकर पैक की मंजूरी दें"],
      createdAt: created,
    })
  );
  await assertFails(repRef.update({ realRevenueInr: 999999 }));

  // FileAsset
  const assetRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("file_assets")
    .doc("asset_1");
  await assertSucceeds(
    assetRef.set({
      userId: ALICE_UID,
      productId: "prod_1",
      productTitle: "Cute Red Panda Sticker Pack",
      fileName: "red-panda-stickers-v1.zip",
      mimeType: "application/zip",
      fileSizeKb: 4200,
      storageProvider: "FIREBASE_STORAGE",
      storagePath: "my-bucket/users/alice/red-panda-stickers-v1.zip",
      sha256Checksum: "pending-server-hash",
      status: "LOCAL_DRAFT_ONLY",
      createdAt: created,
      updatedAt: created,
    })
  );

  // QualityReview (immutable update)
  const qaRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("quality_reviews")
    .doc("qa_1");
  await assertSucceeds(
    qaRef.set({
      userId: ALICE_UID,
      productId: "prod_1",
      productTitle: "Cute Red Panda Sticker Pack",
      originalityChecked: true,
      filesCompleteChecked: true,
      pricingVerified: true,
      licenseIncluded: true,
      qualityScore: 92,
      reviewNotes: "Original art and license verified.",
      decision: "PASSED",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(qaRef.update({ qualityScore: 100 }));

  // DigitalDelivery (terminal DELIVERED_VERIFIED lock)
  const delRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("digital_deliveries")
    .doc("del_1");
  await assertSucceeds(
    delRef.set({
      userId: ALICE_UID,
      orderId: "ord_1",
      orderNumber: "ORD-2026-01",
      productTitle: "Cute Red Panda Sticker Pack",
      buyerName: "Aarav Verma",
      deliveryChannel: "BACKEND_SIGNED_LINK",
      assetPath: "my-bucket/users/alice/red-panda-stickers-v1.zip",
      status: "QUEUED_FOR_DISPATCH",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    delRef.update({
      status: "DELIVERED_VERIFIED",
      updatedAt: pastDate(1500),
    })
  );
  await assertFails(
    delRef.update({
      status: "FAILED",
      updatedAt: pastDate(500),
    })
  );

  // JobRunRecord (immutable update)
  const jobRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("job_runs")
    .doc("run_1");
  await assertSucceeds(
    jobRef.set({
      userId: ALICE_UID,
      taskId: "task_1",
      taskTitle: "Daily Niche Research",
      moduleType: "RESEARCH",
      triggerSource: "MANUAL_APP",
      status: "SKIPPED_MISSING_BACKEND",
      resultSummary: "Backend scheduler not verified yet.",
      createdAt: created,
    })
  );
  await assertFails(jobRef.update({ status: "COMPLETED" }));

  // IntegrationSettings (only docId 'config', delete denied)
  const cfgRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("integration_settings")
    .doc("config");
  await assertSucceeds(
    cfgRef.set({
      userId: ALICE_UID,
      storeProvider: "GUMROAD",
      storePublicUrl: "https://aidigitalceo.gumroad.com",
      paymentProvider: "RAZORPAY",
      storageProvider: "FIREBASE_STORAGE",
      storageBucketName: "my-digital-products",
      currency: "INR",
      backendWebhookUrl: "https://api.example.com",
      schedulerTimeIst: "09:00 IST",
      requireApprovalBeforePublish: true,
      requireQaPassBeforePublish: true,
      requireApprovalBeforeSpend: true,
      requireApprovalBeforeSupportSend: true,
      demoModeEnabled: false,
      backendConnectionStatus: "CONFIGURED_UNTESTED",
      storeConnectionStatus: "CONFIGURED_UNTESTED",
      paymentConnectionStatus: "CONFIGURED_UNTESTED",
      storageConnectionStatus: "CONFIGURED_UNTESTED",
      schedulerConnectionStatus: "CONFIGURED_UNTESTED",
      missingCredentials: ["GUMROAD_ACCESS_TOKEN (server .env)"],
      lastTestSummary: "Awaiting live connection test.",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    cfgRef.update({
      demoModeEnabled: true,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(cfgRef.delete());
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("integration_settings")
      .doc("config")
      .get()
  );
});
