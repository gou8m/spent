// The owner's admin dashboard, redesigned with write actions. Images only; sample people are made up.
// Run from the repository root: node docs/design/admin/screens-admin.js [outputFolder]
const fs = require("fs"), path = require("path"), os = require("os");
const { execFileSync } = require("child_process"), { pathToFileURL } = require("url");
const { ic } = require("../porcelain/lib");
const CHROME = process.env.CHROME || "C:/Program Files/Google/Chrome/Application/chrome.exe";
const out = process.argv[2] || path.join(__dirname, "out");
fs.mkdirSync(out, { recursive: true });
const font = (w) => pathToFileURL(path.resolve(__dirname, `../../../src/app/_font/inter-${w}.ttf`)).href;

const PEOPLE = [
  ["Aarav Mehta", "a••••••@gmail.com", "Active · 12 min ago", "now", "•••• 42", "31 years", "4 Dec 2026", 186, 4, "INR", true, true, "6 Dec"],
  ["Diya Rao", "d••••••@outlook.com", "Active · 3 h ago", "now", "Not given", "27 years", "1 Dec 2026", 94, 3, "INR", true, false, null],
  ["Kabir Shah", "k••••••@gmail.com", "2 days ago", "week", "•••• 07", "Not given", "28 Nov 2026", 41, 2, "USD", false, true, "29 Nov"],
  ["Meera Iyer", "m••••••@yahoo.com", "Never opened", "never", "Not given", "Not given", "27 Nov 2026", 0, 1, "INR", false, true, null],
  ["Rohan Gupta", "r••••••@gmail.com", "9 days ago", "old", "Not given", "24 years", "20 Nov 2026", 12, 1, "INR", false, false, null],
  ["Sara Thomas", "s••••••@icloud.com", "Active · 40 min ago", "now", "•••• 19", "35 years", "14 Nov 2026", 233, 5, "USD", true, true, "5 Dec"],
];
const HUES = [222, 262, 158, 28, 340, 190];

const CSS = `
@font-face{font-family:Inter;font-weight:400;src:url(${font(400)})}@font-face{font-family:Inter;font-weight:600;src:url(${font(600)})}@font-face{font-family:Inter;font-weight:700;src:url(${font(700)})}@font-face{font-family:Inter;font-weight:800;src:url(${font(800)})}
:root{--bg:#08090C;--side:#0C0D11;--surface:#111318;--surface2:#16181F;--line:#1E212A;--line2:#272B36;--text:#F2F3F7;--muted:#8B91A3;--faint:#5C6274;--accent:#7C97FF;--accentBg:#7C97FF1A;--ok:#5FDCA6;--okBg:#5FDCA61A;--warn:#F2BA6B;--danger:#FF8A8F;--dangerBg:#FF8A8F14}
*{box-sizing:border-box;margin:0;padding:0}body{background:var(--bg);color:var(--text);font-family:Inter,sans-serif;-webkit-font-smoothing:antialiased;font-size:14px}
svg{flex:none}
.app{display:grid;grid-template-columns:248px 1fr;min-height:100vh}
aside{background:var(--side);border-right:1px solid var(--line);padding:22px 14px;display:flex;flex-direction:column}
.brand{display:flex;align-items:center;gap:10px;padding:0 10px 22px}.brand b{font-size:22px;font-weight:800;letter-spacing:-.8px;color:var(--accent)}.brand span{font-size:11px;font-weight:700;letter-spacing:.12em;color:var(--faint);text-transform:uppercase;margin-top:4px}
.navi{display:flex;flex-direction:column;gap:2px}.navi a{display:flex;align-items:center;gap:12px;height:40px;padding:0 12px;border-radius:10px;color:var(--muted);font-weight:600;font-size:14px}.navi a.on{background:var(--surface2);color:var(--text)}.navi a.on svg{color:var(--accent)}
.navi .count{margin-left:auto;font-size:12px;color:var(--faint);font-weight:600}
.side-foot{margin-top:auto;border-top:1px solid var(--line);padding:16px 10px 0;display:flex;flex-direction:column;gap:12px}
.sess{display:flex;align-items:center;gap:10px;font-size:12.5px;color:var(--muted)}.dot{width:7px;height:7px;border-radius:50%;background:var(--ok);box-shadow:0 0 0 4px #5FDCA61F}
main{padding:28px 36px 40px;min-width:0}
.top{display:flex;align-items:flex-end;justify-content:space-between;gap:16px}.top h1{font-size:24px;font-weight:800;letter-spacing:-.6px}.top p{color:var(--muted);font-size:13px;margin-top:4px}
.btn{display:inline-flex;align-items:center;justify-content:center;gap:8px;height:38px;padding:0 15px;border-radius:10px;font-weight:600;font-size:13.5px;border:1px solid var(--line2);background:var(--surface);color:var(--text);white-space:nowrap}
.btn.primary{background:var(--accent);border-color:var(--accent);color:#0A0F2E}.btn.danger{color:var(--danger);border-color:#FF8A8F40;background:transparent}.btn.ghost{border-color:transparent;background:transparent;color:var(--muted)}.btn.sm{height:32px;font-size:12.5px;padding:0 12px}
.grid4{display:grid;grid-template-columns:repeat(4,1fr);gap:16px}.grid2{display:grid;grid-template-columns:1fr 1fr;gap:16px}.grid3{display:grid;grid-template-columns:repeat(3,1fr);gap:16px}
.card{background:var(--surface);border:1px solid var(--line);border-radius:16px;padding:20px}
.card h3{font-size:14px;font-weight:700}.card .sub{color:var(--muted);font-size:12.5px;margin-top:3px}
.kpi small{display:block;color:var(--muted);font-size:12px;font-weight:600}.kpi b{display:block;font-size:30px;font-weight:800;letter-spacing:-1px;margin-top:10px}.kpi em{font-style:normal;font-size:12px;color:var(--muted);display:block;margin-top:6px}.kpi em i{font-style:normal;color:var(--ok);font-weight:600}
.spark{height:150px;margin-top:16px}
.list{margin-top:14px;display:flex;flex-direction:column;gap:12px}.row2{display:flex;justify-content:space-between;font-size:13px}.row2 span{color:var(--muted)}
.track{height:6px;border-radius:9px;background:var(--surface2);margin-top:6px;overflow:hidden}.track i{display:block;height:100%;border-radius:9px;background:var(--accent)}
.toolbar{display:flex;align-items:center;gap:10px;margin-top:22px}.search{flex:1;max-width:360px;height:38px;border-radius:10px;border:1px solid var(--line2);background:var(--surface);display:flex;align-items:center;gap:8px;padding:0 12px;color:var(--faint);font-size:13px}
.seg{display:flex;background:var(--surface);border:1px solid var(--line2);border-radius:10px;padding:3px}.seg span{height:30px;padding:0 12px;display:flex;align-items:center;border-radius:7px;font-size:12.5px;font-weight:600;color:var(--muted)}.seg span.on{background:var(--surface2);color:var(--text)}
.table{margin-top:14px;border:1px solid var(--line);border-radius:14px;overflow:hidden;background:var(--surface)}
.tr{display:grid;grid-template-columns:minmax(0,2.1fr) minmax(0,1.5fr) minmax(0,1.1fr) minmax(0,.6fr) minmax(0,.6fr) minmax(0,.8fr) 20px;align-items:center;gap:14px;padding:0 16px;height:60px;border-top:1px solid var(--line)}
.tr.head{height:40px;border-top:0;background:var(--side);font-size:11px;font-weight:700;letter-spacing:.08em;text-transform:uppercase;color:var(--faint)}
.tr.sel{background:#7C97FF0D;box-shadow:inset 2px 0 0 var(--accent)}
.who{display:flex;align-items:center;gap:12px;min-width:0}.av{width:34px;height:34px;border-radius:50%;display:grid;place-items:center;font-size:12px;font-weight:700;color:#fff;flex:none}
.who b{display:block;font-size:13.5px;font-weight:600}.who small{display:block;font-size:12px;color:var(--muted)}
.pres{display:flex;align-items:center;gap:8px;font-size:12.5px;color:var(--muted);white-space:nowrap}.pd{width:6px;height:6px;border-radius:50%}
.num{font-variant-numeric:tabular-nums;font-weight:600;font-size:13px}.mut{color:var(--muted);font-size:13px;white-space:nowrap}
.marks{display:flex;gap:9px;color:var(--faint)}.marks .on{color:var(--accent)}
.split{display:grid;grid-template-columns:1fr 420px;gap:20px;margin-top:0}
.drawer{background:var(--surface);border:1px solid var(--line);border-radius:16px;overflow:hidden;align-self:start}
.dh{padding:22px;display:flex;gap:14px;align-items:center;border-bottom:1px solid var(--line)}.dh .av{width:48px;height:48px;font-size:16px}.dh b{font-size:17px;font-weight:700;display:block}.dh small{color:var(--muted);font-size:12.5px}
.sec{padding:18px 22px;border-bottom:1px solid var(--line)}.sec:last-child{border-bottom:0}.sec h4 .btn{text-transform:none;letter-spacing:0}.sec h4 .lock{text-transform:none;letter-spacing:0}.sec h4{font-size:11px;font-weight:700;letter-spacing:.08em;text-transform:uppercase;color:var(--faint);display:flex;justify-content:space-between;align-items:center}
.kv{display:grid;grid-template-columns:1fr 1fr;gap:14px 16px;margin-top:14px}.kv small{display:block;font-size:11.5px;color:var(--faint)}.kv span{display:block;font-size:13.5px;font-weight:600;margin-top:3px}
.acts{display:flex;flex-direction:column;gap:2px;margin-top:10px}.act{display:flex;align-items:center;gap:12px;height:44px;padding:0 10px;margin:0 -10px;border-radius:10px;font-size:13.5px;font-weight:600}.act svg{color:var(--muted)}.act .chev{margin-left:auto;color:var(--faint)}.act.red,.act.red svg{color:var(--danger)}
.lock{display:inline-flex;align-items:center;gap:6px;font-size:11.5px;color:var(--faint);font-weight:600}
.field{display:flex;flex-direction:column;gap:7px}.field label{font-size:12px;font-weight:600;color:var(--muted)}.input{height:40px;border-radius:10px;border:1px solid var(--line2);background:var(--bg);display:flex;align-items:center;padding:0 12px;font-size:13.5px}.input.area{height:auto;min-height:150px;align-items:flex-start;padding:12px;line-height:1.6;color:var(--text)}
.toggle{width:40px;height:24px;border-radius:99px;background:var(--line2);position:relative;flex:none}.toggle::after{content:"";position:absolute;top:3px;left:3px;width:18px;height:18px;border-radius:50%;background:#fff}.toggle.on{background:var(--accent)}.toggle.on::after{left:19px}
.setrow{display:flex;align-items:center;gap:16px;padding:16px 0;border-top:1px solid var(--line)}.setrow:first-of-type{border-top:0}.setrow div{flex:1}.setrow b{display:block;font-size:13.5px;font-weight:600}.setrow small{display:block;color:var(--muted);font-size:12.5px;margin-top:3px;line-height:1.45}
.scrim{position:fixed;inset:0;background:#000000A6;backdrop-filter:blur(3px)}
.modal{position:fixed;left:50%;top:50%;transform:translate(-50%,-50%);width:420px;background:var(--surface);border:1px solid var(--line2);border-radius:18px;padding:26px;box-shadow:0 40px 80px -20px #000}
.modal .ico{width:44px;height:44px;border-radius:12px;background:var(--accentBg);color:var(--accent);display:grid;place-items:center}.modal h3{font-size:17px;font-weight:700;margin-top:16px}.modal p{color:var(--muted);font-size:13px;line-height:1.55;margin-top:6px}
.otp{display:grid;grid-template-columns:repeat(6,1fr);gap:8px;margin-top:20px}.otp span{height:52px;border-radius:10px;border:1px solid var(--line2);background:var(--bg);display:grid;place-items:center;font-size:20px;font-weight:700}.otp span.f{border-color:var(--accent);box-shadow:0 0 0 3px var(--accentBg)}
.mfoot{display:grid;grid-template-columns:1fr 1fr;gap:10px;margin-top:22px}
.chip{display:inline-flex;align-items:center;gap:6px;height:24px;padding:0 9px;border-radius:99px;font-size:11.5px;font-weight:600;background:var(--surface2);color:var(--muted)}.chip.ok{background:var(--okBg);color:var(--ok)}.chip.red{background:var(--dangerBg);color:var(--danger)}.chip.blue{background:var(--accentBg);color:var(--accent)}
.mail{background:#F4F5F8;border-radius:12px;padding:22px;color:#101320}.mail .wm{font-size:20px;font-weight:800;color:#2654F0;letter-spacing:-.6px}.mail .hero{margin-top:14px;background:linear-gradient(160deg,#1A2147,#0B0E1C);border-radius:16px;padding:24px;color:#fff}.mail .hero h2{font-size:22px;font-weight:800;letter-spacing:-.5px}.mail .hero p{color:#B9BFD8;font-size:13px;line-height:1.6;margin-top:8px}.mail .cta{display:inline-block;margin-top:16px;background:#fff;color:#101320;font-weight:700;font-size:13px;border-radius:99px;padding:10px 20px}.mail .foot{font-size:11px;color:#7C8196;margin-top:14px;text-align:center}
.log{display:flex;flex-direction:column}.lr{display:grid;grid-template-columns:22px 1fr auto;gap:12px;align-items:center;padding:12px 0;border-top:1px solid var(--line);font-size:13px}.lr:first-child{border-top:0}.lr span{color:var(--muted);font-size:12px}
/* phone */
.phone{width:390px;min-height:844px;background:var(--bg)}
.ptop{display:flex;align-items:center;justify-content:space-between;padding:18px 18px 8px}.ptop b{font-size:20px;font-weight:800;color:var(--accent);letter-spacing:-.6px}
.pnav{position:fixed;bottom:0;left:0;width:390px;display:grid;grid-template-columns:repeat(5,1fr);border-top:1px solid var(--line);background:var(--side);padding:8px 6px 18px}.pnav a{display:flex;flex-direction:column;align-items:center;gap:4px;font-size:10.5px;font-weight:600;color:var(--faint)}.pnav a.on{color:var(--text)}.pnav a.on svg{color:var(--accent)}
`;

const side = (on) => `<aside><div class="brand"><b>Spent.</b><span>Admin</span></div><div class="navi">
${[["LayoutGrid", "Overview"], ["Users", "People", "11"], ["Mail", "Email"], ["Smartphone", "App"], ["ShieldCheck", "Security"]].map(([i, n, c]) => `<a class="${n === on ? "on" : ""}">${ic(i, 18, 2)}${n}${c ? `<span class="count">${c}</span>` : ""}</a>`).join("")}
</div><div class="side-foot"><div class="sess"><span class="dot"></span>Signed in · 1 h 42 min left</div><span class="btn sm ghost" style="justify-content:flex-start;padding:0">${ic("LogOut", 16, 2)} Sign out</span></div></aside>`;

const av = (name, i, s = 34) => `<span class="av" style="width:${s}px;height:${s}px;background:linear-gradient(145deg,hsl(${HUES[i % 6]} 55% 50%),hsl(${HUES[i % 6] + 24} 50% 38%))">${name.split(" ").map((w) => w[0]).join("")}</span>`;
const pd = (t) => `<span class="pd" style="background:${t === "now" ? "var(--ok)" : t === "week" ? "var(--accent)" : t === "old" ? "var(--warn)" : "var(--faint)"}"></span>`;
const marks = (p) => `<span class="marks"><span class="${p[11] ? "on" : ""}">${ic("BadgeCheck", 15, 2)}</span><span class="${p[10] ? "on" : ""}">${ic(p[10] ? "Bell" : "BellOff", 15, 2)}</span><span class="${p[12] ? "on" : ""}">${ic("Cloud", 15, 2)}</span></span>`;

const area = (vals, id) => {
  const w = 600, h = 150, max = Math.max(...vals);
  const pts = vals.map((v, i) => `${((i / (vals.length - 1)) * w).toFixed(1)},${(h - 8 - (v / max) * (h - 16)).toFixed(1)}`);
  return `<svg class="spark" viewBox="0 0 ${w} ${h}" preserveAspectRatio="none" width="100%"><defs><linearGradient id="${id}" x1="0" x2="0" y1="0" y2="1"><stop offset="0" stop-color="#7C97FF" stop-opacity=".28"/><stop offset="1" stop-color="#7C97FF" stop-opacity="0"/></linearGradient></defs>${[0.33, 0.66].map((g) => `<line x1="0" x2="${w}" y1="${h * g}" y2="${h * g}" stroke="#fff" stroke-opacity=".05"/>`).join("")}<path d="M${pts.join(" L")} L${w},${h} L0,${h}Z" fill="url(#${id})"/><path d="M${pts.join(" L")}" fill="none" stroke="#7C97FF" stroke-width="2" vector-effect="non-scaling-stroke"/></svg>`;
};
const bars = (rows) => `<div class="list">${rows.map(([l, v, p]) => `<div><div class="row2"><b style="font-weight:600">${l}</b><span>${v}</span></div><div class="track"><i style="width:${p}%"></i></div></div>`).join("")}</div>`;

const overview = `<div class="app">${side("Overview")}<main>
<div class="top"><div><h1>Overview</h1><p>Updated 7 Dec 2026, 10:24 IST</p></div><span class="seg"><span>7 days</span><span class="on">30 days</span><span>All time</span></span></div>
<div class="grid4" style="margin-top:22px">
${[["App downloads", "184", "<i>+38</i> this week"], ["People", "11", "<i>+3</i> this week"], ["Active, 7 days", "6", "55% of everyone"], ["Entries made", "566", "about 51 per person"]].map(([l, v, e]) => `<div class="card kpi"><small>${l}</small><b>${v}</b><em>${e}</em></div>`).join("")}
</div>
<div class="grid2" style="margin-top:16px">
<div class="card"><h3>People over time</h3><div class="sub">Total accounts, last 30 days</div>${area([3, 3, 4, 4, 4, 5, 5, 5, 6, 6, 6, 7, 7, 7, 7, 8, 8, 8, 8, 9, 9, 9, 10, 10, 10, 10, 11, 11, 11, 11], "a1")}</div>
<div class="card"><h3>Entries each day</h3><div class="sub">Transactions saved, last 30 days</div>${area([4, 9, 6, 12, 8, 15, 11, 9, 14, 18, 12, 16, 22, 17, 13, 19, 25, 21, 16, 23, 28, 20, 18, 26, 31, 24, 22, 29, 33, 27], "a2")}</div>
</div>
<div class="grid3" style="margin-top:16px">
<div class="card"><h3>Currencies</h3>${bars([["INR", "8", 73], ["USD", "3", 27]])}</div>
<div class="card"><h3>Ages</h3>${bars([["18 to 24", "2", 18], ["25 to 34", "5", 45], ["Not given", "4", 37]])}</div>
<div class="card"><h3>Reach</h3>${bars([["Phone alerts on", "3 of 11", 27], ["Has a backup", "4 of 11", 36], ["Came back this week", "5 of 9", 55]])}</div>
</div>
</main></div>`;

const table = (sel) => `<div class="table"><div class="tr head"><span>Person</span><span>Last active</span><span>Joined</span><span>Entries</span><span>Cur.</span><span>Status</span><span></span></div>
${PEOPLE.map((p, i) => `<div class="tr ${i === sel ? "sel" : ""}"><span class="who">${av(p[0], i)}<span style="min-width:0"><b>${p[0]}</b><small>${p[1]}</small></span></span><span class="pres">${pd(p[3])}${p[2].replace("Active · ", "")}</span><span class="mut">${p[6]}</span><span class="num">${p[7]}</span><span class="mut">${p[9]}</span>${marks(p)}<span style="color:var(--faint)">${ic("ChevronRight", 16, 2)}</span></div>`).join("")}</div>`;

const drawer = (p, i) => `<div class="drawer"><div class="dh">${av(p[0], i, 48)}<div style="flex:1;min-width:0"><b>${p[0]}</b><small>${p[1]}</small></div><span class="btn sm ghost">${ic("X", 16, 2)}</span></div>
<div class="sec"><h4>Details <span class="btn sm">${ic("Pencil", 14, 2)} Edit</span></h4><div class="kv">${[["Phone", p[4]], ["Age", p[5]], ["Currency", p[9]], ["Joined", p[6]], ["Entries", p[7]], ["Accounts", p[8]], ["Last active", p[2].replace("Active · ", "")], ["Backup", p[12] ? p[12] + " 2026" : "None yet"]].map(([k, v]) => `<div><small>${k}</small><span>${v}</span></div>`).join("")}</div></div>
<div class="sec"><h4>Account help <span class="lock">${ic("Lock", 12, 2.2)} Each needs a code</span></h4><div class="acts">
<div class="act">${ic("KeyRound", 17, 2)}Send a password reset email<span class="chev">${ic("ChevronRight", 16, 2)}</span></div>
<div class="act">${ic("MailCheck", 17, 2)}${p[11] ? "Email is verified" : "Resend the verification email"}<span class="chev">${p[11] ? `<span class="chip ok">Verified</span>` : ic("ChevronRight", 16, 2)}</span></div>
<div class="act">${ic("Mail", 17, 2)}Write to ${p[0].split(" ")[0]}<span class="chev">${ic("ChevronRight", 16, 2)}</span></div>
<div class="act">${ic("Smartphone", 17, 2)}Sign out of all phones<span class="chev">${ic("ChevronRight", 16, 2)}</span></div>
</div></div>
<div class="sec"><h4>Delete account</h4><p style="color:var(--muted);font-size:12.5px;line-height:1.55;margin-top:10px">Closes the account now and removes everything after 30 days. The person can restore it by signing in.</p><div class="grid2" style="margin-top:14px;gap:10px"><span class="btn danger">Delete in 30 days</span><span class="btn danger">${ic("Trash2", 15, 2)} Delete now</span></div></div>
</div>`;

const people = (modal = "") => `<div class="app">${side("People")}<main>
<div class="top"><div><h1>People</h1><p>11 accounts · emails and phones are hidden on screen</p></div><span class="btn">${ic("Download", 16, 2)} Excel</span></div>
<div class="toolbar"><span class="search">${ic("Search", 16, 2)} Search people</span><span class="seg"><span class="on">All</span><span>Active</span><span>Alerts on</span><span>Backed up</span><span>Deleting</span></span></div>
<div class="split" style="margin-top:14px"><div>${table(0).replace('<div class="table">', '<div class="table" style="margin-top:0">')}</div>${drawer(PEOPLE[0], 0)}</div>
</main></div>${modal}`;

const codeModal = (title, text, action, danger) => `<div class="scrim"></div><div class="modal"><div class="ico" style="${danger ? "background:var(--dangerBg);color:var(--danger)" : ""}">${ic(danger ? "Trash2" : "KeyRound", 22, 2)}</div><h3>${title}</h3><p>${text}</p>
<div class="otp">${["4", "8", "1", "", "", ""].map((d, i) => `<span class="${i === 3 ? "f" : ""}">${d}</span>`).join("")}</div>
<p style="font-size:12px;margin-top:12px">Enter the 6-digit code from your authenticator app.</p>
<div class="mfoot"><span class="btn">Cancel</span><span class="btn ${danger ? "danger" : "primary"}" style="${danger ? "background:var(--danger);color:#1A0507;border-color:var(--danger)" : ""}">${action}</span></div></div>`;

const editModal = `<div class="scrim"></div><div class="modal" style="width:460px"><h3 style="margin-top:0">Edit Aarav Mehta</h3><p>Email stays as it is: it is how they sign in.</p>
<div style="display:grid;gap:14px;margin-top:20px">
<div class="field"><label>Name</label><div class="input">Aarav Mehta</div></div>
<div class="grid2" style="gap:12px"><div class="field"><label>Phone</label><div class="input">+91 98765 43242</div></div><div class="field"><label>Date of birth</label><div class="input">14 Mar 1995</div></div></div>
<div class="field"><label>Currency</label><div class="input" style="justify-content:space-between">INR · Indian rupee ${ic("ChevronDown", 16, 2)}</div></div>
</div><div class="mfoot"><span class="btn">Cancel</span><span class="btn primary">Save with code</span></div></div>`;

const email = `<div class="app">${side("Email")}<main>
<div class="top"><div><h1>Email</h1><p>Every message is logged, and sending asks for a code.</p></div></div>
<div class="grid2" style="margin-top:22px;align-items:start">
<div class="card" style="display:grid;gap:16px">
<div class="field"><label>To</label><span class="seg" style="align-self:flex-start"><span>One person</span><span class="on">Everyone · 11</span></span></div>
<div class="field"><label>Subject</label><div class="input">A small update to Spent.</div></div>
<div class="field"><label>Message</label><div class="input area">Hi {first name},<br><br>We fixed a few things you told us about: backups now finish faster, and the calendar opens on today.<br><br>Thank you for using Spent.</div></div>
<div style="display:flex;justify-content:space-between;align-items:center"><span class="chip">${ic("Braces", 13, 2)} {first name} is filled in for each person</span><span class="btn primary">${ic("Send", 15, 2)} Send to 11 people</span></div>
</div>
<div class="card"><h3>Preview</h3><div class="sub">As Aarav will see it</div><div class="mail" style="margin-top:14px"><div class="wm">Spent.</div><div class="hero"><h2>A small update to Spent.</h2><p>Hi Aarav,<br><br>We fixed a few things you told us about: backups now finish faster, and the calendar opens on today.<br><br>Thank you for using Spent.</p></div><div class="foot">Spent. · A calm place for your money</div></div></div>
</div>
<div class="card" style="margin-top:16px"><h3>Recently sent</h3><div class="log" style="margin-top:8px">
${[["Send", "A small update to Spent. · everyone", "11 sent · 9 delivered", "Today"], ["KeyRound", "Password reset · d••••••@outlook.com", "Delivered", "Yesterday"], ["Sparkles", "Spent. has a brand new look · everyone", "11 sent · 10 delivered · 1 bounced", "6 Dec"]].map(([i, t, s, d]) => `<div class="lr"><span style="color:var(--accent)">${ic(i, 16, 2)}</span><div><b style="font-weight:600">${t}</b><br><span>${s}</span></div><span>${d}</span></div>`).join("")}
</div></div>
</main></div>`;

const appScreen = `<div class="app">${side("App")}<main>
<div class="top"><div><h1>App</h1><p>Changes here go live at once, without a deploy. Each one asks for a code.</p></div></div>
<div class="grid2" style="margin-top:22px;align-items:start">
<div class="card"><h3>Maintenance</h3><div class="sub">For a big fix, or a release that needs everyone to pause.</div><div style="margin-top:12px">
<div class="setrow"><div><b>Website under construction</b><small>Every page shows the construction page. Legal pages stay open.</small></div><span class="toggle"></span></div>
<div class="setrow"><div><b>App says "back soon"</b><small>The app shows your message instead of loading. Nobody is signed out.</small></div><span class="toggle"></span></div>
<div class="field" style="margin-top:6px"><label>Message</label><div class="input">Spent is getting a fresh new look. We will be back very soon.</div></div>
</div><div style="display:flex;justify-content:flex-end;margin-top:18px"><span class="btn primary">Save with code</span></div></div>
<div class="card"><h3>App update</h3><div class="sub">What phones are told about when they check for updates.</div><div style="display:grid;gap:14px;margin-top:18px">
<div class="grid2" style="gap:12px"><div class="field"><label>Version name</label><div class="input">4.2.1</div></div><div class="field"><label>Version code</label><div class="input">109</div></div></div>
<div class="field"><label>What is new</label><div class="input area" style="min-height:96px">A new look, backup to your own Google Drive, a 30-day hold before an account is deleted, and a safe-to-spend figure on Home</div></div>
<div class="field"><label>Download link</label><div class="input" style="color:var(--muted)">github.com/gou8m/spent/releases/latest/download/spent.apk</div></div>
</div><div style="display:flex;justify-content:space-between;align-items:center;margin-top:18px"><span class="chip ok">${ic("Check", 13, 2.4)} Matches the latest GitHub release</span><span class="btn primary">Save with code</span></div></div>
</div></main></div>`;

const security = `<div class="app">${side("Security")}<main>
<div class="top"><div><h1>Security</h1><p>Three locks: the private link, the password and the authenticator code.</p></div><span class="btn danger">${ic("LogOut", 15, 2)} Sign out everywhere</span></div>
<div class="grid2" style="margin-top:22px;align-items:start">
<div class="card"><h3>Sign-in</h3><div style="margin-top:12px">
${[["KeyRound", "Password", "Changed 7 Dec 2026", "Change"], ["Link", "Private link", "Changing it makes the old link show “not found”", "Change"], ["Smartphone", "Authenticator", "Connected · each code works once", "Reset"]].map(([i, t, s, b]) => `<div class="setrow"><span style="color:var(--accent)">${ic(i, 18, 2)}</span><div><b>${t}</b><small>${s}</small></div><span class="btn sm">${b}</span></div>`).join("")}
<div class="setrow"><span style="color:var(--ok)">${ic("MonitorSmartphone", 18, 2)}</span><div><b>This browser</b><small>Chrome on Windows · 1 h 42 min left of 2 h</small></div><span class="chip ok">Current</span></div>
</div></div>
<div class="card"><h3>Activity</h3><div class="sub">Every sign-in, change and download</div><div class="log" style="margin-top:8px">
${[["ok", "Signed in", "Today 10:21 · 49.36.x.x"], ["ok", "Edited Aarav Mehta", "Today 10:24 · 49.36.x.x"], ["ok", "Sent “A small update” to 11 people", "Today 10:30"], ["red", "Sign-in failed (code wrong)", "Yesterday 23:02 · 103.21.x.x"], ["ok", "Downloaded the list (11 people)", "Yesterday 18:40"], ["ok", "Signed out", "Yesterday 18:52"]].map(([t, e, d]) => `<div class="lr"><span class="pd" style="background:${t === "red" ? "var(--danger)" : "var(--ok)"};width:7px;height:7px"></span><div><b style="font-weight:600;${t === "red" ? "color:var(--danger)" : ""}">${e}</b></div><span>${d}</span></div>`).join("")}
</div></div>
</div></main></div>`;

const pnav = (on) => `<div class="pnav">${[["LayoutGrid", "Overview"], ["Users", "People"], ["Mail", "Email"], ["Smartphone", "App"], ["ShieldCheck", "Security"]].map(([i, n]) => `<a class="${n === on ? "on" : ""}">${ic(i, 20, 2)}${n}</a>`).join("")}</div>`;
const phoneOverview = `<div class="phone"><div class="ptop"><b>Spent.</b><span class="chip ok"><span class="dot" style="box-shadow:none"></span>1 h 42 min</span></div><div style="padding:6px 18px 110px">
<h1 style="font-size:22px;font-weight:800;letter-spacing:-.5px">Overview</h1>
<div class="grid2" style="gap:10px;margin-top:14px">${[["Downloads", "184", "+38 this week"], ["People", "11", "+3 this week"], ["Active, 7 days", "6", "55%"], ["Entries", "566", "51 each"]].map(([l, v, e]) => `<div class="card kpi" style="padding:14px"><small>${l}</small><b style="font-size:24px;margin-top:6px">${v}</b><em>${e}</em></div>`).join("")}</div>
<div class="card" style="margin-top:12px;padding:16px"><h3>People over time</h3>${area([3, 4, 4, 5, 5, 6, 6, 7, 7, 8, 8, 9, 9, 10, 11, 11], "m1")}</div>
<div class="card" style="margin-top:12px;padding:16px"><h3>Reach</h3>${bars([["Phone alerts on", "3 of 11", 27], ["Has a backup", "4 of 11", 36]])}</div>
</div>${pnav("Overview")}</div>`;
const phonePerson = `<div class="phone"><div class="ptop"><span class="btn sm ghost" style="padding:0">${ic("ChevronLeft", 18, 2)} People</span><span class="btn sm ghost">${ic("Pencil", 15, 2)} Edit</span></div><div style="padding:4px 18px 110px">
<div style="display:flex;gap:14px;align-items:center;margin-top:6px">${av("Aarav Mehta", 0, 52)}<div><b style="font-size:18px;font-weight:700;display:block">Aarav Mehta</b><span style="color:var(--muted);font-size:12.5px">a••••••@gmail.com</span></div></div>
<div class="pres" style="margin-top:12px">${pd("now")}Active · 12 min ago ${marks(PEOPLE[0])}</div>
<div class="card" style="margin-top:16px;padding:16px"><div class="kv" style="margin-top:0">${[["Phone", "•••• 42"], ["Age", "31 years"], ["Joined", "4 Dec 2026"], ["Entries", "186"], ["Accounts", "4"], ["Currency", "INR"]].map(([k, v]) => `<div><small>${k}</small><span>${v}</span></div>`).join("")}</div></div>
<div class="card" style="margin-top:12px;padding:6px 16px"><div class="acts" style="margin-top:0">${[["KeyRound", "Send a password reset email"], ["Mail", "Write to Aarav"], ["Smartphone", "Sign out of all phones"]].map(([i, t]) => `<div class="act">${ic(i, 17, 2)}${t}<span class="chev">${ic("ChevronRight", 16, 2)}</span></div>`).join("")}</div></div>
<div class="grid2" style="gap:10px;margin-top:12px"><span class="btn danger">Delete in 30 days</span><span class="btn danger">Delete now</span></div>
</div>${pnav("People")}</div>`;

const SHOTS = [
  ["01-overview", overview, 1440, 1000],
  ["02-people", people(), 1440, 1000],
  ["03-people-edit", people(editModal), 1440, 1000],
  ["04-confirm-code", people(codeModal("Delete Aarav Mehta now?", "Everything in this account is removed at once and cannot be brought back. Type a code to confirm.", "Delete now", true)), 1440, 1000],
  ["05-email", email, 1440, 1060],
  ["06-app", appScreen, 1440, 860],
  ["07-security", security, 1440, 860],
  ["08-phone-overview", phoneOverview, 390, 844],
  ["09-phone-person", phonePerson, 390, 844],
];
for (const [name, body, w, h] of SHOTS) {
  const f = path.join(os.tmpdir(), `admin-${name}.html`);
  fs.writeFileSync(f, `<!doctype html><meta charset="utf-8"><style>${CSS}</style>${body}`);
  const png = path.join(out, `${name}.png`);
  const phone = w < 500;
  const frame = path.join(os.tmpdir(), `admin-${name}-frame.html`);
  fs.writeFileSync(frame, `<body style="margin:0;background:#000"><iframe src="${pathToFileURL(f).href}" style="border:0;width:${w}px;height:${h}px"></iframe>`);
  execFileSync(CHROME, ["--headless=new", "--disable-gpu", "--hide-scrollbars", "--allow-file-access-from-files", `--window-size=${phone ? 500 : w},${h}`, "--force-device-scale-factor=1.5", `--screenshot=${png}`, pathToFileURL(phone ? frame : f).href], { stdio: "ignore" });
  if (phone) execFileSync("python", ["-c", `from PIL import Image;i=Image.open(r"${png}");i.crop((0,0,${w * 1.5},${h * 1.5})).save(r"${png}")`]);
  console.log("wrote", png);
}
