import { prisma } from "@/lib/db";
import { sendWrappedEmail } from "@/lib/email";
import { signWrappedToken, wrappedUrl, WRAPPED_FROM, WRAPPED_MIN_ENTRIES, WRAPPED_YEAR } from "@/lib/wrapped";
import { countEntries } from "@/lib/wrapped-data";

/**
 * Sends the Wrapped email on its own: the daily morning job calls this, and it only acts from 30 December to 3 January.
 * The first morning sends everything; the later ones pick up anything that failed. The email log makes sure nobody
 * gets it twice.
 */
export const WRAPPED_MAIL_KIND = `wrapped ${WRAPPED_YEAR}`;
const MAIL_UNTIL = new Date(`${WRAPPED_YEAR + 1}-01-04T00:00:00+05:30`);
// Stays inside the mail service's daily allowance and the job's one minute; the rest goes the next morning.
const PER_RUN = 60;
const GAP_MS = 600;

export const wrappedMailDue = (now: Date) => now >= WRAPPED_FROM && now < MAIL_UNTIL;

export async function sendWrappedMails(now = new Date()): Promise<{ sent: number; failed: number } | null> {
  if (!wrappedMailDue(now)) return null;
  const [users, done] = await Promise.all([
    prisma.user.findMany({ where: { emailVerified: { not: null }, deletionDueAt: null }, select: { id: true, email: true, name: true }, orderBy: { createdAt: "asc" } }),
    prisma.emailLog.findMany({ where: { kind: WRAPPED_MAIL_KIND, status: { not: "failed" } }, select: { toEmail: true } }),
  ]);
  const already = new Set(done.map((d) => d.toEmail));
  let sent = 0;
  let failed = 0;
  for (const user of users.filter((u) => !already.has(u.email.toLowerCase())).slice(0, PER_RUN)) {
    try {
      const ready = (await countEntries(user.id)) >= WRAPPED_MIN_ENTRIES;
      await sendWrappedEmail(user.email, user.name, wrappedUrl(await signWrappedToken(user.id)), ready, WRAPPED_MAIL_KIND);
      sent++;
    } catch (err) {
      failed++;
      console.error("[wrapped-send]", err);
    }
    await new Promise((resolve) => setTimeout(resolve, GAP_MS));
  }
  return { sent, failed };
}
