import { NextResponse, type NextRequest } from "next/server";
import { getMaintenance } from "@/lib/admin-settings";

/**
 * Spent is an Android app. The website is one page about it (public/site.html) plus the legal pages; any other old
 * web-app address goes to the home page.
 *
 * Maintenance (switched from the owner's dashboard, no deploy): the website shows the construction page, and the app's
 * API answers every request with the owner's message (a 503, which the app shows without signing anyone out).
 * The legal pages, the pages email links open and the dashboard itself always stay open.
 */
const OPEN_PATHS = ["/AdminLogin", "/terms", "/privacy", "/acceptable-use", "/contact", "/verify-email", "/verify-email-change", "/reset-password", "/downloads", "/wrapped"];
const ALWAYS_OPEN = ["/AdminLogin", "/terms", "/privacy", "/acceptable-use", "/contact", "/verify-email", "/verify-email-change", "/reset-password"];
const under = (pathname: string, list: string[]) => list.some((p) => pathname === p || pathname.startsWith(p + "/"));

export default async function proxy(req: NextRequest) {
  const { pathname, origin } = req.nextUrl;

  if (pathname.startsWith("/api/v1")) {
    const m = await getMaintenance();
    if (!m.app) return NextResponse.next();
    return NextResponse.json({ error: m.message, code: "maintenance" }, { status: 503, headers: { "Retry-After": "600", "Cache-Control": "no-store" } });
  }

  // The owner's dashboard lives at /AdminLogin; any other spelling goes there.
  if (pathname.toLowerCase() === "/adminlogin" && pathname !== "/AdminLogin") return NextResponse.redirect(new URL("/AdminLogin", origin));

  if (!under(pathname, ALWAYS_OPEN) && (await getMaintenance()).site) return NextResponse.rewrite(new URL("/construction.html", origin));

  if (pathname === "/") return NextResponse.rewrite(new URL("/site.html", origin));
  if (under(pathname, OPEN_PATHS)) return NextResponse.next();
  return NextResponse.redirect(new URL("/", origin));
}

export const config = {
  // Static and app-identity files stay as they are: the icons, service worker, the site's own files, email images and the
  // app-links file. The API is left alone except the app's /api/v1, which the maintenance switch covers.
  matcher: ["/((?!api(?!/v1)|_next/static|_next/image|favicon.ico|icon|icons|apple-icon|sw.js|site|site.html|construction.html|email|wrapped-assets|\\.well-known|downloads).*)"],
};
