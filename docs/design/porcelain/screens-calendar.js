// Calendar redesign: three calmer layouts to choose from. Images only, nothing is built.
// Run from the repository root: node docs/design/porcelain/screens-calendar.js
// Same information as today's screen (month, totals, filters, spending per day, bills and other dates, coming up).
const path = require("path");
const assert = require("assert");
const U = require("./lib");
const { ic, tile, money, iconBtn, backHeader, autoSheet } = U;

// November 2026 (the 1st is a Sunday). "Today" is the 29th, as in the other boards.
const SPENT = { 1: 640, 3: 1250, 5: 22000, 6: 2480, 8: 960, 10: 4140, 12: 3300, 13: 780, 14: 5200, 16: 1899, 17: 11200, 19: 649, 20: 2140, 21: 7600, 22: 1100, 24: 1899, 25: 2000, 27: 2140, 28: 6964, 29: 820 };
assert.strictEqual(Object.values(SPENT).reduce((a, b) => a + b, 0), 79161);
const INCOME = [2, 26];
const DUE = { 30: "amber" }; // bill tomorrow
const LOAN = [23];
const HOLIDAY = [8, 24];
const MAX = 22000;
const short = (v) => (v >= 1000 ? `${+(v / 1000).toFixed(1)}k` : `${v}`);
const DOW = ["S", "M", "T", "W", "T", "F", "S"];
const dots = (d) => [INCOME.includes(d) && "income", DUE[d] && "warning", LOAN.includes(d) && "info", HOLIDAY.includes(d) && "sw-pink-fg"].filter(Boolean).map((c) => `<i style="background:var(--${c})"></i>`).join("");
const week = `<div class="dow">${DOW.map((d) => `<span>${d}</span>`).join("")}</div>`;
const grid = (cell, from = 1, to = 30) => `<div class="grid">${Array.from({ length: to - from + 1 }, (_, k) => cell(from + k)).join("")}</div>`;
const monthHead = (right = `<span class="icon">${ic("SlidersHorizontal", 20)}</span>`) => backHeader(`<span class="flex" style="gap:6px">November ${ic("ChevronDown", 18)}</span>`, right);

const line = (icon, sw, title, sub, amount, cls = "") => `<div class="row" style="min-height:58px">${tile(icon, sw, 38)}<div class="g"><b class="cut">${title}</b><small class="cut">${sub}</small></div><b class="${cls}">${amount}</b></div>`;
const todayRows = [line("Coffee", "orange", "Chai Point", "Dining out · Cash", money(-180, 0)), line("ShoppingCart", "emerald", "BigBasket", "Groceries · Savings", money(-640, 0))];

/* ---------- A. airy month, the chosen day listed underneath ---------- */
const dotCell = (sel) => (d) => `<div class="c ${d === sel ? "sel" : ""} ${d === 29 && d !== sel ? "now" : ""}"><b>${d}</b><span class="dots">${dots(d)}</span><small>${SPENT[d] ? short(SPENT[d]) : ""}</small></div>`;
const sums = `<div class="sums"><div><small>Spent</small><b>${money(79161, 0)}</b></div><div><small>Money in</small><b class="pos">${money(115000, 0, true)}</b></div><div><small>Net</small><b>${money(35839, 0, true)}</b></div></div>`;
const airy = `<div class="pad col">${monthHead()}${sums}<div class="card cal">${week}${grid(dotCell(29))}</div>
  <div class="sectitle"><h3>Today, Nov 29</h3><b>${money(-820, 0)}</b></div><div class="card list">${todayRows.join("")}</div></div>`;

/* ---------- B. heat map: colour says how much, no numbers in the boxes ---------- */
const heat = (d) => { const v = SPENT[d] || 0; const p = v ? Math.round(16 + (v / MAX) * 70) : 0; return `<div class="h ${d === 29 ? "now" : ""}" style="${v ? `background:color-mix(in srgb,var(--accent) ${p}%,var(--surface2));${p > 48 ? "color:var(--textOnAccent)" : ""}` : ""}"><b>${d}</b><span class="dots">${dots(d)}</span></div>`; };
const heatMap = `<div class="pad col">${monthHead()}
  <div class="hero"><small style="font-size:13px">Spent in November</small><div class="big">${money(79161, 0)}</div><div class="stats"><div><small>A day</small><b>${money(2730, 0)}</b></div><div><small>Biggest, Nov 5</small><b>${money(22000, 0)}</b></div><div><small>No-spend days</small><b>9</b></div></div></div>
  <div class="card cal">${week}${grid(heat)}<div class="key"><span>Less</span>${[16, 34, 54, 80].map((p) => `<i style="background:color-mix(in srgb,var(--accent) ${p}%,var(--surface2))"></i>`).join("")}<span>More</span></div></div>
  <div class="card flex" style="gap:12px;padding:13px 16px">${tile("Calendar", "amber", 38)}<div class="g"><b>Next: Broadband</b><small>Tomorrow · ${money(999, 0)}</small></div>${ic("ChevronRight", 18)}</div></div>`;

/* ---------- C. one week at a time with a timeline; the month opens on demand ---------- */
const strip = `<div class="strip">${[22, 23, 24, 25, 26, 27, 28, 29].slice(1).map((d, k) => `<div class="${d === 29 ? "sel" : ""}"><small>${["M", "T", "W", "T", "F", "S", "S"][k]}</small><b>${d}</b><span class="dots">${dots(d)}</span></div>`).join("")}</div>`;
const when = (label, total, rows) => `<div class="day"><span>${label}</span><span>${total}</span></div><div class="card list">${rows.join("")}</div>`;
const timeline = `<div class="pad col">${monthHead(`<span class="icon">${ic("CalendarDays", 20)}</span><span class="icon">${ic("SlidersHorizontal", 20)}</span>`)}${strip}
  ${when("TOMORROW, NOV 30", "", [line("Wifi", "amber", "Broadband", "Bill due · Savings", money(999, 0))])}
  ${when("TODAY", money(-820, 0), todayRows)}
  ${when("YESTERDAY", money(-6964, 0), [line("ShoppingBag", "pink", "Myntra", "Shopping · Card", money(-4824, 0)), line("Zap", "amber", "Electricity", "Utilities · Savings", money(-2140, 0))])}</div>`;

/* ---------- shared: the filters behind one button, and a tapped day ---------- */
const filters = airy + autoSheet("Show", `<div class="seg"><span class="on">All</span><span>Spent</span><span>Income</span><span>Bills</span></div><div><div class="flabel">Account</div><div class="field">All accounts ${ic("ChevronDown", 18)}</div></div>
  <div><div class="flabel">Dots mean</div><div class="chips">${[["income", "Income"], ["warning", "Bill due"], ["info", "Loan due"], ["sw-violet-fg", "Goal date"], ["sw-teal-fg", "Budget ends"], ["sw-pink-fg", "Holiday"]].map(([c, n]) => `<span class="chip" style="height:34px;font-size:13px"><i class="k" style="background:var(--${c})"></i>${n}</span>`).join("")}</div></div>`);

const CSS = `
.sums{display:flex;background:var(--surface);border:1px solid var(--border);border-radius:22px;padding:12px 0}.sums>div{flex:1;text-align:center}.sums>div+div{border-left:1px solid var(--divider)}.sums b{display:block;font-size:16px;margin-top:2px}
.cal{padding:12px 8px}.dow,.grid{display:grid;grid-template-columns:repeat(7,1fr)}.dow span{text-align:center;font-size:11px;font-weight:700;color:var(--textMuted);padding-bottom:6px}
.c{height:48px;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:2px;border-radius:16px}.c b{font-size:14px;font-weight:600;line-height:14px}.c small{font-size:9.5px;line-height:11px;height:11px}.c.sel{background:var(--accent);color:var(--textOnAccent)}.c.sel small{color:var(--textOnAccent)}.c.now{box-shadow:0 0 0 2px var(--accent) inset}
.dots{display:flex;gap:2px;height:5px;justify-content:center}.dots i{width:5px;height:5px;border-radius:9px}
.cal .grid{row-gap:2px}.h{aspect-ratio:1;margin:2px;border-radius:12px;background:var(--surface2);display:flex;flex-direction:column;align-items:center;justify-content:center;gap:2px}.h b{font-size:12.5px;font-weight:600}.h.now{box-shadow:0 0 0 2px var(--textPrimary) inset}
.key{display:flex;justify-content:flex-end;align-items:center;gap:5px;padding:8px 8px 0;font-size:11px;color:var(--textMuted)}.key i{width:14px;height:14px;border-radius:5px}
.strip{display:grid;grid-template-columns:repeat(7,1fr);gap:6px}.strip>div{height:70px;border-radius:22px;background:var(--surface);border:1px solid var(--border);display:flex;flex-direction:column;align-items:center;justify-content:center;gap:3px}.strip small{font-size:11px}.strip .sel{background:var(--accent);color:var(--textOnAccent);border-color:var(--accent)}.strip .sel small{color:var(--textOnAccent)}
.k{width:8px;height:8px;border-radius:9px}
`;

U.render([
  ["171-calendar", "Calendar: three calmer layouts", [["A. Airy month", airy], ["B. Heat map", heatMap], ["C. Week and timeline", timeline], ["Filters, behind one button", filters]]],
], path.join(__dirname, "images", "calendar"), CSS);
