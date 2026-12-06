import { NextResponse } from "next/server";
import { applyMailEvent, verifyWebhook } from "@/lib/email-log";

export const dynamic = "force-dynamic";

/**
 * Resend calls this when an email is delivered, delayed, bounced or marked as spam. Set the webhook in the Resend
 * dashboard to POST here, and put its signing secret in RESEND_WEBHOOK_SECRET. Without that secret it refuses.
 */
export async function POST(request: Request) {
  const secret = process.env.RESEND_WEBHOOK_SECRET;
  if (!secret) return NextResponse.json({ error: "Not set up" }, { status: 503 });
  const body = await request.text();
  const ok = verifyWebhook(secret, { id: request.headers.get("svix-id"), timestamp: request.headers.get("svix-timestamp"), signature: request.headers.get("svix-signature") }, body);
  if (!ok) return NextResponse.json({ error: "Bad signature" }, { status: 401 });
  try {
    const event = JSON.parse(body) as { type?: string; data?: { email_id?: string; bounce?: { message?: string; type?: string } } };
    if (event.type && event.data?.email_id) await applyMailEvent(event.type, event.data.email_id, event.data.bounce?.message ?? event.data.bounce?.type);
  } catch {
    return NextResponse.json({ error: "Bad body" }, { status: 400 });
  }
  return NextResponse.json({ ok: true });
}
