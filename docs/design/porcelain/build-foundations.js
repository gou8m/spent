// Draws the Porcelain style sheets from tokens.json and checks text contrast first.
// Run from the repository root: node docs/design/porcelain/build-foundations.js
// Needs Google Chrome (set CHROME to its path if it is elsewhere) and an internet connection for the font.
const fs = require("fs"), path = require("path"), os = require("os");
const { execFileSync } = require("child_process"), { pathToFileURL } = require("url");
const React = require("react"), { renderToStaticMarkup } = require("react-dom/server"), L = require("lucide-react");

const T = require("./tokens.json");
const OUT = path.join(__dirname, "images");
const CHROME = process.env.CHROME || "C:/Program Files/Google/Chrome/Application/chrome.exe";

/* ---------- contrast check ---------- */
const rgba = (h) => [1, 3, 5].map((i) => parseInt(h.slice(i, i + 2), 16)).concat(h.length > 7 ? parseInt(h.slice(7, 9), 16) / 255 : 1);
const over = (top, base) => { const [r, g, b, a] = rgba(top), u = rgba(base); return "#" + [r, g, b].map((v, i) => Math.round(v * a + u[i] * (1 - a)).toString(16).padStart(2, "0")).join(""); };
const lum = (h) => rgba(h).slice(0, 3).map((v) => v / 255).map((v) => (v <= 0.03928 ? v / 12.92 : ((v + 0.055) / 1.055) ** 2.4)).reduce((s, v, i) => s + v * [0.2126, 0.7152, 0.0722][i], 0);
const ratio = (a, b) => { const [x, y] = [lum(a), lum(b)].sort((m, n) => n - m); return (x + 0.05) / (y + 0.05); };

function checkContrast() {
  const results = [], add = (mode, name, fg, bg, min) => results.push({ mode, name, r: ratio(fg, bg), min });
  for (const mode of ["light", "dark"]) {
    const c = T.colors[mode];
    for (const bg of ["bg", "surface", "surface2", "sheet", "sheetCard"]) for (const fg of ["textPrimary", "textSecondary", "textMuted"]) add(mode, `${fg} on ${bg}`, c[fg], c[bg], 4.5);
    for (const bg of ["bg", "surface"]) for (const fg of ["accent", "income", "expense", "warning", "info"]) add(mode, `${fg} on ${bg}`, c[fg], c[bg], 4.5);
    for (const [fg, sub] of [["accentHover", "accentSubtle"], ["income", "incomeSubtle"], ["expense", "expenseSubtle"], ["warning", "warningSubtle"], ["info", "infoSubtle"]])
      for (const base of ["bg", "surface"]) add(mode, `${fg} on ${sub} over ${base}`, c[fg], over(c[sub], c[base]), 4.5);
    add(mode, "textPrimary on segmentOn", c.textPrimary, c.segmentOn, 4.5);
    add(mode, "textOnAccent on accent", c.textOnAccent, c.accent, 4.5);
    const glow = over(c.heroGlow, c.heroStart);
    for (const fg of ["heroText", "heroTextSecondary", "heroIncome", "heroExpense"]) for (const [n, bg] of [["hero", c.heroStart], ["hero glow", glow]]) add(mode, `${fg} on ${n}`, c[fg], bg, 4.5);
    for (const [n, bg] of [["hero", c.heroStart], ["hero glow", glow]]) add(mode, `chartOnHero on ${n}`, c.chartOnHero, bg, 3);
    for (const [n, [fg, bg]] of Object.entries(T.swatches[mode])) add(mode, `swatch ${n}`, fg, bg, 4.5);
  }
  const bad = results.filter((x) => x.r < x.min);
  if (bad.length) {
    console.error(bad.map((x) => `FAIL ${x.mode}: ${x.name} = ${x.r.toFixed(2)} (needs ${x.min})`).join("\n"));
    process.exit(1);
  }
  const worst = results.reduce((a, b) => (a.r / a.min < b.r / b.min ? a : b));
  console.log(`contrast: ${results.length} pairs pass; tightest is ${worst.mode} ${worst.name} ${worst.r.toFixed(2)} (needs ${worst.min})`);
  return results.length;
}

/* ---------- pieces ---------- */
const ic = (n, s = 20, w = 1.8) => { if (!L[n]) throw new Error("no icon " + n); return renderToStaticMarkup(React.createElement(L[n], { size: s, strokeWidth: w })); };
const tile = (icon, sw, s = 42) => `<span class="tile" style="width:${s}px;height:${s}px;color:var(--sw-${sw}-fg);background:var(--sw-${sw}-bg)">${ic(icon, Math.round(s * 0.46))}</span>`;
const block = (title, inner, note = "") => `<section><h2>${title}</h2>${note ? `<p class="note">${note}</p>` : ""}${inner}</section>`;
const lab = (t) => `<span class="lab">${t}</span>`;
const bar = (p, col) => `<div class="bar"><i style="width:${p}%;background:var(--${col})"></i></div>`;
const ring = (p, col, icon) => { const r = 30, C = 2 * Math.PI * r; return `<div class="ring"><svg width="72" height="72"><circle cx="36" cy="36" r="${r}" fill="none" stroke="var(--surface2)" stroke-width="7"/><circle cx="36" cy="36" r="${r}" fill="none" stroke="var(--${col})" stroke-width="7" stroke-linecap="round" stroke-dasharray="${(p / 100) * C} ${C}" transform="rotate(-90 36 36)"/></svg><span>${ic(icon, 22)}</span></div>`; };

const COLOR_GROUPS = [
  ["Surfaces", ["bg", "surface", "surface2", "surface3"]],
  ["Text", ["textPrimary", "textSecondary", "textMuted", "textOnAccent"]],
  ["Accent", ["accent", "accentHover", "accentSubtle", "accentBorder"]],
  ["Meaning", ["income", "expense", "warning", "info"]],
  ["Meaning, soft", ["incomeSubtle", "expenseSubtle", "warningSubtle", "infoSubtle"]],
  ["Lines", ["border", "borderStrong", "divider", "overlay"]],
];

function foundations(mode) {
  const colors = block("Colour", COLOR_GROUPS.map(([g, keys]) => `<div class="crow">${lab(g)}${keys.map((k) => `<div class="chipc"><i style="background:var(--${k})"></i><b>${k}</b><small>${T.colors[mode][k]}</small></div>`).join("")}</div>`).join("") +
    `<div class="crow">${lab("Hero card")}<div class="hero" style="grid-column:span 4"><small>Total balance</small><div class="big">₹2,11,610</div><div class="sb"><span style="color:var(--heroIncome)">+₹1,15,000</span><span style="color:var(--heroExpense)">−₹79,161</span></div></div></div>`);
  const type = block("Type: Inter", Object.entries(T.type).map(([n, [s, w, ls, lh]]) => `<div class="trow">${lab(n)}<span style="font-size:${s}px;font-weight:${w};letter-spacing:${ls}px;line-height:${lh}px">${s >= 28 ? "₹2,11,610" : "Money, made clear. ₹5,891"}</span><small>${s} / ${w}</small></div>`).join(""));
  const space = block("Spacing and corners", `<div class="flex end">${T.space.map((v) => `<div class="sp"><i style="width:${v}px;height:${v}px"></i><small>${v}</small></div>`).join("")}</div><div class="flex" style="margin-top:20px">${Object.entries(T.radius).map(([n, v]) => `<div class="rad" style="border-radius:${v}px"><b>${n}</b><small>${v === 999 ? "full" : v}</small></div>`).join("")}</div>`, "Screen edge 20. Between cards 12. Inside cards 16 to 20. Touch targets at least 48.");
  const swatches = block("Category colours", `<div class="grid6">${Object.keys(T.swatches[mode]).map((n, i) => `<div class="cell">${tile(["ShoppingBasket", "UtensilsCrossed", "CarFront", "ShoppingBag", "House", "Zap", "Clapperboard", "HeartPulse", "GraduationCap", "Gift", "Plane", "Tag"][i], n, 48)}<small>${n}</small></div>`).join("")}</div>`, "The same 12 colour names the app saves today, so existing categories, goals and budgets keep their colour.");
  const accounts = block("Account types", `<div class="grid4">${[["Landmark", "blue", "Bank account"], ["Banknote", "emerald", "Cash"], ["CreditCard", "pink", "Credit card"], ["Wallet", "amber", "Wallet"], ["Smartphone", "violet", "UPI"], ["Gem", "teal", "Emergency Fund"], ["TrendingUp", "indigo", "Investment"], ["CircleDollarSign", "slate", "Other"]].map(([i, s, n]) => `<div class="cell">${tile(i, s)}<small>${n}</small></div>`).join("")}</div>`);
  const avatars = block("Profile avatars", `<div class="grid5">${[["User", "indigo"], ["Star", "amber"], ["Leaf", "emerald"], ["Zap", "violet"], ["Sun", "orange"], ["Moon", "blue"], ["Dog", "rose"], ["Gem", "teal"], ["Coffee", "pink"], ["Target", "cyan"]].map(([i, s]) => `<div class="cell"><span class="av" style="color:var(--sw-${s}-fg);background:var(--sw-${s}-bg)">${ic(i, 22)}</span></div>`).join("")}</div>`);
  return [colors, type + space, swatches + accounts + avatars];
}

function components() {
  const buttons = block("Buttons", `<div class="stack">
    <div class="btn primary">Save expense</div><div class="btn primary pressed">Pressed</div><div class="btn primary disabled">Disabled</div><div class="btn primary"><span class="spin"></span></div>
    <div class="btn secondary">${ic("Share2", 18)} Secondary</div><div class="btn danger">${ic("LogOut", 18)} Destructive</div>
    <div class="flex"><span class="icon">${ic("ChevronLeft")}</span><span class="icon">${ic("Bell")}</span><span class="icon">${ic("Menu")}</span><span class="icon filled">${ic("Plus", 22, 2.4)}</span><span class="textbtn">See all</span></div></div>`);
  const chips = block("Chips and switches", `<div class="flex wrap"><span class="chip on">Groceries</span><span class="chip">Dining out</span><span class="chip">${ic("CalendarDays", 15)} Today</span><span class="chip dashed">${ic("Plus", 15)} More</span></div>
    <div class="seg"><span class="on">Expense</span><span>Income</span><span>Transfer</span></div>
    <div class="seg"><span>${ic("Monitor", 16)} System</span><span class="on">${ic("Sun", 16)} Light</span><span>${ic("Moon", 16)} Dark</span></div>
    <div class="flex wrap" style="margin-top:14px"><span class="switch on"><i></i></span><span class="switch"><i></i></span><span class="badge income">Settled</span><span class="badge warning">Due today</span><span class="badge expense">Over</span><span class="badge info">Paused</span><span class="count">9+</span></div>`);
  const field = (l, v, cls = "", end = "", msg = "") => `<div class="fwrap"><span class="flabel">${l}</span><div class="field ${cls}"><span>${v}</span>${end}</div>${msg ? `<span class="err">${msg}</span>` : ""}</div>`;
  const fields = block("Fields", field("Merchant", "BigBasket") + field("Note", '<em>Add a note</em>') + field("Email", 'alex@example.com<u></u>', "focus") + field("Password", "••••••••••", "", ic("Eye", 20)) + field("Amount", "0", "bad", "", "Enter an amount") +
    `<div class="amount"><i>₹</i>640<u></u></div><div class="search">${ic("Search", 18)} Search merchants, notes, amount</div>`);
  const row = (i, s, n, sub, a, cls = "") => `<div class="row">${tile(i, s)}<div class="g"><b>${n}</b><small>${sub}</small></div><b class="${cls}">${a}</b></div>`;
  const cards = block("Rows and cards", `<div class="card list">${row("ShoppingBasket", "emerald", "BigBasket", "Groceries · Today", "−₹640")}${row("ArrowDownLeft", "teal", "Priya", "Loan returned", "+₹4,000", "pos")}${row("Zap", "amber", "A very long merchant name that has to be cut off", "Utilities · Savings account", "−₹12,34,567")}</div>
    <div class="day"><span>Today</span><span>−₹820</span></div>
    <div class="card list">${["UserRound|Profile", "SlidersHorizontal|Preferences", "KeyRound|Password"].map((x) => { const [i, n] = x.split("|"); return `<div class="row">${tile(i, "blue", 36)}<div class="g"><b>${n}</b></div><span class="muted">${ic("ChevronRight", 18)}</span></div>`; }).join("")}</div>
    <div class="flex"><div class="card stat">${tile("ArrowDownLeft", "emerald", 34)}<small>Income</small><b>₹1,15,000</b></div><div class="card stat">${tile("ArrowUpRight", "orange", 34)}<small>Spent</small><b>₹79,161</b></div></div>`);
  const progress = block("Progress", `<div class="card">${[["On track", 54, "accent"], ["Nearly spent", 82, "warning"], ["Over budget", 100, "expense"]].map(([n, p, c]) => `<div class="sb"><b>${n}</b><small>${p}%</small></div>${bar(p, c)}`).join("")}</div>
    <div class="card flex between">${ring(30, "accent", "ShieldCheck")}${ring(82, "warning", "UtensilsCrossed")}${ring(100, "income", "Check")}</div>`);
  const cols = [["Sep", 62, 31], ["Oct", 62, 39], ["Nov", 90, 62]];
  const charts = block("Charts", `<div class="card"><div class="sb"><b>Cash flow</b><span class="legend"><i style="background:var(--accent)"></i>Income<i style="background:var(--warning)"></i>Expenses</span></div><div class="cols">${cols.map(([m, a, b]) => `<div><span><i style="height:${a}px;background:var(--accent)"></i><i style="height:${b}px;background:var(--warning)"></i></span><small>${m}</small></div>`).join("")}</div></div>
    <div class="card"><small>Spent in November</small><svg width="100%" viewBox="0 0 300 100" preserveAspectRatio="none" height="100"><path d="M0 92 C40 80 60 74 90 68 S150 52 190 40 260 14 296 10 L296 100 L0 100Z" fill="var(--accentSubtle)"/><path d="M0 92 C40 80 60 74 90 68 S150 52 190 40 260 14 296 10" fill="none" stroke="var(--accent)" stroke-width="2.5"/><path d="M0 94 L296 46" stroke="var(--textMuted)" stroke-dasharray="3 5" fill="none"/></svg><div class="sb"><small>1 Nov</small><small>Dotted: October</small><small>29 Nov</small></div></div>`);
  const nav = (on) => `<div class="phoneb"><div class="addbtn ${on === "Home" ? "lg" : ""}">${ic("Plus", on === "Home" ? 26 : 24, 2.5)}</div><nav>${[["House", "Home"], ["ArrowUpDown", "Transactions"], ["CreditCard", "Accounts"], ["SlidersHorizontal", "Settings"]].map(([i, n]) => `<a class="${n === on ? "on" : ""}">${ic(i, 21)}<span>${n}</span></a>`).join("")}</nav></div>`;
  const navs = block("Bottom bar and add button", nav("Home") + nav("Transactions"), "Same four tabs as today. The add button shows on Home and Transactions only.");
  const headers = block("Headers", `<div class="card"><div class="sb"><span class="logo">Spent<i>.</i></span><span class="flex"><span class="icon">${ic("Bell")}</span><span class="icon">${ic("Menu")}</span></span></div></div><div class="card flex"><span class="icon">${ic("ChevronLeft")}</span><h3 class="g">Accounts</h3><span class="icon">${ic("ArrowUpDown")}</span><span class="icon filled">${ic("Plus", 22, 2.4)}</span></div>`);
  const sheet = block("Sheet and menu", `<div class="scrim"><div class="sheet"><div class="grab"></div><div class="sb"><h3>Menu</h3><span class="icon">${ic("X", 18)}</span></div><div class="tiles">${[["Calculator", "Budgets"], ["CalendarDays", "Calendar"], ["Tags", "Categories"], ["Target", "Goals"], ["Repeat", "Recurring"], ["FileText", "Reports"]].map(([i, n]) => `<div><span>${ic(i, 22)}</span><small>${n}</small></div>`).join("")}</div></div></div>`);
  const dialogs = block("Dialog, drop-down and hint", `<div class="scrim center"><div class="dialog"><h3>Delete this expense?</h3><p>It is removed from your account and balances go back.</p><div class="btn danger solid">Yes, delete</div><div class="btn secondary">Cancel</div></div></div>
    <div class="menu"><span>${ic("Pencil", 17)} Edit</span><span>${ic("Merge", 17)} Merge</span><span>${ic("Archive", 17)} Archive</span><span class="red">${ic("Trash2", 17)} Delete</span></div>
    <div class="tip">${ic("Info", 16)} Amounts are not converted.</div>`);
  const feedback = block("Messages", `<div class="banner warning">${ic("TriangleAlert", 18)} 2 waiting to send. They go as soon as you are online.</div><div class="banner expense">This would put Savings account below zero.</div><div class="toast">Account added</div>`, "The short message at the bottom is Android's own toast, as today.");
  const empty = block("Empty and loading", `<div class="empty"><span>${ic("Receipt", 38, 1.7)}</span><h3>No transactions yet</h3><p>Add your first expense or income and it will show up here.</p></div><div class="skel" style="height:96px"></div><div class="skel" style="height:62px"></div><div class="skel" style="height:62px"></div>`);
  return [buttons + chips + fields, cards + progress + charts, headers + navs + sheet, dialogs + feedback + empty];
}

/* ---------- page ---------- */
const vars = (mode) => Object.entries(T.colors[mode]).map(([k, v]) => `--${k}:${v}`).join(";") + ";" + Object.entries(T.swatches[mode]).map(([n, [f, b]]) => `--sw-${n}-fg:${f};--sw-${n}-bg:${b}`).join(";");
const R = T.radius;
const CSS = `
*{box-sizing:border-box;margin:0;padding:0}
body{background:var(--bg);color:var(--textPrimary);font-family:'${T.font}',sans-serif;font-variant-numeric:tabular-nums;-webkit-font-smoothing:antialiased;padding:40px;width:1600px}
h1{font-size:30px;font-weight:700;letter-spacing:-.6px}header p{color:var(--textSecondary);margin-top:4px;font-size:15px}
h2{font-size:17px;font-weight:700;margin-bottom:12px}h3{font-size:19px;font-weight:700;letter-spacing:-.3px}
.cols-wrap{display:grid;gap:32px;margin-top:28px;align-items:start}
section{margin-bottom:30px}small{font-size:12.5px;font-weight:500;color:var(--textMuted)}b{font-size:15px;font-weight:600}
.note{font-size:13px;color:var(--textSecondary);margin:-4px 0 12px;line-height:19px}
.flex{display:flex;align-items:center;gap:10px}.wrap{flex-wrap:wrap}.end{align-items:flex-end;gap:18px}.between{justify-content:space-around}.sb{display:flex;justify-content:space-between;align-items:center;gap:10px}.g{flex:1;min-width:0}.muted{color:var(--textMuted)}.pos{color:var(--income)}
.lab{font-size:12.5px;font-weight:600;color:var(--textSecondary)}
.crow{display:grid;grid-template-columns:100px repeat(4,1fr);gap:10px;margin-bottom:12px;align-items:center}
.chipc i{display:block;height:46px;border-radius:12px;box-shadow:0 0 0 1px var(--borderStrong) inset}.chipc b{display:block;font-size:11.5px;margin-top:5px}.chipc small{font-size:11px}
.hero{border-radius:${R.hero}px;padding:20px;color:var(--heroText);background:radial-gradient(100% 90% at 100% 0%,var(--heroGlow),transparent 60%),var(--heroStart)}.hero small{color:var(--heroTextSecondary)}.hero .big{font-size:36px;font-weight:700;letter-spacing:-1.2px;margin:4px 0 10px}.hero span{font-weight:600}
.trow{display:grid;grid-template-columns:110px 1fr 64px;align-items:center;gap:10px;padding:5px 0;border-bottom:1px solid var(--divider);white-space:nowrap}.trow>span:nth-child(2){overflow:hidden}
.sp{display:flex;flex-direction:column;align-items:center;gap:6px}.sp i{background:var(--accent);border-radius:3px}
.rad{width:76px;height:64px;background:var(--surface);border:2px solid var(--accentBorder);display:flex;flex-direction:column;align-items:center;justify-content:center}.rad b{font-size:12px}
.grid6,.grid4,.grid5{display:grid;gap:12px}.grid6{grid-template-columns:repeat(6,1fr)}.grid4{grid-template-columns:repeat(4,1fr)}.grid5{grid-template-columns:repeat(5,1fr)}.cell{display:flex;flex-direction:column;align-items:center;gap:6px;text-align:center}
.tile{border-radius:${R.tile}px;display:flex;align-items:center;justify-content:center;flex:none}
.av{width:48px;height:48px;border-radius:50%;display:flex;align-items:center;justify-content:center}
.stack{display:flex;flex-direction:column;gap:10px}
.btn{height:54px;border-radius:${R.pill}px;display:flex;align-items:center;justify-content:center;gap:8px;font-weight:600;font-size:15px}
.primary{background:var(--accent);color:var(--textOnAccent);box-shadow:0 12px 22px -12px var(--accent)}.pressed{transform:scale(.97);background:var(--accentHover)}.disabled{opacity:.4;box-shadow:none}
.secondary{background:var(--surface);border:1px solid var(--borderStrong)}.danger{background:var(--expenseSubtle);color:var(--expense)}.danger.solid{background:var(--expense);color:var(--surface)}
.spin{width:22px;height:22px;border-radius:50%;border:2.5px solid var(--textOnAccent);border-right-color:transparent}
.icon{width:48px;height:48px;border-radius:50%;background:var(--surface);border:1px solid var(--border);display:flex;align-items:center;justify-content:center;flex:none}.icon.filled{background:var(--accent);color:var(--textOnAccent);border:0}
.textbtn{color:var(--accent);font-weight:600;font-size:14px;margin-left:6px}
.chip{display:inline-flex;align-items:center;gap:6px;height:40px;padding:0 16px;border-radius:${R.pill}px;background:var(--surface);border:2px solid var(--border);font-size:14px;font-weight:600}.chip.on{background:var(--accentSubtle);border-color:var(--accent);color:var(--accentHover)}.chip.dashed{border-style:dashed;border-color:var(--borderStrong);background:transparent}
.seg{display:flex;background:var(--surface2);border-radius:${R.pill}px;padding:4px;margin-top:14px}.seg span{flex:1;height:40px;display:flex;align-items:center;justify-content:center;gap:6px;border-radius:${R.pill}px;font-size:14px;font-weight:600;color:var(--textSecondary)}.seg .on{background:var(--segmentOn);color:var(--textPrimary);box-shadow:0 4px 12px -6px var(--overlay)}
.switch{width:48px;height:28px;border-radius:99px;background:var(--surface3);position:relative;flex:none}.switch i{position:absolute;left:3px;top:3px;width:22px;height:22px;border-radius:50%;background:var(--textSecondary)}.switch.on{background:var(--accent)}.switch.on i{left:23px;background:var(--textOnAccent)}
.badge{white-space:nowrap;padding:4px 9px;border-radius:99px;font-size:11px;font-weight:600}.badge.income{background:var(--incomeSubtle);color:var(--income)}.badge.warning{background:var(--warningSubtle);color:var(--warning)}.badge.expense{background:var(--expenseSubtle);color:var(--expense)}.badge.info{background:var(--infoSubtle);color:var(--info)}
.count{min-width:22px;height:20px;border-radius:99px;background:var(--expense);color:var(--surface);font-size:11px;font-weight:700;display:flex;align-items:center;justify-content:center}
.fwrap{margin-bottom:10px}.flabel{display:block;font-size:12.5px;font-weight:600;color:var(--textSecondary);margin:0 0 5px 4px}
.field{height:54px;border-radius:${R.field}px;background:var(--surface);border:2px solid var(--border);display:flex;align-items:center;justify-content:space-between;padding:0 16px;font-size:15px}.field em{font-style:normal;color:var(--textMuted)}.field.focus{border-color:var(--accent)}.field.bad{border-color:var(--expense)}.field u,.amount u{display:inline-block;width:2px;height:20px;background:var(--accent);vertical-align:middle;margin-left:2px}.err{display:block;color:var(--expense);font-size:13px;font-weight:600;margin:5px 0 0 4px}
.amount{text-align:center;font-size:56px;font-weight:700;letter-spacing:-2px;margin:10px 0}.amount i{font-style:normal;font-size:30px;color:var(--textMuted);margin-right:6px}.amount u{height:46px;width:3px}
.search{height:48px;border-radius:99px;background:var(--surface);border:1px solid var(--border);display:flex;align-items:center;gap:10px;padding:0 16px;color:var(--textMuted);font-size:14px}
.card{background:var(--surface);border:1px solid var(--border);border-radius:${R.card}px;padding:16px;margin-bottom:12px}
.list{padding:4px 16px}.row{display:flex;align-items:center;gap:12px;padding:11px 0}.row+.row{border-top:1px solid var(--divider)}.row .g b,.row .g small{display:block;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
.day{display:flex;justify-content:space-between;padding:2px 6px 8px;font-size:12.5px;font-weight:600;color:var(--textSecondary)}
.stat{flex:1}.stat .tile{margin-bottom:10px}.stat small{display:block}.stat b{font-size:19px;font-weight:700}
.bar{height:8px;border-radius:9px;background:var(--surface2);margin:8px 0 12px;overflow:hidden}.bar i{display:block;height:100%;border-radius:9px}
.ring{position:relative;width:72px;height:72px}.ring span{position:absolute;inset:0;display:flex;align-items:center;justify-content:center}
.legend{display:flex;align-items:center;gap:5px;font-size:12px;color:var(--textSecondary)}.legend i{width:9px;height:9px;border-radius:9px;margin-left:8px}
.cols{display:flex;justify-content:space-around;margin-top:12px}.cols>div{display:flex;flex-direction:column;align-items:center;gap:6px}.cols span{display:flex;align-items:flex-end;gap:5px;height:92px}.cols i{width:18px;border-radius:6px}
.logo{font-size:28px;font-weight:800;letter-spacing:-1.2px;color:var(--accent)}.logo i{font-style:normal;color:var(--accent)}
.phoneb{position:relative;height:164px;background:var(--surface2);border-radius:${R.card}px;margin-bottom:12px}
nav{position:absolute;left:12px;right:12px;bottom:12px;height:66px;border-radius:99px;background:var(--nav);border:1px solid var(--border);display:flex;padding:5px;box-shadow:0 16px 28px -18px var(--overlay)}nav a{flex:1;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:2px;border-radius:99px;color:var(--textSecondary);font-size:11px;font-weight:600}nav a.on{background:var(--accent);color:var(--textOnAccent)}
.addbtn{position:absolute;right:20px;bottom:90px;width:56px;height:56px;border-radius:20px;background:var(--accent);color:var(--textOnAccent);display:flex;align-items:center;justify-content:center;box-shadow:0 12px 22px -10px var(--accent)}.addbtn.lg{width:64px;height:64px;bottom:88px}
.scrim{background:var(--overlay);border-radius:${R.card}px;padding-top:40px;overflow:hidden;margin-bottom:12px}.scrim.center{padding:24px}
.sheet .icon{background:var(--sheetCard)}
.sheet{background:var(--sheet);box-shadow:0 -1px 0 var(--borderStrong);border-radius:${R.sheet}px ${R.sheet}px 0 0;padding:10px 20px 20px}.grab{width:40px;height:5px;border-radius:9px;background:var(--borderStrong);margin:0 auto 12px}
.tiles{display:grid;grid-template-columns:repeat(3,1fr);gap:10px;margin-top:12px}.tiles div{aspect-ratio:1;border-radius:22px;background:var(--sheetCard);border:1px solid var(--border);display:flex;flex-direction:column;align-items:center;justify-content:center;gap:8px}.tiles span{width:46px;height:46px;border-radius:16px;background:var(--accentSubtle);color:var(--accentHover);display:flex;align-items:center;justify-content:center}.tiles small{color:var(--textPrimary);font-weight:600}
.dialog{background:var(--surface);border-radius:${R.sheet}px;padding:22px;display:flex;flex-direction:column;gap:10px}.dialog p,.empty p{font-size:14px;color:var(--textSecondary);line-height:20px}
.menu{background:var(--surface);border:1px solid var(--borderStrong);border-radius:18px;padding:6px;width:200px;margin-bottom:12px;box-shadow:0 18px 30px -20px var(--overlay)}.menu span{display:flex;align-items:center;gap:12px;padding:11px 12px;font-size:14px;font-weight:600}.menu .red{color:var(--expense)}
.tip{display:inline-flex;gap:8px;align-items:center;background:var(--textPrimary);color:var(--bg);border-radius:14px;padding:10px 14px;font-size:13px;font-weight:600}
.banner{display:flex;gap:10px;border-radius:16px;padding:12px 16px;font-size:14px;font-weight:600;line-height:20px;margin-bottom:10px}.banner.warning{background:var(--warningSubtle);color:var(--warning)}.banner.expense{background:var(--expenseSubtle);color:var(--expense)}
.toast{width:fit-content;margin:6px auto 0;background:var(--surface3);border-radius:99px;padding:12px 22px;font-size:14px}
.empty{text-align:center;padding:24px 20px;display:flex;flex-direction:column;align-items:center;gap:12px}.empty>span{width:84px;height:84px;border-radius:26px;background:var(--accentSubtle);color:var(--accentHover);display:flex;align-items:center;justify-content:center}
.skel{background:var(--surface2);border-radius:${R.card}px;margin-bottom:10px}
`;

const pairs = checkContrast();
fs.mkdirSync(OUT, { recursive: true });
const work = fs.mkdtempSync(path.join(os.tmpdir(), "porcelain-"));
const SHEETS = [["1-foundations", "Foundations", "560px 520px 1fr", foundations, 920], ["2-components", "Components", "repeat(4,1fr)", components, 1590]];
for (const [slug, title, columns, make, height] of SHEETS) for (const mode of ["light", "dark"]) {
  const html = `<!doctype html><meta charset="utf-8"><link href="https://fonts.googleapis.com/css2?family=${T.font}:wght@400;500;600;700;800&display=block" rel="stylesheet"><style>:root{${vars(mode)}}${CSS}</style>
<header><h1>Porcelain: ${title}, ${mode}</h1><p>All ${pairs} colour pairs checked in light and dark pass the readability levels set for them.</p></header><div class="cols-wrap" style="grid-template-columns:${columns}">${make(mode).map((col) => `<div style="min-width:0">${col}</div>`).join("")}</div>`;
  const file = path.join(work, `${slug}-${mode}.html`), png = path.join(OUT, `${slug}-${mode}.png`);
  fs.writeFileSync(file, html);
  execFileSync(CHROME, ["--headless=new", "--disable-gpu", "--hide-scrollbars", "--force-device-scale-factor=2", `--window-size=1600,${height}`, "--virtual-time-budget=15000", `--screenshot=${png}`, pathToFileURL(file).href], { stdio: "ignore" });
  console.log("wrote", path.relative(process.cwd(), png));
}
fs.rmSync(work, { recursive: true, force: true });
