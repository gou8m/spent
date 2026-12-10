// Where Wrapped appears on Home: a card between the greeting and the balance. Mock on a real app screenshot.
// Run from the repository root: node docs/design/wrapped/home-card.js [outputFolder]
const fs = require("fs"), path = require("path"), os = require("os");
const { execFileSync } = require("child_process"), { pathToFileURL } = require("url");
const CHROME = process.env.CHROME || "C:/Program Files/Google/Chrome/Application/chrome.exe";
const out = process.argv[2] || path.join(__dirname, "out");
fs.mkdirSync(out, { recursive: true });
const font = (w) => pathToFileURL(path.resolve(__dirname, `../../../src/app/_font/inter-${w}.ttf`)).href;
const shot = path.resolve(__dirname, "../../screenshots/home.png");

// The screenshot is 780 wide (2x). Everything below the greeting moves down to make room for the card.
const CUT = 256, CARD = 268;
const sparks = [[610, 112, 4], [560, 148, 3], [520, 186, 4], [646, 168, 3], [584, 196, 2]]
  .map(([x, y, s]) => `<i style="left:${x}px;top:${y}px;width:${s * 2}px;height:${s * 2}px"></i>`).join("");
const html = `<!doctype html><meta charset="utf-8"><style>
@font-face{font-family:Inter;font-weight:600;src:url(${font(600)})}@font-face{font-family:Inter;font-weight:800;src:url(${font(800)})}
*{margin:0;padding:0;box-sizing:border-box}body{width:780px;height:1690px;overflow:hidden;font-family:Inter;background:#F4F5F8;position:relative}
.top,.rest{position:absolute;left:0;width:780px;background:url(${pathToFileURL(shot).href}) no-repeat;background-size:780px auto}
.top{top:0;height:${CUT}px}.rest{top:${CUT + CARD}px;height:${1690 - CUT - CARD}px;background-position:0 -${CUT}px}
.card{position:absolute;z-index:2;left:40px;top:${CUT + 20}px;width:700px;height:228px;border-radius:52px;overflow:hidden;color:#fff;padding:36px 44px;
background:radial-gradient(90% 150% at 100% 0%,#6b35c9,transparent 60%),radial-gradient(80% 120% at 0% 110%,#2654f0,transparent 70%),#0b0e1c;box-shadow:0 30px 50px -24px #2654f0cc}
.year{position:absolute;right:-14px;bottom:-46px;font-size:170px;font-weight:800;letter-spacing:-10px;color:transparent;-webkit-text-stroke:2.5px #ffffff2e}
i{position:absolute;border-radius:50%;background:#ffd66b;box-shadow:0 0 18px 6px #ffb30066}
h3{font-size:42px;font-weight:800;letter-spacing:-1.4px;position:relative}p{font-size:26px;font-weight:600;color:#c3caf0;margin-top:6px;position:relative}
.go{display:inline-flex;align-items:center;gap:14px;margin-top:24px;height:62px;padding:0 32px;border-radius:99px;background:#fff;color:#101320;font-size:26px;font-weight:800;position:relative}
.x{position:absolute;right:26px;top:24px;width:48px;height:48px;border-radius:50%;background:#ffffff1f;display:grid;place-items:center}
</style><div class="top"></div>
<div class="card"><span class="year">2026</span>${sparks}<h3>Your 2026 is wrapped</h3><p>See where your year went.</p>
<span class="go"><svg width="22" height="22" viewBox="0 0 24 24" fill="#101320"><path d="M7 4v16l13-8z"/></svg>Watch</span>
<span class="x"><svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="#fff" stroke-width="2.4" stroke-linecap="round"><path d="M18 6 6 18M6 6l12 12"/></svg></span></div>
<div class="rest"></div>`;
const f = path.join(os.tmpdir(), "wrapped-home.html");
fs.writeFileSync(f, html);
const png = path.join(out, "home-with-card.png");
execFileSync(CHROME, ["--headless=new", "--disable-gpu", "--hide-scrollbars", "--allow-file-access-from-files", "--window-size=780,1690", `--screenshot=${png}`, pathToFileURL(f).href], { stdio: "ignore" });
console.log("wrote", png);
