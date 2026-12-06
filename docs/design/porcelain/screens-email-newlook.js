// "Spent. has a new look": the announcement email, drawn inside a mail window. Image only; nothing is sent.
// Run from the repository root: node docs/design/porcelain/screens-email-newlook.js [outputFolder]
const fs = require("fs"), path = require("path"), os = require("os");
const { execFileSync } = require("child_process"), { pathToFileURL } = require("url");
const CHROME = process.env.CHROME || "C:/Program Files/Google/Chrome/Application/chrome.exe";
const shot = (n) => pathToFileURL(path.resolve(__dirname, "../../screenshots", n + ".png")).href;
const out = process.argv[2] || path.join(__dirname, "out");
fs.mkdirSync(out, { recursive: true });

const tick = `<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="#2654F0" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"><path d="M20 6 9 17l-5-5"/></svg>`;
const item = (t, d) => `<tr><td style="width:44px;vertical-align:top;padding:14px 0"><div style="width:32px;height:32px;border-radius:11px;background:#2654F014;text-align:center;line-height:36px">${tick}</div></td><td style="padding:14px 0;border-bottom:1px solid #E3E6EE"><div style="font-weight:700;font-size:16px;color:#101320">${t}</div><div style="font-size:14px;line-height:1.5;color:#4B5064;margin-top:2px">${d}</div></td></tr>`;

const email = (dark) => {
  const bg = dark ? "#000" : "#F4F5F8", card = dark ? "#0F1015" : "#fff", ink = dark ? "#F3F4F8" : "#101320", muted = dark ? "#B4B8C7" : "#4B5064", line = dark ? "#1b1d27" : "#E3E6EE";
  return `<div style="background:${bg};padding:34px 18px;font-family:-apple-system,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;color:${ink}">
  <div style="max-width:560px;margin:0 auto">
    <div style="font-size:30px;font-weight:800;letter-spacing:-1px;color:${dark ? "#8FA8FF" : "#2654F0"}">Spent.</div>
    <div style="margin-top:22px;border-radius:30px;overflow:hidden;background:#0B0E1C;background-image:radial-gradient(120% 90% at 100% 0,#2654F077,transparent 60%),linear-gradient(135deg,#161A2E,#0B0E1C);text-align:center;padding:38px 26px 0">
      <div style="display:inline-block;font-size:12px;font-weight:800;letter-spacing:1.4px;color:#8CA6FF;text-transform:uppercase">What is new</div>
      <h1 style="margin:10px 0 0;font-size:34px;line-height:1.1;letter-spacing:-1.2px;font-weight:800;color:#fff">Spent. has a<br>brand new look.</h1>
      <p style="margin:14px auto 0;max-width:400px;font-size:16px;line-height:1.55;color:#BCC1D6">Calmer, clearer and faster, with more ways to keep your money safe. Same Spent, rebuilt from the ground up.</p>
      <a href="#" style="display:inline-block;margin-top:22px;height:52px;line-height:52px;padding:0 30px;border-radius:99px;background:#2654F0;color:#fff;font-weight:700;font-size:16px;text-decoration:none">Update now</a>
      <div style="margin-top:34px;height:300px;overflow:hidden;position:relative">
        <img src="${shot("budgets")}" style="position:absolute;left:4px;top:40px;width:190px;border-radius:26px;border:6px solid #0c0c0e;transform:rotate(-6deg);box-shadow:0 0 0 2px #50525a">
        <img src="${shot("goals")}" style="position:absolute;right:4px;top:40px;width:190px;border-radius:26px;border:6px solid #0c0c0e;transform:rotate(6deg);box-shadow:0 0 0 2px #50525a">
        <img src="${shot("home")}" style="position:absolute;left:50%;margin-left:-110px;top:6px;width:220px;border-radius:30px;border:7px solid #0c0c0e;box-shadow:0 0 0 2px #50525a,0 30px 50px -10px #000">
      </div>
    </div>
    <div style="margin-top:18px;border-radius:30px;background:${card};border:1px solid ${line};padding:10px 26px 16px">
      <div style="padding:18px 0 4px;font-size:22px;font-weight:800;letter-spacing:-.5px">Here is what you get</div>
      <table role="presentation" style="width:100%;border-collapse:collapse">
        ${item("A fresh, calm design", "Light and dark, easier to read, with a new icon and smoother screens.")}
        ${item("Safe to spend", "Home shows what is really free after bills, goals and budgets.")}
        ${item("Backup to your own Google Drive", "Daily, weekly or monthly copies in a folder only you can open. Restore in a tap.")}
        ${item("A calendar and spending by category", "See which days and which categories took the money.")}
        ${item("Smarter entries", "The category fills in from the name you type, and you can always change it.")}
        ${item("A 30-day safety net", "If you ever delete your account, we hold it for 30 days so you can change your mind.")}
      </table>
    </div>
    <div style="margin-top:18px;border-radius:30px;background:${dark ? "#10162b" : "#E9EEFF"};padding:26px;text-align:center">
      <div style="font-size:20px;font-weight:800;letter-spacing:-.4px">Get the new Spent.</div>
      <div style="margin-top:6px;font-size:14px;line-height:1.5;color:${muted}">Your data is already there. Open the app and tap Update, or download it again below.</div>
      <a href="#" style="display:inline-block;margin-top:16px;height:50px;line-height:50px;padding:0 28px;border-radius:99px;background:#2654F0;color:#fff;font-weight:700;font-size:15px;text-decoration:none">Download for Android</a>
    </div>
    <div style="margin-top:22px;font-size:13px;line-height:1.5;color:${muted}">You get this once because you have a Spent account. No amounts or account details are ever in our emails.</div>
    <div style="margin-top:22px;padding-top:14px;border-top:1px solid ${line};font-size:12px;color:${muted}">Spent. · A calm place for your money · <span style="color:${dark ? "#8FA8FF" : "#2654F0"}">spentonline.in</span></div>
  </div></div>`;
};

const frame = (dark) => `<!doctype html><meta charset="utf-8"><style>*{box-sizing:border-box;margin:0}body{background:#DADDE6;font-family:"Segoe UI",Arial,sans-serif;padding:34px 0 40px;display:flex;justify-content:center}
.win{width:700px;border-radius:16px;overflow:hidden;background:#fff;box-shadow:0 40px 80px -30px #101320aa}.bar{display:flex;gap:8px;align-items:center;padding:12px 16px;background:#EEF0F5;border-bottom:1px solid #DADDE6}.bar i{width:11px;height:11px;border-radius:50%;background:#C7CBD6}
.head{padding:16px 22px;border-bottom:1px solid #E3E6EE;background:#fff}.head b{font-size:19px;display:block;color:#101320}.head span{font-size:13px;color:#5B6074;display:block;margin-top:4px}</style>
<div class="win"><div class="bar"><i></i><i></i><i></i></div><div class="head"><b>Spent. has a brand new look</b><span>From Spent. &lt;no-reply@spentonline.in&gt; &nbsp;·&nbsp; To you &nbsp;·&nbsp; ${dark ? "Dark mode" : "Light mode"}</span></div>${email(dark)}</div>`;

for (const dark of [false, true]) {
  const f = path.join(os.tmpdir(), `newlook-${dark}.html`), png = path.join(out, `email-newlook-${dark ? "dark" : "light"}.png`);
  fs.writeFileSync(f, frame(dark));
  execFileSync(CHROME, ["--headless=new", "--disable-gpu", "--hide-scrollbars", "--allow-file-access-from-files", "--window-size=780,1760", "--force-device-scale-factor=1.5", `--screenshot=${png}`, pathToFileURL(f).href], { stdio: "ignore" });
  console.log("wrote", png);
}
