// Phase 4 screens: Budgets, Goals, Recurring, Calendar, Reports and Categories, following the Android screen files.
// Pages opened from the Menu have no bottom bar. Popups take the height of their content.
// Run from the repository root: node docs/design/porcelain/screens-plan.js
const path = require("path"), assert = require("assert");
const U = require("./lib"), D = require("./sample-data");
const { ic, tile, money, iconBtn, backHeader, label, progress, empty, button, sheet, autoSheet } = U;
const A = D.accounts;
const sum = (a) => a.reduce((s, x) => s + x, 0);

/* ---------- data and checks ---------- */
const BUD = D.budgets.map(([name, spent, limit], i) => ({ name, spent, limit, icon: ["ShoppingCart", "UtensilsCrossed", "CarFront", "ShoppingBag", "Clapperboard"][i], sw: ["emerald", "orange", "cyan", "pink", "violet"][i] }));
const spentAll = sum(BUD.map((b) => b.spent)), limitAll = sum(BUD.map((b) => b.limit)), leftAll = limitAll - spentAll;
assert.strictEqual(leftAll, 11782);
assert.strictEqual(leftAll / 2, 5891);

const GOALS = [
  { name: "Goa trip", icon: "TreePalm", sw: "amber", saved: 18000, target: 30000, due: "Due Feb 2027" },
  { name: "New laptop", icon: "Laptop", sw: "violet", saved: 41000, target: 80000, due: "Due May 2027" },
  { name: "Emergency", icon: "Gem", sw: "teal", saved: 30000, target: 100000, due: "No deadline" },
];
assert.strictEqual(GOALS[0].saved + GOALS[1].saved, A.savings.held, "goal money held in Savings");
assert.strictEqual(GOALS[2].saved, A.emergency.held);
assert.strictEqual((GOALS[0].target - GOALS[0].saved) / 3, 4000);

const RULES = {
  broadband: { name: "Broadband", icon: "Wifi", sw: "cyan", sub: "Monthly · Savings account", amount: 999, chip: ["Tomorrow", "warning"] },
  rent: { name: "Rent", icon: "House", sw: "indigo", sub: "Monthly · Savings account", amount: 22000, chip: ["in 2 days", "warning"] },
  gym: { name: "Gym", icon: "Dumbbell", sw: "rose", sub: "Monthly · Credit card", amount: 2500, chip: ["Dec 10", "accent"] },
  netflix: { name: "Netflix", icon: "Clapperboard", sw: "violet", sub: "Monthly · Credit card", amount: 649, chip: ["Dec 22", ""] },
  water: { name: "Water bill", icon: "Droplet", sw: "blue", sub: "Monthly · Savings account", amount: 450, chip: ["Dec 29", ""] },
  salary: { name: "Salary", icon: "Briefcase", sw: "emerald", sub: "Monthly · Savings account", amount: 85000, income: true, chip: ["Dec 31", ""] },
};
const committed = sum(Object.entries(RULES).filter(([k, r]) => !r.income && k !== "gym").map(([, r]) => r.amount)); // Gym is paused
assert.strictEqual(committed, 24098);

// November, day by day. It has to add up to the month on Home.
const SPEND = { 1: 22000, 2: 24525, 4: 1200, 6: 3180, 9: 640, 12: 4210, 13: 980, 16: 7418, 22: 649, 24: 1899, 27: 2140, 28: 500, 29: 820 };
SPEND[19] = D.month.spent - sum(Object.values(SPEND));
const INCOME = { 2: 85000, 7: 26000, 26: 4000 };
assert(SPEND[19] > 0 && SPEND[19] < SPEND[2], "filler day");
assert.strictEqual(sum(Object.values(SPEND)), D.month.spent);
assert.strictEqual(sum(Object.values(INCOME)), D.month.income);
const noSpendDays = 29 - Object.keys(SPEND).length;
const perDay = Math.round(D.month.spent / 29);
const saved = D.month.income - D.month.spent;

const CATS = [["Transfer", 24525], ["Rent", 22000], ["Utilities", 9558], ["Groceries", 6520]];
const otherCats = D.month.spent - sum(CATS.map((c) => c[1]));
assert.strictEqual(otherCats, 16558);
const more = Math.round(((D.month.spent - D.trend[1][2]) / D.trend[1][2]) * 100);
assert.strictEqual(more, 64);
const WEEK = [["Utilities", 2140], ["Shopping", 1899], ["Groceries", 640], ["Transport", 500], ["Dining out", 180]];
const weekSpent = sum(WEEK.map((w) => w[1])), weekIncome = 4000;
assert.strictEqual(weekSpent, SPEND[24] + SPEND[27] + SPEND[28] + SPEND[29]);

/* ---------- pieces ---------- */
const page = (body) => `<div class="pad col">${body}</div>`;
const bigHead = (title, right) => `<div class="head"><span class="ptitle">${title}</span>${right}</div>`;
const monthPill = `<span class="mpill">November ${ic("ChevronDown", 16)}</span>`;
const seg = (items, on) => `<div class="seg">${items.map((x) => `<span class="${x === on ? "on" : ""}">${x}</span>`).join("")}</div>`;
const cardTitle = (t, right = "") => `<div class="sb"><b style="font-size:16px">${t}</b>${right}</div>`;
const sky = (inner, extra = "") => `<div class="sky" ${extra}>${inner}</div>`;
const field = (name, value, ph = "", error = "") => `<div class="g"><div class="flabel">${name}</div><div class="field ${error ? "bad" : ""}">${value ? `<span>${value}</span>` : `<em>${ph}</em>`}</div>${error ? `<div class="ferr">${error}</div>` : ""}</div>`;
const select = (name, value, ph = "", error = "") => `<div class="g">${name ? `<div class="flabel">${name}</div>` : ""}<div class="field ${error ? "bad" : ""}">${value ? `<span class="cut">${value}</span>` : `<em class="cut">${ph}</em>`}${ic("ChevronDown", 16)}</div>${error ? `<div class="ferr">${error}</div>` : ""}</div>`;
const date = (name, value, ph = "") => `<div class="g"><div class="flabel">${name}</div><div class="field" style="justify-content:flex-start">${ic("Calendar", 17)}${value ? `<span>${value}</span>` : `<em>${ph}</em>`}</div></div>`;
const money_ = (name, v, error = "") => field(name, v ? `<span style="color:var(--textMuted);margin-right:6px">₹</span>${v}` : "", "₹ 0", error);
const two = (a, b) => `<div class="two">${a}${b}</div>`;
const toggle = (t, s, on) => `<div class="card flex" style="gap:12px;padding:12px 16px"><div class="g"><b style="font-size:14px">${t}</b>${s ? `<small>${s}</small>` : ""}</div><span class="switch ${on ? "on" : ""}"><i></i></span></div>`;
const foot = (t, kind = "primary") => `<div class="btn ${kind} grow">${t}</div>`;
const dialog = (title, text, yes, kind = "danger") => `<div class="scrim" style="z-index:8"></div><div class="modal" style="z-index:9"><h3 style="font-size:21px">${title}</h3><p>${text}</p><div class="flex">${button("Cancel", "secondary")}${button(yes, kind)}</div></div>`;
const toast = (t) => `<div class="toast">${t}</div>`;
const skel = (n, h) => Array.from({ length: n }, () => `<div class="skel" style="height:${h}px"></div>`).join("");
const note = (t) => `<p class="center">${t}</p>`;
const swatches = (list, on) => `<div class="chips" style="gap:8px">${list.map((n) => `<span class="sw ${n === on ? "on" : ""}" style="background:var(--sw-${n}-bg)"><i style="background:var(--sw-${n}-fg)"></i></span>`).join("")}</div>`;
const icons = (list, on, sw) => `<div class="chips" style="gap:7px">${list.map((i) => `<span class="ipick ${i === on ? "on" : ""}" ${i === on ? `style="background:var(--sw-${sw}-bg);color:var(--sw-${sw}-fg)"` : ""}>${ic(i, 20)}</span>`).join("")}</div>`;
const bars = (data, hi, h = 72, colour = () => "var(--surface3)") => `<div class="vbars">${data.map(([l, v], i) => `<div><i style="height:${Math.max(4, (v / Math.max(...data.map((d) => d[1]))) * h)}px;background:${i === hi ? "var(--accent)" : colour(v)}"></i><small>${l}</small></div>`).join("")}</div>`;
const ring = (pct, size, sw, colour, inner, track = "var(--surface2)") => { const r = (size - sw) / 2, C = 2 * Math.PI * r; return `<div class="ring" style="width:${size}px;height:${size}px"><svg width="${size}" height="${size}"><circle cx="${size / 2}" cy="${size / 2}" r="${r}" fill="none" stroke="${track}" stroke-width="${sw}"/><circle cx="${size / 2}" cy="${size / 2}" r="${r}" fill="none" stroke="${colour}" stroke-width="${sw}" stroke-linecap="round" stroke-dasharray="${(pct / 100) * C} ${C}" transform="rotate(-90 ${size / 2} ${size / 2})"/></svg><div>${inner}</div></div>`; };
const choice = (icon, title, hint, options, on) => `<div class="pcard"><div class="flex" style="gap:12px;align-items:flex-start"><span class="chead">${ic(icon, 20)}</span><div class="g"><b>${title}</b><small>${hint}</small></div></div><div style="display:flex;flex-direction:column;gap:8px;margin-top:12px">${options.map(([l, n]) => `<div class="opt ${l === on ? "on" : ""}"><b>${l}</b>${n ? `<small>${n}</small>` : ""}</div>`).join("")}</div></div>`;

// Groceries this month: [shop, day of November, amount]. Each fits inside that day's total on the calendar.
const GROC = [["BigBasket", 29, 640], ["BigBasket", 19, 1210], ["DMart", 16, 1680], ["Ratnadeep", 12, 2150], ["DMart", 6, 840]];
assert.strictEqual(sum(GROC.map((x) => x[2])), BUD[0].spent);
GROC.forEach(([, d, v]) => assert(SPEND[d] >= v, "calendar day " + d));
// Weeks run Monday to Sunday; 1 November 2026 is a Sunday, so the month touches six of them.
const weeks = Array.from({ length: 6 }, (_, i) => ["Wk " + (i + 1), sum(GROC.filter(([, d]) => Math.floor((d + 5) / 7) === i).map((x) => x[2]))]);
assert.strictEqual(sum(weeks.map((w) => w[1])), BUD[0].spent);

/* ===================== E. Budgets ===================== */
const budgetHero = (left, spent, limit, line, over) => `<div class="hero"><small style="font-size:14px">${over ? "Over budget by" : "Left to spend"}</small><div class="big">${money(left)}</div><div class="hbar"><i style="width:${Math.min(100, (spent / limit) * 100)}%;${over ? "background:var(--heroExpense)" : ""}"></i></div>${line}</div>`;
const allHero = budgetHero(leftAll, spentAll, limitAll, `<div class="sb" style="margin-top:10px"><small>${money(spentAll)} spent of ${money(limitAll)}</small><small>1 days left</small></div><span class="hpill">${money(leftAll / 2)} a day for the next 2 days</span>`);
const budCard = (b) => { const pct = (b.spent / b.limit) * 100, over = b.spent > b.limit, near = !over && pct >= 80;
  return `<div class="card ${over ? "overcard" : ""}" style="padding:14px 16px"><div class="flex">${tile(b.icon, b.sw, 40)}<b class="g cut">${b.name}</b><span style="font-size:13.5px;font-weight:700">${money(b.spent)} <span style="font-weight:500;color:var(--${over ? "expense" : "textMuted"})">/ ${money(b.limit)}</span></span></div><div style="margin-top:11px">${progress(pct, over ? "expense" : near ? "warning" : "accent")}</div><small style="margin-top:7px;font-weight:600;${over ? "color:var(--expense)" : ""}">${over ? `${money(b.spent - b.limit)} over budget` : `${money(b.limit - b.spent)} left`}</small></div>`; };
const catHead = `<div class="sb" style="margin-top:6px"><h3>Categories</h3><span class="addchip">${ic("Plus", 14, 2.5)} New budget</span></div>`;
const budgets = page(`${bigHead("Budgets", monthPill)}${allHero}${catHead}${BUD.slice(0, 3).map(budCard).join("")}`);
const nearOver = [{ ...BUD[1], spent: 6540 }, { ...BUD[3], spent: 4200 }, BUD[4]];
const archivedBud = `<div class="sb" style="padding:6px 4px"><span class="flabel" style="margin:0">Archived (1)</span>${ic("ChevronUp", 18)}</div><div class="card flex" style="padding:10px 14px">${tile("Gift", "rose", 40)}<b class="g cut" style="font-size:14px">Festival gifts</b><span class="addchip">${ic("ArchiveRestore", 14, 2.2)} Restore</span>${ic("Trash2", 17)}</div>`;
const budgetsStates = page(`${nearOver.map(budCard).join("")}<div class="card" style="padding:14px 16px"><div class="flex">${tile("Plane", "blue", 40)}<b class="g">Travel</b><span style="font-size:13.5px;font-weight:700">₹2,000.00 <span style="font-weight:500;color:var(--textMuted)">/ ₹10,000.00</span></span></div><div style="margin-top:11px">${progress(20)}</div><small style="margin-top:7px;font-weight:600">₹8,000.00 left</small><small>Other-currency spending not included.</small></div>${archivedBud}`);
const monthMenu = page(`${bigHead("Budgets", monthPill)}${allHero}`) + `<div class="menu" style="right:20px;top:108px;width:260px;padding:10px 12px"><div class="sb" style="padding:4px 0">${ic("ChevronLeft", 16)}<b>2026</b>${ic("ChevronRight", 16)}</div><div class="mgrid">${"Jan Feb Mar Apr May Jun Jul Aug Sep Oct Nov Dec".split(" ").map((m) => `<span class="${m === "Nov" ? "on" : ""}">${m}</span>`).join("")}</div></div>`;
const noBudgets = page(`${bigHead("Budgets", monthPill)}${catHead}${empty("Calculator", "Plan your month", "Set a limit and see what is left.", button("Create a budget"))}`);
const budgetsLoading = page(`${bigHead("Budgets", monthPill)}${skel(3, 120)}`);

const budDetailHead = (name) => `<div class="head">${iconBtn("ChevronLeft")}<h2 class="cut">${name}</h2>${iconBtn("Pencil")}${iconBtn("Ellipsis")}</div><small style="font-size:13px;font-weight:600;margin-top:-4px">November · Monthly budget</small>`;
const g = BUD[0];
assert.strictEqual(Math.round((g.spent / 29) * 100) / 100, 224.83);
const detailHero = (b) => budgetHero(b.spent > b.limit ? b.spent - b.limit : b.limit - b.spent, b.spent, b.limit, `<div class="sb" style="margin-top:10px"><small>${money(b.spent)} spent</small><small>${money(b.limit)} limit · ${Math.round((b.spent / b.limit) * 100)}%</small></div>`, b.spent > b.limit);
const statPair = two(`<div class="card"><small style="font-weight:700">Daily average</small><b style="font-size:17px">${money(g.spent / 29)}</b></div>`, `<div class="card"><small style="font-weight:700">Period length</small><b style="font-size:18px">30 days</b></div>`);
const weekCard = `<div class="card">${cardTitle("Spending by week")}${bars(weeks, -1, 72, (v) => (v > g.limit / weeks.length ? "var(--expense)" : "var(--info)"))}</div>`;
const budDetail = page(`${budDetailHead("Groceries")}${detailHero(g)}${statPair}<div class="card tint"><small style="font-weight:700;color:var(--accentHover)">Left to spend per day</small><b style="font-size:17px;color:var(--accentHover)">${money((g.limit - g.spent) / 2)} for the next 2 days</b></div>${weekCard}`);
const budTx = (title, day, amt) => `<div class="row">${tile("ShoppingCart", "emerald", 44)}<div class="g"><b class="cut">${title}</b><small>${day}</small></div><b>${money(-amt)}</b></div>`;
const budDetailMore = page(`<h3>In this budget</h3><div class="card list">${GROC.map(([t, d, v]) => budTx(t, "Nov " + d, v)).join("")}</div>${two(button("Edit budget"), button("Archive", "secondary"))}`);
const over = nearOver[0];
const budOver = page(`${budDetailHead("Dining out")}<div class="card overcard" style="padding:22px;border-radius:28px"><small style="color:var(--expense);font-size:14px;font-weight:600">Over budget by</small><div class="big" style="color:var(--expense)">${money(over.spent - over.limit)}</div><div style="margin-top:12px">${progress(100, "expense")}</div><div class="sb" style="margin-top:10px"><small style="color:var(--expense)">${money(over.spent)} spent</small><small style="color:var(--expense)">${money(over.limit)} limit · ${Math.round((over.spent / over.limit) * 100)}%</small></div></div><h3>In this budget</h3>${note("Loading…")}${two(button("Raise limit"), button("Archive", "secondary"))}`);
const budMenu = budDetail + `<div class="menu" style="right:20px;top:106px;width:190px"><div class="flex" style="color:var(--expense)">${ic("Trash2", 16)}<b>Delete budget</b></div></div>`;
const behindBud = page(`${bigHead("Budgets", monthPill)}${allHero}`);
const budDelete = behindBud + autoSheet("Delete this budget?", `<p style="font-size:14px;color:var(--textSecondary)">Your transactions are not affected.</p>${button("Delete", "danger")}${button("Cancel", "secondary")}`);

const budName = (v, err = "") => `<div class="flex" style="gap:16px;align-items:flex-start"><span style="margin-top:22px">${tile("Calculator", "violet", 52)}</span>${field("Budget name", v, "e.g. Monthly groceries", err)}</div>`;
const periods = (on) => `<div><div class="flabel">Period</div>${seg(["Weekly", "Monthly", "Yearly", "Custom"], on)}</div>`;
const counted = (v) => `<div><div class="flabel" style="line-height:18px">Categories counted (optional — leave empty to cover all spending)</div>${select("", v, "All spending")}<small style="margin:6px 4px 0">Only INR transactions count.</small></div>`;
const rollover = toggle("Roll over unused amount", "Carry what's left (or overspent) into next period.", false);
const budForm = (title, body, save) => behindBud + sheet(title, body, foot(save));
const budNew = budForm("New budget", `${budName("")}${money_("Limit", "")}${periods("Monthly")}${counted("")}${rollover}`, "Create budget");
const budCustom = budForm("New budget", `${budName("Diwali shopping")}${money_("Limit", "15,000")}${periods("Custom")}${two(date("Start date", "Nov 29, 2026"), date("End date", "", "Pick a date"))}<div class="ferr" style="margin-top:-8px;text-align:right">Custom periods need an end date</div>${counted("Shopping")}${rollover}`, "Create budget");
const budErrors = budForm("New budget", `${budName("", "Name is required")}${money_("Limit", "", "Amount must be greater than 0")}${periods("Monthly")}${counted("")}${rollover}`, "Create budget");
const pickRow = (name, on, icon, indent) => `<div class="pick ${on ? "on" : ""}" style="${indent ? "padding-left:32px" : ""}">${icon ? ic(icon, 18) : ""}<b class="g">${name}</b>${on ? ic("Check", 18, 2.5) : ""}</div>`;
const budCats = behindBud + autoSheet("Categories", `<div style="display:flex;flex-direction:column;gap:6px">${pickRow("All spending", false)}${pickRow("Dining out", false, "UtensilsCrossed")}${pickRow("Groceries", true, "ShoppingCart")}${pickRow("Rent", false, "House")}${pickRow("Transport", false, "CarFront")}${pickRow("Fuel", false, "Fuel", true)}${pickRow("Metro", false, "TrainFront", true)}${pickRow("Utilities", false, "Zap")}</div>`);

/* ===================== F. Goals ===================== */
const goalsHead = bigHead("Goals", iconBtn("Plus", true));
const closest = sky(`<div class="flex" style="gap:18px">${ring(60, 112, 13, "var(--info)", `<b style="font-size:22px">60%</b>`, "var(--surface)")}<div class="g"><small>Closest goal</small><b style="font-size:20px;display:block">Goa trip</b><b style="font-size:13.5px;display:block;margin-top:4px">₹18,000.00 of ₹30,000.00</b><small style="margin-top:2px">Due Feb 2027 · ₹4,000.00 / month</small></div></div>`);
const goalCard = (x) => `<div class="card" style="padding:14px 16px"><div class="flex">${tile(x.icon, x.sw, 50)}<div class="g"><b class="cut" style="display:block">${x.name}</b><small>${x.due}</small></div><div style="text-align:right"><b style="display:block">${money(x.saved)}</b><small>of ${money(x.target)}</small></div></div><div style="margin-top:12px">${progress((x.saved / x.target) * 100)}</div></div>`;
const doneCard = `<div class="card tint flex">${`<span class="done">${ic("Check", 22, 2.5)}</span>`}<div><b style="display:block">New phone</b><small style="color:var(--accentHover);font-weight:600">Completed · ₹25,000.00</small></div></div>`;
const goals = page(`${goalsHead}${closest}<h3 style="margin-top:6px">All goals</h3>${GOALS.map(goalCard).join("")}`);
const goalsMore = page(`<h3>All goals</h3>${goalCard(GOALS[2])}${doneCard}<h3 style="margin-top:6px">Archived</h3><div style="opacity:.6">${goalCard({ name: "Old bike", icon: "Bike", sw: "slate", saved: 5000, target: 40000, due: "No deadline" })}</div>`);
const noGoals = page(`${goalsHead}${empty("Target", "No goals yet", "Set a savings target and track your progress toward it.")}`);
const goalsLoading = page(`${goalsHead}${skel(3, 110)}`);
const behindGoals = page(`${goalsHead}${closest}`);
const CONTRIB = [["Added to Goa trip", "Nov 5", 6000], ["Added to Goa trip", "Oct 3", 8000], ["Added to Goa trip", "Sep 2", 4000]];
assert.strictEqual(sum(CONTRIB.map((c) => c[2])), GOALS[0].saved);
const goalHero = sky(`<div style="display:flex;flex-direction:column;align-items:center">${ring(60, 150, 17, "var(--info)", `<b style="font-size:32px;display:block;letter-spacing:-1px">60%</b><small>saved</small>`, "var(--surface)")}<div class="sb" style="align-self:stretch;margin-top:14px">${[["Saved", 18000], ["Target", 30000], ["To go", 12000]].map(([l, v]) => `<div><small>${l}</small><b style="font-size:16px">${money(v)}</b></div>`).join("")}</div></div>`);
const contrib = (list) => `<h3>Contributions</h3>${list.length ? `<div class="card list">${list.map(([t, d, v]) => `<div class="row"><span class="plusbox">${ic("Plus", 18)}</span><div class="g"><b class="cut" style="display:block">${t}</b><small>${d} · from Savings account</small></div><b class="pos">+${money(v)}</b></div>`).join("")}</div>` : note("No contributions yet.")}`;
const goalActions = (arch = "Archive") => `<div class="flex"><div class="btn secondary" style="flex:1">${ic("Pencil", 17)} Edit</div><div class="btn secondary" style="flex:1">${ic(arch === "Archive" ? "Archive" : "ArchiveRestore", 17)} ${arch}</div><div class="btn danger" style="width:58px">${ic("Trash2", 18)}</div></div>`;
const goalDetail = behindGoals + autoSheet("Goal details", `${goalHero}<div class="card tint flex" style="gap:12px"><span class="done" style="width:40px;height:40px;border-radius:14px">${ic("TrendingUp", 18)}</span><b style="font-size:13.5px;color:var(--accentHover);line-height:19px">On track. ₹4,000.00 a month reaches your goal by February 2027.</b></div>${button("Add money", "primary", "Plus")}`);
const goalContribs = behindGoals + autoSheet("Goal details", `${contrib(CONTRIB)}${goalActions()}`);
const goalArchived = behindGoals + autoSheet("Goal details", `${contrib([])}${goalActions("Unarchive")}`);
const goalDelete = goalContribs + dialog("Delete this goal?", "Goals with contributions are archived instead.", "Delete");
const goalMoneyBody = (amount) => `<div class="card"><div class="flex">${tile("TreePalm", "amber", 44)}<div class="g"><b style="display:block">Goa trip</b><small>₹18,000.00 of ₹30,000.00</small></div><b style="color:var(--accent)">60%</b></div><div style="margin-top:10px">${progress(60)}</div></div><div class="hero amount"><small>Amount</small><div class="num">₹<span class="${amount ? "" : "ghost"}">${amount || "0.00"}</span></div>${amount ? `<small style="font-weight:600">Goa trip will be ₹22,000.00 of ₹30,000.00</small>` : ""}</div><div><div class="flabel">Saved in</div><div class="field"><b>Savings account</b></div><small style="margin:6px 4px 0">This money is already in Savings account. It is set aside for this goal, not moved, and can only come from what is not already set aside for other goals.</small></div><div class="chips">${["₹1.2K", "₹3K", "₹6K", "Monthly amount"].map((c) => `<span class="chip ${amount && c === "Monthly amount" ? "on" : ""}">${c}</span>`).join("")}</div><small>Needs ₹4,000.00 a month to finish by February 2027.</small>`;
const addMoney = behindGoals + sheet("Add money", goalMoneyBody(""), foot("Add money"));
const addMoneyFilled = behindGoals + sheet("Add money", goalMoneyBody("4,000"), foot("Add ₹4,000.00"));
const GICONS = ["Target", "Plane", "Laptop", "House", "CarFront", "Gift", "GraduationCap", "Heart", "Baby", "Bike", "Smartphone", "Luggage"];
const GCOL = ["blue", "emerald", "amber", "violet", "rose"];
const ACC_HELP = "The account this goal's money sits in. When money arrives there you will be asked if it is for a goal, and spending from that account warns you before it touches money set aside for goals.";
const goalFields = (name, target, due, acc, accErr = "") => `${field("Name", name, "e.g. Emergency fund")}${two(money_("Target amount", target), date("Target date", due, "Optional"))}<div>${select("Saving account", acc, "Which account do you save this in?", accErr)}<small style="margin:6px 4px 0">${ACC_HELP}</small></div>`;
const goalLooks = `<div><div class="flabel">Icon</div>${icons(GICONS, "Target", "blue")}</div><div><div class="flabel">Colour</div>${swatches(GCOL, "blue")}</div>`;
const goalNew = behindGoals + sheet("New goal", `${goalFields("", "", "", "")}${goalLooks}`, foot("Create goal"));
const goalError = behindGoals + sheet("New goal", goalFields("Goa trip", "30,000", "", "", "Choose the account you save this in, or pick the track-it-myself option"), foot("Create goal"));
const goalAccounts = goalNew + `<div class="menu" style="left:24px;right:24px;top:430px">${["None, I will track it myself", "Savings account (INR)", "Emergency Fund (INR)", "Cash (INR)", "Credit card (INR)"].map((t) => `<div><b>${t}</b></div>`).join("")}</div>`;
const goalEdit = behindGoals + sheet("Edit goal", `${goalLooks}${button("Discard", "secondary")}`, foot("Save changes"));

/* ===================== G. Recurring ===================== */
const recHead = backHeader("Recurring", iconBtn("Plus", true));
const recCard = (r, paused) => { const [t, kind] = paused ? ["Paused", ""] : r.chip; return `<div class="card flex" style="padding:12px 16px;gap:13px;${paused ? "opacity:.6" : ""}">${tile(r.icon, r.sw, 48)}<div class="g"><b class="cut" style="display:block">${r.name}</b><small class="cut">${r.sub}</small></div><div style="text-align:right"><b class="${r.income ? "pos" : ""}" style="display:block">${r.income ? money(r.amount, 2, true) : money(-r.amount)}</b><span class="when ${kind}">${t}</span></div></div>`; };
const dueRow = (t, s) => `<div class="card duecard flex"><div class="g"><b style="display:block">${t}</b><small>${s}</small></div><b style="color:var(--warning)">Confirm</b></div>`;
const summaryCard = (v, line) => sky(`<small>Committed each month</small><b style="font-size:36px;display:block;letter-spacing:-1.4px">${money(v)}</b><small style="font-size:14px">${line}</small>`);
const recurring = page(`${recHead}${label("Needs your amount")}${dueRow("Water bill", "Nov 29 · Savings account")}${summaryCard(committed, "4 recurring items · next due tomorrow")}${seg(["All", "Bills", "Income"], "All")}${label("Coming up")}${recCard(RULES.broadband)}${recCard(RULES.rent)}`);
const recLater = page(`${label("Later")}${recCard(RULES.gym, true)}${recCard(RULES.netflix)}${recCard(RULES.water)}${recCard(RULES.salary)}`);
const recIncome = page(`${recHead}${summaryCard(committed, "4 recurring items · next due tomorrow")}${seg(["All", "Bills", "Income"], "Income")}${label("Later")}${recCard(RULES.salary)}`);
const recNone = page(`${recHead}${summaryCard(committed, "4 recurring items · next due tomorrow")}${seg(["All", "Bills", "Income"], "Income")}${note("Nothing here yet.")}`);
const recEmpty = page(`${recHead}${empty("Repeat", "No recurring transactions yet", "Add rent, salary or subscriptions once.")}`);
const recLoading = page(`${recHead}${skel(3, 84)}`);
const behindRec = page(`${recHead}${summaryCard(committed, "4 recurring items · next due tomorrow")}`);

const confirmSheet = (kicker, title, amt, body) => behindRec + autoSheet("", `<div style="display:flex;flex-direction:column;align-items:center;text-align:center"><span class="done" style="width:64px;height:64px;border-radius:22px">${ic("CalendarClock", 30)}</span><div class="flabel" style="margin:14px 0 0">${kicker}</div><b style="font-size:23px;margin-top:4px">${title}</b><div style="font-size:34px;font-weight:700;letter-spacing:-1px">${money(amt)}</div><small style="font-size:14px">Savings account</small></div>${body}`);
const later = `<p class="center" style="padding:0">Later (2 waiting)</p>`;
const confirmDue = confirmSheet("Due · 29 Nov", "Water bill", 450, `${two(button("Change", "secondary"), button("Confirm"))}${later}`);
const confirmChange = confirmSheet("Due · 29 Nov", "Water bill", 450, `${money_("What was it this time?", "520")}${two(button("Back", "secondary"), button("Save"))}${later}`);
const confirmIncome = confirmSheet("Expected today · 29 Nov", "Freelance retainer", 12000, `${two(button("Change", "secondary"), button("Confirm"))}<p class="center" style="padding:0">Later</p>`);

const recHeadRow = `<div class="flex" style="gap:12px">${tile("House", "indigo", 52)}<div><b style="font-size:18px;display:block">Rent</b><b>-₹22,000.00</b></div></div>`;
const kv = (rows) => `<div class="card kv">${rows.map(([k, v]) => `<div><span>${k}</span><b>${v}</b></div>`).join("")}</div>`;
const rentRows = [["Frequency", "Monthly"], ["Account", "Savings account"], ["Category", "Rent"], ["Started", "Jan 1, 2026"], ["Next occurrence", "Dec 1, 2026"]];
const recDetail = behindRec + autoSheet("Recurring details", `${recHeadRow}${kv(rentRows)}${button("Edit", "primary", "Pencil")}${two(button("Pause", "secondary", "Pause"), button("Delete", "danger", "Trash2"))}`);
const recPause = behindRec + autoSheet("Recurring details", `${recHeadRow}${kv(rentRows)}<p class="center" style="padding:0">Pause "Rent"?</p>${two(button("Cancel", "secondary"), button("Yes, pause"))}`);
const recDelete = behindRec + autoSheet("Recurring details", `${recHeadRow}${kv(rentRows)}<p class="center" style="padding:0">Delete "Rent"? This cannot be undone.</p>${two(button("Cancel", "secondary"), button("Yes, delete", "danger"))}`);
const recPaused = behindRec + autoSheet("Recurring details", `${recHeadRow}${kv([...rentRows.slice(0, 4), ["Ends", "Dec 31, 2027"], ["Status", "Paused"]])}${button("Edit", "primary", "Pencil")}${two(button("Resume", "secondary", "Play"), button("Delete", "danger", "Trash2"))}`);

const recForm = (title, body, save) => behindRec + sheet(title, body, foot(save));
const kinds = (on) => seg(["Expense", "Income"], on);
const freq = (on) => `<div><div class="flabel">Repeats</div>${seg(["Daily", "Weekly", "Monthly", "Yearly"], on)}</div>`;
const amountAccount = (v, err = "", lbl = "Amount") => two(money_(lbl, v, err), select("Account", "Savings account"));
const endToggle = (on) => toggle("Has an end date", "", on);
const everyStarts = (unit, n = "1") => two(field(`Every (${unit}s)`, n), date("Starts", "Today"));
const recNew = recForm("New recurring", `${kinds("Expense")}${field("Title", "", "e.g. Rent, Netflix, Salary")}${amountAccount("")}${select("Category", "", "Choose a category")}${freq("Monthly")}${everyStarts("month")}${endToggle(false)}`, "Save recurring");
const recHint = recForm("New recurring", `${field("Title", "Rent")}<div class="pcard"><div class="flex" style="gap:12px;align-items:flex-start"><span class="chead">${ic("History", 20)}</span><div class="g"><b>Use your last Rent?</b><small>₹22,000.00 from Savings account.</small></div></div><div class="flex" style="margin-top:12px"><span class="pbtn yes">Use it</span><span class="pbtn">No thanks</span></div></div>${amountAccount("")}${select("Category", "Rent")}${freq("Monthly")}${everyStarts("month")}${choice("CalendarClock", "Which day of the month?", "Pick the rule that matches how it is charged.", [["Same date each month", "the 29th"], ["Last day of the month"], ["Last working day", "Mon to Fri"]], "Same date each month")}`, "Save recurring");
const recAmountQ = recForm("New recurring", `${freq("Monthly")}${everyStarts("month")}${choice("Wallet", "Is the amount always the same?", "Rent is mostly the same but changes now and then. Choose ask me to check each time.", [["Always the same", "added automatically"], ["Ask me each time", "confirm or change"]], "Ask me each time")}${endToggle(false)}`, "Save recurring");
const recBonus = recForm("New recurring", `${kinds("Income")}${field("Title", "Salary")}${choice("Gift", "Do you get a bonus?", "Many employers pay one every few months, on top of the regular amount.", [["No bonus"], ["Yes, add a bonus"]], "Yes, add a bonus")}<div class="card">${two(money_("Bonus amount", "10,000"), field("Every (months)", "3"))}<div class="btn primary" style="margin-top:12px">Done</div></div>${endToggle(false)}`, "Save recurring");
const schedule = (text) => `<div class="card flex" style="gap:12px"><span class="chead tinted">${ic("CalendarClock", 20)}</span><div class="g"><b>Schedule</b><small>${text}</small></div><span class="chead round tinted">${ic("X", 16)}</span></div>`;
const recEdit = recForm("Edit recurring transaction", `${field("Title", "Rent")}${amountAccount("22,000", "", "Usual amount")}${select("Category", "Rent")}${freq("Monthly")}${everyStarts("month")}${schedule("Same date each month · Ask me each time")}${date("Ends", "Dec 31, 2027")}${endToggle(true)}`, "Save changes");
const recWeekly = recForm("New recurring", `${field("Title", "Milk")}${amountAccount("350")}${freq("Weekly")}${everyStarts("week", "2")}${schedule("Weekly · Same amount")}${endToggle(false)}`, "Save recurring");
const recErrors = recForm("New recurring", `${kinds("Expense")}${field("Title", "", "e.g. Rent, Netflix, Salary", "Title is required")}${amountAccount("", "Amount must be greater than 0")}${select("Category", "", "Choose a category", "Please select a category.")}${freq("Monthly")}${two(field("Every (months)", "0", "", "Must be at least 1"), date("Starts", "Today"))}${endToggle(false)}`, "Save recurring");
const recEndError = recForm("New recurring", `${freq("Monthly")}${everyStarts("month")}${schedule("Same date each month · Same amount")}${date("Ends", "Nov 1, 2026")}<div class="ferr" style="margin-top:-8px">End date must be after the start date</div>${endToggle(true)}`, "Save recurring");

/* ===================== H. Calendar ===================== */
const calHead = backHeader("Calendar", `<span class="mpill">Today</span>`);
const monthRow = `<div class="sb">${iconBtn("ChevronLeft")}${monthPill}${iconBtn("ChevronRight")}</div>`;
const biggestDay = Object.entries(SPEND).sort((a, b) => b[1] - a[1])[0];
const calHero = `<div class="hero" style="padding:18px 20px"><small style="font-size:14px">Spent in November</small><div class="big" style="font-size:34px">${money(D.month.spent)}</div><div class="two" style="margin-top:10px;gap:10px"><div class="glass"><small>Money in</small><b>${money(D.month.income, 2, true)}</b></div><div class="glass"><small>Net</small><b>${money(saved, 2, true)}</b></div></div><div class="calstats"><div><small>A day</small><b>${money(perDay, 0)}</b></div><div><small>Biggest day, Nov ${biggestDay[0]}</small><b>${money(biggestDay[1], 0)}</b></div><div><small>No-spend days</small><b>${noSpendDays}</b></div></div></div>`;
const calFilters = (on, acc = "") => `<div class="tabs">${["All", "Spent", "Income", "Bills"].map((x) => `<span class="${x === on ? "on" : ""}">${x}</span>`).join("")}</div><div class="field" style="height:44px">${acc ? `<b>${acc}</b>` : "<em>All accounts</em>"}${ic("ChevronDown", 18)}</div>`;
const compact = (v) => (v >= 100000 ? `₹${+(v / 100000).toFixed(1)}L` : v >= 1000 ? `₹${+(v / 1000).toFixed(1)}K` : `₹${v}`);
const DOTS = { 2: ["income"], 7: ["income"], 8: ["holiday"], 26: ["income"], 30: ["warning", "budget"] };
function grid(selected, only) {
  const max = biggestDay[1];
  const cells = Array.from({ length: 30 }, (_, i) => { const d = i + 1, e = only === "BILLS" || only === "INCOME" ? 0 : SPEND[d] || 0; let dots = DOTS[d] || []; if (only === "BILLS") dots = d === 30 ? ["warning"] : []; if (only === "INCOME") dots = dots.filter((x) => x === "income");
    const heat = e ? 8 + Math.round((e / max) * 26) : 0;
    return `<span class="day ${d === selected ? "on" : ""} ${d === 29 && d !== selected ? "today" : ""}" ${heat && d !== selected ? `style="background:color-mix(in srgb,var(--expense) ${heat}%,var(--surface))"` : ""}><b>${d}</b><span class="dots">${dots.map((k) => `<i class="${k}"></i>`).join("")}</span><small>${e ? compact(e) : ""}</small></span>`; });
  return `<div class="card" style="padding:10px"><div class="cgrid7 head7">${"SMTWTFS".split("").map((x) => `<em>${x}</em>`).join("")}</div><div class="cgrid7">${cells.join("")}${"<span></span>".repeat(5)}</div></div>`;
}
const legend = `<div class="legend2">${[["income", "Income"], ["warning", "Bill due"], ["loan", "Loan due"], ["target", "Goal date"], ["budget", "Budget ends"], ["holiday", "Holiday"]].map(([k, t]) => `<span><i class="${k}"></i>${t}</span>`).join("")}<span><i class="heat"></i>Spending (darker = more)</span></div>`;
const agenda = (icon, kind, title, sub, amt) => `<div class="card flex" style="padding:11px 14px"><span class="kind ${kind}">${ic(icon, 20)}</span><div class="g"><b class="cut" style="display:block">${title}</b><small>${sub}</small></div>${amt ? `<b>${money(amt)}</b>` : ""}</div>`;
const coming = `<div><h3 style="font-size:18px">Coming up</h3><small>The next 30 days: bills, loans, goal dates and holidays.</small></div>`;
const calTop = page(`${calHead}${monthRow}${calHero}${calFilters("All")}`);
const calGrid = page(`${grid(0)}${legend}`);
const calComing = page(`${coming}${agenda("Clock", "warning", "Broadband", "Bill due · Mon, Nov 30", 999)}${agenda("Wallet", "budget", "Groceries", "Budget ends · Mon, Nov 30")}${agenda("Clock", "warning", "Rent", "Bill due (forecast) · Tue, Dec 1", 22000)}${agenda("Handshake", "loan", "Priya", "Money to come back · Tue, Dec 15", 6000)}${agenda("Flag", "holiday", "Christmas", "Public holiday · Fri, Dec 25")}`);
const calBills = page(`${calFilters("Bills", "Savings account")}${grid(0, "BILLS")}${legend}<small style="padding:0 4px">Totals count INR only; other-currency transactions are listed on their day.</small>`);
const behindCal = page(`${calHead}${monthRow}${calHero}`);
const txRow = (t) => `<div class="row">${tile(t.icon, t.sw)}<div class="g"><b class="cut" style="display:block">${t.title}</b><small class="cut">${t.cat} · ${A[t.acc].name}</small></div><b>${money(-t.amount)}</b></div>`;
const netRow = (labelText, v) => `<div class="card sb" style="padding:12px 16px"><b style="font-size:14px;color:var(--textSecondary)">${labelText}</b>${v !== undefined ? `<b style="font-size:18px">${money(v)}</b>` : ""}</div>`;
const addOn = (d) => button(`Add transaction on ${d}`, "primary", "Plus");
const dayToday = behindCal + autoSheet("Sunday, Nov 29", `${netRow("Net for the day", -820)}${label("Transactions")}<div class="card list">${txRow(D.transactions[0])}${txRow(D.transactions[1])}</div>${addOn("Nov 29")}`);
const dayBills = behindCal + autoSheet("Monday, Nov 30", `${netRow("Nothing recorded")}${label("On this day")}${agenda("Clock", "warning", "Broadband", "Bill due", 999)}${agenda("Wallet", "budget", "Groceries", "Budget ends")}${addOn("Nov 30")}`);
const dayEmpty = behindCal + autoSheet("Wednesday, Nov 11", `${netRow("Nothing recorded")}${addOn("Nov 11")}`);
const calEmptyAgenda = page(`${coming}<div class="card">${note("Nothing coming up in the next 30 days.")}</div>`);

/* ===================== H. Reports ===================== */
const repHead = backHeader("Reports");
const ranges = (on) => seg(["Week", "Month", "Year", "Custom"], on);
const story = (income, expense, phrase) => { const s = income - expense, neg = s < 0, pct = income > 0 ? Math.max(0, Math.min(100, Math.round((s / income) * 100))) : 0; const c = neg ? "var(--expense)" : "var(--heroText)";
  return `<div class="${neg ? "card overcard" : "hero"}" style="display:flex;gap:16px;align-items:center;padding:20px;border-radius:26px">${ring(neg ? 0 : pct, 96, 12, c, `<b style="font-size:21px;color:${c}">${neg ? "0%" : pct + "%"}</b>`, neg ? "color-mix(in srgb,var(--expense) 25%,transparent)" : "#ffffff33")}<div class="g" style="color:${c}"><small style="font-weight:700;${neg ? "color:var(--expense)" : ""}">${neg ? `You spent more than you earned ${phrase}` : `You saved ${phrase}`}</small><div style="font-size:30px;font-weight:700;letter-spacing:-1px">${money(Math.abs(s), 0)}</div><small style="${neg ? "color:var(--expense)" : ""}">${income > 0 ? (neg ? `short, from ${money(income, 0)} earned` : `of ${money(income, 0)} earned`) : "No income recorded"}</small></div></div>${two(`<div class="card" style="text-align:center"><small style="font-weight:700">Income</small><b style="font-size:20px">${money(income, 0)}</b></div>`, `<div class="card" style="text-align:center"><small style="font-weight:700">Spent</small><b style="font-size:20px">${money(expense, 0)}</b></div>`)}`; };
const insight = (t) => `<div class="card tint flex" style="gap:12px"><span class="done" style="width:40px;height:40px;border-radius:14px">${ic("TrendingUp", 18)}</span><b style="font-size:13.5px;color:var(--accentHover);line-height:19px">${t}</b></div>`;
const PAL = ["var(--accent)", "var(--sw-pink-fg)", "var(--sw-teal-fg)", "var(--sw-amber-fg)", "var(--surface3)"];
const topCats = (list) => `<div class="card">${cardTitle("Top categories", '<span class="link">See all</span>')}${list.slice(0, 4).map(([n, v], i) => `<div style="margin-top:13px"><div class="sb"><b style="font-size:13px">${n}</b><b style="font-size:13px">${money(v, 0)}</b></div><div class="bar" style="margin-top:6px"><i style="width:${Math.max(3, (v / list[0][1]) * 100)}%;background:${PAL[i]}"></i></div></div>`).join("")}</div>`;
function donut(list, centre, total) { let off = 0; const r = 46, C = 2 * Math.PI * r, all = sum(list.map((x) => x[1]));
  return `<div class="ring" style="width:120px;height:120px"><svg width="120" height="120">${list.map(([, v], i) => { const len = (v / all) * C; const s = `<circle cx="60" cy="60" r="${r}" fill="none" stroke="${PAL[i]}" stroke-width="19" stroke-dasharray="${len} ${C}" stroke-dashoffset="${-off}" transform="rotate(-90 60 60)"/>`; off += len; return s; }).join("")}</svg><div><small>${centre}</small><b style="font-size:14px">${money(total, 0)}</b></div></div>`; }
const where = (tab, list) => `<div class="card"><div class="sb"><b style="font-size:16px">Where it went</b><div style="width:176px">${seg(["Expense", "Income"], tab)}</div></div>${list.length ? `<div class="flex" style="gap:16px;margin-top:14px">${donut(list, tab === "Expense" ? "Spent" : "Earned", sum(list.map((x) => x[1])))}<div class="g" style="display:flex;flex-direction:column;gap:9px">${list.map(([n, v], i) => `<div class="flex" style="gap:8px"><span class="sq" style="background:${PAL[i]}"></span><b class="g cut" style="font-size:13px">${n}</b><small>${Math.round((v / sum(list.map((x) => x[1]))) * 100)}%</small></div>`).join("")}</div></div>` : note(`No ${tab === "Expense" ? "expenses" : "income"} in this range`)}</div>`;
const monthly = `<div class="card">${cardTitle("Monthly spending", "<small>Last 6 months</small>")}${bars([["Jun", 36200], ["Jul", 52000], ["Aug", 36000], ["Sep", D.trend[0][2]], ["Oct", D.trend[1][2]], ["Nov", D.month.spent]], 5, 100)}</div>`;
const monthCats = [...CATS, ["Other", otherCats]];
const repMonth = page(`${repHead}${ranges("Month")}${story(D.month.income, D.month.spent, "this month")}${insight(`Spending is ${more}% more than October, mostly on Transfer.`)}${topCats(CATS)}`);
const repMore = page(`${where("Expense", monthCats)}${monthly}`);
const repIncome = page(`${where("Income", [["Salary", 85000], ["Business", 26000], ["Loan Repayment Received", 4000]])}${monthly}`);
const repWeek = page(`${repHead}${ranges("Week")}${story(weekIncome, weekSpent, "this week")}${insight(`Utilities was your biggest spend: ${Math.round((2140 / weekSpent) * 100)}% (₹2,140).`)}${topCats(WEEK)}`);
const repCustom = page(`${repHead}${ranges("Custom")}${two(date("From", "Nov 1, 2026"), date("To", "Today"))}${story(D.month.income, D.month.spent, "in this range")}${insight("Transfer was your biggest spend: 31% (₹24,525).")}`);
const repYear = page(`${repHead}${ranges("Year")}${story(956000, 534700, "this year")}${insight("Rent was your biggest spend: 41% (₹2,20,000).")}${topCats([["Rent", 220000], ["Transfer", 96400], ["Groceries", 74200], ["Utilities", 51800]])}`);
const repEmpty = page(`${repHead}${ranges("Week")}${story(0, 0, "this week")}${where("Expense", [])}${empty("ChartPie", "Nothing in this period", "Add some transactions and they show up here.")}`);
const repLoading = page(`${repHead}${ranges("Month")}${skel(1, 130)}${skel(3, 80)}`);

/* ===================== I. Categories ===================== */
const catHeadRow = backHeader("Categories", iconBtn("Plus", true));
const catKind = (on) => seg(["Expense", "Income"], on);
const catRow = (icon, sw, name, sub, kids) => `<div class="card" style="padding:12px 10px 12px 14px"><div class="flex" style="gap:12px">${tile(icon, sw, 48)}<div class="g"><b class="cut" style="display:block">${name}</b><small>${sub}</small></div>${kids ? ic(kids === "open" ? "ChevronUp" : "ChevronDown", 19) : ""}<span style="padding:0 6px">${ic("Ellipsis", 18)}</span></div>${kids === "open" ? `<div style="margin:8px 0 0 60px;display:flex;flex-direction:column;gap:6px">${[["Fuel", "Fuel", "1,200"], ["TrainFront", "Metro", "1,940"]].map(([i, n, v]) => `<div class="kid">${tile(i, "cyan", 32)}<div class="g"><b style="font-size:13.5px;display:block">${n}</b><small>₹${v} this month</small></div>${ic("Ellipsis", 17)}</div>`).join("")}<div class="dashed" style="height:40px;border-radius:14px;font-size:13px">Add subcategory</div></div>` : ""}</div>`;
const C1 = catRow("ShoppingCart", "emerald", "Groceries", "No subcategories · ₹6,520 this month");
const C2 = catRow("UtensilsCrossed", "orange", "Dining out", "No subcategories · ₹4,690 this month");
const C3 = (open) => catRow("CarFront", "cyan", "Transport", "2 subcategories · ₹3,140 this month", open || "closed");
const cats = page(`${catHeadRow}${catKind("Expense")}${C1}${C2}${C3()}${catRow("ShoppingBag", "pink", "Shopping", "No subcategories · ₹3,400 this month")}${catRow("House", "indigo", "Rent", "No subcategories · ₹22,000 this month")}${catRow("Zap", "amber", "Utilities", "No subcategories · ₹9,558 this month")}`);
const catsOpen = page(`${catHeadRow}${catKind("Expense")}${C1}${C3("open")}`);
const suggestBtn = `<div class="linkbtn" style="height:52px">${ic("Sparkles", 18)} Add suggested categories</div>`;
const catsBottom = page(`${catRow("Clapperboard", "violet", "Fun", "No subcategories · ₹1,468 this month")}${suggestBtn}<div class="sb" style="padding:4px"><span class="flabel" style="margin:0">Archived (1)</span>${ic("ChevronUp", 18)}</div><div class="card flex" style="padding:10px 14px">${tile("Cigarette", "slate", 40)}<b class="g" style="font-size:14px;color:var(--textSecondary)">Smoking</b><span class="addchip">${ic("ArchiveRestore", 14, 2.2)} Restore</span></div>${note("Archived categories keep your history and are hidden from pickers.")}`);
const catsMenu = cats + `<div class="menu" style="right:26px;top:262px;width:200px">${[["Pencil", "Edit"], ["ArrowUp", "Move up"], ["ArrowDown", "Move down"], ["GitMerge", "Merge into…"], ["Archive", "Archive"], ["Trash2", "Delete"]].map(([i, t]) => `<div class="flex" ${t === "Delete" ? 'style="color:var(--expense)"' : ""}>${ic(i, 15)}<b>${t}</b></div>`).join("")}</div>`;
const catsIncome = page(`${catHeadRow}${catKind("Income")}${catRow("Briefcase", "emerald", "Salary", "No subcategories · ₹85,000 this month")}${catRow("Building2", "blue", "Business", "No subcategories · ₹26,000 this month")}${catRow("HandCoins", "teal", "Loan Repayment Received", "No subcategories · ₹4,000 this month")}${suggestBtn}${note("Archived categories keep your history and are hidden from pickers.")}`);
const noCats = page(`${catHeadRow}${catKind("Income")}${empty("Tags", "No categories yet", "Add a category to start organizing your transactions.")}${suggestBtn}`);
const catsLoading = page(`${catHeadRow}${catKind("Expense")}${skel(5, 76)}`);
const behindCats = page(`${catHeadRow}${catKind("Expense")}${C1}${C2}`);
const EICONS = ["ShoppingCart", "Utensils", "Coffee", "CarFront", "BusFront", "TrainFront", "Bike", "Fuel", "House", "Zap", "HeartPulse", "GraduationCap", "Gift", "HandHeart", "BanknoteArrowDown", "UsersRound", "Plane", "Tag"];
const CCOL = ["emerald", "blue", "amber", "violet", "rose", "teal", "slate"];
const catFields = (name, parent) => `${catKind("Expense")}${field("Name", name, "e.g. Groceries")}${parent === null ? `<small>Has subcategories, so it can't be nested.</small>` : select("Parent category", parent)}<div><div class="flabel">Icon</div>${icons(EICONS, "Tag", "slate")}</div><div><div class="flabel">Colour</div>${swatches(CCOL, "slate")}</div>`;
const catNew = behindCats + sheet("Add category", catFields("", "None (top level)"), foot("Add category"));
const catEdit = behindCats + sheet("Edit category", catFields("Transport", null), foot("Save changes"));
const catNameError = behindCats + sheet("Add category", `${catFields("", "Transport")}`, `<div style="flex:1"><div class="ferr" style="margin:0 0 8px">Name is required</div><div class="btn primary">Add category</div></div>`);
const catTitle = (sub = "Expense") => `<div class="flex" style="gap:14px">${tile("ShoppingCart", "emerald", 52)}<div class="g"><h3>Groceries</h3><small>${sub}</small></div>${iconBtn("X")}</div>`;
const months6 = [["Jun", 5900], ["Jul", 7100], ["Aug", 6300], ["Sep", 5200], ["Oct", 5800], ["Nov", 6520]];
const delta = Math.round(((6520 - 5800) / 5800) * 100);
const thisLast = two(`<div class="card"><small style="font-weight:700">This month</small><b style="font-size:20px;display:block">₹6,520</b><span class="when warning">+${delta}% vs last month</span></div>`, `<div class="card"><small style="font-weight:700">Last month</small><b style="font-size:20px">₹5,800</b></div>`);
const catActions = (arch = "Archive") => `<div class="flex"><div class="btn primary" style="flex:1">${ic("Pencil", 16)} Edit</div><div class="btn secondary" style="flex:1">${ic("GitMerge", 16)} Merge</div><div class="btn secondary" style="flex:1">${ic(arch === "Archive" ? "Archive" : "ArchiveRestore", 16)} ${arch}</div></div>`;
const catDetail = behindCats + autoSheet("", `${catTitle()}${thisLast}<div class="card">${cardTitle("Last 6 months")}${bars(months6, 5)}</div><div class="card">${cardTitle("Budgets covering this")}<div class="sb" style="margin:10px 0 6px"><b style="font-size:14px">Groceries</b><small>₹6,520 of ₹12,000</small></div>${progress(54)}</div>`);
const catRecent = behindCats + autoSheet("", `${catTitle()}<div class="sb"><span class="flabel" style="margin:0">Recent</span><span class="link">See all 18 ›</span></div><div class="card list">${GROC.slice(0, 3).map(([t, d, v]) => [t, "Nov " + d + " · Savings account", v]).map(([t, s, v]) => `<div class="row" style="min-height:58px"><div class="g"><b style="display:block">${t}</b><small>${s}</small></div><b>${money(v)}</b></div>`).join("")}</div>${catActions()}`);
const catKids = behindCats + autoSheet("", `${catTitle("Expense · 2 subcategories · Archived")}<div class="card">${note("No transactions in this category yet.")}</div><div><div class="flabel">Subcategories</div><div class="chips"><span class="chip">Vegetables</span><span class="chip">Staples</span></div></div>${catActions("Restore")}`);
const catFailed = behindCats + autoSheet("", `${catTitle()}<div class="banner expense">Could not load this category's numbers. Try again in a moment.</div>${catActions()}`);
const catDelete = behindCats + dialog('Delete "Groceries"?', "Used categories are archived, not deleted. Use Merge to move their transactions.", "Delete");
const mergeText = `<p style="font-size:14px;color:var(--textSecondary);line-height:20px">Everything filed under <b style="font-size:14px;color:var(--textPrimary)">Fun</b> (transactions, recurring bills and budgets) moves to the category you pick, and <b style="font-size:14px;color:var(--textPrimary)">Fun</b> is removed. This can't be undone.</p>`;
const merge = behindCats + autoSheet("Merge category", `${mergeText}${select("Merge into", "", "Choose a category")}<div class="btn primary" style="opacity:.4">Merge</div>`);
const mergePicked = behindCats + autoSheet("Merge category", `${mergeText}${select("Merge into", "Shopping")}${button("Merge into Shopping")}`);
const suggestIntro = `<p style="font-size:14px;color:var(--textSecondary)">Standard expense categories you do not have yet. Tap the ones you want.</p>`;
const chipList = (list, on) => `<div class="chips">${list.map((x) => `<span class="chip ${on.includes(x) ? "on" : ""}">${x}</span>`).join("")}</div>`;
const suggest = behindCats + autoSheet("Suggested categories", `${suggestIntro}<div><div class="flabel">Main categories</div>${chipList(["Travel", "Insurance", "Gifts", "Pets"], ["Travel", "Pets"])}</div><div><div class="flabel">Subcategories</div>${chipList(["Transport › Taxi", "Utilities › Internet", "Health › Pharmacy"], [])}</div>${button("Add 2 categories")}`);
const suggestNone = behindCats + autoSheet("Suggested categories", `${suggestIntro}<div class="card">${note("You already have every suggested category.")}</div><div class="btn primary" style="opacity:.4">Choose categories to add</div>`);

const CSS = `
.kid small,.card .g>small{font-size:12px}
.pad{padding-top:12px}
.ptitle{font-size:32px;font-weight:700;letter-spacing:-1px;flex:1}
.mpill{height:44px;display:inline-flex;align-items:center;gap:6px;padding:0 16px;border-radius:99px;background:var(--surface);border:1px solid var(--border);font-size:14px;font-weight:600}
.two{display:grid;grid-template-columns:1fr 1fr;gap:12px;align-items:start}.two>.card{margin:0}
.sheetbody{gap:14px}.sheet.auto:not(:has(.sheetfoot)) .sheetbody{padding-bottom:30px}
.center{text-align:center;color:var(--textSecondary);font-size:14px;padding:16px;line-height:20px}
.ferr{color:var(--expense);font-size:13px;font-weight:600;margin:6px 0 0 4px}.field.bad{border-color:var(--expense)}
.card.tint{background:var(--accentSubtle);border-color:var(--accentBorder)}.card.overcard{background:var(--expenseSubtle);border-color:transparent}.card.duecard{background:var(--warningSubtle);border-color:transparent}
.hbar{height:11px;border-radius:99px;background:#ffffff2e;overflow:hidden;margin-top:12px}.hbar i{display:block;height:100%;border-radius:99px;background:var(--chartOnHero)}
.hpill{display:inline-block;margin-top:12px;padding:6px 12px;border-radius:99px;background:#ffffff1f;font-size:13px;font-weight:700}
.addchip{display:inline-flex;align-items:center;gap:5px;height:36px;padding:0 13px;border-radius:99px;background:var(--accentSubtle);color:var(--accentHover);font-size:13px;font-weight:700;white-space:nowrap}
.menu{position:absolute;z-index:9;background:var(--sheetCard);border:1px solid var(--borderStrong);border-radius:18px;padding:6px;box-shadow:0 20px 34px -18px var(--overlay)}.menu>div{padding:11px 12px;gap:12px}.menu b{font-size:14px}.menu .mgrid{padding:6px 0 0}
.mgrid{display:grid;grid-template-columns:repeat(3,1fr);gap:6px}.mgrid span{height:40px;border-radius:14px;background:var(--surface2);display:flex;align-items:center;justify-content:center;font-size:14px;font-weight:600}.mgrid span.on{background:var(--accent);color:var(--textOnAccent)}
.vbars{display:flex;gap:12px;align-items:flex-end;margin-top:12px}.vbars>div{flex:1;display:flex;flex-direction:column;align-items:center;gap:6px}.vbars i{width:100%;border-radius:9px 9px 4px 4px;display:block}
.pick{display:flex;align-items:center;gap:12px;height:48px;padding:0 14px;border-radius:14px;background:var(--sheetCard)}.pick.on{background:var(--accentSubtle);color:var(--accentHover)}
.sky{border-radius:28px;padding:20px;background:var(--infoSubtle);border:1px solid var(--border)}
.ring{position:relative;flex:none}.ring svg{display:block}.ring>div{position:absolute;inset:0;display:flex;flex-direction:column;align-items:center;justify-content:center;text-align:center}
.done{width:50px;height:50px;border-radius:17px;background:var(--accent);color:var(--textOnAccent);display:flex;align-items:center;justify-content:center;flex:none}
.plusbox{width:40px;height:40px;border-radius:14px;background:var(--surface2);color:var(--accent);display:flex;align-items:center;justify-content:center;flex:none}
.hero.amount{text-align:center;padding:12px 20px}.hero.amount .num{font-size:46px;font-weight:700;letter-spacing:-2px;line-height:1.25}.hero.amount .ghost{opacity:.45}
.chead{width:40px;height:40px;border-radius:14px;background:var(--sheetCard);color:var(--accentHover);display:flex;align-items:center;justify-content:center;flex:none}.chead.round{width:36px;height:36px;border-radius:50%;color:var(--textSecondary)}.chead.tinted{background:var(--surface2)}
.pcard{border-radius:22px;padding:15px;border:1px solid var(--accentBorder);background:var(--accentSubtle)}.pbtn{flex:1;height:44px;border-radius:99px;background:var(--sheetCard);display:flex;align-items:center;justify-content:center;font-size:13px;font-weight:600}.pbtn.yes{background:var(--accent);color:var(--textOnAccent)}
.opt{min-height:44px;border-radius:99px;background:var(--sheetCard);display:flex;justify-content:space-between;align-items:center;padding:0 16px;gap:10px}.opt b{font-size:13px}.opt.on{background:var(--accent);color:var(--textOnAccent)}.opt.on small{color:var(--textOnAccent)}
.kv{padding:0}.kv>div{display:flex;justify-content:space-between;gap:12px;padding:12px 16px}.kv>div+div{border-top:1px solid var(--divider)}.kv span{font-size:14px;color:var(--textSecondary);font-weight:600}.kv b{font-size:14px}
.when{display:inline-block;margin-top:3px;font-size:11.5px;font-weight:700;color:var(--textSecondary);border-radius:99px}.when.warning{padding:2px 9px;background:var(--warningSubtle);color:var(--warning)}.when.accent{padding:2px 9px;background:var(--accentSubtle);color:var(--accentHover)}
.glass{background:#ffffff17;border-radius:18px;padding:8px 10px;text-align:center}.glass b{display:block;font-size:14px}
.calstats{display:grid;grid-template-columns:1fr 1.3fr 1fr;gap:8px;margin-top:12px;text-align:center}.calstats small{font-size:11px}.calstats b{display:block;font-size:13px}
.cgrid7{display:grid;grid-template-columns:repeat(7,1fr);gap:4px}.head7 em{font-style:normal;text-align:center;font-size:11px;font-weight:700;color:var(--textSecondary);padding-bottom:4px}
.cgrid7 .day{height:54px;border-radius:14px;display:flex;flex-direction:column;align-items:center;justify-content:space-between;padding:6px 1px 3px;background:var(--surface)}.cgrid7 .day b{font-size:13px;line-height:13px}.cgrid7 .day small{font-size:9px;line-height:11px;height:11px;color:var(--textSecondary)}.cgrid7 .day.today{box-shadow:0 0 0 2px var(--accent) inset}.cgrid7 .day.on{background:var(--accent);color:var(--textOnAccent)}
.dots{display:flex;gap:2px;height:6px}.dots i,.legend2 i{width:6px;height:6px;border-radius:50%;display:inline-block}
i.income,.kind.income{background:var(--income)}i.warning,.kind.warning{background:var(--warning)}i.loan,.kind.loan{background:var(--info)}i.target,.kind.target{background:var(--sw-violet-fg)}i.budget,.kind.budget{background:var(--sw-teal-fg)}i.holiday,.kind.holiday{background:var(--sw-pink-fg)}
.legend2{display:flex;flex-wrap:wrap;gap:6px 14px;font-size:12px;color:var(--textSecondary);padding:0 4px}.legend2 span{display:flex;align-items:center;gap:6px}.legend2 i{width:8px;height:8px}.legend2 i.heat{width:20px;border-radius:9px;background:color-mix(in srgb,var(--expense) 40%,transparent)}
.kind{width:44px;height:44px;border-radius:14px;color:var(--surface);display:flex;align-items:center;justify-content:center;flex:none}
.sq{width:11px;height:11px;border-radius:4px;flex:none}.seg span{font-size:13.5px}
.kid{display:flex;align-items:center;gap:10px;background:var(--surface2);border-radius:14px;padding:7px 10px}
.linkbtn{height:44px;border-radius:99px;background:var(--accentSubtle);color:var(--accentHover);display:flex;align-items:center;justify-content:center;gap:8px;font-size:14px;font-weight:600}
.toast{position:absolute;left:60px;right:60px;bottom:60px;background:var(--surface3);border-radius:26px;padding:12px;text-align:center;font-size:13.5px;z-index:9}
`;

U.render([
  ["31-budgets", "Budgets", [["Budgets", budgets], ["Near, over and archived", budgetsStates], ["Pick a month", monthMenu], ["No budgets", noBudgets]]],
  ["32-budget-details", "Budget details", [["Details", budDetail], ["Transactions", budDetailMore], ["Over budget", budOver], ["More options", budMenu]]],
  ["33-budget-form", "Budget form", [["New budget", budNew], ["Custom period", budCustom], ["Missing details", budErrors], ["Categories", budCats]]],
  ["34-budget-other", "Budgets: delete and loading", [["Delete", budDelete], ["Loading", budgetsLoading]]],
  ["35-goals", "Goals", [["Goals", goals], ["Completed and archived", goalsMore], ["No goals", noGoals], ["Loading", goalsLoading]]],
  ["36-goal-details", "Goal details", [["Details", goalDetail], ["Contributions", goalContribs], ["Archived, none yet", goalArchived], ["Delete", goalDelete]]],
  ["37-goal-money", "Add money and new goal", [["Add money", addMoney], ["Amount chosen", addMoneyFilled], ["New goal", goalNew], ["Choose an account", goalError]]],
  ["38-goal-form", "Goal form", [["Account list", goalAccounts], ["Edit, scrolled", goalEdit]]],
  ["41-recurring", "Recurring", [["Recurring", recurring], ["Later, one paused", recLater], ["Income", recIncome], ["No income rules", recNone]]],
  ["42-recurring-states", "Recurring: confirm an amount", [["None yet", recEmpty], ["Confirm", confirmDue], ["Change the amount", confirmChange], ["Expected income", confirmIncome]]],
  ["43-recurring-details", "Recurring details", [["Details", recDetail], ["Pause", recPause], ["Delete", recDelete], ["Paused", recPaused]]],
  ["44-recurring-form", "New recurring", [["Empty", recNew], ["Use your last", recHint], ["Same amount?", recAmountQ], ["Bonus", recBonus]]],
  ["45-recurring-form-more", "Recurring form", [["Edit", recEdit], ["Every two weeks", recWeekly], ["Missing details", recErrors], ["End date", recEndError]]],
  ["46-recurring-loading", "Recurring: loading", [["Loading", recLoading]]],
  ["51-calendar", "Calendar", [["Month summary", calTop], ["Month grid", calGrid], ["Coming up", calComing], ["Bills, one account", calBills]]],
  ["52-calendar-day", "Calendar days", [["Today", dayToday], ["Bills due", dayBills], ["Empty day", dayEmpty], ["Nothing coming up", calEmptyAgenda]]],
  ["55-reports", "Reports", [["Month", repMonth], ["Month, scrolled", repMore], ["Income", repIncome], ["Week, overspent", repWeek]]],
  ["56-reports-more", "Reports: other ranges", [["Custom", repCustom], ["Year", repYear], ["Nothing yet", repEmpty], ["Loading", repLoading]]],
  ["61-categories", "Categories", [["Expense", cats], ["Subcategories", catsOpen], ["Suggested and archived", catsBottom], ["Row menu", catsMenu]]],
  ["62-categories-states", "Categories: other states", [["Income", catsIncome], ["No categories", noCats], ["Loading", catsLoading], ["Delete", catDelete]]],
  ["63-category-form", "Category form", [["Add", catNew], ["Edit a parent", catEdit], ["Missing name", catNameError], ["Merge", merge]]],
  ["64-category-details", "Category details", [["Numbers", catDetail], ["Recent", catRecent], ["Archived, empty", catKids], ["Could not load", catFailed]]],
  ["65-category-sheets", "Merge and suggestions", [["Merge chosen", mergePicked], ["Suggested", suggest], ["Nothing to suggest", suggestNone]]],
], path.join(__dirname, "images", "plan"), CSS);
