import * as admin from "firebase-admin";
import { getFirestore } from "firebase-admin/firestore";

export interface ServerConfig {
  port: number;
  firebaseProjectId: string;
  firebaseDatabaseId: string;
  geminiApiKey: string;
  gumroadAccessToken: string;
  gumroadWebhookSecret: string;
  razorpayWebhookSecret: string;
  stripeWebhookSecret: string;
  storageBucketName: string;
  schedulerAuthSecret: string;
  allowedOrigin: string;
}

export function loadConfig(): ServerConfig {
  return {
    port: parseInt(process.env.PORT || "8080", 10),
    firebaseProjectId: process.env.FIREBASE_PROJECT_ID || "gen-lang-client-0593180019",
    firebaseDatabaseId:
      process.env.FIREBASE_DATABASE_ID ||
      "ai-studio-android-aidigita-97402a6c-a9df-4523-8db0-9889b35a8840",
    geminiApiKey: (process.env.GEMINI_API_KEY || "").trim(),
    gumroadAccessToken: (process.env.GUMROAD_ACCESS_TOKEN || "").trim(),
    gumroadWebhookSecret: (process.env.GUMROAD_WEBHOOK_SECRET || "").trim(),
    razorpayWebhookSecret: (process.env.RAZORPAY_WEBHOOK_SECRET || "").trim(),
    stripeWebhookSecret: (process.env.STRIPE_WEBHOOK_SECRET || "").trim(),
    storageBucketName: (process.env.STORAGE_BUCKET_NAME || "").trim(),
    schedulerAuthSecret: (process.env.SCHEDULER_AUTH_SECRET || "").trim(),
    allowedOrigin: (process.env.ALLOWED_ORIGIN || "").trim(),
  };
}

let initialized = false;

export function getAdminApp(): admin.app.App {
  if (!initialized) {
    const cfg = loadConfig();
    if (admin.apps.length === 0) {
      admin.initializeApp({
        projectId: cfg.firebaseProjectId,
        storageBucket: cfg.storageBucketName || undefined,
      });
    }
    initialized = true;
  }
  return admin.app();
}

export function getNamedFirestore() {
  const cfg = loadConfig();
  return getFirestore(getAdminApp(), cfg.firebaseDatabaseId);
}

export interface SetupReadinessReport {
  geminiConfigured: boolean;
  gumroadConfigured: boolean;
  paymentWebhookConfigured: boolean;
  storageConfigured: boolean;
  schedulerConfigured: boolean;
  missingCredentials: string[];
}

export function getSetupReadiness(
  requestedStoreProvider?: string,
  requestedPaymentProvider?: string,
  requestedStorageProvider?: string,
  requestedBucket?: string
): SetupReadinessReport {
  const cfg = loadConfig();
  const missing: string[] = [];

  const geminiConfigured = cfg.geminiApiKey.length > 0;
  if (!geminiConfigured) missing.push("GEMINI_API_KEY (server .env)");

  const store = (requestedStoreProvider || "GUMROAD").toUpperCase();
  const gumroadConfigured = store === "GUMROAD" && cfg.gumroadAccessToken.length > 0;
  if (store === "NONE") {
    missing.push("STORE_PROVIDER (select Gumroad / Shopify / Etsy / Payhip)");
  } else if (store === "GUMROAD" && !gumroadConfigured) {
    missing.push("GUMROAD_ACCESS_TOKEN (server .env)");
  } else if (store !== "GUMROAD") {
    missing.push(`${store}_API_CREDENTIALS (server .env)`);
  }

  const payment = (requestedPaymentProvider || "NONE").toUpperCase();
  let paymentWebhookConfigured = false;
  if (payment === "RAZORPAY") {
    paymentWebhookConfigured = cfg.razorpayWebhookSecret.length > 0;
    if (!paymentWebhookConfigured) missing.push("RAZORPAY_WEBHOOK_SECRET (server .env)");
  } else if (payment === "STRIPE") {
    paymentWebhookConfigured = cfg.stripeWebhookSecret.length > 0;
    if (!paymentWebhookConfigured) missing.push("STRIPE_WEBHOOK_SECRET (server .env)");
  } else if (payment === "NONE") {
    missing.push("PAYMENT_PROVIDER (select Razorpay / Stripe / Lemon Squeezy)");
  } else {
    missing.push(`${payment}_WEBHOOK_SECRET (server .env)`);
  }

  const storage = (requestedStorageProvider || "NONE").toUpperCase();
  const bucket = cfg.storageBucketName || (requestedBucket || "").trim();
  const storageConfigured = storage !== "NONE" && bucket.length > 0;
  if (storage === "NONE") {
    missing.push("STORAGE_PROVIDER (select Firebase Storage / R2 / S3)");
  } else if (bucket.length === 0) {
    missing.push("STORAGE_BUCKET_NAME (server .env)");
  }

  const schedulerConfigured = cfg.schedulerAuthSecret.length >= 16;
  if (!schedulerConfigured) {
    missing.push("SCHEDULER_AUTH_SECRET (min 16 chars in server .env)");
  }

  return {
    geminiConfigured,
    gumroadConfigured,
    paymentWebhookConfigured,
    storageConfigured,
    schedulerConfigured,
    missingCredentials: missing,
  };
}
