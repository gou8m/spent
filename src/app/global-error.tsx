"use client";

import { SUPPORT_EMAIL } from "@/lib/constants";

export default function GlobalError({ reset }: { error: Error & { digest?: string }; reset: () => void }) {
  const link = { display: "flex", alignItems: "center", justifyContent: "center", height: 52, borderRadius: 18, background: "#ECEEF3", color: "#101320", fontSize: 15, fontWeight: 700, textDecoration: "none" } as const;
  return (
    <html lang="en">
      <body style={{ margin: 0, minHeight: "100dvh", background: "#F4F5F8", color: "#101320", fontFamily: "Inter, ui-sans-serif, system-ui, sans-serif" }}>
        <main style={{ maxWidth: 448, margin: "0 auto", padding: "28px 20px 40px" }}>
          <p style={{ margin: 0, fontSize: 28, fontWeight: 800, letterSpacing: -1, color: "#2654F0" }}>Spent.</p>
          <div style={{ marginTop: 60, textAlign: "center" }}>
            <h1 style={{ margin: 0, fontSize: 26, fontWeight: 800, letterSpacing: -0.8 }}>Something went wrong</h1>
            <p style={{ margin: "8px auto 0", maxWidth: 300, fontSize: 15, lineHeight: 1.45, color: "#4B5064" }}>
              Your data is safe. Try again, and if it keeps happening let us know.
            </p>
          </div>
          <button
            type="button"
            onClick={reset}
            style={{ marginTop: 26, width: "100%", height: 58, border: 0, borderRadius: 20, background: "#2654F0", color: "#fff", fontSize: 17, fontWeight: 700, fontFamily: "inherit", cursor: "pointer" }}
          >
            Try again
          </button>
          <div style={{ marginTop: 10, display: "grid", gridTemplateColumns: "repeat(2, 1fr)", gap: 10 }}>
            <a href="/" style={link}>Home</a>
            <a href={`mailto:${SUPPORT_EMAIL}`} style={link}>Contact support</a>
          </div>
        </main>
      </body>
    </html>
  );
}
