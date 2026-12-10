import { canSeeWrapped, loadWrapped } from "@/lib/wrapped-data";
import { readWrappedToken } from "@/lib/wrapped";
import { renderWrapped, renderWrappedNotice } from "@/lib/wrapped-page";

export const dynamic = "force-dynamic";

const page = (html: string, status = 200) => new Response(html, { status, headers: { "Content-Type": "text/html; charset=utf-8" } });

/** One person's Wrapped. The signed token in the address is the only way in, so no sign-in is asked for. */
export async function GET(_request: Request, { params }: { params: Promise<{ token: string }> }) {
  const userId = await readWrappedToken((await params).token);
  const found = userId ? await loadWrapped(userId) : null;
  if (!found) return page(renderWrappedNotice("This link has closed", "Wrapped links work from 30 December to 31 January, and only the one made for you."), 404);
  if (!canSeeWrapped(found.email)) return page(renderWrappedNotice("Not yet", "Your Wrapped opens on 30 December."), 403);
  return page(renderWrapped(found.data));
}
