// Stills of construction.html at three moments, so the motion can be judged without opening it.
const path = require("path"), { execFileSync } = require("child_process"), { pathToFileURL } = require("url");
const CHROME = process.env.CHROME || "C:/Program Files/Google/Chrome/Application/chrome.exe";
const fs = require("fs"), os = require("os");
const page = pathToFileURL(path.join(__dirname, "construction.html")).href;
// A phone-width frame (Chrome cannot make a window that narrow), so the mobile layout is the real one.
const frame = path.join(os.tmpdir(), "construction-frame.html");
fs.writeFileSync(frame, `<body style="margin:0;background:#fff"><iframe src="${page}" style="border:0;width:390px;height:844px"></iframe>`);
const src = (mobile) => (mobile ? pathToFileURL(frame).href : page), out = path.join(__dirname, "images/construction");
for (const [n, w, h, t] of [["desktop-a", 1440, 900, 2500], ["desktop-b", 1440, 900, 5200], ["mobile-a", 700, 844, 4000]]) {
  const png = path.join(out, `203-premium-${n}.png`);
  execFileSync(CHROME, ["--headless=new", "--disable-gpu", "--hide-scrollbars", `--window-size=${w},${h}`, "--force-device-scale-factor=1", `--virtual-time-budget=${t}`, `--screenshot=${png}`, src(n.startsWith("mobile"))], { stdio: "ignore" });
  if (n.startsWith("mobile")) execFileSync("python", ["-c", `from PIL import Image;i=Image.open(r"${png}");i.crop((0,0,390,844)).save(r"${png}")`]);
  console.log("wrote", png);
}
