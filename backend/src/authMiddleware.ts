import * as crypto from "crypto";
import { Request, Response, NextFunction } from "express";
import { getAdminApp, loadConfig } from "./config";

export interface AuthenticatedRequest extends Request {
  uid?: string;
  userEmail?: string;
}

export async function requireFirebaseAuth(
  req: AuthenticatedRequest,
  res: Response,
  next: NextFunction
): Promise<void> {
  const authHeader = req.headers.authorization || "";
  if (!authHeader.startsWith("Bearer ")) {
    res.status(401).json({ error: "Missing Bearer Firebase ID token." });
    return;
  }

  const token = authHeader.slice(7).trim();
  if (!token) {
    res.status(401).json({ error: "Empty Bearer token." });
    return;
  }

  try {
    const decoded = await getAdminApp().auth().verifyIdToken(token, true);
    req.uid = decoded.uid;
    req.userEmail = decoded.email;
    next();
  } catch {
    res.status(401).json({ error: "Invalid or expired Firebase ID token." });
  }
}

export function timingSafeEqualsString(a: string, b: string): boolean {
  const bufA = Buffer.from(a, "utf8");
  const bufB = Buffer.from(b, "utf8");
  if (bufA.length !== bufB.length) return false;
  return crypto.timingSafeEqual(bufA, bufB);
}

export function requireSchedulerSecret(
  req: Request,
  res: Response,
  next: NextFunction
): void {
  const expected = loadConfig().schedulerAuthSecret;
  if (!expected || expected.length < 16) {
    res.status(503).json({
      error: "SCHEDULER_AUTH_SECRET is not configured on the server.",
      status: "SKIPPED_MISSING_BACKEND",
    });
    return;
  }
  const provided = String(req.headers["x-scheduler-secret"] || "");
  if (!provided || !timingSafeEqualsString(provided, expected)) {
    res.status(403).json({ error: "Invalid scheduler authorization secret." });
    return;
  }
  next();
}

export function verifyHmacSha256Hex(
  rawBody: Buffer,
  secret: string,
  providedHexSignature: string
): boolean {
  if (!secret || !providedHexSignature) return false;
  const expectedHex = crypto
    .createHmac("sha256", secret)
    .update(rawBody)
    .digest("hex");
  return timingSafeEqualsString(expectedHex, providedHexSignature.trim());
}
