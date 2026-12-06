"use server";

import { z } from "zod";
import { prisma } from "@/lib/db";
import { requireUserId } from "@/lib/auth-helpers";
import { TOO_MANY_ATTEMPTS, withinRateLimit } from "@/lib/rate-limit";
import { requestDeletion } from "@/lib/account-deletion";

const schema = z.object({ confirmEmail: z.string().trim().min(1, "Type your email to confirm"), now: z.boolean().optional() });

/**
 * Asks to delete the signed-in person's account. The person must type their own email (case-insensitive).
 * By default the data is held for 30 days (and can be restored by signing in again); `now: true` removes it at once.
 */
export async function deleteMyAccountAction(input: { confirmEmail: string; now?: boolean }): Promise<{ error?: string; dueAt?: string }> {
  const userId = await requireUserId();
  if (!(await withinRateLimit(`delete-account:user:${userId}`, 5, 3600))) return { error: TOO_MANY_ATTEMPTS };

  const parsed = schema.safeParse(input);
  if (!parsed.success) return { error: parsed.error.issues[0]?.message ?? "Type your email to confirm" };

  const user = await prisma.user.findUnique({ where: { id: userId }, select: { email: true } });
  if (!user) return { error: "This account no longer exists" };
  if (parsed.data.confirmEmail.toLowerCase() !== user.email.toLowerCase()) return { error: "That email doesn't match your account" };

  try {
    const { dueAt } = await requestDeletion(userId, parsed.data.now === true);
    return { dueAt: dueAt.toISOString() };
  } catch (error) {
    console.error("[delete-account] failed:", error);
    return { error: "Couldn't delete your account right now. Try again shortly." };
  }
}
