import { prisma } from "@/lib/db";
import { sendWrappedEmail } from "@/lib/email";
import { pushConfigured, sendToDevice } from "@/lib/fcm";
import { wrappedFrom, wrappedPush, wrappedYear, WRAPPED_LINK, WRAPPED_MIN_ENTRIES } from "@/lib/wrapped";
import { countEntries } from "@/lib/wrapped-data";

/**
 * Sends the Wrapped email on its own: the daily morning job calls this, and each year it only acts from 30 December to
 * 3 January. The first morning sends everything; the later ones pick up anything that failed. The email log makes sure nobody
 * gets it twice.
 */
// Stays inside the mail service's daily allowance and the job's one minute; the rest goes the next morning.
const PER_RUN = 60;
const GAP_MS = 600;

export function wrappedMailDue(now: Date): boolean {
  const year = wrappedYear(now);
  return now >= wrappedFrom(year) && now < new Date(`${year + 1}-01-04T00:00:00+05:30`);
}

export async function sendWrappedMails(now = new Date()): Promise<{ sent: number; failed: number } | null> {
  if (!wrappedMailDue(now)) return null;
  const year = wrappedYear(now);
  const kind = `wrapped ${year}`; // one per person per year
  const [users, done] = await Promise.all([
    prisma.user.findMany({ where: { emailVerified: { not: null }, deletionDueAt: null }, select: { id: true, email: true, name: true }, orderBy: { createdAt: "asc" } }),
    prisma.emailLog.findMany({ where: { kind, status: { not: "failed" } }, select: { toEmail: true } }),
  ]);
  const already = new Set(done.map((d) => d.toEmail));
  let sent = 0;
  let failed = 0;
  for (const user of users.filter((u) => !already.has(u.email.toLowerCase())).slice(0, PER_RUN)) {
    try {
      const ready = (await countEntries(user.id, year)) >= WRAPPED_MIN_ENTRIES;
      await sendWrappedEmail(user.email, user.name, WRAPPED_LINK, ready, year, kind);
      sent++;
    } catch (err) {
      failed++;
      console.error("[wrapped-send]", err);
    }
    await new Promise((resolve) => setTimeout(resolve, GAP_MS));
  }
  return { sent, failed };
}

/**
 * The same days, the phone notification: once per person, to every phone they allowed alerts on. The "already sent"
 * record is claimed before sending, and given back if nothing got through, so the next morning tries again.
 */
export async function sendWrappedPushes(now = new Date()): Promise<{ sent: number } | null> {
  if (!wrappedMailDue(now) || !pushConfigured()) return null;
  const devices = await prisma.pushDevice.findMany({ where: { user: { deletionDueAt: null } }, select: { token: true, userId: true } });
  const byUser = new Map<string, string[]>();
  for (const d of devices) byUser.set(d.userId, [...(byUser.get(d.userId) ?? []), d.token]);
  const year = wrappedYear(now);
  const { alertId } = wrappedPush(true, year);
  let sent = 0;
  for (const [userId, tokens] of byUser) {
    try {
      const claimed = await prisma.pushSent.create({ data: { userId, alertId } }).then(() => true, () => false);
      if (!claimed) continue;
      const message = wrappedPush((await countEntries(userId, year)) >= WRAPPED_MIN_ENTRIES, year);
      let reached = 0;
      const dead: string[] = [];
      for (const token of tokens) {
        const result = await sendToDevice(token, { ...message, uid: userId });
        if (result === "sent") reached++;
        if (result === "dead") dead.push(token);
      }
      if (dead.length) await prisma.pushDevice.deleteMany({ where: { token: { in: dead } } });
      if (reached === 0 && dead.length < tokens.length) await prisma.pushSent.deleteMany({ where: { userId, alertId } });
      sent += reached;
    } catch (err) {
      console.error("[wrapped-push]", err);
    }
  }
  return { sent };
}
