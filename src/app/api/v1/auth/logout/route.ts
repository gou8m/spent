import type { NextRequest } from "next/server";
import { revokeSession } from "@/lib/api/tokens";
import { json, readJson } from "@/lib/api/route";

export const dynamic = "force-dynamic";

/** POST /api/v1/auth/logout { refreshToken } -> ends that device's session. */
export async function POST(req: NextRequest) {
  const { refreshToken } = await readJson<{ refreshToken?: string }>(req);
  if (refreshToken) await revokeSession(refreshToken);
  return json({ ok: true });
}
