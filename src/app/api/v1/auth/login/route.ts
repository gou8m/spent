import type { NextRequest } from "next/server";
import bcrypt from "bcryptjs";
import { prisma } from "@/lib/db";
import { loginSchema } from "@/lib/validations/auth";
import { ACCESS_TOKEN_SECONDS, createSession, signAccessToken, signDeletionToken } from "@/lib/api/tokens";
import { json, readJson } from "@/lib/api/route";
import { publicUser } from "@/lib/api/user";
import { TOO_MANY_ATTEMPTS, ipFromHeaders, withinRateLimit } from "@/lib/rate-limit";

export const dynamic = "force-dynamic";

/** POST /api/v1/auth/login { email, password, deviceName? } -> tokens + the user. */
export async function POST(req: NextRequest) {
  const body = await readJson<{ email?: string; password?: string; deviceName?: string }>(req);
  const parsed = loginSchema.safeParse(body);
  if (!parsed.success) return json({ error: parsed.error.issues[0]?.message ?? "Check your email and password" }, 400);

  // Guessing a password is limited per email (10 in 15 minutes) and per address (30 in 15 minutes), like the website.
  const ip = ipFromHeaders(req.headers);
  const allowed = (await withinRateLimit(`login:email:${parsed.data.email}`, 10, 900)) && (await withinRateLimit(`login:ip:${ip}`, 30, 900));
  if (!allowed) return json({ error: TOO_MANY_ATTEMPTS }, 429);

  const user = await prisma.user.findUnique({ where: { email: parsed.data.email } });
  // Same message for an unknown email and a wrong password, so the response never reveals which emails exist.
  const valid = user ? await bcrypt.compare(parsed.data.password, user.passwordHash) : false;
  if (!user || !valid) return json({ error: "Incorrect email or password" }, 401);
  if (!user.emailVerified) {
    return json({ error: "Please confirm your email first. Check your inbox for the link.", code: "email-not-verified" }, 403);
  }

  if (user.deletionDueAt) {
    return json({ error: "This account is scheduled for deletion.", code: "deletion-pending", dueAt: user.deletionDueAt, holdToken: await signDeletionToken(user.id) }, 403);
  }

  const [accessToken, refreshToken] = await Promise.all([signAccessToken(user.id), createSession(user.id, body.deviceName)]);
  return json({ accessToken, refreshToken, expiresIn: ACCESS_TOKEN_SECONDS, user: publicUser(user) });
}
