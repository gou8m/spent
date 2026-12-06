import { readFile } from "node:fs/promises";
import { join } from "node:path";
import { ImageResponse } from "next/og";

export const size = { width: 180, height: 180 };
export const contentType = "image/png";

// iOS rounds the corners itself, so this one is full-bleed.
export default async function AppleIcon() {
  const fontData = await readFile(join(process.cwd(), "src/app/_font/inter-800.ttf"));

  return new ImageResponse(
    (
      <div style={{ width: "100%", height: "100%", display: "flex", alignItems: "center", justifyContent: "center", background: "radial-gradient(circle at 85% 8%, #2654F0aa, #0F1220 62%)" }}>
        <span style={{ fontFamily: "Inter", fontSize: 92, color: "#ffffff", letterSpacing: -4 }}>S<span style={{ color: "#6E96FF" }}>.</span></span>
      </div>
    ),
    { ...size, fonts: [{ name: "Inter", data: fontData, style: "normal", weight: 800 }] },
  );
}
