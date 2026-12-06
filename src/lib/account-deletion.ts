import { prisma } from "@/lib/db";
import { sendAccountDeletedEmail, sendAccountRestoredEmail, sendDeletionReminderEmail, sendDeletionRequestedEmail } from "@/lib/email";

/** How long a deleted account is held before everything is removed. */
export const DELETION_HOLD_DAYS = 30;
const DAY = 86_400_000;

/** Removes the person and everything they own, in dependency order inside one transaction. */
export async function purgeUser(userId: string): Promise<void> {
  await prisma.$transaction([
    prisma.apiSession.deleteMany({ where: { userId } }),
    prisma.apiRequest.deleteMany({ where: { userId } }),
    prisma.emailVerificationToken.deleteMany({ where: { userId } }),
    prisma.passwordResetToken.deleteMany({ where: { userId } }),
    prisma.emailChangeToken.deleteMany({ where: { userId } }),
    prisma.splitGroup.deleteMany({ where: { userId } }),
    prisma.loan.deleteMany({ where: { userId } }),
    prisma.party.deleteMany({ where: { userId } }),
    prisma.transactionTag.deleteMany({ where: { transaction: { userId } } }),
    prisma.transaction.deleteMany({ where: { userId } }),
    prisma.recurringTransaction.deleteMany({ where: { userId } }),
    prisma.budgetCategory.deleteMany({ where: { budget: { userId } } }),
    prisma.budget.deleteMany({ where: { userId } }),
    prisma.goal.deleteMany({ where: { userId } }),
    prisma.account.deleteMany({ where: { userId } }),
    prisma.category.deleteMany({ where: { userId } }),
    prisma.tag.deleteMany({ where: { userId } }),
    prisma.pushDevice.deleteMany({ where: { userId } }),
    prisma.pushSent.deleteMany({ where: { userId } }),
    prisma.user.delete({ where: { id: userId } }),
  ]);
}

/** Emails never block the action they report on. */
async function quietly(task: Promise<unknown>) {
  try {
    await task;
  } catch (err) {
    console.error("[email]", err);
  }
}

/**
 * Starts the 30-day hold (or deletes at once with `now`). Signing in ends everywhere, phones stop getting
 * notifications, and the data is kept untouched until the due date.
 */
export async function requestDeletion(userId: string, now: boolean): Promise<{ dueAt: Date }> {
  const user = await prisma.user.findUniqueOrThrow({ where: { id: userId }, select: { email: true, name: true } });
  const requestedAt = new Date();
  const dueAt = now ? requestedAt : new Date(requestedAt.getTime() + DELETION_HOLD_DAYS * DAY);
  await quietly(sendDeletionRequestedEmail(user.email, user.name, dueAt, now));
  if (now) {
    await purgeUser(userId);
    return { dueAt };
  }
  await prisma.$transaction([
    prisma.user.update({ where: { id: userId }, data: { deletionRequestedAt: requestedAt, deletionDueAt: dueAt, deletionReminderAt: null } }),
    prisma.apiSession.deleteMany({ where: { userId } }),
    prisma.pushDevice.deleteMany({ where: { userId } }),
  ]);
  return { dueAt };
}

/** Cancels a pending deletion. Returns false when there was nothing to restore. */
export async function restoreAccount(userId: string): Promise<boolean> {
  const user = await prisma.user.findUnique({ where: { id: userId }, select: { email: true, name: true, deletionDueAt: true } });
  if (!user?.deletionDueAt) return false;
  await prisma.user.update({ where: { id: userId }, data: { deletionRequestedAt: null, deletionDueAt: null, deletionReminderAt: null } });
  await quietly(sendAccountRestoredEmail(user.email, user.name, process.env.NEXT_PUBLIC_APP_URL || "https://spentonline.in"));
  return true;
}

/** The daily job: remind 7 days ahead, then remove accounts whose hold has run out. */
export async function runDeletionJob(): Promise<{ reminded: number; deleted: number }> {
  const now = new Date();
  let reminded = 0;
  let deleted = 0;

  const soon = await prisma.user.findMany({
    where: { deletionDueAt: { gt: now, lte: new Date(now.getTime() + 7 * DAY) }, deletionReminderAt: null },
    select: { id: true, email: true, name: true, deletionDueAt: true },
  });
  for (const u of soon) {
    try {
      await sendDeletionReminderEmail(u.email, u.name, u.deletionDueAt!);
      await prisma.user.update({ where: { id: u.id }, data: { deletionReminderAt: now } });
      reminded++;
    } catch (err) {
      console.error("[deletion-job] reminder failed", u.id, err);
    }
  }

  const due = await prisma.user.findMany({ where: { deletionDueAt: { lte: now } }, select: { id: true, email: true, name: true } });
  for (const u of due) {
    try {
      // Say goodbye first; if the data cannot be removed the next run tries again.
      await quietly(sendAccountDeletedEmail(u.email, u.name));
      await purgeUser(u.id);
      deleted++;
    } catch (err) {
      console.error("[deletion-job] delete failed", u.id, err);
    }
  }
  return { reminded, deleted };
}
