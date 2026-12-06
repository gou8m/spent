// The "under construction" page for spentonline.in. The old Android app (a shell around the website) shows the same page.
// Images only. Run from the repository root: node docs/design/porcelain/screens-construction.js
const fs = require("fs"), path = require("path"), os = require("os");
const { execFileSync } = require("child_process"), { pathToFileURL } = require("url");
const CHROME = process.env.CHROME || "C:/Program Files/Google/Chrome/Application/chrome.exe";
const out = path.join(__dirname, "images/construction");

const wrench = `<svg width="38" height="38" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M14.7 6.3a1 1 0 0 0 0 1.4l1.6 1.6a1 1 0 0 0 1.4 0l3.77-3.77a6 6 0 0 1-7.94 7.94l-6.91 6.91a2.12 2.12 0 0 1-3-3l6.91-6.91a6 6 0 0 1 7.94-7.94l-3.76 3.76z"/></svg>`;
const html = (m) => `<!doctype html><meta charset="utf-8"><style>
*{box-sizing:border-box;margin:0}body{font-family:Inter,"Segoe UI",Arial,sans-serif;background:#F4F5F8;color:#101320;width:${m ? 390 : 1440}px;min-height:${m ? 844 : 900}px;display:flex;flex-direction:column;align-items:center;justify-content:space-between;padding:${m ? "56px 28px 32px" : "72px 40px 40px"};text-align:center;position:relative;overflow:hidden}
.glow{position:absolute;top:-220px;left:50%;transform:translateX(-50%);width:${m ? 520 : 900}px;height:${m ? 520 : 900}px;border-radius:50%;background:radial-gradient(circle,#2654F022,transparent 65%)}
.logo{font-size:${m ? 34 : 38}px;font-weight:800;letter-spacing:-1.4px;color:#2654F0;position:relative}
main{display:flex;flex-direction:column;align-items:center;position:relative}
.tile{width:${m ? 92 : 108}px;height:${m ? 92 : 108}px;border-radius:32px;background:#FFFFFF;border:1px solid #E3E6EE;box-shadow:0 22px 40px -26px #2654F0;display:flex;align-items:center;justify-content:center;color:#2654F0;margin-bottom:28px}
h1{font-size:${m ? 34 : 56}px;line-height:1.08;letter-spacing:${m ? -1.2 : -2}px;font-weight:800}h1 span{color:#2654F0}
p.lede{margin-top:16px;font-size:${m ? 16 : 19}px;line-height:1.55;color:#4B5064;max-width:${m ? 320 : 520}px}
.pill{margin-top:28px;display:inline-flex;align-items:center;gap:8px;height:44px;padding:0 20px;border-radius:99px;background:#2654F014;color:#1A3FD6;font-weight:700;font-size:14px}
.dot{width:8px;height:8px;border-radius:50%;background:#2654F0}
footer{position:relative;font-size:13px;color:#4B5064;display:flex;gap:${m ? 18 : 28}px;flex-wrap:wrap;justify-content:center}footer b{font-weight:600}
</style><div class="glow"></div><div class="logo">Spent.</div>
<main><div class="tile">${wrench}</div><h1>We are building<br><span>something better.</span></h1>
<p class="lede">Spent is getting a fresh new look. We will be back very soon.</p><span class="pill"><i class="dot"></i> Under construction</span></main>
<footer><b>Terms</b><b>Privacy</b><b>Acceptable use</b><b>Contact</b></footer>`;

for (const [name, w, h, m] of [["201-construction-desktop", 1440, 900, false], ["202-construction-mobile", 390, 844, true]]) {
  const f = path.join(os.tmpdir(), name + ".html");
  fs.writeFileSync(f, html(m));
  const png = path.join(out, name + ".png");
  execFileSync(CHROME, ["--headless=new", "--disable-gpu", "--hide-scrollbars", `--window-size=${m ? 700 : w},${h}`, "--force-device-scale-factor=2", `--screenshot=${png}`, pathToFileURL(f).href], { stdio: "ignore" });
  if (m) execFileSync("python", ["-c", `from PIL import Image;i=Image.open(r"${png}");i.crop((0,0,780,1688)).save(r"${png}")`]);
  console.log("wrote", png);
}
