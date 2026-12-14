import { FieldValue } from "firebase-admin/firestore";
import { getAdminApp, getNamedFirestore, loadConfig } from "../config";

export interface StorageTestResult {
  connected: boolean;
  status: "VERIFIED" | "NOT_CONFIGURED" | "TEST_FAILED";
  message: string;
}

export async function testStorageBucketConnection(
  requestedBucket?: string
): Promise<StorageTestResult> {
  const bucketName = (loadConfig().storageBucketName || requestedBucket || "").trim();
  if (!bucketName) {
    return {
      connected: false,
      status: "NOT_CONFIGURED",
      message: "STORAGE_BUCKET_NAME is missing from server environment variables.",
    };
  }

  try {
    const bucket = getAdminApp().storage().bucket(bucketName);
    const [exists] = await bucket.exists();
    if (!exists) {
      return {
        connected: false,
        status: "TEST_FAILED",
        message: `Storage bucket '${bucketName}' was not found or service account lacks access.`,
      };
    }
    return {
      connected: true,
      status: "VERIFIED",
      message: `Storage bucket '${bucketName}' verified live.`,
    };
  } catch (err) {
    return {
      connected: false,
      status: "TEST_FAILED",
      message: `Storage verification failed: ${(err as Error).message}`,
    };
  }
}

/**
 * Automated digital product delivery for a verified PAID real order.
 * Generates a 24-hour signed download URL ONLY if the file genuinely exists in cloud storage.
 * Never fakes DELIVERED_VERIFIED if storage or file object is missing.
 */
export async function dispatchDigitalDelivery(
  uid: string,
  orderId: string
): Promise<{ status: string; downloadUrl?: string; reason: string }> {
  const db = getNamedFirestore();
  const userDoc = db.collection("users").doc(uid);

  const orderSnap = await userDoc.collection("orders").doc(orderId).get();
  if (!orderSnap.exists) {
    return { status: "FAILED", reason: "Order not found." };
  }
  const order = orderSnap.data()!;
  if (order.dataSource !== "REAL" || (order.status !== "PAID" && order.status !== "DELIVERED")) {
    return {
      status: "FAILED",
      reason: "Digital delivery only dispatches for verified REAL orders with PAID/DELIVERED status.",
    };
  }

  const bucketName = loadConfig().storageBucketName;
  if (!bucketName) {
    const reason = "STORAGE_BUCKET_NAME is not configured on the backend server. Delivery was not faked.";
    await userDoc.collection("digital_deliveries").add({
      userId: uid,
      orderId,
      orderNumber: String(order.orderNumber || orderId),
      productTitle: String(order.productTitle || "Digital Product"),
      buyerName: String(order.buyerName || "Buyer"),
      deliveryChannel: "UNCONFIGURED",
      assetPath: "unconfigured",
      status: "AWAITING_BACKEND_SETUP",
      failureReason: reason,
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });
    return { status: "AWAITING_BACKEND_SETUP", reason };
  }

  // Locate registered file asset for this product
  const assetSnap = await userDoc
    .collection("file_assets")
    .where("productTitle", "==", order.productTitle)
    .limit(1)
    .get();

  if (assetSnap.empty) {
    const reason = `No file asset registered for '${order.productTitle}'.`;
    await userDoc.collection("digital_deliveries").add({
      userId: uid,
      orderId,
      orderNumber: String(order.orderNumber || orderId),
      productTitle: String(order.productTitle || "Digital Product"),
      buyerName: String(order.buyerName || "Buyer"),
      deliveryChannel: "BACKEND_SIGNED_LINK",
      assetPath: "missing",
      status: "FAILED",
      failureReason: reason,
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });
    return { status: "FAILED", reason };
  }

  const asset = assetSnap.docs[0].data();
  const objectPath = String(asset.storagePath || "").replace(`${bucketName}/`, "");
  const file = getAdminApp().storage().bucket(bucketName).file(objectPath);
  const [exists] = await file.exists();

  if (!exists) {
    const reason = `File object '${objectPath}' has not been uploaded to bucket '${bucketName}' yet.`;
    await userDoc.collection("digital_deliveries").add({
      userId: uid,
      orderId,
      orderNumber: String(order.orderNumber || orderId),
      productTitle: String(order.productTitle || "Digital Product"),
      buyerName: String(order.buyerName || "Buyer"),
      deliveryChannel: "BACKEND_SIGNED_LINK",
      assetPath: objectPath,
      status: "FAILED",
      failureReason: reason,
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });
    return { status: "FAILED", reason };
  }

  const [signedUrl] = await file.getSignedUrl({
    action: "read",
    expires: Date.now() + 24 * 60 * 60 * 1000,
  });

  await userDoc.collection("digital_deliveries").add({
    userId: uid,
    orderId,
    orderNumber: String(order.orderNumber || orderId),
    productTitle: String(order.productTitle || "Digital Product"),
    buyerName: String(order.buyerName || "Buyer"),
    deliveryChannel: "BACKEND_SIGNED_LINK",
    assetPath: objectPath,
    status: "DELIVERED_VERIFIED",
    createdAt: FieldValue.serverTimestamp(),
    updatedAt: FieldValue.serverTimestamp(),
  });

  await userDoc.collection("orders").doc(orderId).update({
    status: "DELIVERED",
    updatedAt: FieldValue.serverTimestamp(),
  });

  return {
    status: "DELIVERED_VERIFIED",
    downloadUrl: signedUrl,
    reason: "Signed 24-hour digital download URL generated and verified.",
  };
}
