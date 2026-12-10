import { prisma } from "@/lib/db";
import { isOwnerEmail } from "@/lib/verified";
import { computeWrapped, wrappedOpen, wrappedYear, WRAPPED_MIN_ENTRIES, type WrappedData } from "@/lib/wrapped";

/** That year in India's time, as the database stores moments. */
const range = (year: number) => ({
  gte: new Date(`${year}-01-01T00:00:00+05:30`),
  lt: new Date(`${year + 1}-01-01T00:00:00+05:30`),
});

export async function loadWrapped(userId: string, now = new Date()): Promise<{ email: string; data: WrappedData } | null> {
  const user = await prisma.user.findUnique({ where: { id: userId }, select: { email: true, name: true, currency: true, deletionDueAt: true } });
  if (!user || user.deletionDueAt) return null;
  const [txs, goals] = await Promise.all([
    prisma.transaction.findMany({
      where: { userId, status: "COMPLETED", date: range(wrappedYear(now)) },
      orderBy: { date: "asc" },
      select: { type: true, amount: true, currency: true, title: true, date: true, repaysLoanId: true, category: { select: { name: true } }, loan: { select: { id: true } } },
    }),
    prisma.goal.findMany({ where: { userId, status: { not: "ARCHIVED" } }, select: { name: true, targetAmount: true, currentAmount: true, status: true } }),
  ]);
  const data = computeWrapped({
    name: user.name,
    currency: user.currency,
    now,
    txs: txs.map((t) => ({ type: t.type, amount: t.amount, currency: t.currency, title: t.title, date: t.date, category: t.category?.name ?? null, isLoan: !!t.loan || !!t.repaysLoanId })),
    goals: goals.map((g) => ({ name: g.name, target: g.targetAmount, saved: g.currentAmount, completed: g.status === "COMPLETED" || (g.targetAmount > 0 && g.currentAmount >= g.targetAmount) })),
  });
  return { email: user.email, data };
}

/** Wrapped is open to everyone from 30 December to 31 January; the owner can see it any time before, to try it. */
export const canSeeWrapped = (email: string, now = new Date()) => wrappedOpen(now) || isOwnerEmail(email);

/** The person's year as plain figures; the app draws the screens itself. */
export async function wrappedStory(userId: string, now = new Date()): Promise<{ story: WrappedData | null }> {
  const found = await loadWrapped(userId, now);
  return { story: found && canSeeWrapped(found.email, now) ? found.data : null };
}

export const countEntries = (userId: string, year: number) => prisma.transaction.count({ where: { userId, status: "COMPLETED", date: range(year) } });

/**
 * What the app's Home screen asks: show the card or not. Everyone gets the card; `ready` is false for someone with
 * too few entries, who sees the "start fresh" screens instead of a story.
 */
export async function wrappedCard(userId: string, now = new Date()): Promise<{ show: boolean; ready: boolean; year: number }> {
  const year = wrappedYear(now);
  const hidden = { show: false, ready: false, year };
  const user = await prisma.user.findUnique({ where: { id: userId }, select: { email: true, deletionDueAt: true } });
  if (!user || user.deletionDueAt || !canSeeWrapped(user.email, now)) return hidden;
  const ready = (await countEntries(userId, year)) >= WRAPPED_MIN_ENTRIES;
  return { show: true, ready, year };
}
