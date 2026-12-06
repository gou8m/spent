// Three directions for the Notifications screen, to choose from. Not built.
// Run from the repository root: node docs/design/porcelain/screens-notifications.js
// Only things the server already sends are shown: kind, title, one line of detail, read or not. There are no
// timestamps, so nothing is grouped by "today" or "yesterday"; groups come from the kind of alert.
const path = require("path");
const U = require("./lib");
const { ic, tile, backHeader, nav, label } = U;

const markAll = '<span class="pill">Mark all read</span>';
const head = (actions = markAll) => backHeader("Notifications", actions);
const screen = (body) => `<div class="pad col">${body}</div>`;

/* ---------- A: grouped by what needs doing ---------- */
const item = (icon, sw, title, text, extra = "") => `<div class="row">${tile(icon, sw, 42)}<div class="g"><b class="clip">${title}</b><small class="clip">${text}</small></div>${extra || '<u class="udot"></u>'}</div>`;
const group = (rows) => `<div class="card list">${rows.join("")}</div>`;
const grouped = screen(`${head()}
  ${label("Needs you")}${group([
    item("Handshake", "rose", "Arjun was due to pay you", "4 days late · ₹5,000"),
    item("CircleAlert", "amber", "Confirm Electricity", "Usually ₹2,140"),
  ])}
  ${label("Coming up")}${group([
    item("Calendar", "amber", "Broadband due Nov 30", "₹999 · Savings account"),
    item("Calculator", "amber", "Dining out is almost spent", "85% · ₹5,100 of ₹6,000"),
  ])}
  ${label("Good to know")}${group([
    item("Target", "emerald", "New phone is 92% funded", "₹46,000 of ₹50,000"),
    item("PartyPopper", "violet", "Welcome to Spent", "Budgets, goals and net worth in one place"),
  ])}`);

/* ---------- B: the most urgent one on top, with a way to act ---------- */
const row = (icon, sw, title, text) => `<div class="card flex" style="gap:12px;padding:13px 14px">${tile(icon, sw, 42)}<div class="g"><b class="clip">${title}</b><small class="clip">${text}</small></div>${ic("ChevronRight", 18)}</div>`;
const focus = screen(`${head()}
  <div class="hero"><small style="font-size:12px;font-weight:700;letter-spacing:.5px">OVERDUE</small>
    <div class="big" style="font-size:34px">₹5,000</div><div style="font-size:15px;font-weight:600">Arjun was due to pay you 4 days ago</div>
    <div class="flex" style="margin-top:16px"><span class="act main">Open loan</span><span class="act">Send reminder</span></div></div>
  ${label("5 more")}
  ${row("CircleAlert", "amber", "Confirm Electricity", "Usually ₹2,140")}
  ${row("Calendar", "amber", "Broadband due Nov 30", "₹999 · Savings account")}
  ${row("Calculator", "amber", "Dining out is almost spent", "85% of ₹6,000")}
  ${row("Target", "emerald", "New phone is 92% funded", "₹4,000 to go")}
  ${row("PartyPopper", "violet", "Welcome to Spent", "Budgets, goals and net worth in one place")}`);

/* ---------- C: filters and a compact list ---------- */
const chips = `<div class="chips">${[["All", 6, true], ["Money", 3], ["Budgets", 1], ["Goals", 1]].map(([n, c, on]) => `<span class="chip ${on ? "on" : ""}">${n} <em class="count">${c}</em></span>`).join("")}</div>`;
const line = (icon, sw, title, text, side, sideClass = "") => `<div class="row" style="min-height:62px">${tile(icon, sw, 38)}<div class="g"><b class="clip">${title}</b><small class="clip">${text}</small></div><div class="r"><b class="${sideClass}">${side}</b></div></div>`;
const compact = screen(`${head(`<span class="icon">${ic("CheckCheck", 20)}</span>`)}${chips}
  <div class="card list">
    ${line("Handshake", "rose", "Arjun", "Loan, 4 days late", "₹5,000", "neg")}
    ${line("CircleAlert", "amber", "Electricity", "Enter this month's amount", "Confirm", "link")}
    ${line("Calendar", "amber", "Broadband", "Due Nov 30", "₹999")}
    ${line("Calculator", "amber", "Dining out", "Budget almost spent", "85%")}
    ${line("Target", "emerald", "New phone", "Goal almost there", "92%", "pos")}
    ${line("PartyPopper", "violet", "Welcome to Spent", "Budgets, goals and net worth", "")}
  </div>`);

/* ---------- shared: nothing to show, and the push on the phone ---------- */
const caughtUp = screen(`${head("")}${U.empty("BellRing", "You're all caught up", "Bills, loans, budgets and goals will show here when they need you.", U.button("Alert settings", "secondary", "SlidersHorizontal"))}`);
const push = (title, text) => `<div class="push"><span class="app">S.</span><div class="g"><small>Spent · now</small><b>${title}</b><small>${text}</small></div></div>`;
const lock = `<div class="lock"><div class="time">8:00</div><div class="date">Sunday, 29 November</div>
  ${push("Bill due soon", "Open Spent to see it.")}${push("Loan reminder", "A repayment date is here or close.")}${push("Budget alert", "One of your budgets is nearly used up or over.")}</div>`;

const CSS = `
.clip{display:block;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
.udot{width:9px;height:9px;border-radius:9px;background:var(--accent);flex:none}
.act{height:40px;border-radius:99px;display:flex;align-items:center;padding:0 16px;font-size:14px;font-weight:600;border:1px solid #ffffff3d}
.act.main{background:#fff;border-color:#fff;color:#101320}
.chips .chip{height:36px;padding:0 11px;font-size:13px;gap:5px}.count{font-style:normal;font-size:11px;opacity:.65}
.lock{padding:46px 14px 0;text-align:center;display:flex;flex-direction:column;gap:10px}.time{font-size:68px;font-weight:700;letter-spacing:-3px;line-height:1}.date{font-size:15px;color:var(--textSecondary);margin-bottom:34px}
.push{display:flex;gap:12px;text-align:left;background:var(--surface);border:1px solid var(--border);border-radius:24px;padding:14px}
.app{width:36px;height:36px;border-radius:12px;background:var(--accent);color:var(--textOnAccent);display:flex;align-items:center;justify-content:center;font-weight:800;flex:none}
`;

U.render([
  ["161-directions", "Notifications: three directions", [["A. Grouped", grouped], ["B. Focus", focus], ["C. Compact", compact], ["All caught up", caughtUp]]],
  ["162-phone", "Notifications: on the phone and in the app", [["Lock screen, no amounts", lock], ["A. Grouped", grouped], ["B. Focus", focus], ["C. Compact", compact]]],
], path.join(__dirname, "images", "notifications"), CSS);
