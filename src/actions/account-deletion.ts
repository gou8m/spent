"use server";

import { z } from "zod";
import { prisma } from "@/lib/db";
import { requireUserId } from "@/lib/auth-helpers";
import { TOO_MANY_ATTEMPTS, withinRateLimit } from "@/lib/rate-limit";

const schema = z.object({ confirmEmail: z.string().trim().min(1, "Type your email to confirm") });

/**
 * Permanently deletes the signed-in person and everything they own. The person must type their own email
 * (case-insensitive) as confirmation. Child rows are removed explicitly, in dependency order and inside one
 * transaction, then the user row itself; every relation to User also cascades at the database level, so
 * nothing is left behind (API sessions, tokens and idempotency keys included).
 */
export async function deleteMyAccountAction(input: { confirmEmail: string }): Promise<{ error?: string }> {
  const userId = await requireUserId();
  if (!(await withinRateLimit(`delete-account:user:${userId}`, 5, 3600))) return { error: TOO_MANY_ATTEMPTS };

  const parsed = schema.safeParse(input);
  if (!parsed.success) return { error: parsed.error.issues[0]?.message ?? "Type your email to confirm" };

  const user = await prisma.user.findUnique({ where: { id: userId }, select: { email: true } });
  if (!user) return { error: "This account no longer exists" };
  if (parsed.data.confirmEmail.toLowerCase() !== user.email.toLowerCase()) return { error: "That email doesn't match your account" };

  try {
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
      prisma.user.delete({ where: { id: userId } }),
    ]);
  } catch (error) {
    console.error("[delete-account] failed:", error);
    return { error: "Couldn't delete your account right now. Try again shortly." };
  }
  return {};
}
