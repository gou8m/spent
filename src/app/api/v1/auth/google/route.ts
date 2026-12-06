import type { NextRequest } from "next/server";
import bcrypt from "bcryptjs";
import { randomUUID } from "crypto";
import { prisma } from "@/lib/db";
import { seedNewUserDefaults } from "@/lib/onboard-user";
import { ACCESS_TOKEN_SECONDS, createSession, signAccessToken, signDeletionToken } from "@/lib/api/tokens";
import { json, readJson } from "@/lib/api/route";
import { publicUser } from "@/lib/api/user";
import { TOO_MANY_ATTEMPTS, ipFromHeaders, withinRateLimit } from "@/lib/rate-limit";

export const dynamic = "force-dynamic";

type TokenInfo = {
  aud?: string;
  iss?: string;
  email?: string;
  email_verified?: string | boolean;
  name?: string;
  exp?: string;
};

/**
 * POST /api/v1/auth/google { idToken, deviceName? } -> tokens + the user.
 * The app signs in with Google on the phone and sends the ID token here. It is checked with Google, must have been
 * issued for this site's own Google client (AUTH_GOOGLE_ID), and then follows the same rules as the website's Google
 * sign-in: the account is found by email, or created with the default categories.
 */
export async function POST(req: NextRequest) {
  const clientId = process.env.AUTH_GOOGLE_ID;
  if (!clientId) return json({ error: "Google sign-in is not set up yet." }, 503);

  const body = await readJson<{ idToken?: string; deviceName?: string }>(req);
  if (!body.idToken || typeof body.idToken !== "string" || body.idToken.length > 4096) return json({ error: "Google sign-in failed. Try again." }, 400);

  const ip = ipFromHeaders(req.headers);
  if (!(await withinRateLimit(`google:ip:${ip}`, 30, 900))) return json({ error: TOO_MANY_ATTEMPTS }, 429);

  let info: TokenInfo;
  try {
    const res = await fetch(`https://oauth2.googleapis.com/tokeninfo?id_token=${encodeURIComponent(body.idToken)}`, { cache: "no-store" });
    if (!res.ok) return json({ error: "Google sign-in failed. Try again." }, 401);
    info = (await res.json()) as TokenInfo;
  } catch {
    return json({ error: "Could not reach Google. Check your connection." }, 502);
  }

  const issuerOk = info.iss === "accounts.google.com" || info.iss === "https://accounts.google.com";
  const verified = info.email_verified === true || info.email_verified === "true";
  if (info.aud !== clientId || !issuerOk || !info.email || !verified) return json({ error: "Google sign-in failed. Try again." }, 401);

  const email = info.email.toLowerCase();
  let user = await prisma.user.findUnique({ where: { email } });
  if (!user) {
    user = await prisma.user.create({
      data: {
        email,
        name: info.name || email.split("@")[0],
        passwordHash: await bcrypt.hash(randomUUID(), 12),
        emailVerified: new Date(),
      },
    });
    await seedNewUserDefaults(user.id, user.currency);
  } else if (!user.emailVerified) {
    user = await prisma.user.update({ where: { id: user.id }, data: { emailVerified: new Date() } });
  }

  if (user.deletionDueAt) {
    return json({ error: "This account is scheduled for deletion.", code: "deletion-pending", dueAt: user.deletionDueAt, holdToken: await signDeletionToken(user.id) }, 403);
  }

  const [accessToken, refreshToken] = await Promise.all([signAccessToken(user.id), createSession(user.id, body.deviceName)]);
  return json({ accessToken, refreshToken, expiresIn: ACCESS_TOKEN_SECONDS, user: publicUser(user) });
}
