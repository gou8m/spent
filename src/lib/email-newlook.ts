import { escapeHtml } from "./email-layout";

/** Three short lines, once, so the HTML and the plain-text version never drift apart. */
const POINTS: [string, string][] = [
  ["Smooth, calm screens", "Light and dark, with a new icon and nothing in the way."],
  ["Safe to spend", "Home shows what is really free after bills, goals and budgets."],
  ["Backup to your own Drive", "Daily, weekly or monthly copies that only you can open."],
];

const FONT = "-apple-system,'Segoe UI',Roboto,Helvetica,Arial,sans-serif";
const FOOT = "You get this once because you have a Spent account. We never put amounts or account details in an email.";

/** The one-time "new look" announcement: a greeting by name, a thank you, and the new look. */
export function newLookEmail(name: string, downloadUrl: string, imageUrl: string): { subject: string; html: string; text: string } {
  const first = escapeHtml(name.split(" ")[0] || "there");
  const rows = POINTS.map(
    ([t, d], i) =>
      `<tr><td style="padding:18px 0;${i ? "border-top:1px solid #E7E9F0;" : ""}"><div style="font-size:16px;font-weight:700;letter-spacing:-0.2px;color:#101320;">${t}</div><div style="margin-top:3px;font-size:14px;line-height:1.5;color:#5E6376;">${d}</div></td></tr>`,
  ).join("");
  const html = `<div style="background:#F4F5F8;padding:36px 14px;font-family:${FONT};color:#101320;">
<div style="max-width:560px;margin:0 auto;">
<div style="text-align:center;font-size:26px;font-weight:800;letter-spacing:-1px;color:#2654F0;">Spent.</div>
<div style="margin-top:22px;border-radius:32px;overflow:hidden;text-align:center;background-color:#0B0E1C;background-image:linear-gradient(160deg,#1A2147,#0B0E1C 62%);">
<div style="padding:46px 28px 0;">
<div style="font-size:11.5px;font-weight:700;letter-spacing:2.4px;color:#8CA6FF;">A NEW LOOK</div>
<h1 style="margin:14px 0 0;font-size:38px;line-height:1.08;letter-spacing:-1.5px;font-weight:800;color:#FFFFFF;">Same Spent.<br>Beautifully new.</h1>
<p style="margin:16px auto 0;max-width:410px;font-size:16px;line-height:1.6;color:#B9BFD8;">Hi ${first}, thank you for using Spent. We rebuilt it to feel calmer, smoother and clearer, and your data is already there.</p>
<a href="${downloadUrl}" style="display:inline-block;margin-top:26px;padding:0 34px;height:52px;line-height:52px;border-radius:99px;background:#FFFFFF;color:#101320;font-size:15px;font-weight:700;text-decoration:none;">Update now</a>
</div>
<img src="${imageUrl}" width="440" alt="The new Spent.: Home, Budgets and Goals" style="display:block;width:100%;max-width:440px;height:auto;margin:34px auto 0;border:0;">
</div>
<div style="margin-top:14px;border-radius:28px;background:#FFFFFF;padding:10px 28px;border:1px solid #E7E9F0;">
<table role="presentation" cellpadding="0" cellspacing="0" style="width:100%;border-collapse:collapse;">${rows}</table>
</div>
<p style="margin:26px 12px 0;text-align:center;font-size:15px;line-height:1.6;color:#4B5064;">Thank you for being here.<br>Open the app and tap Update, or download it again with the button above.</p>
<p style="margin:22px 12px 0;text-align:center;font-size:12px;line-height:1.55;color:#7C8196;">${FOOT}<br>Spent. &middot; A calm place for your money</p>
</div></div>`;
  const text = [
    `Hi ${name.split(" ")[0] || "there"}, thank you for using Spent.`,
    "",
    "Spent. has a brand new look. Same Spent, beautifully new: calmer, smoother and clearer, and your data is already there.",
    "",
    ...POINTS.map(([t, d]) => `- ${t}: ${d}`),
    "",
    `Update now: ${downloadUrl}`,
    "",
    "Thank you for being here.",
    "",
    FOOT,
  ].join("\n");
  return { subject: "Spent. has a brand new look", html, text };
}
