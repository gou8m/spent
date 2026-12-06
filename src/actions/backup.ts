"use server";

import { revalidatePath } from "next/cache";
import { requireUserId } from "@/lib/auth-helpers";
import { prisma } from "@/lib/db";
import { sendDataClearedEmail, sendDataRestoredEmail } from "@/lib/email";
import { getOrigin } from "@/lib/origin";
import { validateBackup, restoreUserBackup, clearUserData, BackupValidationError } from "@/lib/backup";

export interface RestoreResult {
  error?: string;
  counts?: { accounts: number; categories: number; transactions: number; budgets: number; goals: number; recurring: number; loans?: number };
}

/** A heads-up that never blocks the action it reports on. */
async function tell(userId: string, send: (to: string, name: string, appUrl: string) => Promise<void>) {
  try {
    const user = await prisma.user.findUnique({ where: { id: userId }, select: { email: true, name: true } });
    if (user) await send(user.email, user.name, await getOrigin());
  } catch (err) {
    console.error("[email]", err);
  }
}

export async function restoreBackupAction(jsonText: string): Promise<RestoreResult> {
  const userId = await requireUserId();

  let parsed: unknown;
  try {
    parsed = JSON.parse(jsonText);
  } catch {
    return { error: "That file isn't valid JSON." };
  }

  try {
    validateBackup(parsed);
  } catch (e) {
    return { error: e instanceof BackupValidationError ? e.message : "Invalid backup file" };
  }

  const counts = await restoreUserBackup(userId, parsed);
  await tell(userId, sendDataRestoredEmail);

  revalidatePath("/", "layout");
  return { counts };
}

export async function clearAllDataAction(): Promise<{ error?: string }> {
  const userId = await requireUserId();
  await clearUserData(userId);
  await tell(userId, sendDataClearedEmail);
  revalidatePath("/", "layout");
  return {};
}
