import type { Metadata } from "next";
import { cookies, headers } from "next/headers";
import { notFound } from "next/navigation";
import { ADMIN_COOKIE, isAdminKey, verifyAdminSession } from "@/lib/admin";
import { ipFromHeaders, withinRateLimit } from "@/lib/rate-limit";
import { Dashboard } from "../dashboard";
import { LoginForm } from "../login-form";

export const dynamic = "force-dynamic";
export const metadata: Metadata = { title: "Spent. Admin", robots: { index: false, follow: false, nocache: true }, referrer: "no-referrer" };

export default async function AdminPage({ params }: { params: Promise<{ key: string }> }) {
  const { key } = await params;
  // Guessing the address is limited, and a wrong one looks exactly like a page that does not exist.
  if (!(await withinRateLimit(`admin-key:${ipFromHeaders(await headers())}`, 20, 900))) notFound();
  if (!(await isAdminKey(key))) notFound();

  const agent = (await headers()).get("user-agent") ?? "";
  if (await verifyAdminSession((await cookies()).get(ADMIN_COOKIE)?.value, agent)) return <Dashboard secret={key} />;
  return (
    <main className="mx-auto flex min-h-dvh max-w-sm flex-col justify-center px-6 py-12">
      <p className="text-[2rem] font-extrabold tracking-[-1.2px] text-accent-text">Spent.</p>
      <h1 className="mt-1 text-2xl font-extrabold tracking-tight text-text-primary">Admin</h1>
      <p className="mt-2 text-sm text-text-secondary">Sign in to see the dashboard.</p>
      <LoginForm secret={key} />
    </main>
  );
}
