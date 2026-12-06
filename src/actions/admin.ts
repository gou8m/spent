"use server";

import { cookies, headers } from "next/headers";
import { redirect } from "next/navigation";
import { ADMIN_COOKIE, audit, checkAdminCode, checkAdminPassword, isAdminKey, revokeAdminSessions, signAdminSession, verifyAdminSession } from "@/lib/admin";
import { ipFromHeaders, withinRateLimit } from "@/lib/rate-limit";

const WRONG = "Incorrect details.";

async function who() {
  const h = await headers();
  return { ip: ipFromHeaders(h), agent: h.get("user-agent") ?? "" };
}

/**
 * Signs the owner in. Needs the secret address, the password AND a fresh code from the authenticator app. Every wrong answer
 * looks the same, work is done for each factor even when an earlier one failed (so timing does not say which was wrong), and
 * attempts are limited per address and across everyone.
 */
export async function adminLoginAction(_prev: { error?: string } | undefined, form: FormData): Promise<{ error?: string }> {
  const { ip, agent } = await who();
  if (!(await withinRateLimit(`admin-login:ip:${ip}`, 5, 900)) || !(await withinRateLimit("admin-login:all", 20, 900))) {
    await audit("sign-in blocked (too many tries)", ip, agent);
    return { error: "Too many attempts. Try again in a few minutes." };
  }
  const key = String(form.get("key") ?? "");
  const password = String(form.get("password") ?? "");
  const code = String(form.get("code") ?? "");
  const keyOk = await isAdminKey(key);
  const passOk = password.length > 0 && password.length <= 200 && (await checkAdminPassword(password));
  const codeOk = await checkAdminCode(code, false);
  if (!(keyOk && passOk && codeOk && (await checkAdminCode(code)))) {
    await audit(`sign-in failed (${[keyOk ? "" : "address", passOk ? "" : "password", codeOk ? "" : "code"].filter(Boolean).join(", ")} wrong)`, ip, agent);
    return { error: WRONG };
  }
  const { token, maxAge } = await signAdminSession(agent);
  (await cookies()).set(ADMIN_COOKIE, token, { httpOnly: true, secure: true, sameSite: "strict", path: "/AdminLogin", maxAge });
  await audit("signed in", ip, agent);
  redirect(`/AdminLogin/${key}`);
}

export async function adminLogoutAction(form: FormData) {
  const { ip, agent } = await who();
  const key = String(form.get("key") ?? "");
  if (await isAdminKey(key) && (await verifyAdminSession((await cookies()).get(ADMIN_COOKIE)?.value, agent))) {
    await revokeAdminSessions();
    await audit("signed out", ip, agent);
  }
  (await cookies()).delete({ name: ADMIN_COOKIE, path: "/AdminLogin" });
  redirect(/^[a-f0-9]{64}$/.test(key) ? `/AdminLogin/${key}` : "/");
}

/** Ends every dashboard session at once (use when a browser or link may have been exposed). */
export async function adminSignOutEverywhereAction(form: FormData) {
  const { ip, agent } = await who();
  const key = String(form.get("key") ?? "");
  if (await isAdminKey(key) && (await verifyAdminSession((await cookies()).get(ADMIN_COOKIE)?.value, agent))) {
    await revokeAdminSessions();
    await audit("all sessions ended", ip, agent);
  }
  (await cookies()).delete({ name: ADMIN_COOKIE, path: "/AdminLogin" });
  redirect(`/AdminLogin/${key}`);
}
