import { Resend } from "resend";
import { escapeHtml, renderEmailLayout } from "@/lib/email-layout";
import { newLookEmail } from "@/lib/email-newlook";
import { adminMessage } from "@/lib/email-admin-message";
import { wrappedEmail } from "@/lib/email-wrapped";
import { addressIsSuppressed, logEmail } from "@/lib/email-log";

/**
 * RESEND_API_KEY must be set for real delivery. Each transactional email uses
 * a purpose-specific sender address once you've verified a domain — set
 * EMAIL_FROM_WELCOME / EMAIL_FROM_NOREPLY (and optionally EMAIL_REPLY_TO) in
 * .env; all fall back to EMAIL_FROM, and that falls back to Resend's shared
 * testing sender (onboarding@resend.dev), which works without a verified
 * domain but can only deliver to your own Resend account email.
 */
const resend = process.env.RESEND_API_KEY ? new Resend(process.env.RESEND_API_KEY) : null;
const SANDBOX_FROM = "Spent <onboarding@resend.dev>";
const FROM_WELCOME = process.env.EMAIL_FROM_WELCOME ?? process.env.EMAIL_FROM ?? SANDBOX_FROM;
const FROM_NOREPLY = process.env.EMAIL_FROM_NOREPLY ?? process.env.EMAIL_FROM ?? SANDBOX_FROM;
const REPLY_TO = process.env.EMAIL_REPLY_TO || undefined;

async function send(params: { from: string; to: string; subject: string; html: string; text?: string }, fallbackLinkDescription: string, url: string) {
  if (!resend) {
    console.warn(`[email] RESEND_API_KEY not set — ${fallbackLinkDescription} for ${params.to}: ${url}`);
    return;
  }

  // An address that bounced or reported us as spam is not mailed again.
  if (await addressIsSuppressed(params.to)) {
    console.warn(`[email] skipped ${fallbackLinkDescription}: ${params.to} bounced or complained before`);
    return;
  }

  const { data, error } = await resend.emails.send({ ...params, replyTo: REPLY_TO });
  if (error) {
    // Same fallback as the "no API key" branch above — keeps local testing usable even when
    // Resend rejects the send (e.g. sandbox mode, or an unverified domain — see TODO.md).
    console.warn(`[email] send failed (${error.message}) — ${fallbackLinkDescription} for ${params.to}: ${url}`);
    await logEmail(fallbackLinkDescription, params.to, null, "failed", error.message);
    throw new Error(`Resend rejected the ${fallbackLinkDescription}: ${error.message}`);
  }
  await logEmail(fallbackLinkDescription, params.to, data?.id ?? null);
}

export async function sendVerificationEmail(to: string, name: string, verifyUrl: string) {
  const html = renderEmailLayout({
    heading: `Hi ${escapeHtml(name.split(" ")[0])}, welcome to Spent`,
    bodyHtml: `<p style="margin:0;">Confirm your email address to finish setting up your account.</p>`,
    ctaLabel: "Verify email",
    ctaUrl: verifyUrl,
    footerNote: "This link expires in 24 hours. If you didn't create a Spent account, you can ignore this email.",
  });

  await send({ from: FROM_WELCOME, to, subject: "Verify your email for Spent", html }, "verification link", verifyUrl);
}

export async function sendPasswordResetEmail(to: string, name: string, resetUrl: string) {
  const html = renderEmailLayout({
    heading: `Hi ${escapeHtml(name.split(" ")[0])},`,
    bodyHtml: `<p style="margin:0;">We got a request to reset your Spent password. If this was you, choose a new one below.</p>`,
    ctaLabel: "Reset password",
    ctaUrl: resetUrl,
    footerNote: "This link expires in 1 hour. If you didn't request this, you can safely ignore this email — your password won't change.",
  });

  await send({ from: FROM_NOREPLY, to, subject: "Reset your Spent password", html }, "password reset link", resetUrl);
}

export async function sendBirthdayEmail(to: string, name: string, appUrl: string) {
  const html = renderEmailLayout({
    heading: `Happy birthday, ${escapeHtml(name.split(" ")[0])}`,
    bodyHtml: `<p style="margin:0;">Here is to a year of calm money and goals met, and every rupee well spent. Enjoy your day.</p>`,
    ctaLabel: "Open Spent.",
    ctaUrl: appUrl,
    footerNote: "You get this once a year on your birthday, because you shared your date of birth with Spent.",
  });

  await send({ from: FROM_WELCOME, to, subject: `Happy birthday from Spent, ${name.split(" ")[0]}`, html }, "birthday email", appUrl);
}

export async function sendEmailChangeVerification(to: string, name: string, verifyUrl: string) {
  const html = renderEmailLayout({
    heading: `Hi ${escapeHtml(name.split(" ")[0])},`,
    bodyHtml: `<p style="margin:0;">Confirm this address to make it your new sign-in email for Spent.</p>`,
    ctaLabel: "Confirm new email",
    ctaUrl: verifyUrl,
    footerNote: "This link expires in 24 hours. If you didn't request this change, you can ignore this email — your account email won't change.",
  });

  await send({ from: FROM_NOREPLY, to, subject: "Confirm your new email for Spent", html }, "email change link", verifyUrl);
}

/* ---- account security, backups and the 30-day deletion hold. No amounts or account details in any of them. ---- */

const first = (name: string) => escapeHtml(name.split(" ")[0] || "there");
const when = (d: Date) => d.toLocaleDateString("en-IN", { day: "numeric", month: "long", year: "numeric", timeZone: "Asia/Kolkata" });
const NOT_YOU = "If this wasn't you, reset your password at once and write to us from the Contact page.";

export async function sendPasswordChangedEmail(to: string, name: string, appUrl: string) {
  const html = renderEmailLayout({
    heading: `Hi ${first(name)}, your password was changed`,
    bodyHtml: `<p style="margin:0;">The password for your Spent account was just changed. You will use the new one next time you sign in.</p>`,
    footerNote: NOT_YOU,
  });
  await send({ from: FROM_NOREPLY, to, subject: "Your Spent password was changed", html }, "password changed email", appUrl);
}

/** Goes to the OLD address, so the real owner hears of it if someone else changed it. */
export async function sendEmailChangedEmail(to: string, name: string, newEmail: string, appUrl: string) {
  const html = renderEmailLayout({
    heading: `Hi ${first(name)}, your email was changed`,
    bodyHtml: `<p style="margin:0;">The sign-in email for your Spent account is now ${escapeHtml(newEmail)}. This address no longer signs in to Spent.</p>`,
    footerNote: "If you did not do this, write to us from the Contact page right away.",
  });
  await send({ from: FROM_NOREPLY, to, subject: "Your Spent email was changed", html }, "email changed notice", appUrl);
}

export async function sendDeletionRequestedEmail(to: string, name: string, dueAt: Date, immediate: boolean) {
  const html = renderEmailLayout({
    heading: immediate ? `Hi ${first(name)}, your account is being deleted` : `Hi ${first(name)}, your account will be deleted on ${when(dueAt)}`,
    bodyHtml: immediate
      ? `<p style="margin:0;">You chose to delete your Spent account now. Everything in it is being removed and cannot be brought back.</p>`
      : `<p style="margin:0;">We hold your data for 30 days in case you change your mind. To keep your account, open the Spent app before ${when(dueAt)}, sign in and choose <b>Restore my account</b>. After that date everything is removed for good.</p>`,
    footerNote: immediate ? "This is the last email about this account." : "Backups you saved to your own Google Drive or phone are yours and are not touched.",
  });
  await send({ from: FROM_NOREPLY, to, subject: immediate ? "Your Spent account is being deleted" : "Your Spent account will be deleted", html }, "deletion request email", to);
}

export async function sendDeletionReminderEmail(to: string, name: string, dueAt: Date) {
  const html = renderEmailLayout({
    heading: `Hi ${first(name)}, 7 days left`,
    bodyHtml: `<p style="margin:0;">Your Spent account will be deleted on ${when(dueAt)}. To keep it, open the app, sign in and choose <b>Restore my account</b>.</p>`,
    footerNote: "After that date your data is removed and cannot be recovered.",
  });
  await send({ from: FROM_NOREPLY, to, subject: "Your Spent account is deleted in 7 days", html }, "deletion reminder", to);
}

export async function sendAccountRestoredEmail(to: string, name: string, appUrl: string) {
  const html = renderEmailLayout({
    heading: `Welcome back, ${first(name)}`,
    bodyHtml: `<p style="margin:0;">Your Spent account is restored with everything in it. The deletion was cancelled.</p>`,
    footerNote: NOT_YOU,
  });
  await send({ from: FROM_NOREPLY, to, subject: "Your Spent account was restored", html }, "account restored email", appUrl);
}

export async function sendAccountDeletedEmail(to: string, name: string) {
  const html = renderEmailLayout({
    heading: `Goodbye, ${first(name)}`,
    bodyHtml: `<p style="margin:0;">Your Spent account and everything in it has been deleted. You are welcome back any time with a new account.</p>`,
    footerNote: "Copies you saved yourself, on your phone or in your Google Drive, are still yours.",
  });
  await send({ from: FROM_NOREPLY, to, subject: "Your Spent account was deleted", html }, "account deleted email", to);
}

export async function sendDataRestoredEmail(to: string, name: string, appUrl: string) {
  const html = renderEmailLayout({
    heading: `Hi ${first(name)}, your data was restored`,
    bodyHtml: `<p style="margin:0;">Your Spent data was replaced with the backup you chose. Anything entered after that backup was made is no longer there.</p>`,
    footerNote: NOT_YOU,
  });
  await send({ from: FROM_NOREPLY, to, subject: "Your Spent data was restored from a backup", html }, "data restored email", appUrl);
}

export async function sendDataClearedEmail(to: string, name: string, appUrl: string) {
  const html = renderEmailLayout({
    heading: `Hi ${first(name)}, your data was cleared`,
    bodyHtml: `<p style="margin:0;">All transactions, budgets, goals and other records in your Spent account were cleared. Your account itself is still open.</p>`,
    footerNote: NOT_YOU,
  });
  await send({ from: FROM_NOREPLY, to, subject: "All your Spent data was cleared", html }, "data cleared email", appUrl);
}

/** The one-time "new look" announcement. Not sent by anything yet: the owner decides when, and to whom. */
export async function sendNewLookEmail(to: string, name: string) {
  const origin = process.env.NEXT_PUBLIC_APP_URL || "https://spentonline.in";
  const { subject, html, text } = newLookEmail(name, "https://github.com/gou8m/spent/releases/latest/download/spent.apk", `${origin}/email/new-look.png`);
  await send({ from: FROM_WELCOME, to, subject, html, text }, "new look announcement", origin);
}

/** The 30 December email. `ready` is false for someone with too few entries for a Wrapped. */
export async function sendWrappedEmail(to: string, name: string, url: string, ready: boolean, kind: string) {
  const origin = process.env.NEXT_PUBLIC_APP_URL || "https://spentonline.in";
  const { subject, html, text } = wrappedEmail(name, url, `${origin}/email/wrapped-2026.gif`, ready);
  await send({ from: FROM_WELCOME, to, subject, html, text }, kind, url);
}

/** A message the owner wrote in the dashboard, to one person. Logged like every other email. */
export async function sendAdminMessage(to: string, name: string, subject: string, body: string) {
  const { html, text } = adminMessage(subject, body, name);
  await send({ from: FROM_WELCOME, to, subject, html, text }, `message: ${subject.slice(0, 80)}`, process.env.NEXT_PUBLIC_APP_URL || "https://spentonline.in");
}
