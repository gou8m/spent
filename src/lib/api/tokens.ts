import { createHash, randomBytes } from "node:crypto";
import { SignJWT, jwtVerify } from "jose";
import { prisma } from "@/lib/db";

/** Access tokens are short-lived and stateless; the refresh token (hashed in ApiSession) is what keeps a phone signed in. */
export const ACCESS_TOKEN_SECONDS = 30 * 60;
const REFRESH_TOKEN_DAYS = 90;

function secret() {
  const value = process.env.AUTH_SECRET;
  if (!value) throw new Error("AUTH_SECRET is not set");
  return new TextEncoder().encode(value);
}

function hash(token: string) {
  return createHash("sha256").update(token).digest("hex");
}

export async function signAccessToken(userId: string): Promise<string> {
  return new SignJWT({ typ: "app-access" })
    .setProtectedHeader({ alg: "HS256" })
    .setSubject(userId)
    .setIssuedAt()
    .setExpirationTime(`${ACCESS_TOKEN_SECONDS}s`)
    .sign(secret());
}

/** The user id inside a valid access token, or null. */
export async function verifyAccessToken(token: string): Promise<string | null> {
  try {
    const { payload } = await jwtVerify(token, secret(), { algorithms: ["HS256"] });
    if (payload.typ !== "app-access" || typeof payload.sub !== "string") return null;
    return payload.sub;
  } catch {
    return null;
  }
}

/** A 15-minute pass, given after a correct sign-in to an account in its 30-day deletion hold. It only lets the person restore it or delete it now. */
export async function signDeletionToken(userId: string): Promise<string> {
  return new SignJWT({ typ: "deletion-hold" }).setProtectedHeader({ alg: "HS256" }).setSubject(userId).setIssuedAt().setExpirationTime("15m").sign(secret());
}

export async function verifyDeletionToken(token: string): Promise<string | null> {
  try {
    const { payload } = await jwtVerify(token, secret(), { algorithms: ["HS256"] });
    return payload.typ === "deletion-hold" && typeof payload.sub === "string" ? payload.sub : null;
  } catch {
    return null;
  }
}

/** Starts a session for a device and returns its (only-ever-shown-once) refresh token. */
export async function createSession(userId: string, deviceName?: string | null): Promise<string> {
  const refreshToken = randomBytes(32).toString("base64url");
  await prisma.apiSession.create({
    data: {
      userId,
      tokenHash: hash(refreshToken),
      deviceName: deviceName?.slice(0, 80) || null,
      expiresAt: new Date(Date.now() + REFRESH_TOKEN_DAYS * 86_400_000),
    },
  });
  return refreshToken;
}

/**
 * Checks a refresh token and keeps its session alive (sliding 90-day expiry). The token is not rotated
 * on use: a rotation whose response is lost on a bad connection would sign the phone out for good.
 * Returns the user id, or null if the token is unknown or expired.
 */
export async function refreshSession(refreshToken: string): Promise<string | null> {
  const session = await prisma.apiSession.findUnique({ where: { tokenHash: hash(refreshToken) } });
  if (!session) return null;
  if (session.expiresAt.getTime() < Date.now()) {
    await prisma.apiSession.delete({ where: { id: session.id } }).catch(() => {});
    return null;
  }
  await prisma.apiSession.update({
    where: { id: session.id },
    data: { lastUsedAt: new Date(), expiresAt: new Date(Date.now() + REFRESH_TOKEN_DAYS * 86_400_000) },
  });
  return session.userId;
}

export async function revokeSession(refreshToken: string, pushToken?: string): Promise<void> {
  if (pushToken) {
    // Only the owner of the session being ended can stop that phone's notifications.
    const session = await prisma.apiSession.findUnique({ where: { tokenHash: hash(refreshToken) }, select: { userId: true } });
    if (session) await prisma.pushDevice.deleteMany({ where: { token: pushToken, userId: session.userId } }).catch(() => {});
  }
  await prisma.apiSession.deleteMany({ where: { tokenHash: hash(refreshToken) } });
}
