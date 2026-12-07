"use server";

import { randomBytes } from "node:crypto";
import { cookies, headers } from "next/headers";
import QRCode from "qrcode";
import { prisma } from "@/lib/db";
import {
  ADMIN_COOKIE, audit, checkAdminCode, finishAdminTotpReset, isAdminKey, maskEmail, setAdminKey, setAdminPassword, startAdminTotpReset, verifyAdminSession,
} from "@/lib/admin";
import { setMaintenance, setRelease } from "@/lib/admin-settings";
import { requestDeletion, restoreAccount } from "@/lib/account-deletion";
import { createAndSendPasswordResetEmail } from "@/lib/password-reset";
import { createAndSendVerificationEmail } from "@/lib/email-verification";
import { sendAdminMessage } from "@/lib/email";
import { getOrigin } from "@/lib/origin";
import { otpauthUri, toBase32 } from "@/lib/totp";
import { ipFromHeaders, withinRateLimit } from "@/lib/rate-limit";
import { CURRENCIES } from "@/lib/constants";
import { normalizePhone } from "@/lib/phone";
import { birthDateError, parseBirthDate } from "@/lib/age";

/**
 * Every change the owner makes from the dashboard. Each one needs the secret address, the signed-in session (in the same
 * browser) AND a fresh authenticator code, is limited per address, and is written to the security log.
 */
export type WriteResult = { ok?: true; error?: string; message?: string; url?: string; svg?: string; secret?: string };

type Who = { ip: string; agent: string };

async function guard(key: string, code: string | null, what: string): Promise<Who | { error: string }> {
  const h = await headers();
  const who = { ip: ipFromHeaders(h), agent: h.get("user-agent") ?? "" };
  if (!(await withinRateLimit(`admin-write:${who.ip}`, 30, 900))) return { error: "Too many changes in a short time. Wait a few minutes." };
  if (!(await isAdminKey(key)) || !(await verifyAdminSession((await cookies()).get(ADMIN_COOKIE)?.value, who.agent))) {
    return { error: "Your session has ended. Sign in again." };
  }
  if (code !== null && !(await checkAdminCode(String(code)))) {
    await audit(`${what} refused (wrong code)`, who.ip, who.agent);
    return { error: "That code is not right. Use the next one from your app." };
  }
  return who;
}
const failed = (g: Who | { error: string }): g is { error: string } => "error" in g;

/* ---------------- people ---------------- */

export type PersonOp = "reset" | "verify-resend" | "verify-mark" | "sign-out" | "delete-30" | "delete-now" | "restore";
const OP_LABEL: Record<PersonOp, string> = {
  reset: "Sent a password reset", "verify-resend": "Resent the verification email", "verify-mark": "Marked email verified",
  "sign-out": "Signed out of all phones", "delete-30": "Started 30-day deletion", "delete-now": "Deleted at once", restore: "Restored account",
};

export async function adminPersonAction(key: string, code: string, userId: string, op: PersonOp): Promise<WriteResult> {
  if (!(op in OP_LABEL)) return { error: "Unknown action." };
  const g = await guard(key, code, OP_LABEL[op]);
  if (failed(g)) return g;
  const user = await prisma.user.findUnique({ where: { id: userId }, select: { id: true, email: true, name: true, emailVerified: true, deletionDueAt: true } });
  if (!user) return { error: "This person no longer exists." };
  try {
    switch (op) {
      case "reset":
        await createAndSendPasswordResetEmail(user.id, user.email, user.name, await getOrigin());
        break;
      case "verify-resend":
        if (user.emailVerified) return { error: "This email is already verified." };
        await createAndSendVerificationEmail(user.id, user.email, user.name, await getOrigin());
        break;
      case "verify-mark":
        await prisma.user.update({ where: { id: user.id }, data: { emailVerified: new Date() } });
        break;
      case "sign-out":
        await prisma.$transaction([prisma.apiSession.deleteMany({ where: { userId: user.id } }), prisma.pushDevice.deleteMany({ where: { userId: user.id } })]);
        break;
      case "delete-30":
        if (user.deletionDueAt) return { error: "This account is already waiting to be deleted." };
        await requestDeletion(user.id, false);
        break;
      case "delete-now":
        await requestDeletion(user.id, true);
        break;
      case "restore":
        if (!(await restoreAccount(user.id))) return { error: "This account is not waiting to be deleted." };
        break;
    }
  } catch (err) {
    console.error("[admin]", op, err);
    return { error: "That did not work. Try again in a moment." };
  }
  await audit(`${OP_LABEL[op]} · ${user.name} (${maskEmail(user.email)})`, g.ip, g.agent);
  return { ok: true, message: OP_LABEL[op] };
}

export async function adminEditPersonAction(
  key: string, code: string, userId: string, input: { name: string; phone: string; dateOfBirth: string; currency: string },
): Promise<WriteResult> {
  const name = String(input.name ?? "").trim();
  const currency = String(input.currency ?? "");
  const phone = String(input.phone ?? "").trim();
  const dob = String(input.dateOfBirth ?? "").trim();
  // Check the form before asking for a code, so a typo does not use one up.
  if (!name || name.length > 60) return { error: "Enter a name (up to 60 characters)." };
  if (!CURRENCIES.some((c) => c.code === currency)) return { error: "Choose a currency from the list." };
  const normalized = phone ? normalizePhone(phone, currency) : null;
  if (phone && !normalized) return { error: "That phone number does not look right." };
  if (dob && birthDateError(dob)) return { error: birthDateError(dob) ?? "Check the date of birth." };

  const g = await guard(key, code, "Edit person");
  if (failed(g)) return g;
  const user = await prisma.user.findUnique({ where: { id: userId }, select: { id: true, email: true, name: true } });
  if (!user) return { error: "This person no longer exists." };
  await prisma.user.update({
    where: { id: user.id },
    data: { name, currency, ...(normalized ? { phone: normalized } : {}), ...(dob ? { dateOfBirth: parseBirthDate(dob) } : {}) },
  });
  await audit(`Edited ${name} (${maskEmail(user.email)})`, g.ip, g.agent);
  return { ok: true, message: "Saved" };
}

/* ---------------- email ---------------- */

export async function adminSendEmailAction(key: string, code: string, input: { to: string; subject: string; body: string }): Promise<WriteResult> {
  const subject = String(input.subject ?? "").trim();
  const body = String(input.body ?? "").trim();
  if (!subject || subject.length > 120) return { error: "Write a subject (up to 120 characters)." };
  if (!body || body.length > 5000) return { error: "Write a message (up to 5,000 characters)." };
  const g = await guard(key, code, "Send email");
  if (failed(g)) return g;

  const people = input.to === "all"
    ? await prisma.user.findMany({ where: { emailVerified: { not: null }, deletionDueAt: null }, select: { email: true, name: true } })
    : await prisma.user.findMany({ where: { id: String(input.to) }, select: { email: true, name: true } });
  if (!people.length) return { error: "Nobody to send to." };

  let sent = 0;
  let bad = 0;
  for (let i = 0; i < people.length; i += 4) {
    const results = await Promise.allSettled(people.slice(i, i + 4).map((p) => sendAdminMessage(p.email, p.name, subject, body)));
    results.forEach((r) => (r.status === "fulfilled" ? sent++ : bad++));
  }
  await audit(`Sent “${subject.slice(0, 60)}” to ${input.to === "all" ? `${people.length} people` : maskEmail(people[0].email)}${bad ? ` (${bad} failed)` : ""}`, g.ip, g.agent);
  return { ok: true, message: bad ? `Sent to ${sent}, ${bad} failed` : `Sent to ${sent} ${sent === 1 ? "person" : "people"}` };
}

/* ---------------- app ---------------- */

export async function adminSaveMaintenanceAction(key: string, code: string, input: { site: boolean; app: boolean; message: string }): Promise<WriteResult> {
  const message = String(input.message ?? "").trim();
  if (!message || message.length > 300) return { error: "Write the message people will see (up to 300 characters)." };
  const g = await guard(key, code, "Maintenance");
  if (failed(g)) return g;
  await setMaintenance({ site: !!input.site, app: !!input.app, message });
  await audit(`Maintenance: website ${input.site ? "under construction" : "open"}, app ${input.app ? "paused" : "open"}`, g.ip, g.agent);
  return { ok: true, message: "Saved. Every server picks it up within 30 seconds." };
}

export async function adminSaveReleaseAction(key: string, code: string, input: { versionName: string; versionCode: number; notes: string }): Promise<WriteResult> {
  const versionName = String(input.versionName ?? "").trim();
  const versionCode = Number(input.versionCode);
  const notes = String(input.notes ?? "").split("\n").map((l) => l.trim()).filter(Boolean).slice(0, 8);
  if (!/^\d+(\.\d+){1,3}$/.test(versionName)) return { error: "Version name looks like 4.2.1." };
  if (!Number.isInteger(versionCode) || versionCode < 1 || versionCode > 2_000_000_000) return { error: "Version code is a whole number, like 109." };
  if (!notes.length) return { error: "Write at least one line about what is new." };
  const g = await guard(key, code, "App update info");
  if (failed(g)) return g;
  await setRelease({ versionName, versionCode, notes });
  await audit(`App update info set to ${versionName} (${versionCode})`, g.ip, g.agent);
  return { ok: true, message: "Saved. Phones see it on their next daily check." };
}

/* ---------------- dashboard security ---------------- */

export async function adminChangePasswordAction(key: string, code: string, input: { password: string; confirm: string }): Promise<WriteResult> {
  const password = String(input.password ?? "");
  if (password.length < 16 || password.length > 200) return { error: "Use at least 16 characters." };
  if (password !== String(input.confirm ?? "")) return { error: "The two passwords are not the same." };
  const g = await guard(key, code, "Change password");
  if (failed(g)) return g;
  await setAdminPassword(password);
  await audit("Changed the dashboard password", g.ip, g.agent);
  return { ok: true, message: "Password changed" };
}

export async function adminChangeLinkAction(key: string, code: string): Promise<WriteResult> {
  const g = await guard(key, code, "Change private link");
  if (failed(g)) return g;
  const fresh = randomBytes(32).toString("hex");
  await setAdminKey(fresh);
  await audit("Changed the private link", g.ip, g.agent);
  return { ok: true, url: `${await getOrigin()}/AdminLogin/${fresh}` };
}

export async function adminStartAuthenticatorResetAction(key: string, code: string): Promise<WriteResult> {
  const g = await guard(key, code, "Reset authenticator");
  if (failed(g)) return g;
  const secret = await startAdminTotpReset();
  const svg = await QRCode.toString(otpauthUri(secret, "owner"), { type: "svg", margin: 1, color: { dark: "#0B0E1C", light: "#FFFFFF" } });
  await audit("Started replacing the authenticator", g.ip, g.agent);
  return { ok: true, svg, secret: toBase32(secret) };
}

/** The second step: a code from the NEW authenticator proves it is set up before the old one stops working. */
export async function adminFinishAuthenticatorResetAction(key: string, newCode: string): Promise<WriteResult> {
  const g = await guard(key, null, "Finish authenticator reset");
  if (failed(g)) return g;
  if (!(await finishAdminTotpReset(String(newCode)))) return { error: "That code is not from the new authenticator, or ten minutes have passed. Start again." };
  await audit("Replaced the authenticator", g.ip, g.agent);
  return { ok: true, message: "Authenticator replaced. Your old one no longer works." };
}
