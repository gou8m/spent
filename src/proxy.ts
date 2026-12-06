import { NextResponse, type NextFetchEvent, type NextRequest } from "next/server";
import { auth } from "@/auth";

const PUBLIC_PATHS = ["/login", "/register"];
// Accessible while logged out, but — unlike PUBLIC_PATHS — never bounces an
// already-logged-in user away (e.g. clicking an old verification link after
// signing in elsewhere should just show the result, not redirect).
// /forgot-password and /reset-password belong here rather than in
// PUBLIC_PATHS: a logged-in user can legitimately land on either — e.g.
// Profile's "Change password" links to /forgot-password for someone who
// doesn't remember their *current* password to complete that form.
const ALWAYS_ACCESSIBLE_PATHS = [
  "/verify-email",
  "/verify-email-change",
  "/forgot-password",
  "/reset-password",
  "/terms",
  "/acceptable-use",
  "/privacy",
  "/contact",
  "/get-started",
  "/session-ended",
];

const authProxy = auth((req) => {
  const { pathname, origin } = req.nextUrl;
  const isPublic = PUBLIC_PATHS.some((p) => pathname.startsWith(p));
  const isAlwaysAccessible = isPublic || ALWAYS_ACCESSIBLE_PATHS.some((p) => pathname.startsWith(p));
  const isLoggedIn = !!req.auth;

  if (!isLoggedIn && !isAlwaysAccessible && pathname !== "/") {
    const loginUrl = new URL("/login", origin);
    loginUrl.searchParams.set("callbackUrl", pathname);
    return NextResponse.redirect(loginUrl);
  }

  if (isLoggedIn && isPublic) {
    return NextResponse.redirect(new URL("/dashboard", origin));
  }
});

/**
 * While the website is being rebuilt, every page shows one "under construction" page. What stays open: the app's own
 * API, the legal pages, and the pages that email links lead to (verify, reset), so nothing already sent breaks.
 */
const OPEN_PATHS = ["/api", "/terms", "/privacy", "/acceptable-use", "/contact", "/verify-email", "/verify-email-change", "/forgot-password", "/reset-password", "/downloads", "/construction.html"];

export default function proxy(req: NextRequest, event: NextFetchEvent) {
  const { pathname } = req.nextUrl;
  if (pathname === "/construction.html") return NextResponse.next();
  if (!OPEN_PATHS.some((p) => pathname === p || pathname.startsWith(p + "/"))) {
    return NextResponse.rewrite(new URL("/construction.html", req.url));
  }
  return (authProxy as unknown as (r: NextRequest, e: NextFetchEvent) => Response | Promise<Response>)(req, event);
}

export const config = {
  // Static/app-identity files stay public: the favicon, app icons, manifest and service worker
  // must load for signed-out visitors too (the login page, the install flow, the offline page).
  matcher: ["/((?!api|_next/static|_next/image|favicon.ico|icon|icons|apple-icon|manifest.webmanifest|sw.js|offline.html|\\.well-known|downloads).*)"],
};
