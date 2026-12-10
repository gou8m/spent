// Wrapped looks different every year: ten designs that take turns (2026 is design 1, 2036 is design 1 again).
// Draws a preview sheet of the ten opening screens, and each year's email picture into public/email/.
// Run from the repository root: node docs/design/wrapped/themes.js [previewFolder]
const fs = require("fs"), path = require("path"), os = require("os");
const { execFileSync } = require("child_process"), { pathToFileURL } = require("url");
const CHROME = process.env.CHROME || "C:/Program Files/Google/Chrome/Application/chrome.exe";
const out = process.argv[2] || path.join(__dirname, "out");
const email = path.resolve(__dirname, "../../../public/email");
fs.mkdirSync(out, { recursive: true });
const font = (w) => pathToFileURL(path.resolve(__dirname, `../../../public/site/inter-${w}.ttf`)).href;
const FACE = [400, 600, 800].map((w) => `@font-face{font-family:Inter;font-weight:${w};src:url(${font(w)})}`).join("");

let seed = 1;
const rnd = () => (seed = (seed * 16807) % 2147483647) / 2147483647;
const many = (n, f) => Array.from({ length: n }, (_, i) => f(i)).join("");
const dots = (w, h, n, colour, max) => many(n, () => `<circle cx="${rnd() * w}" cy="${rnd() * h}" r="${rnd() * max + 0.6}" fill="${colour}" opacity="${0.25 + rnd() * 0.7}"/>`);

/* the decorations: each draws into a w x h picture; s is the size relative to a phone */
const MOTIF = {
  fireworks: (w, h, s) => dots(w, h * 0.8, 60, "#fff", 1.8 * s) + [[0.2, 0.17, 70, "#ffd66b"], [0.82, 0.12, 58, "#8fa8ff"], [0.84, 0.64, 46, "#ff9f68"], [0.14, 0.58, 34, "#f0a6ff"]]
    .map(([x, y, r, c]) => many(28, (k) => { const a = (k / 28) * 6.283, l = r * s * (0.75 + rnd() * 0.35); return `<line x1="${x * w + Math.cos(a) * l * 0.45}" y1="${y * h + Math.sin(a) * l * 0.45}" x2="${x * w + Math.cos(a) * l}" y2="${y * h + Math.sin(a) * l}" stroke="${c}" stroke-width="${2.4 * s}" stroke-linecap="round"/><circle cx="${x * w + Math.cos(a) * l}" cy="${y * h + Math.sin(a) * l}" r="${2 * s}" fill="#fff"/>`; })).join(""),

  sunset: (w, h, s) => {
    const cx = w / 2, cy = h * 0.4, r = Math.min(w, h) * 0.36;
    return `<defs><linearGradient id="sun" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#fff0a8"/><stop offset="1" stop-color="#ff5d7a"/></linearGradient><mask id="cut"><rect width="${w}" height="${h}" fill="#fff"/>${many(6, (i) => `<rect x="0" y="${cy + r * (0.18 + i * 0.15)}" width="${w}" height="${(3 + i * 2) * s}" fill="#000"/>`)}</mask></defs>
    <circle cx="${cx}" cy="${cy}" r="${r}" fill="url(#sun)" mask="url(#cut)"/>
    ${[[0.16, 0.14], [0.26, 0.1], [0.8, 0.18], [0.72, 0.13]].map(([x, y]) => `<path d="M${x * w - 14 * s} ${y * h} q${7 * s} ${-9 * s} ${14 * s} 0 q${7 * s} ${-9 * s} ${14 * s} 0" fill="none" stroke="#3a0b2e" stroke-width="${3 * s}" stroke-linecap="round"/>`).join("")}
    <path d="M0 ${h * 0.86} Q${w * 0.3} ${h * 0.76} ${w * 0.6} ${h * 0.86} T${w} ${h * 0.84} V${h} H0Z" fill="#3a0b2e"/>`;
  },

  aurora: (w, h, s) => dots(w, h * 0.7, 90, "#eafff6", 1.6 * s) + `<defs><filter id="soft"><feGaussianBlur stdDeviation="${16 * s}"/></filter></defs><g filter="url(#soft)" fill="none" stroke-linecap="round">
    ${[["#3dffb0", 0.22, 62], ["#19c9ff", 0.33, 44], ["#a06bff", 0.14, 34]].map(([c, y, t]) => `<path d="M${-40 * s} ${h * (y + 0.1)} C${w * 0.28} ${h * (y - 0.14)} ${w * 0.55} ${h * (y + 0.2)} ${w + 40 * s} ${h * (y - 0.06)}" stroke="${c}" stroke-width="${t * s}" opacity=".75"/>`).join("")}</g>
    <path d="M0 ${h} V${h * 0.86} L${w * 0.2} ${h * 0.74} L${w * 0.36} ${h * 0.85} L${w * 0.58} ${h * 0.7} L${w * 0.8} ${h * 0.86} L${w} ${h * 0.78} V${h}Z" fill="#031a1c"/>`,

  lamps: (w, h, s) => many(3, (row) => {
    const y = h * (0.06 + row * 0.055), n = 11;
    return `<path d="M0 ${y} Q${w / 2} ${y + 46 * s} ${w} ${y}" fill="none" stroke="#ffcf6a55" stroke-width="${1.5 * s}"/>` + many(n, (i) => { const t = (i + 0.5 + row * 0.2) / n, yy = y + 46 * s * 2 * t * (1 - t) + 6 * s; return `<circle cx="${t * w}" cy="${yy}" r="${11 * s}" fill="#ffb02033"/><circle cx="${t * w}" cy="${yy}" r="${4 * s}" fill="#ffd66b"/>`; });
  }) + [0.14, 0.38, 0.62, 0.86].map((x, i) => { const y = h * (i % 3 === 0 ? 0.88 : 0.92), r = 30 * s; return `<ellipse cx="${x * w}" cy="${y - 20 * s}" rx="${26 * s}" ry="${40 * s}" fill="#ffb02030"/><path d="M${x * w} ${y - 44 * s} q${13 * s} ${20 * s} 0 ${30 * s} q${-13 * s} ${-10 * s} 0 ${-30 * s}" fill="#ffd66b"/><path d="M${x * w - r} ${y - 10 * s} Q${x * w} ${y + 30 * s} ${x * w + r} ${y - 10 * s}Z" fill="#e0662a"/>`; }).join(""),

  ocean: (w, h, s) => many(26, () => { const r = (5 + rnd() * 24) * s, x = rnd() * w, y = rnd() * h * 0.95; return `<circle cx="${x}" cy="${y}" r="${r}" fill="#7ff3ff14" stroke="#9ff6ff88" stroke-width="${1.5 * s}"/><circle cx="${x - r * 0.35}" cy="${y - r * 0.35}" r="${r * 0.16}" fill="#fff" opacity=".8"/>`; })
    + [["#0b6c93", 0.82], ["#084f74", 0.88], ["#063654", 0.94]].map(([c, y]) => `<path d="M0 ${h * y} q${w / 8} ${-26 * s} ${w / 4} 0 t${w / 4} 0 t${w / 4} 0 t${w / 4} 0 V${h} H0Z" fill="${c}"/>`).join(""),

  neon: (w, h, s) => {
    const top = h * 0.68;
    return dots(w, top, 40, "#7df9ff", 1.5 * s) + `<g stroke="#ff2fb9" stroke-width="${1.5 * s}" opacity=".85">${many(9, (i) => `<line x1="0" y1="${top + (h - top) * (i / 9) ** 1.7}" x2="${w}" y2="${top + (h - top) * (i / 9) ** 1.7}"/>`)}${many(15, (i) => `<line x1="${w / 2 + (i - 7) * w * 0.07}" y1="${top}" x2="${w / 2 + (i - 7) * w * 0.3}" y2="${h}"/>`)}</g>
    <g fill="none" stroke-width="${4 * s}"><circle cx="${w * 0.16}" cy="${h * 0.18}" r="${34 * s}" stroke="#2ef2ff"/><path d="M${w * 0.82} ${h * 0.1} l${34 * s} ${58 * s} h${-68 * s}Z" stroke="#fff23d"/><rect x="${w * 0.76}" y="${h * 0.56}" width="${46 * s}" height="${46 * s}" transform="rotate(18 ${w * 0.8} ${h * 0.58})" stroke="#ff2fb9"/></g>`;
  },

  blossom: (w, h, s) => {
    const flower = (x, y, r, c) => many(5, (i) => `<ellipse cx="${x}" cy="${y - r * 0.62}" rx="${r * 0.42}" ry="${r * 0.62}" fill="${c}" transform="rotate(${i * 72} ${x} ${y})"/>`) + `<circle cx="${x}" cy="${y}" r="${r * 0.24}" fill="#ffd66b"/>`;
    return `<path d="M${w} ${h * 0.05} C${w * 0.72} ${h * 0.1} ${w * 0.62} ${h * 0.2} ${w * 0.34} ${h * 0.17} M${w * 0.72} ${h * 0.12} C${w * 0.68} ${h * 0.2} ${w * 0.76} ${h * 0.23} ${w * 0.82} ${h * 0.27}" fill="none" stroke="#5a2238" stroke-width="${7 * s}" stroke-linecap="round"/>`
      + [[0.34, 0.17, 24], [0.5, 0.15, 18], [0.66, 0.15, 28], [0.82, 0.27, 22], [0.9, 0.07, 26]].map(([x, y, r]) => flower(x * w, y * h, r * s, "#ffb3cf")).join("")
      + many(34, () => { const x = rnd() * w, y = h * 0.25 + rnd() * h * 0.72, r = (4 + rnd() * 8) * s; return `<ellipse cx="${x}" cy="${y}" rx="${r * 0.6}" ry="${r}" fill="#ffc2d9" opacity="${0.35 + rnd() * 0.55}" transform="rotate(${rnd() * 360} ${x} ${y})"/>`; });
  },

  forest: (w, h, s) => many(40, () => { const x = rnd() * w, y = rnd() * h * 0.75, r = rnd() * 3 * s + 1; return `<circle cx="${x}" cy="${y}" r="${r * 4}" fill="#d8ff5c22"/><circle cx="${x}" cy="${y}" r="${r}" fill="#eaff8a"/>`; })
    + [["#0f5a37", 0.74, 7], ["#0a4229", 0.82, 6], ["#052b1b", 0.9, 8]].map(([c, y, n]) => many(n, (i) => { const x = ((i + rnd() * 0.5) / n) * w * 1.1, base = h, tall = h * (1 - y) + (30 + rnd() * 60) * s, half = (26 + rnd() * 16) * s; return `<path d="M${x} ${base - tall} L${x + half} ${base} H${x - half}Z" fill="${c}"/>`; })).join(""),

  snow: (w, h, s) => `<circle cx="${w * 0.78}" cy="${h * 0.14}" r="${40 * s}" fill="#fff" opacity=".92"/>` + many(70, () => { const x = rnd() * w, y = rnd() * h * 0.9, r = (1.5 + rnd() * 3) * s; return `<circle cx="${x}" cy="${y}" r="${r}" fill="#fff" opacity="${0.4 + rnd() * 0.6}"/>`; })
    + many(7, () => { const x = rnd() * w, y = rnd() * h * 0.7, r = (10 + rnd() * 14) * s; return `<g stroke="#fff" stroke-width="${2 * s}" stroke-linecap="round" opacity=".85">${many(3, (i) => `<line x1="${x - r}" y1="${y}" x2="${x + r}" y2="${y}" transform="rotate(${i * 60} ${x} ${y})"/>`)}</g>`; })
    + `<path d="M0 ${h * 0.85} Q${w * 0.28} ${h * 0.76} ${w * 0.58} ${h * 0.87} T${w} ${h * 0.82} V${h} H0Z" fill="#dff0ff"/><path d="M0 ${h * 0.93} Q${w * 0.4} ${h * 0.86} ${w} ${h * 0.94} V${h} H0Z" fill="#fff"/>`,

  gold: (w, h, s) => `<g fill="none" stroke="#e8c36a">${many(9, (i) => `<circle cx="${w / 2}" cy="${h * 0.4}" r="${(70 + i * 34) * s}" stroke-width="${(i % 3 === 0 ? 2 : 0.8) * s}" opacity="${0.75 - i * 0.07}"/>`)}</g>`
    + many(60, () => { const x = rnd() * w, y = rnd() * h, r = (2 + rnd() * 7) * s; return `<path d="M${x} ${y - r} Q${x} ${y} ${x + r} ${y} Q${x} ${y} ${x} ${y + r} Q${x} ${y} ${x - r} ${y} Q${x} ${y} ${x} ${y - r}Z" fill="#ffe29a" opacity="${0.3 + rnd() * 0.7}"/>`; }),
};

/* the ten designs, in the order they take turns */
const THEMES = [
  { name: "Midnight Fireworks", motif: "fireworks", bg: "radial-gradient(90% 55% at 80% 6%,#2d4fd6,transparent 70%),radial-gradient(80% 45% at 8% 96%,#6b35c9,transparent 70%),#0b0e1c", accent: "#8fa8ff", ink: "#fff", glow: "#2654f0", style: "stack" },
  { name: "Golden Sunset", motif: "sunset", bg: "linear-gradient(175deg,#4a1456,#c2336b 45%,#ff8a4c 75%,#ffc46b)", accent: "#fff0b8", ink: "#fff", glow: "#7a1140", style: "plain" },
  { name: "Northern Lights", motif: "aurora", bg: "linear-gradient(180deg,#020b1c,#052a33 60%,#031a1c)", accent: "#6dffc4", ink: "#fff", glow: "#19c9ff", style: "outline" },
  { name: "Festival of Lamps", motif: "lamps", bg: "radial-gradient(90% 50% at 50% 100%,#c4511b,transparent 75%),linear-gradient(180deg,#2b0716,#5c0f26)", accent: "#ffd66b", ink: "#fff6e0", glow: "#ff9d00", style: "gradient", grad: "linear-gradient(180deg,#fff3c4,#ffb020)" },
  { name: "Deep Ocean", motif: "ocean", bg: "linear-gradient(180deg,#0fb5c9,#0a6f9c 40%,#06345c 75%,#031d36)", accent: "#b6fbff", ink: "#fff", glow: "#03263f", style: "plain" },
  { name: "Neon Arcade", motif: "neon", bg: "radial-gradient(70% 40% at 50% 62%,#5a0d7a,transparent 75%),#08040f", accent: "#2ef2ff", ink: "#fff", glow: "#ff2fb9", style: "neon" },
  { name: "Cherry Blossom", motif: "blossom", bg: "linear-gradient(180deg,#fff1f6,#ffd3e3 60%,#f7a8c4)", accent: "#b52a5e", ink: "#3d1426", glow: "#fff", style: "plain" },
  { name: "Firefly Forest", motif: "forest", bg: "radial-gradient(80% 45% at 50% 30%,#1c7a4a,transparent 75%),linear-gradient(180deg,#04170f,#0a3320)", accent: "#d8ff5c", ink: "#fff", glow: "#a8e63d", style: "outline" },
  { name: "First Snow", motif: "snow", bg: "linear-gradient(180deg,#2c5f9e,#6da6db 55%,#cfe6fa)", accent: "#eaf6ff", ink: "#fff", glow: "#16406f", style: "plain" },
  { name: "Black & Gold", motif: "gold", bg: "radial-gradient(75% 45% at 50% 40%,#3a2b0c,transparent 75%),#070605", accent: "#e8c36a", ink: "#fff8e6", glow: "#b8892c", style: "gradient", grad: "linear-gradient(160deg,#fff6d0,#e8c36a 45%,#9a7424 70%,#ffe9a8)" },
];

function yearText(t, year, size) {
  const base = `font-weight:800;font-size:${size}px;line-height:1;letter-spacing:${-size * 0.06}px;text-align:center;white-space:nowrap;`;
  if (t.style === "stack") {
    const ghost = `${base}color:transparent;-webkit-text-stroke:${size / 100}px #ffffff40`;
    return `<div style="${ghost}">${year}${year}</div><div style="${base}color:#fff;text-shadow:0 ${size * 0.15}px ${size * 0.45}px ${t.glow}">${year}</div><div style="${ghost}">${year}${year}</div>`;
  }
  if (t.style === "outline") return `<div style="${base}color:${t.ink};text-shadow:0 0 ${size * 0.35}px ${t.glow}">${year}</div><div style="${base}color:transparent;-webkit-text-stroke:${size / 75}px ${t.accent};opacity:.7">${year}</div>`;
  if (t.style === "neon") return `<div style="${base}color:#fff;text-shadow:0 0 ${size * 0.05}px #fff,0 0 ${size * 0.18}px ${t.glow},0 0 ${size * 0.4}px ${t.glow};transform:skewX(-8deg)">${year}</div>`;
  if (t.style === "gradient") return `<div style="${base}background:${t.grad};-webkit-background-clip:text;color:transparent;filter:drop-shadow(0 ${size * 0.08}px ${size * 0.2}px ${t.glow}88)">${year}</div>`;
  return `<div style="${base}color:${t.ink};text-shadow:0 ${size * 0.08}px ${size * 0.3}px ${t.glow}aa">${year}</div>`;
}

function picture(t, i, w, h, s) {
  seed = 17 + i * 101;
  return `<svg width="${w}" height="${h}" viewBox="0 0 ${w} ${h}" style="position:absolute;inset:0">${MOTIF[t.motif](w, h, s)}</svg>`;
}

const shoot = (html, png, w, h, scale = 1) => {
  const f = path.join(os.tmpdir(), path.basename(png) + ".html");
  fs.writeFileSync(f, `<!doctype html><meta charset="utf-8"><style>${FACE}*{margin:0;padding:0;box-sizing:border-box}body{font-family:Inter;width:${w}px;height:${h}px;overflow:hidden}</style>${html}`);
  execFileSync(CHROME, ["--headless=new", "--disable-gpu", "--hide-scrollbars", "--allow-file-access-from-files", `--window-size=${w},${h}`, `--force-device-scale-factor=${scale}`, `--screenshot=${png}`, pathToFileURL(f).href], { stdio: "ignore" });
};

/* 1. the preview sheet: each design's opening screen */
const phone = (t, i) => {
  const year = 2026 + i;
  const sunk = t.motif === "sunset" || t.motif === "snow" || t.motif === "ocean" || t.motif === "forest" || t.motif === "neon";
  // the blossom screen is light, so its words are dark
  return `<div><div style="width:390px;height:844px;border-radius:44px;overflow:hidden;position:relative;background:${t.bg};color:${t.ink}">${picture(t, i, 390, 844, 1)}
    <div style="position:absolute;left:18px;top:30px;font-weight:800;font-size:17px;letter-spacing:-.6px">Spent.<span style="font-weight:600;font-size:12px;opacity:.7;margin-left:8px;letter-spacing:0">Wrapped ${year}</span></div>
    <div style="position:absolute;left:-20px;right:-20px;top:${t.style === "stack" ? 170 : t.style === "outline" ? 232 : 270}px">${yearText(t, year, 146)}</div>
    <div style="position:absolute;left:20px;right:20px;top:${sunk ? 520 : 548}px;text-align:center;${t.motif === "sunset" ? "text-shadow:0 3px 18px #3a0b2e" : t.motif === "snow" ? "text-shadow:0 3px 16px #16406f" : t.motif === "ocean" ? "text-shadow:0 3px 16px #03263f" : ""}">
      <div style="font-size:38px;font-weight:800;letter-spacing:-1.5px;line-height:1.08">Alex, your year<br>is wrapped.</div>
      <div style="margin-top:14px;font-size:15px;opacity:.9">A year of money, written down by you.</div>
      <div style="display:inline-block;margin-top:24px;padding:12px 26px;border-radius:99px;background:${t.accent};color:${t.motif === "blossom" ? "#fff" : "#16101c"};font-weight:800;font-size:14px;text-shadow:none">Tap to begin</div>
    </div></div>
    <div style="text-align:center;margin-top:16px;color:#101320;font-size:25px;font-weight:800;letter-spacing:-.6px">${i + 1}. ${t.name}</div>
    <div style="text-align:center;margin-top:4px;color:#5b6074;font-size:18px;font-weight:600">${year}, then ${year + 10}</div></div>`;
};
shoot(`<div style="background:#E9ECF3;padding:36px;height:100%"><div style="font-size:42px;font-weight:800;letter-spacing:-1.4px;color:#101320;margin-bottom:28px">Spent Wrapped: a new design every year</div>
<div style="display:grid;grid-template-columns:repeat(5,390px);gap:34px 30px">${THEMES.map(phone).join("")}</div></div>`, path.join(out, "designs.png"), 2142, 2000, 0.8);

/* 2. each year's email picture (still, no names or numbers) */
THEMES.forEach((t, i) => {
  const year = 2026 + i;
  if (year === 2026) return; // 2026 keeps the picture already approved
  const html = `<div style="width:1040px;height:760px;position:relative;overflow:hidden;background:${t.bg}">${picture(t, i, 1040, 760, 1.5)}<div style="position:absolute;left:0;right:0;top:${t.style === "outline" ? 120 : 220}px">${yearText(t, year, 300)}</div></div>`;
  shoot(html, path.join(email, `wrapped-${year}.png`), 1040, 760);
});
// after 2035: a picture with no year on it
shoot(`<div style="width:1040px;height:760px;position:relative;overflow:hidden;background:${THEMES[0].bg}">${picture(THEMES[0], 0, 1040, 760, 1.5)}<div style="position:absolute;left:0;right:0;top:290px;text-align:center;color:#fff;font-weight:800;font-size:150px;letter-spacing:-7px">Wrapped</div></div>`, path.join(email, "wrapped-any.png"), 1040, 760);
console.log("wrote", path.join(out, "designs.png"), "and the email pictures");
