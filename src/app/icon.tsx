import { readFile } from "node:fs/promises";
import { join } from "node:path";
import { ImageResponse } from "next/og";

export const size = { width: 32, height: 32 };
export const contentType = "image/png";

// Same weight/family as the site's display font (Inter, see layout.tsx) —
// next/font can't be reused here, so its ExtraBold TTF is vendored in ./_font instead.
export default async function Icon() {
  const fontData = await readFile(join(process.cwd(), "src/app/_font/inter-800.ttf"));

  return new ImageResponse(
    (
      <div
        style={{
          width: "100%",
          height: "100%",
          display: "flex",
          alignItems: "center",
          justifyContent: "center",
          background: "radial-gradient(circle at 85% 8%, #2654F0aa, #0F1220 62%)",
          borderRadius: 7,
        }}
      >
        <span style={{ fontFamily: "Inter", fontSize: 22, color: "#ffffff", letterSpacing: -1 }}>S<span style={{ color: "#6E96FF" }}>.</span></span>
      </div>
    ),
    { ...size, fonts: [{ name: "Inter", data: fontData, style: "normal", weight: 800 }] },
  );
}
