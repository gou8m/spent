import { after } from "next/server";
import { prisma } from "@/lib/db";
import { getNotifications } from "@/lib/data/notifications";
import { pushConfigured, sendToDevice } from "@/lib/fcm";
import { PUSH_KINDS, pushText } from "@/lib/push-text";

// Not a "use server" file on purpose: these take any user id and must never be callable from outside.

/** More new alerts than this arrive as one summary instead of a pile. */
const MAX_SINGLE = 3;

/**
 * Pushes this person's alerts that have not been pushed yet. An alert is pushed once for as long as it stays
 * true; once it clears, it may be pushed again. The in-app rules decide what is an alert, so the switches in
 * Preferences, muted people and "mark all read" all apply. Returns how many messages went out.
 */
export async function pushForUser(userId: string, kinds: readonly string[] = PUSH_KINDS): Promise<number> {
  if (!pushConfigured()) return 0;
  const devices = await prisma.pushDevice.findMany({ where: { userId }, select: { token: true } });
  if (devices.length === 0) return 0;
  const user = await prisma.user.findUnique({ where: { id: userId } });
  if (!user) return 0;

  const ofKind = (id: string) => kinds.some((k) => id.startsWith(k));
  const current = (
    await getNotifications(
      userId,
      user.currency,
      {
        notifyBills: user.notifyBills,
        notifyBudgets: user.notifyBudgets,
        notifyGoals: user.notifyGoals,
        notifyHolidays: user.notifyHolidays,
        notifyLoans: user.notifyLoans,
      },
      user.readNotificationIds,
      new Date(),
      user.createdAt,
      { dateOfBirth: user.dateOfBirth, firstName: user.name.split(" ")[0] },
    )
  ).filter((n) => ofKind(n.id));

  const before = (await prisma.pushSent.findMany({ where: { userId }, select: { alertId: true } })).map((r) => r.alertId).filter(ofKind);
  const live = new Set(current.map((n) => n.id));
  const cleared = before.filter((id) => !live.has(id));
  if (cleared.length > 0) await prisma.pushSent.deleteMany({ where: { userId, alertId: { in: cleared } } });

  // Claim each one before sending: two saves at once must not both send it.
  const sentBefore = new Set(before);
  const claimed: typeof current = [];
  for (const alert of current) {
    if (sentBefore.has(alert.id)) continue;
    const ok = await prisma.pushSent.create({ data: { userId, alertId: alert.id } }).then(
      () => true,
      () => false,
    );
    if (ok) claimed.push(alert);
  }
  if (claimed.length === 0) return 0;

  const messages =
    claimed.length > MAX_SINGLE
      ? [{ alertId: claimed.map((n) => n.id).join(","), title: `${claimed.length} reminders`, body: "Open Spent to see them." }]
      : claimed.map((n) => ({ alertId: n.id, ...pushText(n) }));

  let sent = 0;
  const dead = new Set<string>();
  for (const message of messages) {
    for (const { token } of devices) {
      if (dead.has(token)) continue;
      const result = await sendToDevice(token, { ...message, uid: userId });
      if (result === "sent") sent++;
      if (result === "dead") dead.add(token);
    }
  }
  if (dead.size > 0) await prisma.pushDevice.deleteMany({ where: { token: { in: [...dead] } } });
  // Nothing got through (Firebase down or misconfigured): let the next run try again.
  if (sent === 0 && dead.size < devices.length) await prisma.pushSent.deleteMany({ where: { userId, alertId: { in: claimed.map((n) => n.id) } } });
  return sent;
}

/** After a save: tell the phone about a budget or goal line just crossed. Never slows or fails the save. */
export function pushSoon(userId: string): void {
  try {
    after(() => pushForUser(userId, ["budget:", "goal:"]).catch((err) => console.error("[push] after save", err)));
  } catch {
    // Outside a request (tests, scripts) there is nothing to do.
  }
}
