/**
 * Shared visual shell for every transactional email, in the app's Porcelain look: the "Spent." wordmark, a dark hero card
 * holding the heading, message and button, a copy-the-link fallback, and a quiet
 * footer. Colours are hardcoded hex, not CSS variables: most email clients strip
 * <style> blocks and custom properties, so every value has to be inlined. Dark-mode
 * email support is inconsistent across clients, so a single light theme is used.
 */

const COLORS = {
  bg: "#F4F5F8",
  surface: "#FFFFFF",
  surface2: "#ECEEF4",
  divider: "#E3E6EE",
  textPrimary: "#101320",
  textSecondary: "#4B5064",
  accent: "#2654F0",
  heroFrom: "#161A2E",
  heroTo: "#0B0E1C",
  heroText: "#FFFFFF",
  heroMuted: "#BCC1D6",
};

// System fonts only: nothing is loaded from the internet, and most mail apps ignore web fonts anyway.
const FONT = "-apple-system,'Segoe UI',Roboto,Helvetica,Arial,sans-serif";

/** Escapes text before it is placed inside an email's HTML (a sign-up name is chosen by whoever registers). */
export function escapeHtml(text: string): string {
  return text.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;").replace(/'/g, "&#39;");
}

export function renderEmailLayout({
  heading,
  bodyHtml,
  ctaLabel,
  ctaUrl,
  footerNote,
}: {
  heading: string;
  bodyHtml: string;
  ctaLabel?: string;
  ctaUrl?: string;
  footerNote?: string;
}): string {
  return `
<div style="background:${COLORS.bg};padding:40px 16px;font-family:${FONT};color:${COLORS.textPrimary};">
  <div style="max-width:528px;margin:0 auto;">
    <div style="font-size:30px;font-weight:800;letter-spacing:-1px;color:${COLORS.accent};">Spent.</div>
    <div style="margin-top:26px;border-radius:28px;padding:32px 30px;background-color:${COLORS.heroFrom};background-image:linear-gradient(135deg,${COLORS.heroFrom},${COLORS.heroTo});">
      <h1 style="margin:0;font-size:28px;font-weight:800;letter-spacing:-0.8px;line-height:1.15;color:${COLORS.heroText};">${heading}</h1>
      <div style="margin-top:12px;font-size:16px;line-height:1.55;font-weight:500;color:${COLORS.heroMuted};">${bodyHtml}</div>
      ${
        ctaUrl && ctaLabel
          ? `<a href="${ctaUrl}" style="display:inline-block;margin-top:24px;height:54px;line-height:54px;padding:0 30px;border-radius:18px;background:${COLORS.accent};color:#ffffff;font-size:16px;font-weight:700;text-decoration:none;">${ctaLabel}</a>`
          : ""
      }
    </div>
    ${
      ctaUrl
        ? `<div style="margin-top:22px;font-size:13px;line-height:1.45;color:${COLORS.textSecondary};">If the button does not work, copy this link into your browser:</div>
    <div style="margin-top:6px;padding:12px 14px;border-radius:14px;background:${COLORS.surface2};font-size:12px;color:${COLORS.textSecondary};word-break:break-all;">${ctaUrl}</div>`
        : ""
    }
    ${footerNote ? `<div style="margin-top:18px;font-size:13px;line-height:1.45;color:${COLORS.textSecondary};">${footerNote}</div>` : ""}
    <div style="margin-top:30px;padding-top:16px;border-top:1px solid ${COLORS.divider};font-size:12px;color:${COLORS.textSecondary};">Spent. · A calm place for your money</div>
  </div>
</div>`;
}
