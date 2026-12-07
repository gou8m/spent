import { compareVersions } from "@/lib/app-release";
import { getRelease } from "@/lib/admin-settings";

export const dynamic = "force-dynamic";

/** GET /api/app-update?v=1.0.0: is there a newer Android build than the one the caller runs?
 * Public (no personal data); the app calls it at most once a day. The owner can change the answer from the dashboard. */
export async function GET(request: Request) {
  const installed = new URL(request.url).searchParams.get("v") ?? "";
  const latest = await getRelease();
  const updateAvailable = /^\d+(\.\d+){0,3}$/.test(installed) && compareVersions(latest.versionName, installed) > 0;
  return Response.json({ updateAvailable, installed, latest }, { headers: { "Cache-Control": "no-store" } });
}
