"use server";

import { cookies, headers } from "next/headers";
import { redirect } from "next/navigation";
import { ADMIN_COOKIE, checkAdminPassword, isAdminKey, signAdminSession } from "@/lib/admin";
import { ipFromHeaders, withinRateLimit } from "@/lib/rate-limit";

/** Signs the owner in to /AdminLogin. Five wrong tries per address in 15 minutes, and 30 across everyone. */
export async function adminLoginAction(_prev: { error?: string } | undefined, form: FormData): Promise<{ error?: string }> {
  const ip = ipFromHeaders(await headers());
  if (!(await withinRateLimit(`admin-login:ip:${ip}`, 5, 900)) || !(await withinRateLimit("admin-login:all", 30, 900))) return { error: "Too many attempts. Try again in a few minutes." };
  const key = String(form.get("key") ?? "");
  const password = String(form.get("password") ?? "");
  if (!(await isAdminKey(key))) return { error: "Incorrect password." };
  if (!password || password.length > 200 || !(await checkAdminPassword(password))) return { error: "Incorrect password." };
  const { token, maxAge } = await signAdminSession();
  (await cookies()).set(ADMIN_COOKIE, token, { httpOnly: true, secure: true, sameSite: "strict", path: "/AdminLogin", maxAge });
  redirect(`/AdminLogin/${key}`);
}

export async function adminLogoutAction(form: FormData) {
  (await cookies()).delete({ name: ADMIN_COOKIE, path: "/AdminLogin" });
  const key = String(form.get("key") ?? "");
  redirect(/^[a-f0-9]{64}$/.test(key) ? `/AdminLogin/${key}` : "/");
}
