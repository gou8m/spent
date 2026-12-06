// Phase 2 screens: Home, Transactions and Accounts, following the Android screen files.
// Run from the repository root: node docs/design/porcelain/screens-main.js
const path = require("path");
const U = require("./lib"), D = require("./sample-data");
const { ic, tile, money, iconBtn, backHeader, nav, fab, tabs, label, progress, empty, button, sheet, autoSheet } = U;
const A = D.accounts;

/* ---------- Home (HomeScreen.kt) ---------- */
const homeHead = (badge) => `<div class="head"><span class="logo">Spent<i>.</i></span><span class="icon">${ic("Bell", 21)}${badge ? `<span class="dot">${badge}</span>` : ""}</span>${iconBtn("Menu")}</div><div class="greet">Good evening, Alex</div>`;
const birthday = `<div class="banner accent">${ic("Cake", 21)}<span class="g">Add your date of birth</span>${ic("ChevronRight", 18)}</div>`;
const balance = (total, income, spent) => `<div class="hero"><small style="font-size:14px">Total Balance</small><div class="big">${money(total)}</div><div class="stats"><div><small>Income</small><b>${money(income, 2, true)}</b></div><div><small>Spent</small><b>-${money(spent)}</b></div></div></div>`;
function cashFlow(rows, max = 120000) {
  const H = 150;
  return `<div class="card"><div class="sb"><b style="font-size:16px">Cash flow</b><span class="legend"><i style="background:var(--accent)"></i>Income<i style="background:var(--warning)"></i>Expenses</span></div>
  <svg width="316" height="${H + 34}" style="display:block;margin-top:12px;font:11px Inter">${[0, 1, 2, 3, 4].map((i) => { const y = 8 + H - (H * i) / 4, v = (max * i) / 4; return `<line x1="46" x2="316" y1="${y}" y2="${y}" stroke="var(--divider)"/><text x="38" y="${y + 4}" text-anchor="end" fill="var(--textMuted)">₹${v >= 100000 ? v / 100000 + "L" : v >= 1000 ? v / 1000 + "K" : v}</text>`; }).join("")}
  ${rows.map(([m, a, b], i) => { const cx = 91 + i * 90; return `<rect x="${cx - 31}" y="${8 + H - (H * a) / max}" width="28" height="${(H * a) / max}" rx="5" fill="var(--accent)"/><rect x="${cx + 3}" y="${8 + H - (H * b) / max}" width="28" height="${(H * b) / max}" rx="5" fill="var(--warning)"/><text x="${cx}" y="${H + 28}" text-anchor="middle" fill="var(--textMuted)">${m}</text>`; }).join("")}</svg></div>`;
}

function txRow(t, showAfter = true) {
  const lead = t.type === "move" ? tile("ArrowLeftRight", "cyan") : tile(t.icon, t.sw);
  const sub = t.type === "move" ? `${A[t.acc].name} → ${A[t.to].name}` : `${t.cat} · ${A[t.acc].name}`;
  const amount = t.type === "in" ? money(t.amount, 2, true) : money(t.type === "out" ? -t.amount : t.amount);
  const flags = (t.upcoming ? `<span style="color:var(--warning)">${ic("Clock", 12, 2.4)}</span>` : "") + (t.loan ? `<span style="color:var(--accent)">${ic("Handshake", 12, 2.4)}</span>` : "");
  return `<div class="row">${lead}<div class="g"><div class="flex" style="gap:6px"><b class="cut">${t.title}</b>${flags}</div><small class="cut">${sub}</small></div><div class="r"><b class="${t.type === "in" ? "pos" : ""}">${amount}</b>${showAfter ? `<small>${money(t.after)}</small>` : ""}</div></div>`;
}
const txList = (rows, after) => `<div class="card list">${rows.map((t) => txRow(t, after)).join("")}</div>`;

const goalsRow = `<div class="flex" style="overflow:hidden;margin-right:-20px">${D.goals.map(([n, i], k) => `<div class="card goal"><span style="color:var(--${["info", "accent", "textPrimary"][k]})">${ic(i, 24)}</span><b class="cut">${n}</b></div>`).join("")}</div>`;
const miniEmpty = (icon, title, text) => `<div class="empty mini"><span>${ic(icon, 28, 1.7)}</span><b>${title}</b><p style="font-size:13px">${text}</p></div>`;
const cardHead = (t, a) => `<div class="sb"><b style="font-size:16px">${t}</b><span class="link">${a}</span></div>`;
const upcomingCard = (list) => `<div class="card">${cardHead("Upcoming bills", "Manage")}${list.length ? list.map((u) => `<div class="row" style="min-height:56px;padding:8px 0">${tile(u.icon, u.sw, 40)}<div class="g"><b class="cut">${u.title}</b><small>${u.date}</small></div><b>${money(u.amount)}</b></div>`).join("") : miniEmpty("Calendar", "Nothing upcoming", "Scheduled bills and income will show up here.")}</div>`;
const budgetsCard = (list) => `<div class="card col" style="gap:13px">${cardHead("Budgets", "View all")}${list.length ? list.map(([n, s, l]) => `<div><div class="sb" style="margin-bottom:6px"><b style="font-size:14px">${n}</b><small>${money(s, 0)} of ${money(l, 0)}</small></div>${progress((s / l) * 100, s > l ? "expense" : "accent")}</div>`).join("") : miniEmpty("Calculator", "No budgets yet", "Set a spending limit for a category to see your progress here.")}</div>`;
const checklist = `<div class="card col" style="gap:9px"><div class="sb"><h3 style="font-size:17px">Get started</h3><span class="link">1 of 4 done</span></div>${progress(25)}
  <div class="check done"><span>${ic("Check", 16, 3)}</span><b class="g">Create your account</b></div>
  ${[["Add an account", "Bank, cash or card"], ["Add your first transaction", "Takes about 10 seconds"], ["Set a monthly budget", "See what is left to spend"]].map(([n, s]) => `<div class="check"><span></span><div class="g"><b style="font-size:14px">${n}</b><small>${s}</small></div>${ic("ChevronRight", 18)}</div>`).join("")}
  <small style="font-weight:600">Hide this</small></div>`;

const home1 = `<div class="pad col">${homeHead(3)}${birthday}${balance(D.assets, D.month.income, D.month.spent)}${cashFlow(D.trend)}</div>${fab(true)}${nav("Home")}`;
const home2 = `<div class="pad col"><div class="sectitle"><h3>Recent Transactions</h3><span class="link">See all</span></div>${txList(D.transactions.slice(0, 6), false)}<div class="sectitle"><h3>Quick Goals</h3></div>${goalsRow}</div>${fab(true)}${nav("Home")}`;
const home3 = `<div class="pad col">${upcomingCard(D.upcoming)}${budgetsCard(D.budgets)}</div>${nav("Home")}`;
const homeNew = `<div class="pad col">${homeHead(1)}${checklist}${balance(0, 0, 0)}</div>${fab(true)}${nav("Home")}`;
const homeNew2 = `<div class="pad col"><div class="sectitle"><h3>Recent Transactions</h3></div>${empty("Receipt", "No transactions yet", "Add your first expense or income and it will show up here.").replace('class="empty"', 'class="empty" style="padding:8px 20px"')}<div class="sectitle"><h3>Quick Goals</h3></div><div class="dashed">${ic("Plus", 20)} Create your first goal</div>${upcomingCard([])}</div>${fab(true)}${nav("Home")}`;
const homeLoading = `<div class="pad col">${homeHead(0)}<div class="skel" style="height:172px"></div><div class="skel" style="height:250px"></div><div class="skel" style="height:78px"></div><div class="skel" style="height:78px"></div></div>${fab(true)}${nav("Home")}`;
const menu = `<div class="pad col">${homeHead(3)}${birthday}${balance(D.assets, D.month.income, D.month.spent)}</div>${nav("Home")}` + autoSheet("Menu", `<div class="tiles">${[["Calculator", "Budgets"], ["CalendarDays", "Calendar"], ["Tags", "Categories"], ["Target", "Goals"], ["Repeat", "Recurring"], ["FileText", "Reports"]].map(([i, n]) => `<div><span>${ic(i, 23)}</span>${n}</div>`).join("")}</div>`).replace('class="sheetbody"', 'class="sheetbody" style="padding-bottom:36px"');

/* ---------- Notifications (BackupAndMore.kt, texts from the server) ---------- */
const noti = (icon, sw, title, text, rose) => `<div class="noti ${rose ? "rose" : ""}">${tile(icon, sw)}<div class="g"><b>${title}</b><small>${text}</small></div><u></u></div>`;
const notifications = `<div class="pad col">${backHeader("Notifications", '<span class="pill">Mark all read</span>')}
  ${noti("PartyPopper", "violet", "Welcome to Spent", "Track transactions, set budgets, and see your net worth all in one place.")}
  ${noti("Calendar", "amber", "Broadband due Nov 30", "₹999.00 · Savings account")}
  ${noti("Handshake", "rose", "Arjun was due to return your money", "Overdue by 4 days · ₹5,000.00", true)}</div>`;
const notificationsEmpty = `<div class="pad col">${backHeader("Notifications")}<p style="text-align:center;color:var(--textSecondary);font-size:14px;padding:40px 12px">You're all caught up.</p></div>`;

/* ---------- Transactions (TransactionsScreen.kt) ---------- */
const txHead = (count = 0, search = "") => `${backHeader("Transactions")}${tabs(["Timeline", "People", "Groups"], "Timeline")}
  <div class="flex" style="gap:12px"><div class="search g">${ic("Search", 18)} ${search ? `<span style="color:var(--textPrimary);font-weight:600">${search}</span>` : "Search merchants, notes, amount"}</div><span class="icon">${ic("SlidersHorizontal", 21)}${count ? `<span class="dot">${count}</span>` : ""}</span></div>`;
const kinds = (on) => tabs(["All", "Expenses", "Income", "Transfers"], on);
const dayNet = (rows) => { const s = rows.filter((t) => t.type !== "move"); if (!s.length) return ""; const v = s.reduce((n, t) => n + (t.type === "out" ? -t.amount : t.amount), 0); return money(v, 2, v > 0); };
const days = (rows) => [...new Set(rows.map((t) => t.day))].map((d) => { const list = rows.filter((t) => t.day === d); return `<div class="day"><span>${d}</span><span>${dayNet(list)}</span></div>${txList(list, true)}`; }).join("");
const upcomingBar = (open) => {
  const rows = D.upcoming.slice(0, 2).map((u) => ({ title: u.title, cat: u.cat, icon: u.icon, sw: u.sw, acc: u.acc, type: "out", amount: u.amount, upcoming: true }));
  return `<div class="card" style="padding:0"><div class="sb" style="padding:14px 16px"><div class="flex" style="gap:8px"><span style="color:var(--warning)">${ic("Clock", 16, 2.2)}</span><b style="font-size:14px">Upcoming (2)</b></div>${ic(open ? "ChevronUp" : "ChevronDown", 17)}</div>${open ? `<div style="border-top:1px solid var(--divider);padding:0 16px">${rows.map((t) => txRow(t, false)).join("")}</div>` : ""}</div>`;
};
const timeline = `<div class="pad col">${txHead()}${kinds("All")}${upcomingBar(false)}${days(D.transactions)}</div>${fab(false)}${nav("Transactions")}`;
const filtered = `<div class="pad col">${txHead(1)}${kinds("Expenses")}<span class="link" style="margin-left:4px">Clear filters</span>${upcomingBar(true)}${days(D.transactions.filter((t) => t.type === "out" && t.acc === "savings"))}</div>${fab(false)}${nav("Transactions")}`;
const chipSet = (items, on) => `<div class="chips">${items.map((x) => `<span class="chip ${x === on ? "on" : ""}">${x}</span>`).join("")}</div>`;
const select = (t) => `<div class="field"><em>${t}</em>${ic("ChevronDown", 18)}</div>`;
const filterSheet = `<div class="pad col">${txHead()}${kinds("All")}</div>` + sheet("Filters",
  `<div><div class="flabel">Date</div>${chipSet(["This month", "Last 30 days", "Last month", "Custom"], "This month")}</div>
   <div><div class="flabel">Account</div>${chipSet(["Savings account", "Emergency Fund", "Cash", "Credit card"], "")}</div>
   <div><div class="flabel">Category</div>${select("All categories")}</div>
   <div><div class="flabel">Tag</div>${select("All tags")}</div>
   <div><div class="flabel">Amount</div><div class="flex"><div class="field g"><em>Min</em></div><span style="width:12px;height:2px;background:var(--borderStrong)"></span><div class="field g"><em>Max</em></div></div></div>`,
  `<span class="link" style="padding:0 8px">Clear</span><div class="btn primary grow">Show 8 results</div>`, 90);
const offline = `<div class="pad col">${backHeader("Transactions")}${tabs(["Timeline", "People", "Groups"], "Timeline")}
  <div class="banner warning">1 waiting to send. They go as soon as you are online.</div>
  <div class="banner expense">Could not send one: Please select a category. Tap to remove it.</div>
  <div class="flex" style="gap:12px"><div class="search g">${ic("Search", 18)} Search merchants, notes, amount</div>${iconBtn("SlidersHorizontal")}</div>${kinds("All")}${days(D.transactions.slice(0, 3))}</div>${fab(false)}${nav("Transactions")}`;
const noMatch = `<div class="pad col">${txHead(0, "flight")}${kinds("All")}<span class="link" style="margin-left:4px">Clear filters</span>${empty("Receipt", "No matching transactions", "Try adjusting or clearing your filters.")}</div>${fab(false)}${nav("Transactions")}`;
const loadError = `<div class="pad col">${txHead()}${kinds("All")}${empty("CircleAlert", "Couldn't load", "No connection. Check your internet and try again.")}</div>${fab(false)}${nav("Transactions")}`;

/* ---------- Accounts (AccountsScreen.kt) ---------- */
const accHead = (actions) => backHeader("Accounts", actions);
const accActions = iconBtn("ArrowUpDown") + iconBtn("Plus", true);
function accCard(a, opts = {}) {
  const pct = a.limit ? Math.round((-a.balance / a.limit) * 100) : 0;
  const right = opts.reorder ? `<div style="display:flex;flex-direction:column;gap:6px;color:var(--textSecondary)"><span style="opacity:${opts.reorder.first ? 0.3 : 1}">${ic("ChevronUp", 18)}</span><span style="opacity:${opts.reorder.last ? 0.3 : 1}">${ic("ChevronDown", 18)}</span></div>` : `<b style="font-size:17px">${money(a.balance)}</b>`;
  return `<div class="card" style="padding:13px 16px;${opts.dim ? "opacity:.6" : ""}"><div class="flex" style="gap:13px">${tile(a.icon, a.sw, 48)}<div class="g"><b class="cut" style="display:block">${a.name}</b><small>${a.kind}${opts.dim ? " · Archived" : ""}</small></div>${right}</div>
  ${a.held && !opts.reorder ? `<small style="margin:6px 0 0 61px;color:var(--accentHover);font-weight:600">${money(a.held)} set aside for goals</small>` : ""}
  ${a.limit && !opts.reorder ? `<div style="margin-top:11px">${progress(pct, pct >= 90 ? "expense" : "accent")}<small style="margin-top:6px;font-weight:600">${pct}% of ${money(a.limit)} limit used</small></div>` : ""}</div>`;
}
const netHero = (note = "") => `<div class="hero"><small style="font-size:14px">Net worth</small><div class="big">${money(D.net)}</div><div class="stats"><div><small>Assets</small><b>${money(D.assets)}</b></div><div><small>Owed</small><b>${money(D.owed)}</b></div></div>${note ? `<small style="margin-top:12px">${note}</small>` : ""}</div>`;
const netCard = netHero();
const loansCard = `<div class="card"><div class="flex" style="gap:12px">${tile("Handshake", "blue", 44)}<div class="g"><b>Loans</b><small>${D.loans.open} open · ${D.loans.closed} closed</small></div>${ic("ChevronRight", 18)}</div><div style="display:flex;border-top:1px solid var(--divider);margin-top:13px;padding-top:12px"><div class="g"><small>You are owed</small><b class="pos" style="font-size:18px">${money(D.loans.owedToYou, 0)}</b></div><div class="g"><small>You owe</small><b class="neg" style="font-size:18px">${money(D.loans.youOwe, 0)}</b></div></div></div>`;
const accounts = `<div class="pad col" style="gap:10px">${accHead(accActions)}${netCard}${label("Cash &amp; bank")}${accCard(A.savings)}${accCard(A.emergency)}${accCard(A.cash)}${label("Credit")}${accCard(A.card)}</div>${nav("Accounts")}`;
const old = { name: "Old wallet", kind: "Wallet", icon: "Wallet", sw: "slate", balance: 0 };
const accountsBottom = `<div class="pad col" style="gap:10px">${label("Credit")}${accCard(A.card)}${label("Loans")}${loansCard}<span class="link" style="padding:8px 4px;font-size:14px">Hide archived</span>${accCard(old, { dim: true })}</div>${nav("Accounts")}`;
const reorder = `<div class="pad col" style="gap:10px">${accHead(`<span class="btn primary" style="height:44px">${ic("Check", 18, 2.4)} Done</span>`)}${[A.savings, A.emergency, A.cash, A.card].map((a, i) => accCard(a, { reorder: { first: i === 0, last: i === 3 } })).join("")}</div>${nav("Accounts")}`;
const noAccounts = `<div class="pad col">${accHead(iconBtn("Plus", true))}${empty("Wallet", "No accounts yet", "Add your bank account with today's balance, a credit card, or cash in hand.", button("Add an account", "primary", "Plus"))}</div>${nav("Accounts")}`;

/* ---------- Account sheets (AccountSheets.kt) ---------- */
const TYPES = [["Landmark", "Bank"], ["Banknote", "Cash"], ["CreditCard", "Credit card"], ["Wallet", "Wallet"], ["Smartphone", "UPI"], ["Gem", "Emergency Fund"], ["TrendingUp", "Investment"], ["CircleDollarSign", "Other"]];
const typeChips = (on) => `<div><div class="flabel">Type</div><div class="chips">${TYPES.map(([i, n]) => `<span class="chip ${n === on ? "on" : ""}">${ic(i, 15)}${n}</span>`).join("")}</div></div>`;
const nameRow = (icon, sw, value, placeholder) => `<div class="flex" style="gap:16px;align-items:flex-end">${tile(icon, sw, 52)}<div class="g"><div class="flabel">Account name</div><div class="field">${value ? value : `<em>${placeholder}</em>`}</div></div></div>`;
const SW = Object.keys(U.T.swatches.light);
const picker = `<div class="picker"><div class="flabel">Color</div><div class="chips" style="gap:7px">${SW.map((n) => `<span class="sw ${n === "blue" ? "on" : ""}" style="background:var(--sw-${n}-bg)"><i style="background:var(--sw-${n}-fg)"></i></span>`).join("")}</div><div class="flabel">Icon</div><div class="chips">${["Landmark", "Building", "Banknote", "Wallet", "CreditCard", "Receipt", "Calculator", "Coins"].map((i) => `<span class="ipick ${i === "Landmark" ? "on" : ""}" ${i === "Landmark" ? 'style="background:var(--sw-blue-bg);color:var(--sw-blue-fg)"' : ""}>${ic(i, 21)}</span>`).join("")}</div></div>`;
const fieldBlock = (name, value) => `<div class="g"><div class="flabel">${name}</div><div class="field">${value}</div></div>`;
const currency = fieldBlock("Currency", `INR ${ic("ChevronDown", 18)}`);
const amount = (name, v) => fieldBlock(name, v ? `<span><span style="color:var(--textMuted);margin-right:6px">₹</span>${v}</span>` : `<span><span style="color:var(--textMuted);margin-right:6px">₹</span><em>0</em></span>`);
const behind = `<div class="pad col">${accHead(accActions)}${netCard}</div>`;
const addBank = behind + sheet("Add account", `${nameRow("Landmark", "blue", "", "e.g. Chase Checking")}${picker}${typeChips("Bank")}`, `<div class="btn primary grow">Add account</div>`, 48);
const addBankMore = behind + sheet("Add account", `${typeChips("Bank")}<div><div class="flabel">Bank account kind</div><div class="seg"><span class="on">Savings</span><span>Current</span></div></div>${currency}${amount("Starting balance", "")}`, `<div class="btn primary grow">Add account</div>`, 48);
const addCard = behind + sheet("Add account", `${nameRow("CreditCard", "rose", "Credit card", "")}${typeChips("Credit card")}${currency}<div class="flex" style="gap:12px">${amount("Credit limit", "50,000")}${amount("Already used", "13,669")}</div>`, `<div class="btn primary grow">Add account</div>`, 120);
const toggle = (t, s, on) => `<div class="card flex" style="gap:12px;padding:12px 16px"><div class="g"><b style="font-size:14px">${t}</b><small>${s}</small></div><span class="switch ${on ? "on" : ""}"><i></i></span></div>`;
const editFund = behind + sheet("Edit account", `${currency}${amount("Starting balance", "30,000")}${toggle("Use for daily expenses?", "Off keeps it out of the account list when you're logging an expense.", false)}${toggle("This is my Emergency Fund", "Recurring rules categorized “Emergency Fund” send money here automatically. Only one account can hold this.", true)}${button("Discard", "secondary")}`, `<div class="btn primary grow">Save changes</div>`, 48);

const accountTitle = (a) => `<div class="flex" style="gap:12px">${tile(a.icon, a.sw, 48)}<h3 style="font-size:18px">${a.name}</h3></div>`;
const quick = `<div class="flex">${[["ArrowLeftRight", "Transfer"], ["Plus", "Add income"], ["Pencil", "Edit"]].map(([i, n]) => `<div class="card quick">${ic(i, 22)}<b>${n}</b></div>`).join("")}</div>`;
const activity = (rows) => `<div class="sb" style="margin-bottom:-6px"><h3 style="font-size:17px">Activity</h3><span class="link">See all</span></div>${txList(rows, true)}`;
const archive = `<div class="btn secondary grow">${ic("Archive", 18)} Archive</div><div class="btn danger" style="width:60px">${ic("Trash2", 19)}</div>`;
const spark = `<svg width="302" height="64" style="display:block;margin-top:8px"><path d="M0 52 L40 55 L75 18 L120 22 L165 30 L205 28 L250 36 L302 40" fill="none" stroke="var(--chartOnHero)" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"/></svg>`;
const bankHero = `<div class="hero"><small style="font-size:14px">Savings account</small><div class="big">${money(A.savings.balance)}</div>${spark}<div class="sb" style="margin-top:8px"><small>30 days ago</small><small>+₹21,400.00 this month</small></div></div>`;
const savingsRows = D.transactions.filter((t) => t.acc === "savings").slice(0, 3);
const detail = behind + sheet("Account details", `${accountTitle(A.savings)}${bankHero}${quick}${activity(savingsRows)}`, archive, 48);
const used = -A.card.balance, usedPct = Math.round((used / A.card.limit) * 100);
const cardDetail = behind + sheet("Account details", `${accountTitle(A.card)}<div class="card"><div class="flabel" style="margin:0">Credit limit</div><div style="font-size:26px;font-weight:700;letter-spacing:-.8px;margin-top:2px">${money(A.card.limit)}</div><div class="sb" style="margin:10px 0 6px"><small>${money(used)} used</small><small>${usedPct}%</small></div>${progress(usedPct)}<small style="margin-top:6px">${money(A.card.limit - used)} available</small></div>${quick}${activity(D.transactions.filter((t) => t.acc === "card"))}`, archive, 48);
const confirmDelete = detail + `<div class="scrim" style="z-index:7"></div><div class="modal"><h3 style="font-size:21px">Delete this account?</h3><p>Accounts with transactions are archived instead.</p><div class="flex">${button("Cancel", "secondary")}${button("Delete", "danger")}</div></div>`;

/* ---------- remaining states ---------- */
const dateField = (t) => `<div class="field g" style="justify-content:flex-start">${ic("Calendar", 18)}${t}</div>`;
const filterCustom = `<div class="pad col">${txHead()}${kinds("All")}</div>` + sheet("Filters",
  `<div><div class="flabel">Date</div>${chipSet(["This month", "Last 30 days", "Last month", "Custom"], "Custom")}<div class="flex" style="gap:12px;margin-top:12px">${dateField("Nov 1, 2026")}${dateField("Today")}</div></div>
   <div><div class="flabel">Account</div>${chipSet(["Savings account", "Emergency Fund", "Cash", "Credit card"], "Cash")}</div>
   <div><div class="flabel">Category</div>${select("All categories")}</div>
   <div><div class="flabel">Tag</div>${select("All tags")}</div>
   <div><div class="flabel">Amount</div><div class="flex"><div class="field g">100</div><span style="width:12px;height:2px;background:var(--borderStrong)"></span><div class="field g">500</div></div></div>`,
  `<span class="link" style="padding:0 8px">Clear</span><div class="btn primary grow">Show 1 results</div>`, 90);
const usd = `<div class="card" style="padding:13px 16px"><div class="flex" style="gap:13px">${tile("Landmark", "indigo", 48)}<div class="g"><b>Travel dollars</b><small>Savings account</small></div><b style="font-size:17px">$420.00</b></div></div>`;
const otherCurrency = `<div class="pad col" style="gap:10px">${accHead(accActions)}${netHero("Other-currency accounts are not included above.")}${label("Cash &amp; bank")}${accCard(A.savings)}${usd}${accCard(A.cash)}</div>${nav("Accounts")}`;
const archivedDetail = behind + sheet("Account details", `${accountTitle(old)}<div class="hero"><small style="font-size:14px">Old wallet</small><div class="big">${money(0)}</div><div style="height:64px"></div></div>${quick}<div class="sb" style="margin-bottom:-6px"><h3 style="font-size:17px">Activity</h3><span class="link">See all</span></div><p style="text-align:center;color:var(--textSecondary);font-size:14px;padding:16px">No activity yet.</p>`, `<div class="btn secondary grow">${ic("ArchiveRestore", 18)} Unarchive</div><div class="btn danger" style="width:60px">${ic("Trash2", 19)}</div>`, 48);
const nameError = behind + sheet("Add account", `<div>${nameRow("Landmark", "blue", "", "e.g. Chase Checking").replace('class="field"', 'class="field" style="border-color:var(--expense)"')}<div style="color:var(--expense);font-size:13px;font-weight:600;margin:6px 0 0 72px">Name is required</div></div>${typeChips("Bank")}<div><div class="flabel">Bank account kind</div><div class="seg"><span class="on">Savings</span><span>Current</span></div></div>`, `<div class="btn primary grow">Add account</div>`, 48);
const skel = (n, h) => Array.from({ length: n }, () => `<div class="skel" style="height:${h}px"></div>`).join("");
const txLoading = `<div class="pad col">${txHead()}${kinds("All")}${skel(5, 78)}</div>${fab(false)}${nav("Transactions")}`;
const accLoading = `<div class="pad col">${accHead(iconBtn("Plus", true))}${skel(4, 84)}</div>${nav("Accounts")}`;

/* ---------- boards ---------- */
U.render([
  ["01-home", "Home", [["Home", home1], ["Home, scrolled", home2], ["Home, bottom", home3], ["Menu", menu]]],
  ["02-home-states", "Home states and notifications", [["New user", homeNew], ["New user, scrolled", homeNew2], ["Loading", homeLoading], ["Notifications", notifications]]],
  ["03-transactions", "Transactions", [["Timeline", timeline], ["Filtered, upcoming open", filtered], ["Filters", filterSheet], ["Waiting and failed to send", offline]]],
  ["04-states-accounts", "Empty states and Accounts", [["No match", noMatch], ["Could not load", loadError], ["No notifications", notificationsEmpty], ["Accounts", accounts]]],
  ["05-accounts", "Accounts and the account form", [["Loans and archived", accountsBottom], ["Reorder", reorder], ["No accounts", noAccounts], ["Add account", addBank]]],
  ["06-account-form", "Account form", [["Add account, scrolled", addBankMore], ["Credit card", addCard], ["Edit Emergency Fund, scrolled", editFund], ["Account details", detail]]],
  ["07-account-details", "Account details", [["Credit card details", cardDetail], ["Delete account", confirmDelete]]],
  ["08-more-states", "More states", [["Custom filter", filterCustom], ["Another currency", otherCurrency], ["Archived, no activity", archivedDetail], ["Missing name", nameError]]],
  ["09-loading", "Loading", [["Transactions loading", txLoading], ["Accounts loading", accLoading]]],
], path.join(__dirname, "images", "main"));
