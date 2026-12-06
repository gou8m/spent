import { NextResponse, type NextRequest } from "next/server";

/**
 * Spent is an Android app. The website is one page about it (public/site.html) plus the legal pages, so the old
 * web app is retired: its pages send visitors to the home page.
 *
 * Left open: the legal and contact pages, the pages that email links lead to (verify, reset), and downloads.
 * The matcher below leaves the API, static files and the app-links file alone.
 */
const OPEN_PATHS = ["/terms", "/privacy", "/acceptable-use", "/contact", "/verify-email", "/verify-email-change", "/forgot-password", "/reset-password", "/downloads"];

export default function proxy(req: NextRequest) {
  const { pathname, origin } = req.nextUrl;
  if (pathname === "/") return NextResponse.rewrite(new URL("/site.html", origin));
  if (OPEN_PATHS.some((p) => pathname === p || pathname.startsWith(p + "/"))) return NextResponse.next();
  return NextResponse.redirect(new URL("/", origin));
}

export const config = {
  // Static and app-identity files stay as they are: the icons, manifest, service worker, the site's own files and the
  // app-links file; the API answers for itself.
  matcher: ["/((?!api|_next/static|_next/image|favicon.ico|icon|icons|apple-icon|manifest.webmanifest|sw.js|offline.html|site|site.html|email|\.well-known|downloads).*)"],
};
