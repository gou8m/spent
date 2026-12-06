import { createHmac, timingSafeEqual } from "node:crypto";
import { prisma } from "@/lib/db";

/** What a mail event means for our log. Anything else (clicked, opened...) is ignored. */
const EVENT_STATUS: Record<string, string> = {
  "email.sent": "sent",
  "email.delivered": "delivered",
  "email.delivery_delayed": "delayed",
  "email.bounced": "bounced",
  "email.complained": "complained",
  "email.failed": "failed",
  "email.suppressed": "bounced",
};

// A later event never moves an email backwards (a late "sent" must not undo "delivered").
const RANK: Record<string, number> = { failed: 0, sent: 1, delayed: 2, delivered: 3, bounced: 4, complained: 5 };

/** Records an email we handed to the mail service. Never throws: logging must not stop an email. */
export async function logEmail(kind: string, toEmail: string, resendId: string | null, status = "sent", detail?: string) {
  try {
    await prisma.emailLog.create({ data: { kind, toEmail: toEmail.toLowerCase(), resendId, status, detail: detail?.slice(0, 300) } });
  } catch (err) {
    console.error("[email-log] could not record:", err);
  }
}

/** True when this address bounced hard or complained before: mailing it again only hurts our sender reputation. */
export async function addressIsSuppressed(toEmail: string): Promise<boolean> {
  try {
    return (await prisma.emailLog.count({ where: { toEmail: toEmail.toLowerCase(), status: { in: ["bounced", "complained"] } } })) > 0;
  } catch {
    return false;
  }
}

export async function applyMailEvent(type: string, resendId: string, detail?: string) {
  const status = EVENT_STATUS[type];
  if (!status) return false;
  const row = await prisma.emailLog.findUnique({ where: { resendId }, select: { id: true, status: true } });
  if (!row) return false;
  if ((RANK[status] ?? 0) < (RANK[row.status] ?? 0)) return true;
  await prisma.emailLog.update({ where: { id: row.id }, data: { status, detail: detail?.slice(0, 300) } });
  return true;
}

/** Checks a Resend (Svix) webhook signature: the id, timestamp and body signed with the webhook secret, within 5 minutes. */
export function verifyWebhook(secret: string, headers: { id: string | null; timestamp: string | null; signature: string | null }, body: string, now = Date.now()): boolean {
  const { id, timestamp, signature } = headers;
  if (!id || !timestamp || !signature) return false;
  const ts = Number(timestamp);
  if (!Number.isFinite(ts) || Math.abs(now / 1000 - ts) > 300) return false;
  const key = Buffer.from(secret.replace(/^whsec_/, ""), "base64");
  const expected = createHmac("sha256", key).update(`${id}.${timestamp}.${body}`).digest();
  return signature.split(" ").some((part) => {
    const [version, sig] = part.split(",");
    if (version !== "v1" || !sig) return false;
    const given = Buffer.from(sig, "base64");
    return given.length === expected.length && timingSafeEqual(given, expected);
  });
}
