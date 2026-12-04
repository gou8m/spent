import type { NextRequest } from "next/server";
import { revokeSession } from "@/lib/api/tokens";
import { json, readJson } from "@/lib/api/route";

export const dynamic = "force-dynamic";

/** POST /api/v1/auth/logout { refreshToken, pushToken? } -> ends that device's session and its notifications. */
export async function POST(req: NextRequest) {
  const { refreshToken, pushToken } = await readJson<{ refreshToken?: string; pushToken?: string }>(req);
  if (refreshToken) await revokeSession(refreshToken, pushToken);
  return json({ ok: true });
}
