import { SignJWT, importPKCS8 } from "jose";

/**
 * Sends to Firebase Cloud Messaging over its HTTP API, signed with the service account in
 * FIREBASE_SERVICE_ACCOUNT (the whole JSON key file, kept only in the host's settings).
 */
interface ServiceAccount {
  project_id: string;
  client_email: string;
  private_key: string;
}

function serviceAccount(): ServiceAccount | null {
  try {
    const parsed = JSON.parse(process.env.FIREBASE_SERVICE_ACCOUNT ?? "") as ServiceAccount;
    return parsed.project_id && parsed.client_email && parsed.private_key ? parsed : null;
  } catch {
    // Never log the value: it holds a private key.
    return null;
  }
}

export function pushConfigured(): boolean {
  return serviceAccount() !== null;
}

let cached: { token: string; expiresAt: number } | null = null;

async function accessToken(account: ServiceAccount): Promise<string> {
  if (cached && cached.expiresAt > Date.now() + 60_000) return cached.token;
  const assertion = await new SignJWT({ scope: "https://www.googleapis.com/auth/firebase.messaging" })
    .setProtectedHeader({ alg: "RS256", typ: "JWT" })
    .setIssuer(account.client_email)
    .setSubject(account.client_email)
    .setAudience("https://oauth2.googleapis.com/token")
    .setIssuedAt()
    .setExpirationTime("1h")
    .sign(await importPKCS8(account.private_key, "RS256"));
  const res = await fetch("https://oauth2.googleapis.com/token", {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({ grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer", assertion }),
  });
  if (!res.ok) throw new Error(`Google sign-in for messaging failed (${res.status})`);
  const body = (await res.json()) as { access_token: string; expires_in: number };
  cached = { token: body.access_token, expiresAt: Date.now() + body.expires_in * 1000 };
  return cached.token;
}

/** "dead" means the phone no longer has this app, so its token should be forgotten. */
export type SendResult = "sent" | "dead" | "failed";

export async function sendToDevice(deviceToken: string, data: Record<string, string>): Promise<SendResult> {
  const account = serviceAccount();
  if (!account) return "failed";
  try {
    const res = await fetch(`https://fcm.googleapis.com/v1/projects/${account.project_id}/messages:send`, {
      method: "POST",
      headers: { Authorization: `Bearer ${await accessToken(account)}`, "Content-Type": "application/json" },
      // Data only, so the app decides how to show it (and shows nothing if signed out).
      body: JSON.stringify({ message: { token: deviceToken, data, android: { priority: "high", ttl: "86400s" } } }),
    });
    if (res.ok) return "sent";
    const text = await res.text();
    if (res.status === 404 || text.includes("UNREGISTERED")) return "dead";
    console.error("[push] send failed", res.status, text.slice(0, 300));
    return "failed";
  } catch (err) {
    console.error("[push] send failed", err);
    return "failed";
  }
}
