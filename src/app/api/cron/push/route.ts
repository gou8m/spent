import { NextResponse } from "next/server";
import { timingSafeEqual } from "crypto";
import { prisma } from "@/lib/db";
import { pushConfigured } from "@/lib/fcm";
import { pushForUser } from "@/lib/push";

export const dynamic = "force-dynamic";
export const maxDuration = 60;

const AT_ONCE = 5;

/**
 * Runs once each morning (see vercel.json, about 8:00 in India) and pushes the day's reminders to phones.
 * Vercel calls it with `Authorization: Bearer $CRON_SECRET`; without that secret set, it refuses.
 */
export async function GET(request: Request) {
  const secret = process.env.CRON_SECRET;
  const given = Buffer.from(request.headers.get("authorization") ?? "");
  const expected = Buffer.from(`Bearer ${secret ?? ""}`);
  if (!secret || given.length !== expected.length || !timingSafeEqual(given, expected)) {
    return NextResponse.json({ error: "Unauthorized" }, { status: 401 });
  }
  if (!pushConfigured()) return NextResponse.json({ error: "Push is not configured" }, { status: 503 });

  const users = await prisma.pushDevice.findMany({ distinct: ["userId"], select: { userId: true } });
  let sent = 0;
  let failed = 0;
  for (let i = 0; i < users.length; i += AT_ONCE) {
    const results = await Promise.allSettled(users.slice(i, i + AT_ONCE).map((u) => pushForUser(u.userId)));
    for (const r of results) {
      if (r.status === "fulfilled") sent += r.value;
      else {
        failed++;
        console.error("[cron/push]", r.reason);
      }
    }
  }
  return NextResponse.json({ users: users.length, sent, failed });
}
