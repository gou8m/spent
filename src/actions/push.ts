"use server";

import { prisma } from "@/lib/db";
import { requireUserId } from "@/lib/auth-helpers";

const MAX_DEVICES = 10;
const valid = (token: unknown): token is string => typeof token === "string" && token.length >= 20 && token.length <= 512;

/** The app's push address for this phone. A phone that changes hands moves to whoever signed in last. */
export async function registerPushDeviceAction(token: string): Promise<{ error?: string; userId?: string }> {
  const userId = await requireUserId();
  if (!valid(token)) return { error: "Not a valid device token" };
  await prisma.pushDevice.upsert({ where: { token }, update: { userId }, create: { token, userId } });
  const extra = await prisma.pushDevice.findMany({ where: { userId }, orderBy: { updatedAt: "desc" }, skip: MAX_DEVICES, select: { token: true } });
  if (extra.length > 0) await prisma.pushDevice.deleteMany({ where: { token: { in: extra.map((d) => d.token) } } });
  // The phone shows only messages addressed to this id.
  return { userId };
}

export async function unregisterPushDeviceAction(token: string): Promise<{ error?: string }> {
  const userId = await requireUserId();
  if (!valid(token)) return {};
  await prisma.pushDevice.deleteMany({ where: { token, userId } });
  return {};
}
