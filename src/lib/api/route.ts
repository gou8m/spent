import { NextResponse, type NextRequest } from "next/server";
import { runAsApiUser } from "@/lib/api/context";
import { verifyAccessToken } from "@/lib/api/tokens";
import { prisma } from "@/lib/db";

export function json(data: unknown, status = 200) {
  return NextResponse.json(data, { status, headers: { "Cache-Control": "no-store" } });
}

/** The user id behind an `Authorization: Bearer <access token>` header, or null. */
export async function bearerUserId(req: NextRequest): Promise<string | null> {
  const header = req.headers.get("authorization");
  if (!header?.startsWith("Bearer ")) return null;
  return verifyAccessToken(header.slice(7).trim());
}

/**
 * Wraps an app API route: rejects requests without a valid access token (401, which the app answers
 * by refreshing the token and retrying) and runs the handler as that user, so the website's own server
 * actions and queries can be called as-is.
 */
export function authedRoute<P = Record<string, string>>(
  handler: (req: NextRequest, ctx: { userId: string; params: P }) => Promise<Response>,
) {
  return async (req: NextRequest, ctx: { params: Promise<P> }): Promise<Response> => {
    const userId = await bearerUserId(req);
    if (!userId) return json({ error: "Unauthorized" }, 401);
    // An account in its 30-day deletion hold is closed to the app even while an old access token is still valid.
    const hold = await prisma.user.findUnique({ where: { id: userId }, select: { deletionDueAt: true } });
    if (!hold || hold.deletionDueAt) return json({ error: "This account is scheduled for deletion." }, 401);
    try {
      const params = await ctx.params;
      return await runAsApiUser(userId, () => handler(req, { userId, params }));
    } catch (err) {
      // The account behind a valid token no longer exists (the website's redirect to "session ended"): the app must sign out.
      if (err && typeof err === "object" && "digest" in err && String((err as { digest: unknown }).digest).startsWith("NEXT_REDIRECT")) {
        return json({ error: "This account no longer exists." }, 401);
      }
      console.error("[api/v1]", req.nextUrl.pathname, err);
      return json({ error: "Something went wrong. Please try again." }, 500);
    }
  };
}

export async function readJson<T = Record<string, unknown>>(req: NextRequest): Promise<T> {
  try {
    return (await req.json()) as T;
  } catch {
    return {} as T;
  }
}
