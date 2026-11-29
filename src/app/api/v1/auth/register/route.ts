import type { NextRequest } from "next/server";
import { checkPasswordResetTokenAction, confirmEmailChangeAction, registerAction, requestPasswordResetAction, resendVerificationEmailAction, resetPasswordAction, verifyEmailAction } from "@/actions/auth";
import { json, readJson } from "@/lib/api/route";

export const dynamic = "force-dynamic";

/**
 * POST /api/v1/auth/register { op: "register" | "forgot" | "resend", ... }
 * The signed-out account steps, run through the same server actions the website uses (they send the
 * verification and reset emails). Sign-in itself is /auth/login once the email is confirmed.
 */
export async function POST(req: NextRequest) {
  const body = await readJson<{ op?: string; name?: string; email?: string; password?: string; currency?: string; dateOfBirth?: string; phone?: string; token?: string }>(req);
  if (body.op === "register") {
    return json(await registerAction({ name: body.name ?? "", email: body.email ?? "", password: body.password ?? "", currency: body.currency ?? "INR", dateOfBirth: body.dateOfBirth ?? "", ...(body.phone ? { phone: body.phone } : {}) }));
  }
  if (body.op === "forgot") return json(await requestPasswordResetAction({ email: body.email ?? "" }));
  if (body.op === "resend") return json(await resendVerificationEmailAction(body.email ?? ""));
  // The links in the emails, opened in the app instead of the browser.
  if (body.op === "check-reset") return json(await checkPasswordResetTokenAction(body.token ?? ""));
  if (body.op === "reset") return json(await resetPasswordAction(body.token ?? "", { password: body.password ?? "" }));
  if (body.op === "verify") return json(await verifyEmailAction(body.token ?? ""));
  if (body.op === "verify-change") return json(await confirmEmailChangeAction(body.token ?? ""));
  return json({ error: "Unknown operation" }, 400);
}
