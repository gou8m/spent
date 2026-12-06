import { escapeHtml, renderEmailLayout } from "./email-layout";

/** What the announcement says, once, so the HTML and the plain-text version never drift apart. */
const POINTS: [string, string][] = [
  ["A fresh, calm design", "Light and dark, easier to read, with a new icon and smoother screens."],
  ["Safe to spend", "Home shows what is really free after bills, goals and budgets."],
  ["Backup to your own Google Drive", "Daily, weekly or monthly copies in a folder only you can open, and restore in a tap."],
  ["A calendar and spending by category", "See which days and which categories took the money."],
  ["Smarter entries", "The category fills in from the name you type, and you can always change it."],
  ["A 30-day safety net", "If you ever delete your account, we hold it for 30 days so you can change your mind."],
];

const FOOT = "You get this once because you have a Spent account. We never put amounts or account details in an email.";

export function newLookEmail(name: string, downloadUrl: string, imageUrl: string): { subject: string; html: string; text: string } {
  const first = escapeHtml(name.split(" ")[0] || "there");
  const list = POINTS.map(
    ([t, d]) =>
      `<tr><td style="vertical-align:top;padding:10px 12px 10px 0;color:#8CA6FF;font-size:18px;line-height:22px;">&#10003;</td><td style="padding:10px 0;"><div style="font-size:16px;font-weight:700;color:#FFFFFF;">${t}</div><div style="font-size:14px;line-height:1.5;color:#BCC1D6;margin-top:2px;">${d}</div></td></tr>`,
  ).join("");
  const body = `<p style="margin:0;">Hi ${first}, thank you for using Spent. We have rebuilt it from the ground up: calmer, clearer and faster, with smooth screens and more ways to keep your money safe. Your data is already there.</p>
<img src="${imageUrl}" width="420" alt="The new Spent. app: Home, Budgets and Goals" style="display:block;width:100%;max-width:420px;height:auto;margin:22px auto 6px;border:0;">
<table role="presentation" cellpadding="0" cellspacing="0" style="width:100%;margin-top:8px;border-collapse:collapse;">${list}</table>`;
  const html = renderEmailLayout({
    heading: "Spent. has a brand new look",
    bodyHtml: body,
    ctaLabel: "Update now",
    ctaUrl: downloadUrl,
    footerNote: FOOT,
  });
  const text = [
    `Hi ${name.split(" ")[0] || "there"}, thank you for using Spent.`,
    "",
    "We have rebuilt it from the ground up: calmer, clearer and faster, with smooth screens and more ways to keep your money safe. Your data is already there.",
    "",
    ...POINTS.map(([t, d]) => `- ${t}: ${d}`),
    "",
    `Update now: ${downloadUrl}`,
    "",
    FOOT,
  ].join("\n");
  return { subject: "Spent. has a brand new look", html, text };
}
