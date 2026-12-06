// Phase 3 screens: adding, editing and viewing a transaction (TransactionSheets.kt, SplitFromTransaction.kt).
// Run from the repository root: node docs/design/porcelain/screens-money.js
const path = require("path"), assert = require("assert");
const U = require("./lib"), D = require("./sample-data");
const { ic, tile, money, iconBtn, nav, fab, button, sheet, autoSheet } = U;
const A = D.accounts;

/* ---------- figures used on screen, worked out and checked ---------- */
const after = (acc, v) => A[acc].balance + v;
assert.strictEqual(after("savings", -640), 177470);
const diningNear = { spent: D.budgets[1][1] + 640, limit: D.budgets[1][2] };
assert(diningNear.spent / diningNear.limit >= 0.8 && diningNear.spent <= diningNear.limit, "near-limit warning needs 80 to 100%");
const diningOver = D.budgets[1][1] + 5000;
const free = A.savings.balance - A.savings.held;
assert.strictEqual(free, 119110);
// Loan interest, the same way the app works it out: simple, by day, 30 days to a month.
const days = Math.round((Date.UTC(2026, 10, 29) - Date.UTC(2026, 8, 29)) / 864e5);
const interest = Math.round(10000 * 100 * (2 / 100) * (days / 30)) / 100;
const ravi = 10000 + interest;
assert.strictEqual(days, 61);
assert.strictEqual(interest, 406.67);
// Savings balance just before the oldest savings row in the shared data, which is later than Nov 20.
const oldestSavings = D.transactions.filter((t) => t.acc === "savings").pop();
const onNov20 = oldestSavings.after + (oldestSavings.type === "in" ? -oldestSavings.amount : oldestSavings.amount);
assert.strictEqual(onNov20, 179390);

/* ---------- pieces ---------- */
const seg = (items, on) => `<div class="seg">${items.map((x) => `<span class="${x === on ? "on" : ""}">${x}</span>`).join("")}</div>`;
const types = (on) => seg(["Expense", "Income", "Transfer"], on);
const hero = (amount, foot = "", error = "") => `<div class="hero amount"><small>Amount</small><div class="num">₹<span class="${amount ? "" : "ghost"}">${amount || "0.00"}</span>${amount ? "<u></u>" : ""}</div>${foot ? `<small class="foot">${foot}</small>` : ""}${error ? `<div class="herr">${error}</div>` : ""}</div>`;
const err = (t) => `<div class="ferr">${t}</div>`;
const field = (name, value, ph = "", error = "") => `<div class="g">${name ? `<div class="flabel">${name}</div>` : ""}<div class="field ${error ? "bad" : ""}">${value ? `<span>${value}</span>` : `<em>${ph}</em>`}</div>${error ? err(error) : ""}</div>`;
const select = (name, value) => `<div class="g">${name ? `<div class="flabel">${name}</div>` : ""}<div class="field"><span>${value}</span>${ic("ChevronDown", 16)}</div></div>`;
const date = (name, value = "Today") => `<div class="g"><div class="flabel">${name}</div><div class="field" style="justify-content:flex-start">${ic("Calendar", 18)}<span>${value}</span></div></div>`;
const account = (name, key, error = false) => {
  const a = key && A[key];
  return `<div class="g"><div class="flabel">${name}</div><div class="field acc ${error ? "bad" : ""}">${a ? `${tile(a.icon, a.sw, 32)}<div class="g"><b class="cut">${a.name}</b><small>${money(a.balance)}</small></div>` : `<em class="g">${name === "To" ? "Choose" : "Select"}</em>`}${ic("ChevronDown", 16)}</div></div>`;
};
const row2 = (a, b) => `<div class="two ${a.includes("field acc") ? "wide" : ""}">${a}${b}</div>`;
const category = (picked, cats = ["Groceries", "Dining out", "Transport"], error = "") => {
  const other = picked && !cats.includes(picked);
  return `<div><div class="flabel">Category</div><div class="cats">${cats.map((c) => `<span class="qc ${c === picked ? "on" : ""}"><i>${c}</i></span>`).join("")}<span class="qc ${other ? "on" : "dash"}"><i>${other ? picked : "More"}</i></span></div>${error ? err(error) : ""}</div>`;
};
const ICONS = { Note: "StickyNote", Repeat: "Repeat", Loan: "Handshake", Split: "Users", Goal: "Target" };
const details = (list, on = []) => `<div><div class="flabel">More details</div><div class="dchips">${list.map((n) => `<span class="dc ${on.includes(n) ? "on" : ""}">${ic(ICONS[n], 15, 2.2)}${n}</span>`).join("")}</div></div>`;
const banner = (text, kind, icon = true) => `<div class="banner ${kind} top">${icon ? ic("TriangleAlert", 18) : ""}<span>${text}</span></div>`;
const cardHead = (icon, title, hint, remove) => `<div class="flex" style="gap:12px;align-items:flex-start"><span class="chead">${ic(icon, 20)}</span><div class="g"><b>${title}</b>${hint ? `<small>${hint}</small>` : ""}</div>${remove ? `<span class="chead round">${ic("X", 16, 2.2)}</span>` : ""}</div>`;
const prompt = (icon, title, hint, yes, no, kind = "accentcard", error = "") => `<div class="pcard ${error ? "expcard" : kind}">${cardHead(icon, title, hint)}<div class="flex" style="margin-top:12px"><span class="pbtn yes">${yes}</span><span class="pbtn">${no}</span></div>${error ? err(error) : ""}</div>`;
const detail = (icon, title, hint, body = "", green = false) => `<div class="pcard ${green ? "accentcard" : "plain"}">${cardHead(icon, title, hint, true)}${body ? `<div class="stackin">${body}</div>` : ""}</div>`;
const choice = (icon, title, hint, options, on) => `<div class="pcard accentcard">${cardHead(icon, title, hint)}<div class="stackin" style="gap:8px">${options.map(([l, note]) => `<div class="opt ${l === on ? "on" : ""}"><b>${l}</b>${note ? `<small>${note}</small>` : ""}</div>`).join("")}</div></div>`;
const toggleLine = (title, hint, on) => `<div class="flex" style="gap:12px"><div class="g"><b>${title}</b><small>${hint}</small></div><span class="switch ${on ? "on" : ""}"><i></i></span></div>`;

const homeCard = `<div class="hero"><small style="font-size:14px">Total Balance</small><div class="big">${money(D.assets)}</div></div>`;
const backdrop = `<div class="pad col"><div class="head"><span class="logo">Spent<i>.</i></span>${iconBtn("Bell")}${iconBtn("Menu")}</div>${homeCard}</div>`;
const form = (body, save = "Save expense", o = {}) => backdrop + sheet(o.title || "New transaction", body, `${o.discard ? `<div class="btn secondary">Discard</div>` : ""}<div class="btn primary grow">${save}</div>`, 60);

/* ---------- 11: adding an expense ---------- */
const empty = form(`${types("Expense")}${hero("")}${field("Merchant", "", "e.g. Amazon, Starbucks")}${category("")}${row2(account("Account", null), date("Date"))}${details(["Note", "Repeat", "Loan", "Split"])}`);
const filled = form(`${types("Expense")}${hero("640", `Savings account balance after: ${money(after("savings", -640))}`)}${field("Merchant", "BigBasket")}${category("Groceries")}${row2(account("Account", "savings"), date("Date"))}${details(["Note", "Repeat", "Loan", "Split"])}`);
const catTile = ([n, i, sw], on) => `<div class="ctile ${on ? "on" : ""}">${tile(i, sw, 44)}<small>${n}</small></div>`;
const MOST = [["Groceries", "ShoppingCart", "emerald"], ["Dining out", "UtensilsCrossed", "orange"], ["Transport", "CarFront", "cyan"], ["Shopping", "ShoppingBag", "pink"]];
const REST = [["Utilities", "Zap", "amber"], ["Rent", "House", "indigo"], ["Fun", "Clapperboard", "violet"], ["Health", "HeartPulse", "rose"], ["Education", "GraduationCap", "blue"], ["Transfer", "ArrowLeftRight", "slate"], ["Loan Repayment", "HandCoins", "teal"]];
const catSheet = filled + `<div class="scrim" style="z-index:8"></div><div class="sheet auto" style="z-index:9"><div class="grab"></div><div class="sheetbody" style="gap:12px"><h3>Category</h3><div class="field"><em>Search categories</em></div><div class="flabel">Most used</div><div class="cgrid">${MOST.map((c, i) => catTile(c, i === 0)).join("")}</div><div class="flabel">Other categories</div><div class="cgrid">${REST.map((c) => catTile(c)).join("")}</div></div></div>`;
const missing = form(`${types("Expense")}${hero("", "", "Amount must be greater than 0")}${field("Merchant", "", "e.g. Amazon, Starbucks", "Add a title")}${category("", undefined, "Please select a category.")}<div>${row2(account("Account", null, true), date("Date"))}${err("Choose an account")}</div>${details(["Note", "Repeat", "Loan", "Split"])}`);

/* ---------- 12: warnings and account list ---------- */
const nearBudget = form(`${types("Expense")}${hero("640", `Savings account balance after: ${money(after("savings", -640))}`)}${banner(`This takes "Dining out" to ${Math.round((diningNear.spent / diningNear.limit) * 100)}% — ${money(diningNear.limit - diningNear.spent)} left of ${money(diningNear.limit)}.`, "warning")}${field("Merchant", "Pizza night")}${category("Dining out")}${row2(account("Account", "savings"), date("Date"))}${details(["Note", "Repeat", "Loan", "Split"])}`);
const overBudget = form(`${types("Expense")}${hero("5,000", `Cash balance after: ${money(after("cash", -5000))}`)}${banner(`This puts "Dining out" ${money(diningOver - 6000)} over budget (${Math.round((diningOver / 6000) * 100)}% of ${money(6000)}).`, "expense")}${banner("This would put Cash below zero.", "expense", false)}${field("Merchant", "Team dinner")}${category("Dining out")}${row2(account("Account", "cash"), date("Date"))}`);
const goalMoney = form(`${types("Expense")}${hero("1,50,000", `Savings account balance after: ${money(after("savings", -150000))}`)}${banner(`Savings account holds ${money(A.savings.held)} for goals (Goa trip, New laptop). Only ${money(free)} is free, so this would use ${money(150000 - free)} of goal money.`, "warning")}${field("Merchant", "Car down payment")}${category("Transport")}${row2(account("Account", "savings"), date("Date"))}`);
const accountOpen = filled + `<div class="menu" style="top:520px;left:24px;width:250px">${["savings", "cash", "card"].map((k) => `<div class="flex">${tile(A[k].icon, A[k].sw, 32)}<div><b>${A[k].name}</b><small>${money(A[k].balance)}</small></div></div>`).join("")}<div class="flex">${tile("TrendingUp", "indigo", 32)}<div><b>Mutual funds</b><small>${money(80000)}</small></div></div></div>`;

/* ---------- 13: pickers and extras ---------- */
const dialog = (inner, top = 300) => `<div class="scrim" style="z-index:8"></div><div class="modal" style="top:${top}px;z-index:9">${inner}</div>`;
const investment = filled + dialog(`<h3 style="font-size:21px">Use this account?</h3><p>"Mutual funds" is an investment account. Recording this transaction against it will affect its tracked balance.</p><div class="flex">${button("Cancel", "secondary")}${button("Use it", "secondary")}</div>`);
const monthGrid = `<div class="dpgrid">${"SMTWTFS".split("").map((d) => `<em>${d}</em>`).join("")}${Array.from({ length: 30 }, (_, i) => `<span class="${i === 28 ? "on" : ""}">${i + 1}</span>`).join("")}</div>`;
const datePicker = filled + dialog(`<small>Select date</small><h3 style="font-size:28px;margin:6px 0 14px">Nov 29, 2026</h3><div class="sb" style="border-top:1px solid var(--divider);padding-top:12px"><b>November 2026</b><span class="flex">${ic("ChevronLeft", 18)}${ic("ChevronRight", 18)}</span></div>${monthGrid}<div style="display:flex;justify-content:flex-end;gap:24px;margin-top:8px"><span class="link" style="color:var(--textSecondary);font-size:14px">Cancel</span><span class="link" style="font-size:14px">OK</span></div>`, 170);
const noteSplit = form(`${category("Groceries")}${row2(account("Account", "savings"), date("Date"))}${details(["Note", "Repeat", "Loan", "Split"], ["Note", "Split"])}${detail("StickyNote", "Note", "", field("", "Weekly vegetables"))}${detail("Users", "Split with a group", "After saving, choose the group and how to split.")}`);
const duplicate = form(`${types("Expense")}${hero("500", `Savings account balance after: ${money(after("savings", -500))}`)}${field("Merchant", "Metro card")}${category("Transport")}${row2(account("Account", "savings"), date("Date"))}${details(["Note", "Repeat", "Loan", "Split"])}`);

/* ---------- 14 and 15: income, repeat, goal ---------- */
const INC = ["Salary", "Business", "Interest"];
const incomeHead = (amount = "85,000") => `${types("Income")}${hero(amount, `Savings account balance after: ${money(after("savings", Number(amount.replace(/,/g, ""))))}`)}${field("Source", "Salary")}`;
const salaryPrompt = form(`${incomeHead()}${category("Salary", INC)}${row2(account("Account", "savings"), date("Date"))}${details(["Note", "Repeat", "Loan", "Goal"])}${prompt("Repeat", "Is this your regular salary?", "Set it to repeat, on the last working day or any day you choose.", "Yes, repeat it", "Not now")}`, "Save income");
const repeats = detail("Repeat", "Repeats every month", "Creates a recurring income from the next month");
const repeatTop = `${category("Salary", INC)}${details(["Note", "Repeat", "Loan", "Goal"], ["Repeat"])}${repeats}`;
const whichDay = form(`${repeatTop}${choice("CalendarClock", "When does your salary arrive?", "Most people are paid on the last working day.", [["Same date each month", "the 29th"], ["Last day of the month"], ["Last working day", "Mon to Fri"]], "Same date each month")}`, "Save income");
const amountQ = form(`${repeatTop}${choice("Wallet", "Does the amount stay the same?", "Ask me each time shows a prompt on the due date to confirm or change it.", [["Always the same", "added automatically"], ["Ask me each time", "confirm or change"]], "Always the same")}`, "Save income");
const bonusQ = form(`${repeatTop}${choice("Gift", "Do you get a bonus?", "Many employers pay one every few months, on top of the regular amount.", [["No bonus"], ["Yes, add a bonus"]], "Yes, add a bonus")}<div class="pcard plain">${row2(field("Bonus amount", "10,000"), field("Every (months)", "3"))}<div class="btn primary" style="margin-top:12px">Done</div></div>`, "Save income");
const summary = form(`${repeatTop}${detail("CalendarClock", "Schedule", "Last working day · Same amount · No bonus")}`, "Save income");
const billPrompt = form(`${types("Expense")}${hero("22,000", `Savings account balance after: ${money(after("savings", -22000))}`)}${field("Merchant", "House rent")}${category("Rent")}${row2(account("Account", "savings"), date("Date"))}${details(["Note", "Repeat", "Loan", "Split"])}${prompt("Repeat", "Does this repeat every month?", "Add it as a monthly item so it is recorded for you.", "Yes, repeat it", "Not now")}`);
const rentAmount = form(`${category("Rent")}${details(["Note", "Repeat", "Loan"], ["Repeat"])}${detail("Repeat", "Repeats every month", "Creates a recurring bill from the next month")}${choice("Wallet", "Is the amount always the same?", "Rent is mostly the same but changes now and then. Choose ask me to check each time.", [["Always the same", "added automatically"], ["Ask me each time", "confirm or change"]], "Ask me each time")}`);
const chipRow = (items, on) => `<div class="chips">${items.map((x) => `<span class="chip ${x === on ? "on" : ""}">${x}</span>`).join("")}</div>`;
const goalContribution = form(`${incomeHead("5,000")}${category("Salary", INC)}${row2(account("Account", "savings"), date("Date"))}${details(["Note", "Repeat", "Loan", "Goal"], ["Goal"])}${detail("Target", "For a goal", "It stays in Savings account but is set aside, so it is not spent by mistake.", chipRow(["Goa trip", "New laptop"], "Goa trip"))}`, "Save income");

/* ---------- 16: transfers ---------- */
const swap = `<span class="swap">${ic("ArrowLeftRight", 17)}</span>`;
const fromTo = (from, to, e = "") => `<div><div class="fromto">${account("From", from)}${swap}${to === "usd" ? `<div class="g"><div class="flabel">To</div><div class="field acc">${tile("Landmark", "indigo", 32)}<div class="g"><b class="cut">Travel dollars</b><small>$420.00</small></div>${ic("ChevronDown", 16)}</div></div>` : account("To", to, !!e)}</div>${e ? err(e) : ""}</div>`;
const transfer = form(`${types("Transfer")}${hero("2,000")}${fromTo("savings", "cash")}${date("Date")}${details(["Note"])}`, "Save transfer");
const crossTransfer = form(`${types("Transfer")}${hero("5,000")}${fromTo("savings", "usd")}<div>${field("Recipient gets", "$ 59.50")}<small style="margin:6px 4px 0">Live exchange rate — edit the amount if your bank used a different one.</small></div>${date("Date")}${details(["Note"])}`, "Save transfer");
const transferError = form(`${types("Transfer")}${hero("2,000")}${fromTo("savings", null, "Choose a destination account")}${date("Date")}${details(["Note"])}`, "Save transfer");
const transferGoal = form(`${types("Transfer")}${hero("10,000")}${fromTo("cash", "savings")}${banner("This would put Cash below zero.", "expense", false)}${date("Date")}${details(["Note", "Goal"], ["Note", "Goal"])}${detail("StickyNote", "Note", "", field("", "", "Add a detail"))}${detail("Target", "For a goal", "It stays in Savings account but is set aside, so it is not spent by mistake.", chipRow(["Goa trip", "New laptop"], "Goa trip"))}`, "Save transfer");

/* ---------- 17 and 18: lending, borrowing ---------- */
const lendHead = `${types("Expense")}${hero("10,000", `Savings account balance after: ${money(after("savings", -10000))}`)}${field("Merchant", "Priya")}`;
const lendQ = (e) => form(`${lendHead}${prompt("Handshake", "Paying a person. Do you expect it back?", "Gifts are never counted as owed.", "Yes, I'm lending", "Gift or payment", "warncard", e)}${category("Transfer")}${row2(account("Account", "savings"), date("Date"))}`);
const interestFields = (borrowed, on) => `${toggleLine(borrowed ? "Paying interest?" : "Charging interest?", "Worked out for you, day by day, until it is paid", on)}${on ? `<div class="two" style="grid-template-columns:1fr 1.4fr">${field("Rate (%)", "2")}<div><div class="flabel">Per</div>${seg(["Month", "Year"], "Month")}</div></div><small>About ${money(200)} per month on ${money(10000)}. Simple interest on what is still unpaid; payments go to interest first, then the amount.</small>` : ""}`;
const lending = form(`${field("Merchant", "Priya", "e.g. Rahul, Family, Hospital")}${detail("Handshake", "Lending to Priya", "Shown under Accounts and in their chat.", `${date("Return by", "Dec 29, 2026")}${interestFields(false, true)}`, true)}${category("Transfer")}`);
const gift = form(`${lendHead}${detail("Gift", "Gift or payment", "Not counted as owed.")}${category("Transfer")}${row2(account("Account", "savings"), date("Date"))}${details(["Note", "Repeat", "Loan"])}`);
const borrowQ = form(`${types("Income")}${hero("20,000", `Savings account balance after: ${money(after("savings", 20000))}`)}${field("Source", "Dad")}${prompt("Handshake", "Is this a loan you will repay?", "Counted as owed until repaid.", "Yes, I'm borrowing", "No, ordinary income", "warncard")}${category("", INC)}${row2(account("Account", "savings"), date("Date"))}`, "Save income");
const borrowing = form(`${field("Source", "Dad")}${detail("Handshake", "Borrowing from Dad", "Counted as owed until repaid.", `${select("Borrowed from", "Family")}${date("Repay by", "Dec 29, 2026")}${interestFields(true, false)}`, true)}${category("Loan / Borrowed Money", INC)}`, "Save income");
const paidBack = form(`${types("Income")}${hero("4,000", `Savings account balance after: ${money(after("savings", 4000))}`)}${field("Source", "Priya")}${prompt("HandCoins", "Is this Priya paying you back?", `Priya owes you ${money(6000)} in total.`, "Yes, repayment", "No, other income")}${category("", INC)}${row2(account("Account", "savings"), date("Date"))}`, "Save income");
const payBack = form(`${types("Expense")}${hero("5,000", `Savings account balance after: ${money(after("savings", -5000))}`)}${field("Merchant", "Dad")}${prompt("HandCoins", "Are you paying back Dad?", `You owe Dad ${money(20000)} in total.`, "Yes, repayment", "No, other payment")}${category("")}${row2(account("Account", "savings"), date("Date"))}`);

/* ---------- 19: repayment ---------- */
const loanRow = (name, sub, on) => `<div class="loan ${on ? "on" : ""}"><div class="g"><b>${name}</b><small>${sub}</small></div><span class="box">${on ? ic("Check", 14, 3) : ""}</span></div>`;
const remaining = (v, options) => `<div class="pcard plain"><b>What about the remaining ${money(v)}?</b><div class="stackin" style="gap:8px">${options.map(([t, h], i) => `<div class="radio ${i === 0 ? "on" : ""}"><div class="g"><b>${t}</b><small>${h}</small></div><span class="dotr"></span></div>`).join("")}</div></div>`;
const owedBox = (owed, name, pay, left) => `<div class="pcard plain"><div class="sb"><b style="color:var(--textSecondary);font-size:14px">Owed on the selected</b><b>${money(owed)}</b></div>${pay !== owed ? `<span class="link">Pay all of it (${money(owed)})</span>` : ""}<div style="border-top:1px solid var(--divider);margin-top:12px;padding-top:12px"><div class="flex"><span class="g">${name}</span><b>${money(Math.min(pay, owed))}</b><small style="color:var(--${left > 0 ? "warning" : "accent"})">${left > 0 ? `${money(left)} left` : "settled"}</small></div>${pay > owed ? `<div class="ferr">${money(pay - owed)} is more than is owed on the selected loans.</div>` : ""}</div></div>`;
const repayCard = (body) => detail("HandCoins", "Repayment", "Oldest loan first, interest first.", body, true);
const loanTitle = `<div class="sb"><div class="flabel" style="margin:0">Which loans is this repaying?</div></div>`;
const loanTitleAll = `<div class="sb"><div class="flabel" style="margin:0">Which loans is this repaying?</div><span class="link">Select all</span></div>`;
const NO_INTEREST = [["Keep it open", "It stays as a loan until it is paid"], ["Waive it", "Write the rest off; the loan is closed"], ["Move it to a new loan", "Closes this loan and opens a new one for what is left, with no interest"]];
const WITH_INTEREST = [["Keep it open", "Interest keeps adding up on what is left"], ["Keep it, stop interest", "The amount owed is frozen from this date"], NO_INTEREST[1], NO_INTEREST[2]];
const part = form(`${repayCard(`${loanTitleAll}${loanRow("Priya", `${money(6000)} owed · Oct 2`, true)}${loanRow("Arjun", `${money(5000)} owed · Oct 20`, false)}${owedBox(6000, "Priya", 4000, 2000)}${remaining(2000, NO_INTEREST)}`)}`, "Save income");
const withInterest = form(`${repayCard(`${loanTitle}${loanRow("Ravi", `${money(ravi)} owed (incl. ${money(interest)} interest) · Sep 29 · 2% per month`, true)}${remaining(Math.round((ravi - 4000) * 100) / 100, WITH_INTEREST)}`)}`, "Save income");
const tooMuch = form(`${hero("7,000", `Savings account balance after: ${money(after("savings", 7000))}`)}${field("Source", "Priya")}${repayCard(`${loanTitle}${loanRow("Priya", `${money(6000)} owed · Oct 2`, true)}${owedBox(6000, "Priya", 7000, 0)}`)}`, "Save income");
const noLoans = form(`${types("Expense")}${hero("500")}${field("Merchant", "Kiran")}${repayCard(`<div class="flabel" style="margin:0">Which loans is this repaying?</div><p style="font-size:14px;color:var(--textSecondary)">You don't have any open borrowed loans right now.</p>`)}${category("Loan Repayment")}`);

/* ---------- 20 and 21: details ---------- */
const txHead = (icon, sw, title, day) => `<div class="flex" style="gap:14px">${tile(icon, sw, 54)}<div class="g"><h3>${title}</h3><small>${day}</small></div>${iconBtn("X")}</div>`;
const big = (t, pos) => `<div class="bignum ${pos ? "pos" : ""}">${t}</div>`;
const kv = (rows) => `<div class="card kv">${rows.map(([k, v]) => `<div><span>${k}</span><b>${v}</b></div>`).join("")}</div>`;
const linkBtn = (text, icon) => `<div class="linkbtn">${icon ? ic(icon, 16, 2.2) : ""}${text}</div>`;
const actions = `<div class="actions"><span class="edit">${ic("Pencil", 16, 2.2)}Edit</span><span class="dup">${ic("Copy", 16, 2.2)}Duplicate</span><span class="del">Delete</span></div>`;
const detailsSheet = (body) => backdrop + autoSheet("", body);
const expenseBody = txHead("ShoppingCart", "emerald", "BigBasket", "Nov 29") + big("-₹640.00") + kv([["Category", "Groceries"], ["Account", "Savings account"], ["Balance after", money(A.savings.balance)], ["Date", "Nov 29, 2026"], ["Note", "Weekly vegetables"]]);
const viewExpense = detailsSheet(expenseBody + linkBtn("Split with a group", "Users") + actions);
const deleteConfirm = detailsSheet(expenseBody + linkBtn("Split with a group", "Users") + `<div class="flex"><div class="btn secondary grow" style="flex:1">Cancel</div><div class="btn danger" style="flex:1">Yes, delete</div></div>`);
const viewTransfer = detailsSheet(txHead("ArrowLeftRight", "blue", "Transfer", "Nov 20") + big("₹5,000.00") + kv([["From account", "Savings account"], ["To account", "Travel dollars"], ["Converted to", "$59.50"], ["Balance after", money(onNov20)], ["Date", "Nov 20, 2026"]]) + actions);
const viewLoan = detailsSheet(txHead("ArrowLeftRight", "slate", "Priya", "Oct 2") + big("-₹10,000.00") + kv([["Category", "Transfer"], ["Account", "Savings account"], ["Date", "Oct 2, 2026"], ["Returns by", "Dec 15, 2026"], ["Interest", "None"], ["Paid back so far", money(4000)]]) + linkBtn("View loan history") + actions);
const viewShared = detailsSheet(txHead("BedDouble", "indigo", "Villa, night 1", "Nov 14") + big("-₹2,250.00") + kv([["Category", "Fun"], ["Account", "Savings account"], ["Date", "Nov 14, 2026"], ["Shared in", "Goa trip"], ["You paid", money(9000)], ["Your share", money(2250)]]) + linkBtn("Open group to change it", "Users"));
const viewLoading = detailsSheet(`<div class="skel" style="height:64px"></div><div class="skel" style="height:200px"></div>`);
const viewFailed = detailsSheet(`<p style="color:var(--textSecondary);padding:24px 0">Could not load this transaction.</p>`);
const edit = form(`${types("Expense")}${hero("640", `Savings account balance after: ${money(A.savings.balance)}`)}${field("Merchant", "BigBasket")}${category("Groceries")}${row2(account("Account", "savings"), date("Date"))}${details(["Note", "Loan"], ["Note"])}${detail("StickyNote", "Note", "", field("", "Weekly vegetables"))}`, "Save changes", { title: "Edit transaction", discard: true });

/* ---------- 22: split a saved expense, and messages ---------- */
const PEOPLE = ["You", "Priya", "Arjun", "Meera"];
const member = (name, value, input) => `<div class="mrow"><span class="box on">${ic("Check", 14, 3)}</span><b class="g">${name}</b>${input !== undefined ? `<span class="mini-in">${input}</span>` : ""}${value ? `<b class="mamt">${value}</b>` : ""}</div>`;
const splitForm = (type, rows, hint) => backdrop + sheet("Split with a group", `${chipRow(["Goa trip", "Flat 302"], "Goa trip")}${field("What was it for", "BigBasket")}${row2(`<div style="opacity:.5">${field("Amount (INR)", "640")}</div>`, date("Date"))}<div><div class="flabel">Paid by</div><div class="chips">${PEOPLE.map((p, i) => `<span class="chip ${i === 0 ? "on" : ""}" style="${i ? "opacity:.4" : ""}">${p}</span>`).join("")}</div></div><div><div class="flabel">Split</div>${seg(["Equally", "Exact", "Percent", "Shares"], type)}</div><div class="card" style="padding:0">${rows}</div><small>${hint}</small><div class="note">${ic("Wallet", 16)}Paid from your account. Your share is the spending.</div>${field("Note (optional)", "")}`, `<div class="btn primary grow">${ic("Receipt", 18)}Add expense</div>`, 60);
assert.strictEqual(640 / 4, 160);
const splitEqual = splitForm("Equally", PEOPLE.map((p) => member(p, money(160))).join(""), `Each owes ${money(160)}`);
const splitExact = backdrop + sheet("Split with a group", `<div><div class="flabel">Split</div>${seg(["Equally", "Exact", "Percent", "Shares"], "Exact")}</div><div class="card" style="padding:0">${[["You", "200"], ["Priya", "200"], ["Arjun", "140"], ["Meera", "0.00"]].map(([p, v]) => member(p, "", v)).join("")}</div><small>${money(640 - 540)} left to assign</small><div class="note">${ic("Wallet", 16)}Paid from your account. Your share is the spending.</div>${field("Note (optional)", "")}`, `<div class="btn primary grow">${ic("Receipt", 18)}Add expense</div>`, 60);
const noGroup = backdrop + autoSheet("Split with a group", `<div class="empty" style="padding:16px 4px"><span style="width:64px;height:64px;border-radius:20px">${ic("Users", 30)}</span><p>You have no group in INR yet.</p><div class="btn primary" style="align-self:stretch">Create a group</div></div>`);
const savedOffline = `<div class="pad col"><div class="head"><span class="logo">Spent<i>.</i></span>${iconBtn("Bell")}${iconBtn("Menu")}</div>${homeCard}</div>${fab(true)}${nav("Home")}<div class="toast">Saved on this phone. It will be sent when you are online.</div>`;

const saveFailed = filled + `<div class="toast" style="z-index:9;bottom:130px">Something went wrong.</div>`;
const saving = filled.replace('<div class="btn primary grow">Save expense</div>', '<div class="btn primary grow"><span class="spin"></span></div>');
assert(saving.includes('class="spin"'));
const splitMsg = (text) => backdrop + autoSheet("Split with a group", `<p style="text-align:center;color:var(--textSecondary);font-size:14px;font-weight:600;padding:32px 0">${text}</p>`);

/* ---------- styles for the form pieces ---------- */
const CSS = `
.spin{width:22px;height:22px;border-radius:50%;border:2.5px solid var(--textOnAccent);border-right-color:transparent}
.sheetbody{gap:14px}
.hero.amount{text-align:center;padding:14px 20px}.hero.amount .num{font-size:52px;font-weight:700;letter-spacing:-2px;line-height:1.25;display:flex;justify-content:center;align-items:center;gap:4px}.hero.amount .ghost{opacity:.45}.hero.amount u{width:3px;height:42px;background:var(--heroText);border-radius:3px}.hero.amount .foot{font-weight:600}.herr{font-size:13px;font-weight:600;color:var(--heroExpense);margin-top:4px}
.ferr{color:var(--expense);font-size:13px;font-weight:600;margin:6px 0 0 4px}.field.bad{border-color:var(--expense)}
.two{display:grid;grid-template-columns:1fr 1fr;gap:12px;align-items:start}.two.wide{grid-template-columns:1.45fr 1fr;gap:10px}
.fromto .field.acc{padding:0 8px;gap:6px}.fromto .field.acc>svg{display:none}.fromto .field.acc .tile{width:26px!important;height:26px!important}.fromto .field.acc b{font-size:12px}
.field.acc{padding:0 10px;gap:8px}.field.acc b{font-size:13px;display:block;line-height:16px}.field.acc small{font-size:11.5px;line-height:14px}
.cats{display:grid;grid-template-columns:repeat(4,1fr);gap:7px}.qc{height:40px;border-radius:99px;background:var(--sheetCard);border:2px solid var(--border);display:flex;align-items:center;justify-content:center;font-size:12px;font-weight:600;white-space:nowrap;overflow:hidden;padding:0 5px}.qc i{font-style:normal;overflow:hidden;text-overflow:ellipsis;min-width:0}.qc.on{background:var(--accentSubtle);border-color:var(--accent);color:var(--accentHover)}.qc.dash{border:2px dashed var(--borderStrong);background:transparent}
.dchips{display:flex;gap:7px}.dc{flex:1;height:46px;border-radius:99px;background:var(--sheetCard);border:2px solid var(--border);display:flex;align-items:center;justify-content:center;gap:5px;font-size:13px;font-weight:600}.dc.on{background:var(--accentSubtle);border-color:var(--accent);color:var(--accentHover)}
.banner.top{align-items:flex-start;font-size:13.5px;padding:11px 14px;line-height:19px}
.pcard{border-radius:22px;padding:15px;border:1px solid var(--border);background:var(--sheetCard)}.pcard.accentcard{background:var(--accentSubtle);border-color:var(--accentBorder)}.pcard.warncard{background:var(--warningSubtle);border-color:var(--warning)}.pcard.expcard{background:var(--expenseSubtle);border-color:var(--expense)}
.chead{width:40px;height:40px;border-radius:14px;background:var(--sheetCard);color:var(--accentHover);display:flex;align-items:center;justify-content:center;flex:none}.chead.round{width:36px;height:36px;border-radius:50%;color:var(--textSecondary)}.warncard .chead{color:var(--warning)}.pcard.plain .chead{background:var(--surface2)}
.pbtn{flex:1;height:44px;border-radius:99px;background:var(--sheetCard);display:flex;align-items:center;justify-content:center;font-size:13px;font-weight:600;white-space:nowrap}.pbtn.yes{background:var(--accent);color:var(--textOnAccent)}
.stackin{margin-top:12px;display:flex;flex-direction:column;gap:12px}
.opt{min-height:44px;border-radius:99px;background:var(--sheetCard);display:flex;justify-content:space-between;align-items:center;padding:0 16px;gap:10px}.opt b{font-size:13px}.opt.on{background:var(--accent);color:var(--textOnAccent)}.opt.on small{color:var(--textOnAccent)}
.loan,.radio{display:flex;align-items:center;gap:12px;border-radius:18px;background:var(--sheetCard);padding:11px 14px;border:2px solid transparent}.loan.on,.radio.on{border-color:var(--accent)}.radio b{font-size:14px}
.box{width:24px;height:24px;border-radius:7px;border:2px solid var(--borderStrong);display:flex;align-items:center;justify-content:center;flex:none}.loan.on .box,.box.on{background:var(--accent);border-color:var(--accent);color:var(--textOnAccent)}
.dotr{width:20px;height:20px;border-radius:50%;border:2px solid var(--borderStrong);flex:none}.radio.on .dotr{border-color:var(--accent);background:radial-gradient(circle,var(--accent) 45%,transparent 50%)}
.fromto{display:grid;grid-template-columns:1fr 36px 1fr;gap:6px;align-items:end}.swap{width:36px;height:36px;margin-bottom:8px;border-radius:50%;background:var(--accentSubtle);color:var(--accentHover);display:flex;align-items:center;justify-content:center}
.menu{position:absolute;z-index:9;background:var(--sheetCard);border:1px solid var(--borderStrong);border-radius:18px;padding:6px;box-shadow:0 20px 34px -18px var(--overlay)}.menu>div{padding:8px 10px;gap:10px}.menu b{font-size:14px;display:block}
.cgrid{display:grid;grid-template-columns:repeat(3,1fr);gap:4px}.ctile{display:flex;flex-direction:column;align-items:center;gap:5px;text-align:center;padding:5px 2px}.ctile.on .tile{box-shadow:0 0 0 2px var(--accent)}.ctile small{font-size:11.5px;line-height:14px}
.dpgrid{display:grid;grid-template-columns:repeat(7,1fr);text-align:center;margin-top:8px}.dpgrid em{font-style:normal;font-size:12px;color:var(--textMuted);padding:6px 0}.dpgrid span{height:38px;display:flex;align-items:center;justify-content:center;font-size:13px;border-radius:50%}.dpgrid span.on{background:var(--accent);color:var(--textOnAccent);width:38px;justify-self:center;font-weight:700}
.bignum{font-size:42px;font-weight:700;letter-spacing:-1.6px;line-height:1.1}
.kv{padding:0}.kv>div{display:flex;justify-content:space-between;gap:12px;padding:13px 16px}.kv>div+div{border-top:1px solid var(--divider)}.kv span{font-size:14px;color:var(--textSecondary);font-weight:600}.kv b{font-size:14px}
.linkbtn{height:44px;border-radius:99px;background:var(--accentSubtle);color:var(--accentHover);display:flex;align-items:center;justify-content:center;gap:8px;font-size:14px;font-weight:600}
.actions{display:grid;grid-template-columns:1fr 1.2fr 1fr;gap:10px}.actions span{height:52px;border-radius:99px;display:flex;align-items:center;justify-content:center;gap:8px;font-size:14px;font-weight:600}.actions .edit{background:var(--accent);color:var(--textOnAccent)}.actions .dup{background:var(--sheetCard);border:1px solid var(--borderStrong)}.actions .del{background:var(--expenseSubtle);color:var(--expense)}
.sheet.auto:not(:has(.sheetfoot)) .sheetbody{padding-top:14px;padding-bottom:30px}
.mrow{display:flex;align-items:center;gap:12px;padding:10px 16px;min-height:52px}.mrow+.mrow{border-top:1px solid var(--divider)}.mamt{width:80px;text-align:right}.mini-in{width:96px;height:38px;border-radius:14px;background:var(--surface2);display:flex;align-items:center;justify-content:flex-end;padding:0 12px;font-size:14px;font-weight:600}
.note{display:flex;gap:8px;align-items:center;background:var(--sheetCard);border-radius:18px;padding:12px 16px;font-size:12.5px;font-weight:600;color:var(--textSecondary);line-height:18px}.note svg{color:var(--accentHover)}
.toast{position:absolute;left:40px;right:40px;bottom:176px;background:var(--surface3);border:1px solid var(--border);border-radius:26px;padding:13px 20px;text-align:center;font-size:13.5px;line-height:19px;z-index:6}
`;

U.render([
  ["11-add-expense", "Add an expense", [["Empty", empty], ["Filled", filled], ["All categories", catSheet], ["Missing details", missing]]],
  ["12-warnings", "Warnings and accounts", [["Near a budget limit", nearBudget], ["Over budget, below zero", overBudget], ["Uses goal money", goalMoney], ["Account list", accountOpen]]],
  ["13-extras", "Pickers and extras", [["Investment account", investment], ["Date picker", datePicker], ["Note and split", noteSplit], ["Duplicate", duplicate]]],
  ["14-income-repeat", "Income that repeats", [["Salary prompt", salaryPrompt], ["Which day", whichDay], ["Same amount?", amountQ], ["Bonus", bonusQ]]],
  ["15-repeat-goal", "Repeating bills and goals", [["Schedule set", summary], ["Bill prompt", billPrompt], ["Rent amount", rentAmount], ["Save for a goal", goalContribution]]],
  ["16-transfer", "Transfers", [["Transfer", transfer], ["Another currency", crossTransfer], ["Missing account", transferError], ["With note and goal", transferGoal]]],
  ["17-lending", "Lending", [["Lend or gift?", lendQ("")], ["Must choose", lendQ("Choose lending or gift")], ["Lending", lending], ["Gift or payment", gift]]],
  ["18-borrowing", "Borrowing and paying back", [["Loan you will repay?", borrowQ], ["Borrowing", borrowing], ["Paying you back?", paidBack], ["Paying them back?", payBack]]],
  ["19-repayment", "Repayments", [["Part payment", part], ["With interest", withInterest], ["More than owed", tooMuch], ["No open loans", noLoans]]],
  ["20-details", "Transaction details", [["Expense", viewExpense], ["Delete", deleteConfirm], ["Another currency", viewTransfer], ["Loan", viewLoan]]],
  ["21-details-edit", "Details and edit", [["Shared expense", viewShared], ["Loading", viewLoading], ["Could not load", viewFailed], ["Edit", edit]]],
  ["22-split", "Split and messages", [["Split equally", splitEqual], ["Exact amounts", splitExact], ["No group yet", noGroup], ["Saved offline", savedOffline]]],
  ["23-saving", "Saving and loading", [["Saving", saving], ["Save failed", saveFailed], ["Split loading", splitMsg("Loading…")], ["Split could not load", splitMsg("Could not load. Check your connection.")]]],
], path.join(__dirname, "images", "money"), CSS);
