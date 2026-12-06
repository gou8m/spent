// The single web page for spentonline.in: about the app, a download button, and the legal pages in the footer.
// Light only. Everything is centred and in equal parts, so both sizes are symmetrical. Images only; nothing is built.
// Run from the repository root: node docs/design/porcelain/screens-website.js
const fs = require("fs"), path = require("path"), os = require("os");
const { execFileSync } = require("child_process"), { pathToFileURL } = require("url");
const U = require("./lib");
const { ic, T } = U;
const CHROME = process.env.CHROME || "C:/Program Files/Google/Chrome/Application/chrome.exe";
const shot = (n) => pathToFileURL(path.join(__dirname, "images/website/shots", n + ".png")).href;
const C = T.colors.light, SW = T.swatches.light;
const vars = Object.entries(C).map(([k, v]) => `--${k}:${v}`).join(";") + ";" + Object.entries(SW).map(([n, [f, b]]) => `--sw-${n}-fg:${f};--sw-${n}-bg:${b}`).join(";");
const tile = (icon, sw, s = 52) => `<span class="tile" style="width:${s}px;height:${s}px;color:var(--sw-${sw}-fg);background:var(--sw-${sw}-bg)">${ic(icon, Math.round(s * 0.46))}</span>`;
const phone = (img, cls = "") => `<div class="phone ${cls}"><img src="${shot(img)}"></div>`;

const FEATURES = [
  ["Landmark", "blue", "Accounts", "Bank, cash and cards with today's balance."],
  ["Calculator", "emerald", "Budgets", "A limit per category, and what is left."],
  ["Target", "violet", "Goals", "Set money aside and watch it fill."],
  ["Repeat", "amber", "Bills", "Rent, subscriptions and salary, before they are due."],
  ["Handshake", "rose", "People and loans", "Who owes you, and who you owe."],
  ["ChartPie", "cyan", "Reports", "Where the month went, day by day."],
];
const STEPS = [["Add what you have", "Name your accounts and write down what is in them today."], ["Write every payment", "A few seconds each, and the category fills itself in."], ["See where it goes", "Reports, budgets and a calendar show the rest."]];
const FAQ = [
  ["Which phones?", "Android 12 or newer. There is no iPhone version."],
  ["Does it read my bank or messages?", "No. You write your own entries. It never asks for your bank login, SMS, contacts or location."],
  ["How do I install it?", "Download the file, open it, and allow installs from your browser when Android asks."],
  ["Can I take my data with me?", "Yes. Download a full backup or a PDF statement whenever you like."],
];

function page(device) {
  const m = device === "mobile";
  const W = m ? 390 : 1440;
  const buttons = `<div class="cta"><a class="btn primary">${ic("Download", 20, 2.2)} Download for Android</a><span class="btn soft">${ic("Play", 18, 2)} Google Play <em>soon</em></span></div>`;
  const hero = `<header class="hero"><img class="mark" src="${shot("icon")}"><p class="kicker">Personal finance, calm and manual</p><h1>Your money,<br><span class="grad">written down by you.</span></h1>
    <p class="lede">Simple, private and fully manual. Nothing to connect, nothing to allow.</p>${buttons}<p class="small">Android 12 or newer · version 4.1 · 7 MB</p>
    <div class="stage"><div class="glow"></div>${m ? phone("home", "c") : phone("budgets", "l") + phone("home", "c") + phone("goals", "r")}</div></header>`;
  const asks = `<section class="sec"><p class="kicker">What it asks for</p><h2>Four details. No permissions.</h2>
    <div class="pills">${[["UserRound", "Name"], ["Mail", "Email"], ["CalendarDays", "Date of birth"], ["Phone", "Phone, optional"]].map(([i, t]) => `<span class="pill">${ic(i, 18)} ${t}</span>`).join("")}</div>
    <p class="never">Never asked for</p><div class="pills ghosts">${["Bank login", "SMS", "Contacts", "Location"].map((t) => `<span class="pill ghost">${ic("X", 14, 2.4)} ${t}</span>`).join("")}</div></section>`;
  const features = `<section class="sec"><p class="kicker">Everything in one app</p><h2>What Spent keeps track of</h2><div class="grid f">${FEATURES.map(([i, s, t, d]) => `<div class="card">${tile(i, s, m ? 48 : 56)}<h3>${t}</h3><p>${d}</p></div>`).join("")}</div></section>`;
  const steps = `<section class="sec"><p class="kicker">How it works</p><h2>Three steps, every day</h2><div class="grid s">${STEPS.map(([t, d], i) => `<div class="step"><span class="num">${i + 1}</span><h3>${t}</h3><p>${d}</p></div>`).join("")}</div></section>`;
  const promise = `<section class="sec"><div class="dark"><p class="kicker light">Our promise</p><h2>Private by design</h2><p class="lede light">What you enter stays your own. Nothing is sold, and there are no ads or tracking.</p>
    <div class="pills ticks">${["You choose what to enter", "Lock it with fingerprint or face", "Alerts never show amounts or names", "Back up or delete everything yourself"].map((t) => `<span class="tick">${ic("Check", 18, 2.6)} ${t}</span>`).join("")}</div></div></section>`;
  const faq = `<section class="sec"><p class="kicker">Questions</p><h2>Good to know</h2><div class="grid q">${FAQ.map(([q, a]) => `<div class="card"><h3>${q}</h3><p>${a}</p></div>`).join("")}</div></section>`;
  const final = `<section class="sec"><div class="finale"><img class="mark sm" src="${shot("icon")}"><h2>Start with what you have today.</h2><p class="lede">Add an account, add what is in it, and write down your first expense.</p>${buttons}</div></section>`;
  const foot = `<footer><span class="logo">Spent<i>.</i></span><div class="fl"><a>Terms</a><a>Privacy</a><a>Acceptable use</a><a>Contact</a></div><small>© Spent. Made in India.</small></footer>`;
  const css = `
:root{${vars}}*{box-sizing:border-box;margin:0;padding:0}
body{width:${W}px;background:var(--bg);color:var(--textPrimary);font-family:'${T.font}',sans-serif;-webkit-font-smoothing:antialiased;overflow-x:hidden;text-align:center;
 background-image:radial-gradient(70% 520px at 50% 0%,#2654F022,transparent 70%)}
a{color:inherit;text-decoration:none}em{font-style:normal}
nav.top{position:relative;display:flex;align-items:center;justify-content:space-between;padding:${m ? "16px 20px" : "22px 72px"};${m ? "" : "max-width:1440px"}}
.logo{font-size:${m ? 26 : 30}px;font-weight:800;letter-spacing:-1.1px;color:var(--accent)}.links{position:absolute;left:50%;transform:translateX(-50%);display:flex;gap:40px;font-weight:600;color:var(--textSecondary);font-size:15px}
.btn{display:inline-flex;align-items:center;justify-content:center;gap:9px;height:46px;padding:0 22px;border-radius:99px;font-weight:700;font-size:15px;white-space:nowrap}
.btn.primary{background:var(--accent);color:var(--textOnAccent);box-shadow:0 16px 30px -14px var(--accent),inset 0 1px 0 #ffffff40}.btn.soft{background:var(--surface);border:1px solid var(--borderStrong);color:var(--textSecondary)}.btn.soft em{font-size:11px;font-weight:700;background:var(--surface2);padding:3px 8px;border-radius:99px}
.hero{padding:${m ? "26px 22px 0" : "40px 40px 0"};display:flex;flex-direction:column;align-items:center}
.mark{width:${m ? 76 : 92}px;height:${m ? 76 : 92}px;border-radius:${m ? 22 : 26}px;box-shadow:0 26px 40px -20px #0F1220aa}.mark.sm{width:64px;height:64px;border-radius:19px;margin-bottom:18px}
.kicker{font-size:12.5px;font-weight:800;letter-spacing:1.5px;text-transform:uppercase;color:var(--accent);margin-top:${m ? 22 : 26}px}.kicker.light{color:#8CA6FF;margin-top:0}
h1{font-size:${m ? 40 : 84}px;line-height:1.02;letter-spacing:${m ? -1.6 : -3.4}px;font-weight:800;margin-top:14px}
.grad{background:linear-gradient(100deg,#2654F0,#6B35C9);-webkit-background-clip:text;color:transparent}
.lede{font-size:${m ? 17 : 21}px;line-height:1.5;color:var(--textSecondary);max-width:${m ? 330 : 620}px;margin:18px auto 0}.lede.light{color:var(--heroTextSecondary)}
.cta{display:flex;${m ? "flex-direction:column;width:100%;max-width:310px" : "flex-direction:row"};gap:12px;margin-top:30px;justify-content:center}.cta .btn{height:56px;font-size:16px;${m ? "width:100%" : "width:250px"}}
.small{margin-top:16px;font-size:13px;color:var(--textMuted);font-weight:600}
.stage{position:relative;width:100%;margin-top:${m ? 36 : 64}px;display:flex;justify-content:center;align-items:flex-end;height:${m ? 470 : 650}px;overflow:hidden}
.glow{position:absolute;left:50%;top:40%;width:${m ? 360 : 820}px;height:${m ? 360 : 520}px;transform:translate(-50%,-50%);background:radial-gradient(closest-side,#2654F040,transparent);filter:blur(10px)}
.phone{position:relative;flex:none;border-radius:46px;background:#0c0c0e;padding:9px;box-shadow:0 0 0 2px #50525a,0 50px 80px -30px #0a0d2a99}.phone img{width:100%;height:100%;object-fit:cover;object-position:top;border-radius:38px;display:block}
.phone.c{width:${m ? 270 : 320}px;height:${m ? 560 : 690}px;z-index:2;margin-bottom:${m ? -90 : -70}px}.phone.l,.phone.r{width:290px;height:610px;margin-bottom:-110px;opacity:.97}.phone.l{transform:rotate(-7deg);margin-right:-34px}.phone.r{transform:rotate(7deg);margin-left:-34px}
.sec{margin:${m ? "72px 0 0" : "120px auto 0"};padding:0 ${m ? 20 : 40}px;max-width:1160px}h2{font-size:${m ? 30 : 48}px;letter-spacing:${m ? -1 : -1.7}px;line-height:1.08;font-weight:800;margin-top:12px}h3{font-size:${m ? 16 : 19}px;font-weight:700;letter-spacing:-.3px;margin:${m ? "14px 0 6px" : "18px 0 8px"}}
.pills{display:grid;grid-template-columns:repeat(${m ? 2 : 4},${m ? "1fr" : "auto"});gap:10px;justify-content:center;margin-top:${m ? 24 : 34}px}.pill{display:flex;align-items:center;justify-content:center;gap:8px;height:48px;padding:0 20px;border-radius:99px;background:var(--surface);border:1px solid var(--border);font-weight:700;font-size:15px;box-shadow:0 12px 20px -18px var(--overlay)}
.never{margin-top:26px;font-size:12.5px;font-weight:800;letter-spacing:1.3px;text-transform:uppercase;color:var(--textMuted)}.pills.ghosts{margin-top:14px}.pill.ghost{height:40px;font-size:13.5px;color:var(--textMuted);text-decoration:line-through;background:var(--surface2);border:0;box-shadow:none}
.grid{display:grid;gap:${m ? 12 : 22}px;margin-top:${m ? 28 : 44}px}.grid.f{grid-template-columns:repeat(${m ? 2 : 3},1fr)}.grid.s{grid-template-columns:repeat(${m ? 1 : 3},1fr)}.grid.q{grid-template-columns:repeat(${m ? 1 : 2},1fr)}
.card{background:var(--surface);border:1px solid var(--border);border-radius:${m ? 26 : 32}px;padding:${m ? "22px 14px" : "34px 28px"};box-shadow:0 22px 36px -30px var(--overlay);display:flex;flex-direction:column;align-items:center}.card p,.step p{color:var(--textSecondary);line-height:1.5;font-size:${m ? 13.5 : 15.5}px}.grid.q .card{padding:${m ? "22px" : "30px 34px"}}.grid.q h3{margin-top:0}
.tile{border-radius:18px;display:flex;align-items:center;justify-content:center}
.step{display:flex;flex-direction:column;align-items:center;padding:${m ? "6px 20px 22px" : "10px 24px"}}.step+.step{${m ? "border-top:1px solid var(--divider);padding-top:26px" : ""}}.num{width:52px;height:52px;border-radius:50%;background:var(--accentSubtle);color:var(--accentHover);border:1px solid var(--accentBorder);display:flex;align-items:center;justify-content:center;font-weight:800;font-size:20px}
.dark{background:radial-gradient(110% 130% at 100% 0%,var(--heroGlow),transparent 60%),var(--heroStart);color:#fff;border-radius:${m ? 32 : 48}px;padding:${m ? "40px 22px" : "76px 60px"};display:flex;flex-direction:column;align-items:center;box-shadow:0 50px 80px -50px #0F1220}.dark .lede{margin-top:16px}
.pills.ticks{grid-template-columns:repeat(${m ? 1 : 2},1fr);width:100%;max-width:760px;margin-top:${m ? 28 : 40}px}.tick{display:flex;align-items:center;justify-content:center;gap:12px;height:56px;border-radius:99px;background:#ffffff14;border:1px solid #ffffff1a;font-weight:600;font-size:${m ? 14.5 : 16}px;padding:0 20px}.tick svg{color:#6EE7B7;flex:none}
.finale{display:flex;flex-direction:column;align-items:center;background:linear-gradient(180deg,var(--accentSubtle),transparent);border:1px solid var(--accentBorder);border-radius:${m ? 32 : 48}px;padding:${m ? "42px 22px" : "76px 40px"}}
footer{margin-top:${m ? 64 : 110}px;border-top:1px solid var(--border);padding:${m ? "30px 20px 44px" : "40px 40px 56px"};display:flex;flex-direction:column;align-items:center;gap:16px}.fl{display:flex;gap:${m ? 20 : 34}px;flex-wrap:wrap;justify-content:center;font-weight:600;color:var(--textSecondary);font-size:14.5px}footer small{color:var(--textMuted)}
`;
  const nav = `<nav class="top"><span class="logo">Spent<i>.</i></span>${m ? "" : `<div class="links"><a>Features</a><a>Privacy</a><a>Help</a></div>`}<a class="btn primary" style="height:42px">${ic("Download", 16, 2.2)} Download</a></nav>`;
  return `<!doctype html><meta charset="utf-8"><link href="https://fonts.googleapis.com/css2?family=${T.font}:wght@400;500;600;700;800&display=block" rel="stylesheet"><style>${css}</style>${nav}${hero}${asks}${features}${steps}${promise}${faq}${final}${foot}`;
}

const out = path.join(__dirname, "images", "website");
const work = fs.mkdtempSync(path.join(os.tmpdir(), "site-"));
for (const [device, h] of [["desktop", 5200], ["mobile", 6900]]) {
  const file = path.join(work, `${device}.html`), png = path.join(out, `182-site-${device}.png`);
  fs.writeFileSync(file, page(device));
  execFileSync(CHROME, ["--headless=new", "--disable-gpu", "--hide-scrollbars", "--allow-file-access-from-files", "--force-device-scale-factor=1", `--window-size=${device === "mobile" ? 390 : 1440},${h}`, "--virtual-time-budget=15000", `--screenshot=${png}`, pathToFileURL(file).href], { stdio: "ignore" });
  console.log("wrote", path.relative(process.cwd(), png));
}
fs.rmSync(work, { recursive: true, force: true });
