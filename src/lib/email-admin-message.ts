import { escapeHtml, renderEmailLayout } from "./email-layout";

/**
 * An email the owner writes from the dashboard. Shared by the server (to send) and the dashboard (to preview), so what is
 * previewed is exactly what goes out. "{first name}" is filled in for each person; everything typed is escaped.
 */
export function adminMessage(subject: string, body: string, name: string): { subject: string; html: string; text: string } {
  const first = name.trim().split(/\s+/)[0] || "there";
  const filled = body.replace(/\{first name\}/gi, first);
  const paragraphs = filled.split(/\n{2,}/).map((p) => `<p style="margin:0 0 14px;">${escapeHtml(p).replace(/\n/g, "<br>")}</p>`).join("");
  const html = renderEmailLayout({
    heading: escapeHtml(subject),
    bodyHtml: paragraphs,
    footerNote: "You are getting this because you have a Spent account. We never put amounts or account details in an email.",
  });
  return { subject, html, text: `${filled}\n\nSpent. · A calm place for your money` };
}
