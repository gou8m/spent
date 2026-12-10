import { escapeHtml } from "@/lib/email-layout";

/** The picture for each year: ten designs are drawn ahead, up to 2035 (docs/design/wrapped/themes.js makes them). */
export const wrappedPicture = (year: number) => `https://www.spentonline.in/email/wrapped-${year >= 2026 && year <= 2035 ? year : "any"}.png`;

/**
 * The 30 December email, with that year's picture on top. Two versions: one for people who have a Wrapped, and one for
 * people with too few entries. Neither carries amounts or account details.
 */
export function wrappedEmail(name: string, url: string, imageUrl: string, ready: boolean, year: number): { subject: string; html: string; text: string } {
  const first = name.trim().split(/\s+/)[0] || "there";
  const safe = escapeHtml(first);
  const link = escapeHtml(url);

  const subject = ready ? `${first}, your ${year} is wrapped` : `${first}, a new year is here`;
  const heading = ready ? `${safe}, your ${year}<br>is wrapped.` : `Not enough entries<br>for your Wrapped.`;
  const line = ready
    ? "A year of money, written down by you. It is waiting in the Spent app, with music."
    : `No worries, ${safe}. A new year is here, so start new with Spent.`;
  const getApp = "No app yet, or an older one? The button takes you to spentonline.in to get it.";
  const button = ready ? "Watch in the app" : "Open Spent";

  const rows = ready
    ? [["Where your money went", "Your top categories, and the month that cost the most."], ["Your favourite place", "The one that knows your order by now."], ["Your money personality", "What a year of your habits says about you."]]
    : [];
  const details = rows.length
    ? `<div style="margin-top:14px;border-radius:28px;background:#ffffff;border:1px solid #E7E9F0;padding:10px 28px">
<table role="presentation" cellpadding="0" cellspacing="0" style="width:100%;border-collapse:collapse">
${rows.map(([t, d], i) => `<tr><td style="padding:17px 0;${i ? "border-top:1px solid #E7E9F0" : ""}"><div style="font-size:16px;font-weight:700">${t}</div><div style="margin-top:3px;font-size:14px;line-height:1.5;color:#5E6376">${d}</div></td></tr>`).join("")}
</table></div>`
    : "";

  const html = `<!doctype html><html lang="en"><body style="margin:0;padding:0;background:#F4F5F8">
<div style="background:#F4F5F8;padding:34px 14px 38px;font-family:Inter,-apple-system,'Segoe UI',Roboto,Arial,sans-serif;color:#101320">
<div style="max-width:560px;margin:0 auto">
<div style="text-align:center;font-size:26px;font-weight:800;letter-spacing:-1px;color:#2654F0">Spent.</div>
<div style="margin-top:20px;border-radius:32px;overflow:hidden;background:#0B0E1C;text-align:center">
<a href="${link}"><img src="${escapeHtml(imageUrl)}" width="560" alt="${year}, wrapped" style="display:block;width:100%;height:auto;border:0"></a>
<div style="padding:28px 30px 40px">
<div style="font-size:11.5px;font-weight:700;letter-spacing:2.4px;color:#8CA6FF">SPENT WRAPPED</div>
<h1 style="margin:12px 0 0;font-size:${ready ? 36 : 30}px;line-height:1.15;letter-spacing:-1.2px;font-weight:800;color:#ffffff">${heading}</h1>
<p style="margin:16px auto 0;max-width:400px;font-size:16px;line-height:1.6;color:#B9BFD8">${line}</p>
<a href="${link}" style="display:inline-block;margin-top:26px;height:54px;line-height:54px;padding:0 36px;border-radius:99px;background:#ffffff;color:#101320;font-size:16px;font-weight:700;text-decoration:none">${ready ? "&#9654;&nbsp; " : ""}${button}</a>
<p style="margin:16px auto 0;max-width:340px;font-size:12.5px;line-height:1.55;color:#8D94B3">${getApp}</p>
</div></div>
${details}
<div style="margin-top:14px;border-radius:28px;padding:30px 26px;text-align:center;background:#E9EEFF">
<div style="font-size:26px;font-weight:800;letter-spacing:-.8px">Happy New Year, ${safe}.</div>
<div style="margin-top:8px;font-size:15px;line-height:1.55;color:#4B5064">${ready ? "Here is to a year well spent." : "Here is to a fresh start."}<br>From all of us at Spent.</div></div>
<p style="margin:22px 12px 0;text-align:center;font-size:12px;line-height:1.55;color:#7C8196">Spent. &middot; A calm place for your money</p>
</div></div></body></html>`;

  const text = ready
    ? `${first}, your ${year} is wrapped.\n\nA year of money, written down by you. Watch it in the Spent app:\n${url}\n\n${getApp}\n\nHappy New Year.\nFrom all of us at Spent.`
    : `${first}, there were not enough entries for your Wrapped this year.\n\nNo worries. A new year is here, so start new with Spent.\n${url}\n\n${getApp}\n\nHappy New Year.\nFrom all of us at Spent.`;
  return { subject, html, text };
}
