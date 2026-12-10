// Spent Wrapped prototype: builds one self-contained wrapped.html (fonts embedded) and stills of every screen.
// Design only, with made-up sample data. Run from the repository root: node docs/design/wrapped/build.js [outputFolder]
const fs = require("fs"), path = require("path"), os = require("os");
const { execFileSync } = require("child_process"), { pathToFileURL } = require("url");
const CHROME = process.env.CHROME || "C:/Program Files/Google/Chrome/Application/chrome.exe";
const out = process.argv[2] || path.join(__dirname, "out");
fs.mkdirSync(out, { recursive: true });

const fonts = [400, 600, 800].map((w) => `@font-face{font-family:Inter;font-weight:${w};src:url(data:font/ttf;base64,${fs.readFileSync(path.resolve(__dirname, `../../../src/app/_font/inter-${w}.ttf`)).toString("base64")})}`).join("\n");
// Music: Kevin MacLeod (incompetech.com), CC BY 4.0. The MP3s are kept outside the repository; the first 100 seconds
// of each (256 kbps = 32,000 bytes a second) are enough for one run of the story.
const MUSIC = process.env.WRAPPED_MUSIC || path.join(os.homedir(), "spent-apk/music");
const tracks = [["Life of Riley", "life-of-riley"]]
  .filter(([, f]) => fs.existsSync(path.join(MUSIC, f + ".mp3")))
  .map(([name, f]) => ({ name, src: "data:audio/mpeg;base64," + fs.readFileSync(path.join(MUSIC, f + ".mp3")).subarray(0, 100 * 32000).toString("base64") }));
const html = fs.readFileSync(path.join(__dirname, "wrapped.src.html"), "utf8").replace("/*FONTS*/", fonts).replace("/*TRACKS*/[]", () => JSON.stringify(tracks));
console.log("music:", tracks.map((t) => t.name).join(", ") || "none found");
const page = path.join(out, "spent-wrapped.html");
fs.writeFileSync(page, html);
console.log("wrote", page);

const names = ["intro", "streak", "total", "categories", "favourite", "month", "quiet", "goals", "personality", "new-year", "share"];
names.forEach((name, i) => {
  const png = path.join(out, `${String(i + 1).padStart(2, "0")}-${name}.png`);
  execFileSync(CHROME, ["--headless=new", "--disable-gpu", "--hide-scrollbars", "--window-size=500,844", "--force-device-scale-factor=2", "--virtual-time-budget=4000", `--screenshot=${png}`, `${pathToFileURL(page).href}?s=${i}&still=1`], { stdio: "ignore" });
  execFileSync("python", ["-c", `from PIL import Image;Image.open(r"${png}").crop((0,0,780,1688)).save(r"${png}")`]);
});
execFileSync("python", ["-c", `
from PIL import Image
import glob, os
files = sorted(glob.glob(os.path.join(r"${out}", "[0-1][0-9]-*.png")))
w, h, g = 390, 844, 28
sheet = Image.new("RGB", (6 * w + 7 * g, 2 * h + 3 * g), (14, 15, 20))
for i, f in enumerate(files):
    sheet.paste(Image.open(f).convert("RGB").resize((w, h), Image.LANCZOS), (g + (i % 6) * (w + g), g + (i // 6) * (h + g)))
sheet.save(os.path.join(r"${out}", "all-screens.png"))
`]);
console.log("wrote stills and all-screens.png");
