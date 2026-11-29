import type { NextRequest } from "next/server";
import { ACCESS_TOKEN_SECONDS, refreshSession, signAccessToken } from "@/lib/api/tokens";
import { json, readJson } from "@/lib/api/route";

export const dynamic = "force-dynamic";

/** POST /api/v1/auth/refresh { refreshToken } -> a new access token (401 means: sign in again). */
export async function POST(req: NextRequest) {
  const { refreshToken } = await readJson<{ refreshToken?: string }>(req);
  if (!refreshToken) return json({ error: "Missing refresh token" }, 400);
  const userId = await refreshSession(refreshToken);
  if (!userId) return json({ error: "Session expired. Please sign in again." }, 401);
  return json({ accessToken: await signAccessToken(userId), expiresIn: ACCESS_TOKEN_SECONDS });
}
