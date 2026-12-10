// The "your 2026 is wrapped" email: its picture (no names or numbers, everyone gets the same one) and how it looks
// in a mail app. Design only; nothing is sent. Run from the repository root: node docs/design/wrapped/email.js [folder]
const fs = require("fs"), path = require("path"), os = require("os");
const { execFileSync } = require("child_process"), { pathToFileURL } = require("url");
const CHROME = process.env.CHROME || "C:/Program Files/Google/Chrome/Application/chrome.exe";
const out = process.argv[2] || path.join(__dirname, "out");
fs.mkdirSync(out, { recursive: true });
const font = (w) => pathToFileURL(path.resolve(__dirname, `../../../src/app/_font/inter-${w}.ttf`)).href;
const FACE = [400, 600, 800].map((w) => `@font-face{font-family:Inter;font-weight:${w};src:url(${font(w)})}`).join("");
const chrome = (html, png, w, h, scale = 1) => {
  const f = path.join(os.tmpdir(), path.basename(png) + ".html");
  fs.writeFileSync(f, html);
  execFileSync(CHROME, ["--headless=new", "--disable-gpu", "--hide-scrollbars", "--allow-file-access-from-files", `--window-size=${w},${h}`, `--force-device-scale-factor=${scale}`, `--screenshot=${png}`, pathToFileURL(f).href], { stdio: "ignore" });
};

/* 1. the picture, animated: 24 frames that loop. The first frame is a complete picture on its own, because some
   versions of Outlook only ever show that one. */
const FRAMES = 24, MS = 90;
let seed = 11;
const rnd = () => (seed = (seed * 16807) % 2147483647) / 2147483647;
const STARS = Array.from({ length: 70 }, () => ({ x: rnd() * 1040, y: rnd() * 700, r: rnd() * 2.2 + 0.7, o: 0.3 + rnd() * 0.6, p: rnd() }));
// x, y, size, colour, where in its life it is on the first frame
const BURSTS = [[190, 150, 112, "#ffd66b", 0.5], [860, 128, 98, "#8fa8ff", 0.34], [905, 560, 80, "#ff9f68", 0.66], [150, 372, 62, "#f0a6ff", 0.04], [872, 352, 66, "#6ee7b7", 0.84]]
  .map(([x, y, r, c, at]) => ({ x, y, r, c, at, rays: Array.from({ length: 28 }, () => ({ len: 0.75 + rnd() * 0.35, o: 0.6 + rnd() * 0.4 })) }));
const wave = (t, offset = 0) => Math.sin((t + offset) * Math.PI * 2);

function burst(b, t) {
  const life = (t + b.at) % 1;
  const grow = 1 - Math.pow(1 - Math.min(1, life / 0.62), 3);
  const fade = life < 0.55 ? 1 : Math.max(0, 1 - (life - 0.55) / 0.38);
  if (life > 0.93) return "";
  const drop = Math.max(0, life - 0.5) * 34;
  return b.rays.map((ray, k) => {
    const a = (k / b.rays.length) * Math.PI * 2, len = b.r * ray.len * grow;
    const tail = len * (0.2 + 0.55 * life);
    const x2 = b.x + Math.cos(a) * len, y2 = b.y + Math.sin(a) * len + drop;
    return `<line x1="${b.x + Math.cos(a) * tail}" y1="${b.y + Math.sin(a) * tail + drop}" x2="${x2}" y2="${y2}" stroke="${b.c}" stroke-width="4" stroke-linecap="round" opacity="${ray.o * fade}"/><circle cx="${x2}" cy="${y2}" r="3.4" fill="#fff" opacity="${fade}"/>`;
  }).join("");
}
const bubble = (x, y, s, c, icon) => `<div class="b" style="left:${x}px;top:${y}px;width:${s}px;height:${s}px;background:linear-gradient(145deg,${c})"><svg width="${s * 0.46}" height="${s * 0.46}" viewBox="0 0 24 24" fill="none" stroke="#fff" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="${icon}"/></svg></div>`;
const art = (t) => `<!doctype html><meta charset="utf-8"><style>${FACE}*{margin:0;padding:0;box-sizing:border-box}
body{width:1040px;height:760px;overflow:hidden;font-family:Inter;position:relative;background:radial-gradient(80% 70% at 85% 0%,#6b35c9,transparent 60%),radial-gradient(90% 80% at 0% 110%,#2654f0,transparent 65%),#0b0e1c}
svg.sky{position:absolute;inset:0}.y{position:absolute;left:0;right:0;text-align:center;font-weight:800;line-height:1;letter-spacing:-18px;font-size:300px}
.ghost{color:transparent;-webkit-text-stroke:3px #ffffff2e}.solid{color:#fff;text-shadow:0 30px 80px #2654f0}
.b{position:absolute;border-radius:50%;display:grid;place-items:center;box-shadow:inset -12px -16px 30px #0004,inset 12px 12px 26px #fff4,0 26px 46px -16px #000a}</style>
<div class="y ghost" style="top:-20px">2026</div>
<div class="y ghost" style="top:476px;opacity:.55">2026</div>
<svg class="sky" width="1040" height="760">${STARS.map((st) => `<circle cx="${st.x}" cy="${st.y}" r="${st.r}" fill="#fff" opacity="${st.o * (0.55 + 0.45 * wave(t, st.p))}"/>`).join("")}${BURSTS.map((b) => burst(b, t)).join("")}</svg>
<div class="y solid" style="top:228px">2026</div>
${bubble(70, 505 + 16 * wave(t), 150, "#ff9f68,#e8556b", "M3 2v7c0 1.1.9 2 2 2h4a2 2 0 0 0 2-2V2M7 2v20M21 15V2a5 5 0 0 0-5 5v6c0 1.1.9 2 2 2h3Zm0 0v7")}
${bubble(250, 590 + 14 * wave(t, 0.33), 96, "#6ee7b7,#0f9d76", "M2 2h2l2.7 12.4a2 2 0 0 0 2 1.6h9.7a2 2 0 0 0 2-1.6L22 7H5.1M9 22a1 1 0 1 0 0-2 1 1 0 0 0 0 2M20 22a1 1 0 1 0 0-2 1 1 0 0 0 0 2")}
${bubble(720, 572 + 15 * wave(t, 0.66), 112, "#ffd66b,#e08a00", "m16.24 7.76-2.12 6.36-6.36 2.12 2.12-6.36zM22 12a10 10 0 1 1-20 0 10 10 0 0 1 20 0z")}
<div style="position:absolute;left:0;right:0;bottom:0;height:150px;background:linear-gradient(transparent,#0b0e1c 96%)"></div>
<div style="position:absolute;left:${491 - 4 * wave(t)}px;top:${610 - 4 * wave(t)}px;width:${58 + 8 * wave(t)}px;height:${58 + 8 * wave(t)}px;border-radius:50%;background:#7c9bff;box-shadow:0 0 ${60 + 24 * wave(t)}px ${22 + 12 * wave(t)}px #7c9bff77"></div>`;

const frameDir = fs.mkdtempSync(path.join(os.tmpdir(), "wrapped-gif-"));
for (let k = 0; k < FRAMES; k++) chrome(art(k / FRAMES), path.join(frameDir, `${String(k).padStart(2, "0")}.png`), 1040, 760);
const hero = path.join(out, "email-hero.gif");
fs.copyFileSync(path.join(frameDir, "00.png"), path.join(out, "email-hero.png"));
// One shared palette for every frame, so still areas stay identical and the file stays small.
execFileSync("python", ["-c", `
import glob, os, sys
from PIL import Image
files = sorted(glob.glob(os.path.join(sys.argv[1], "*.png")))
frames = [Image.open(f).convert("RGB").resize((560, 410), Image.LANCZOS) for f in files]
sample = Image.new("RGB", (560, 410 * 12))
for i, k in enumerate(range(0, len(frames), len(frames) // 6)):
    if i < 6: sample.paste(frames[k], (0, i * 410))
# The colourful bits are tiny next to the dark sky, so show them to the palette enlarged, or they come out striped.
boxes = [(30, 265, 135, 370), (130, 315, 195, 380), (385, 300, 455, 370), (20, 10, 180, 140), (410, 10, 540, 130), (440, 265, 545, 350)]
for i, box in enumerate(boxes):
    sample.paste(frames[(i * 4) % len(frames)].crop(box).resize((560, 410), Image.BILINEAR), (0, (6 + i) * 410))
pal = sample.quantize(colors=255, method=Image.MEDIANCUT)
q = [f.quantize(palette=pal, dither=Image.NONE) for f in frames]
q[0].save(sys.argv[2], save_all=True, append_images=q[1:], duration=${MS}, loop=0, optimize=True, disposal=1)
`, frameDir, hero]);
fs.rmSync(frameDir, { recursive: true, force: true });
console.log("gif:", Math.round(fs.statSync(hero).size / 1024), "KB,", FRAMES, "frames");

/* 2. the email in a mail window */
const email = `<div style="background:#F4F5F8;padding:34px 14px 38px;font-family:Inter,-apple-system,'Segoe UI',Roboto,Arial,sans-serif;color:#101320">
<div style="max-width:560px;margin:0 auto">
<div style="text-align:center;font-size:26px;font-weight:800;letter-spacing:-1px;color:#2654F0">Spent.</div>
<div style="margin-top:20px;border-radius:32px;overflow:hidden;background:#0B0E1C;text-align:center">
<img src="${pathToFileURL(path.join(out, "email-hero.png")).href}" width="560" alt="2026, wrapped" style="display:block;width:100%;height:auto">
<div style="padding:28px 30px 40px">
<div style="font-size:11.5px;font-weight:700;letter-spacing:2.4px;color:#8CA6FF">SPENT WRAPPED</div>
<h1 style="margin:12px 0 0;font-size:36px;line-height:1.1;letter-spacing:-1.4px;font-weight:800;color:#fff">Alex, your 2026<br>is wrapped.</h1>
<p style="margin:16px auto 0;max-width:400px;font-size:16px;line-height:1.6;color:#B9BFD8">A year of money, written down by you. Come and see where it went, with music.</p>
<a href="#" style="display:inline-block;margin-top:26px;height:54px;line-height:54px;padding:0 36px;border-radius:99px;background:#fff;color:#101320;font-size:16px;font-weight:700;text-decoration:none">&#9654;&nbsp; Watch my Wrapped</a>
</div></div>
<div style="margin-top:14px;border-radius:28px;background:#fff;border:1px solid #E7E9F0;padding:10px 28px">
<table role="presentation" cellpadding="0" cellspacing="0" style="width:100%;border-collapse:collapse">
${[["Where your money went", "Your top categories, and the month that cost the most."], ["Your favourite place", "The one that knows your order by now."], ["Your money personality", "What a year of your habits says about you."]]
  .map(([t, d], i) => `<tr><td style="padding:17px 0;${i ? "border-top:1px solid #E7E9F0" : ""}"><div style="font-size:16px;font-weight:700">${t}</div><div style="margin-top:3px;font-size:14px;line-height:1.5;color:#5E6376">${d}</div></td></tr>`).join("")}
</table></div>
<div style="margin-top:14px;border-radius:28px;padding:30px 26px;text-align:center;background:#E9EEFF">
<div style="font-size:26px;font-weight:800;letter-spacing:-.8px">Happy New Year, Alex.</div>
<div style="margin-top:8px;font-size:15px;line-height:1.55;color:#4B5064">Here is to a year well spent.<br>From all of us at Spent.</div></div>
<p style="margin:22px 12px 0;text-align:center;font-size:12px;line-height:1.55;color:#7C8196">Spent. &middot; A calm place for your money</p>
</div></div>`;
const mail = `<!doctype html><meta charset="utf-8"><style>${FACE}*{box-sizing:border-box;margin:0}body{background:#DADDE6;font-family:Inter;padding:30px 0;display:flex;justify-content:center}
.win{width:660px;border-radius:16px;overflow:hidden;background:#fff;box-shadow:0 40px 80px -30px #101320aa}.bar{display:flex;gap:8px;padding:12px 16px;background:#EEF0F5;border-bottom:1px solid #DADDE6}.bar i{width:11px;height:11px;border-radius:50%;background:#C7CBD6}
.head{padding:16px 22px;border-bottom:1px solid #E3E6EE}.head b{font-size:18px;display:block;color:#101320}.head span{font-size:12.5px;color:#5B6074;display:block;margin-top:5px}</style>
<div class="win"><div class="bar"><i></i><i></i><i></i></div><div class="head"><b>Alex, your 2026 is wrapped</b><span>From Spent. &lt;welcome@spentonline.in&gt; &nbsp;·&nbsp; 30 December</span></div>${email}</div>`;
const png = path.join(out, "email-wrapped.png");
chrome(mail, png, 760, 1660, 1.25);
console.log("wrote", hero, "and", png);
