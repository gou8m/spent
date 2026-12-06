// Phase 5 screens: Loans, People and Groups, following LoansScreen.kt, PeopleScreen.kt and GroupsScreen.kt.
// People and Groups are views of the Transactions tab (bottom bar and add button). Loans, a chat and a group are pages on top.
// Run from the repository root: node docs/design/porcelain/screens-people.js
const path = require("path"), assert = require("assert");
const U = require("./lib"), D = require("./sample-data");
const { ic, tile, money, iconBtn, backHeader, nav, fab, tabs, empty, button, sheet, autoSheet } = U;
const sum = (a) => a.reduce((s, x) => s + x, 0);
const paise = (v) => Math.round(v * 100) / 100;

/* ---------- loans, checked against the Accounts page ---------- */
const L = {
  arjun: { name: "Arjun", dir: "LENT", amount: 5000, paid: 0, date: "Oct 20, 2026", status: ["Overdue 4d", "expense"] },
  priya: { name: "Priya", dir: "LENT", amount: 10000, paid: 4000, date: "Oct 2, 2026", status: ["Due Dec 15", "accent"] },
  dad: { name: "Dad", dir: "BORROWED", amount: 20000, paid: 0, date: "Sep 12, 2026", status: ["Due Mar 31", "accent"] },
  kiran: { name: "Kiran", dir: "LENT", amount: 3000, paid: 3000, date: "Aug 3, 2026", status: ["Settled", ""], closed: true, outside: true },
};
const left = (l) => l.amount - l.paid;
const owedToYou = left(L.arjun) + left(L.priya), youOwe = left(L.dad);
assert.strictEqual(owedToYou, D.loans.owedToYou);
assert.strictEqual(youOwe, D.loans.youOwe);
assert.strictEqual(Object.values(L).filter((l) => !l.closed).length, D.loans.open);
assert.strictEqual(Object.values(L).filter((l) => l.closed).length, D.loans.closed);
// Interest, worked out as the app does it: simple, by day.
const days = (a, b) => Math.round((b - a) / 864e5), TODAY = Date.UTC(2026, 10, 29);
const raviInterest = paise(10000 * 0.02 * (days(Date.UTC(2026, 8, 29), TODAY) / 30));
const raviPerDay = paise((10000 * 0.02) / 30);
const bankDays = days(Date.UTC(2026, 4, 29), TODAY);
const bankInterest = paise(50000 * 0.12 * (bankDays / 365)), bankPerDay = paise((50000 * 0.12) / 365);
assert.strictEqual(raviInterest, 406.67);
assert.strictEqual(bankDays, 184);
assert.strictEqual(bankInterest, 3024.66);

/* ---------- Goa trip, checked ---------- */
const PEOPLE = ["You", "Priya", "Arjun", "Meera"];
const EXPENSES = [["Dinner at the beach", "Priya", 2000, "Nov 16"], ["Villa, night 2", "Arjun", 9600, "Nov 15"], ["Villa, night 1", "You", 9000, "Nov 14"]];
const SETTLED = [["Meera", "You", 1000]];
const spent = sum(EXPENSES.map((e) => e[2])), share = spent / PEOPLE.length;
const net = Object.fromEntries(PEOPLE.map((p) => [p, sum(EXPENSES.filter((e) => e[1] === p).map((e) => e[2])) - share + sum(SETTLED.filter((s) => s[0] === p).map((s) => s[2])) - sum(SETTLED.filter((s) => s[1] === p).map((s) => s[2]))]));
assert.strictEqual(spent, 20600);
assert.strictEqual(share, 5150);
assert.strictEqual(sum(Object.values(net)), 0);
const transfers = (() => {
  const bal = { ...net }, out = [];
  for (;;) {
    const to = PEOPLE.reduce((a, p) => (bal[p] > bal[a] ? p : a), PEOPLE[0]), from = PEOPLE.reduce((a, p) => (bal[p] < bal[a] ? p : a), PEOPLE[0]);
    const v = Math.min(bal[to], -bal[from]);
    if (!(v > 0)) return out;
    out.push([from, to, v]); bal[to] -= v; bal[from] += v;
  }
})();
assert(transfers.length <= PEOPLE.length - 1);
assert.strictEqual(sum(transfers.filter((t) => t[1] === "You").map((t) => t[2])), net.You);

/* ---------- pieces ---------- */
const page = (body) => `<div class="pad col">${body}</div>`;
const seg = (items, on) => `<div class="seg">${items.map((x) => `<span class="${x === on ? "on" : ""}">${x}</span>`).join("")}</div>`;
const label = (t) => `<div class="label">${t}</div>`;
const field = (name, value, ph = "", error = "") => `<div class="g">${name ? `<div class="flabel">${name}</div>` : ""}<div class="field ${error ? "bad" : ""}">${value ? `<span class="cut">${value}</span>` : `<em class="cut">${ph}</em>`}</div>${error ? `<div class="ferr">${error}</div>` : ""}</div>`;
const select = (name, value, ph = "") => `<div class="g">${name ? `<div class="flabel">${name}</div>` : ""}<div class="field">${value ? `<span class="cut">${value}</span>` : `<em class="cut">${ph}</em>`}${ic("ChevronDown", 16)}</div></div>`;
const date = (name, value) => `<div class="g">${name ? `<div class="flabel">${name}</div>` : ""}<div class="field" style="justify-content:flex-start">${ic("Calendar", 17)}<span>${value}</span></div></div>`;
const amountField = (name, v, error = "") => field(name, v ? `<span style="color:var(--textMuted);margin-right:6px">₹</span>${v}` : "", "₹ 0", error);
const two = (a, b) => `<div class="two">${a}${b}</div>`;
const toggle = (t, s, on) => `<div class="flex" style="gap:12px"><div class="g"><b>${t}</b>${s ? `<small>${s}</small>` : ""}</div><span class="switch ${on ? "on" : ""}"><i></i></span></div>`;
const foot = (t, icon = "") => `<div class="btn primary grow">${icon ? ic(icon, 18) : ""}${t}</div>`;
const note = (t) => `<p class="center">${t}</p>`;
const skel = (n, h) => Array.from({ length: n }, () => `<div class="skel" style="height:${h}px"></div>`).join("");
const dialog = (title, text, yes, kind = "danger") => `<div class="scrim" style="z-index:8"></div><div class="modal" style="z-index:9"><h3 style="font-size:20px">${title}</h3><p>${text}</p><div class="flex">${button("Cancel", "secondary")}${button(yes, kind)}</div></div>`;
const TONE = { Priya: "pink", Arjun: "violet", Meera: "teal", You: "blue", Dad: "amber", Kiran: "cyan", Ravi: "orange", Sneha: "rose", Nikhil: "emerald", "HDFC Bank": "indigo", BigBasket: "emerald", "Chai Point": "orange", Netflix: "violet" };
const initials = (n) => n.split(/\s+/).map((w) => w[0]).join("").slice(0, 2).toUpperCase();
const av = (n, s = 48, bank = false) => `<span class="av" style="width:${s}px;height:${s}px;font-size:${Math.round(s * 0.34)}px;color:var(--sw-${TONE[n] || "slate"}-fg);background:var(--sw-${TONE[n] || "slate"}-bg)">${bank ? ic("Landmark", Math.round(s * 0.46)) : initials(n)}</span>`;
const badge = (t, kind) => `<span class="badge ${kind}">${t}</span>`;
const dashedAdd = (icon, title, hint) => `<div class="addcard"><span class="chead tinted">${ic(icon, 21)}</span><div><b>${title}</b><small>${hint}</small></div></div>`;
const kv = (rows, more) => `<div class="card kv">${rows.map(([k, v]) => `<div><span>${k}</span><b class="cut">${v}</b></div>`).join("")}${more ? `<div class="more">${more}${ic(more === "Less" ? "ChevronUp" : "ChevronDown", 16)}</div>` : ""}</div>`;
const heroStats = (a, b) => `<div class="two" style="gap:10px;margin-top:10px"><div class="glass"><small>${a[0]}</small><b>${a[1]}</b></div><div class="glass"><small>${b[0]}</small><b>${b[1]}</b></div></div>`;

/* ===================== J. Loans ===================== */
const loanHead = backHeader("Loans", iconBtn("Plus", true));
const totalTile = (t, v, icon, kind, extra = "") => `<div class="card" style="margin:0"><span class="round ${kind}">${ic(icon, 18, 2.25)}</span><small style="margin-top:9px;font-weight:600">${t}</small><b style="font-size:20px;display:block">${money(v, 0)}</b>${extra ? `<small>${extra}</small>` : ""}</div>`;
const totals = (a = owedToYou, b = youOwe, ia, ib) => two(totalTile("You are owed", a, "ArrowDownLeft", "income", ia), totalTile("You owe", b, "ArrowUpRight", "expense", ib));
const switches = (dir, filter, n) => `${seg(["I lent", "I borrowed"], dir)}<div class="tabs"><span class="${filter === "open" ? "on" : ""}">Open${n ? ` (${n})` : ""}</span><span class="${filter === "closed" ? "on" : ""}">Closed</span></div>`;
const loanCard = (l, extra = "") => `<div class="card"><div class="flex" style="align-items:flex-start"><div class="g"><div class="flex" style="gap:8px"><b class="cut">${l.name}</b>${l.outside ? badge("Outside Spent", "plain") : ""}</div><small>${money(l.amount)} · ${l.date}</small></div>${badge(l.status[0], l.status[1] || "plain")}</div><div class="flex" style="align-items:flex-end;margin-top:11px"><div class="g"><small style="font-weight:600">${l.closed ? "Paid back" : "Owed now"}</small><b style="font-size:22px">${money(l.closed ? l.paid : left(l))}</b>${extra}</div>${ic("ChevronRight", 18)}</div>${l.paid && !l.closed ? `<div style="margin-top:11px"><div class="bar"><i style="width:${(l.paid / l.amount) * 100}%;background:var(--accent)"></i></div><small style="margin-top:5px">${Math.floor((l.paid / l.amount) * 100)}% paid back</small></div>` : ""}</div>`;
const addExisting = dashedAdd("Landmark", "Add an existing loan", "Taken or given long ago? Record it here. No transaction is created.");
const lent = page(`${loanHead}${totals()}${switches("I lent", "open", 2)}${loanCard(L.arjun)}${loanCard(L.priya)}`);
const borrowed = page(`${loanHead}${totals()}${switches("I borrowed", "open", 1)}${loanCard(L.dad)}${addExisting}`);
const closed = page(`${loanHead}${totals()}${switches("I lent", "closed", 2)}${loanCard(L.kiran)}${addExisting}`);
const noLoans = page(`${loanHead}${totals(0, 0)}${switches("I lent", "open", 0)}${empty("Handshake", "Nothing open", "Lent money from an account? Add it as a Loan in a new transaction. Gave it long ago or in cash? Use the + button.")}${addExisting}`);
const noBorrow = page(`${loanHead}${totals(0, 0)}${switches("I borrowed", "closed", 0)}${empty("Handshake", "No closed loans", "Borrowed into an account? Add it as a Loan in a new transaction. Took it long ago or in cash? Use the + button.")}${addExisting}`);
const usd = { name: "Sam", amount: 500, status: ["Open", "accent"], date: "Nov 1, 2026", paid: 0, outside: true };
const usdRate = 83.63, usdHome = Math.round(usd.amount * usdRate);
assert.strictEqual(usdHome, 41815);
const usdCard = `<div class="card"><div class="flex" style="align-items:flex-start"><div class="g"><div class="flex" style="gap:8px"><b>Sam</b>${badge("Outside Spent", "plain")}</div><small>$500.00 · Nov 1, 2026</small></div>${badge("Open", "accent")}</div><div class="flex" style="align-items:flex-end;margin-top:11px"><div class="g"><small style="font-weight:600">Owed now</small><b style="font-size:22px;display:block">$500.00</b><small style="font-weight:600">About ${money(usdHome, 0)} today</small></div>${ic("ChevronRight", 18)}</div></div>`;
const otherCurrency = page(`${loanHead}${totals(owedToYou + usdHome, youOwe)}<small style="margin-top:-4px">Other currencies are counted at today's rate.</small>${switches("I lent", "open", 3)}${loanCard(L.arjun)}${loanCard(L.priya)}${usdCard}`);
const loansLoading = page(`${loanHead}${skel(3, 110)}`);
const behindLoans = page(`${loanHead}${totals()}${switches("I lent", "open", 2)}`);

const loanHero = (title, value, status, lines = []) => `<div class="hero" style="text-align:center;padding:18px"><small style="font-size:14px">${title}</small><div class="big" style="font-size:36px">${money(value)}</div>${badge(status[0], status[1] || "plain")}${lines.map((t) => `<small style="margin-top:6px;font-weight:600">${t}</small>`).join("")}</div>`;
const event = (t, d, v, o = {}) => `<div class="card flex" style="padding:11px 14px;margin:0"><div class="g"><b style="font-size:14px;display:block">${t}</b><small>${d}</small></div>${v !== undefined ? `<b class="${o.pay ? "pos" : ""}" style="font-size:14px">${o.pay ? "+" : ""}${money(v)}</b>` : ""}${o.trash ? ic("Trash2", 16) : ""}</div>`;
const history = (items) => `<div style="display:flex;flex-direction:column;gap:8px">${label("History")}${items}</div>`;
const priyaOverview = `${loanHero("Owed now", 6000, ["Due Dec 15", "accent"])}${kv([["Lent", "₹10,000.00 on Oct 2, 2026"], ["Return by", "Dec 15, 2026"], ["Paid back", "₹4,000.00"]], "More details")}`;
const priyaHistory = history(event("Lent", "Oct 2, 2026", 10000) + event("Paid back to you", "Nov 26, 2026", 4000, { pay: true }));
const mainActions = (extra = "") => `${button("Record a payment received", "primary", "Plus")}${two(button("Edit terms", "secondary", "Pencil"), button("Close out", "secondary"))}${extra}`;
const loanSheet = behindLoans + autoSheet("Priya", priyaOverview + priyaHistory);
const loanActions = behindLoans + autoSheet("Priya", `${priyaHistory}${mainActions(`<p class="link" style="text-align:center">View the original transaction</p>`)}`);
const closeOut = (extra = "") => `<div class="card col" style="gap:9px"><b>Close out the remaining ₹6,000.00</b>${[["Ban", "Waive it", "Write it off; this loan is closed"], ["FilePlus2", "Move it to a new loan", "Closes this one and opens a new loan for the same amount, no interest"]].concat(extra ? [["Snowflake", "Keep it, stop interest", "The amount owed stays as it is today"]] : []).map(([i, t, h]) => `<div class="settle"><span class="round accent">${ic(i, 18)}</span><div class="g"><b style="font-size:14px">${t}</b><small>${h}</small></div></div>`).join("")}${button("Back", "secondary")}</div>`;
const loanClose = behindLoans + autoSheet("Priya", priyaHistory + closeOut());
const raviOverview = `${loanHero("Owed now", 10000 + raviInterest, ["Open", "accent"], [`Grows by about ${money(raviPerDay)} a day`, `₹10,000.00 + ${money(raviInterest)} interest`])}${kv([["Lent", "₹10,000.00 on Sep 29, 2026"], ["Paid back", "₹0.00"], ["Interest", "2% per month"], ["Interest so far", money(raviInterest)], ["Amount left", "₹10,000.00"]], "Less")}`;
const loanInterest = behindLoans + autoSheet("Ravi", raviOverview);
const loanInterestHistory = behindLoans + autoSheet("Ravi", `${history(event("Lent", "Sep 29, 2026", 10000) + event("Interest owed today", "Calculated up to Nov 29, 2026", raviInterest))}${mainActions()}`);
const kiranBody = `${loanHero("Settled", 0, ["Settled", "plain"])}${history(event("Lent", "Aug 3, 2026", 3000) + event("Paid back to you", "Sep 1, 2026 · Outside Spent · cash", 3000, { pay: true, trash: true }))}${button("Edit terms", "secondary", "Pencil")}${button("Delete this loan", "danger", "Trash2")}`;
const loanStandalone = behindLoans + autoSheet("Kiran", kiranBody);
const waived = behindLoans + autoSheet("Sneha", `${loanHero("Waived", 1500, ["Waived", "plain"])}${history(event("Lent", "Jul 8, 2026", 1500) + event("Waived", "Oct 1, 2026", 1500))}${button("Edit terms", "secondary", "Pencil")}${button("Reopen this loan", "secondary", "Undo2")}`);
const stopped = behindLoans + autoSheet("Ravi", `${kv([["Lent", "₹10,000.00 on Sep 29, 2026"], ["Paid back", "₹0.00"], ["Interest", "2% per month (stopped Nov 15)"]], "More details")}${mainActions(button("Resume interest", "secondary", "Play"))}`);
const removePayment = loanStandalone + `<div class="scrim" style="z-index:8"></div>` + autoSheet("Remove this payment?", `<p class="txt">It was recorded outside Spent. The amount goes back onto the loan.</p>${button("Remove", "danger")}${button("Cancel", "secondary")}`).replace('<div class="scrim"></div>', "").replace('class="sheet auto"', 'class="sheet auto" style="z-index:9"');
const deleteLoan = behindLoans + autoSheet("Delete this loan?", `<p class="txt">The loan and the payments recorded on it are removed. Your transactions are not touched.</p>${button("Delete", "danger")}${button("Cancel", "secondary")}`);

const paymentSheet = (title, v, err = "") => behindLoans + sheet(title, `${amountField("Amount", v)}${date("Date", "Today")}${field("Note (optional)", "")}`, err ? `<div style="flex:1"><div class="ferr" style="margin:0 0 8px">${err}</div><div class="btn primary">Save payment</div></div>` : foot("Save payment"));
const payReceived = paymentSheet("Payment received", "2,000");
const payError = paymentSheet("Payment made", "", "Enter an amount above 0");
const editTerms = behindLoans + sheet("Edit terms", `${toggle("Repay-by date", "", true)}${date("", "Dec 15, 2026")}${toggle("Interest", "", false)}`, foot("Save"));
const editStandalone = behindLoans + sheet("Edit terms", `${field("Who is it with", "Kiran")}${amountField("Amount", "3,000")}${date("Started", "Aug 3, 2026")}${toggle("Repay-by date", "", false)}${toggle("Interest", "", true)}${field("Rate (%)", "2")}${seg(["Per month", "Per year"], "Per month")}`, foot("Save"));

const dchip = (icon, t, on) => `<span class="dc ${on ? "on" : ""}">${ic(icon, 15, 2.2)}${t}</span>`;
const interestBox = (on, borrowedSide, rate, per, hint) => `<div class="card col" style="gap:12px">${toggle(borrowedSide ? "Paying interest?" : "Charging interest?", "Worked out for you, day by day, until it is paid", on)}${on ? `<div class="two" style="grid-template-columns:1fr 1.4fr">${field("Rate (%)", rate)}<div><div class="flabel">Per</div>${seg(["Month", "Year"], per)}</div></div><small>${hint}</small>` : ""}</div>`;
const preview = (t) => `<div class="card tint flex" style="gap:12px"><span class="done">${ic("Calculator", 18)}</span><b style="font-size:13.5px;color:var(--accentHover);line-height:19px">${t}</b></div>`;
const noTx = `<div class="card flex" style="gap:12px"><span class="round accent">${ic("ShieldCheck", 18)}</span><small style="font-weight:600">No transaction is created and no account balance changes.</small></div>`;
const who = (on) => `<div><div class="flabel">Who is it</div><div class="four">${["Friend", "Family", "Lender", "Bank"].map((x) => `<span class="chip ${x === on ? "on" : ""}">${x}</span>`).join("")}</div></div>`;
const moreChips = (due, cur) => `<div><div class="flabel">More details</div><div class="dchips">${dchip("CalendarClock", "Repay by", due)}${dchip("Coins", "Currency", cur)}</div></div>`;
const addSheet = (body, save = "Save loan") => behindLoans + sheet("Add an existing loan", body, foot(save, "Handshake"));
const addEmpty = addSheet(`${seg(["I owe", "They owe me"], "They owe me")}${field("Lent to", "", "e.g. Suresh, a bank")}${two(amountField("Amount", ""), date("Given on", "Today"))}${interestBox(false)}${moreChips()}${noTx}`);
const addBank = addSheet(`${who("Bank")}${two(amountField("Amount", "50,000"), date("Taken on", "May 29, 2026"))}${interestBox(true, true, "12", "Year", `About ₹6,000.00 per year on ₹50,000.00. Simple interest on what is still unpaid; payments go to interest first, then the amount.`)}${preview(`By today: ${money(bankInterest)} interest, ${money(50000 + bankInterest)} in all, about ${money(bankPerDay)} more each day.`)}${moreChips()}${noTx}`);
const addMore = addSheet(`${preview("No interest. They owe you ₹3,000.00.")}${moreChips(true, true)}<div class="card col" style="gap:10px">${toggleHead("CalendarClock", "Return by", "Reminders start the day before.")}${date("", "Dec 29, 2026")}</div><div class="card col" style="gap:10px">${toggleHead("Coins", "Currency", "The loan keeps its own currency.")}${select("", "INR")}</div>${noTx}`);
function toggleHead(icon, t, s) { return `<div class="flex" style="gap:12px"><span class="chead tinted">${ic(icon, 20)}</span><div class="g"><b>${t}</b><small>${s}</small></div><span class="chead round tinted">${ic("X", 16)}</span></div>`; }
const addErrors = addSheet(`${seg(["I owe", "They owe me"], "They owe me")}${field("Lent to", "", "e.g. Suresh, a bank", "Enter who it is with")}${two(amountField("Amount", "", "Enter an amount above 0"), date("Given on", "Today"))}${interestBox(true, false, "", "Year", "Simple interest on what is still unpaid; payments go to interest first, then the amount.")}<div class="ferr" style="margin-top:-10px">Enter an interest rate above 0</div>${moreChips()}`);

/* ===================== K. People ===================== */
const partyTop = (view) => `${backHeader("Transactions")}${tabs(["Timeline", "People", "Groups"], view)}`;
const search = (v, ph) => `<div class="search">${ic("Search", 18)}${v ? `<span style="color:var(--textPrimary)">${v}</span>` : ph}</div>`;
const tabbed = (body) => `${page(body)}${fab(false)}${nav("Transactions")}`;
const netLoans = owedToYou - youOwe;
const peopleHero = `<div class="hero" style="padding:18px 22px"><small style="font-size:14px">Open loans only</small><div class="big" style="font-size:30px">${netLoans < 0 ? "-" : "+"}${money(Math.abs(netLoans))}</div>${heroStats(["Owed to you", money(owedToYou, 0)], ["You owe", money(youOwe, 0)])}<small style="margin-top:10px">Gifts are never counted as owed.</small></div>`;
const party = (name, sub, right, o = {}) => `<div class="card flex" style="gap:13px;padding:13px 16px">${av(name, 48, o.bank)}<div class="g"><div class="flex" style="gap:6px"><b class="cut">${name}</b>${o.chip ? badge(o.chip, o.chip === "Lent" ? "accent" : "warning") : ""}${o.pin ? ic("Pin", 12) : ""}${o.mute ? ic("BellOff", 12) : ""}</div><small class="${o.late ? "neg" : ""}">${sub}</small></div><div style="text-align:right">${right}</div></div>`;
const owes = (v) => `<small>Owes you</small><b class="pos">${money(v)}</b>`;
const youOweR = (v) => `<small>You owe</small><b class="neg">${money(v)}</b>`;
const monthR = (v) => `<b style="display:block">${money(-v)}</b><small>This month</small>`;
const suggestion = `<div class="banner warning">${ic("GitMerge", 20)}<span class="g">“Big Basket” and “BigBasket” look alike. Same person?</span><b>Review</b></div>`;
const dadCard = party("Dad", "+₹20,000.00", youOweR(20000), { chip: "Borrowed", pin: true });
const priyaCard = party("Priya", "+₹4,000.00", owes(6000), { chip: "Lent" });
const arjunCard = party("Arjun", "-₹5,000.00", owes(5000), { chip: "Lent", late: true });
const people1 = tabbed(`${partyTop("People")}${search("", "Search people")}${peopleHero}${suggestion}${label("Pinned")}${dadCard}`);
const people2 = tabbed(`${label("People")}${priyaCard}${arjunCard}${label("Banks")}${party("HDFC Bank", "+₹1,250.00", "", { bank: true })}${label("Shops and merchants")}${party("BigBasket", "-₹640.00", monthR(1850))}${party("Chai Point", "-₹180.00", monthR(180))}${party("Netflix", "-₹649.00", monthR(649), { mute: true })}`);
const peopleSearch = tabbed(`${partyTop("People")}${search("pri", "")}${label("People")}${priyaCard}`);
const peopleNone = tabbed(`${partyTop("People")}${search("zed", "")}${empty("Users", "No match", "Try another name.")}`);
const peopleEmpty = tabbed(`${partyTop("People")}${search("", "Search people")}${empty("Users", "Nothing here yet", "Payments that share a name are grouped into one chat, so you can see everything with a person or a shop in one place.")}`);
const peopleError = tabbed(`${partyTop("People")}${search("", "Search people")}${empty("CircleAlert", "Couldn't load", "No connection. Check your internet and try again.")}`);
const peopleLoading = tabbed(`${partyTop("People")}${search("", "Search people")}${skel(5, 76)}`);
const radio = (name, hint, on) => `<div class="radio ${on ? "on" : ""}">${av(name, 40)}<div class="g"><b>Keep “${name}”</b><small>${hint}</small></div><span class="dotr"></span></div>`;
const mergeSheet = tabbed(`${partyTop("People")}${search("", "Search people")}${peopleHero}`) + autoSheet("Same person?", `<p class="txt">Put every payment under one name. You can undo it.</p>${radio("BigBasket", "3 payments", true)}${radio("Big Basket", "1 payment", false)}${two(button("Keep separate", "secondary"), button("Merge"))}`);

/* ---------- chats ---------- */
const chatHead = (name, sub) => `${backHeader(name, iconBtn("Ellipsis"))}<small style="margin:-8px 0 0 56px;font-size:13px">${sub}</small>`;
const chatHero = (title, value, chips) => `<div class="hero" style="padding:16px 20px"><small style="font-size:13px">${title}</small><div class="big" style="font-size:28px">${value}</div>${chips.map((t) => `<span class="hpill">${t}</span>`).join(" ")}</div>`;
const reminder = (text, late, muted) => `<div class="banner ${late ? "expense" : "warning"}" style="font-size:13px">${ic(muted ? "BellOff" : "Bell", 18)}<span>${text}</span></div>`;
const day = (d) => `<div class="cday">${d}</div>`;
const bubble = (o) => `<div class="bwrap ${o.out ? "out" : ""}"><div class="bubble ${o.style}">${o.tag ? `<span class="tag ${o.tagTone}">${o.tag}</span>` : ""}${o.upcoming ? `<div class="flex" style="gap:4px;font-size:11px;font-weight:700">${ic("Clock", 11)}Upcoming</div>` : ""}<div class="amt ${o.tone || ""}">${o.amount}</div><div class="lead">${o.lead}</div>${(o.meta || []).map((m) => `<div class="meta">${m}</div>`).join("")}</div></div>`;
const loanOut = (o) => bubble({ out: true, style: "green", tagTone: "ongreen", ...o });
const gift = bubble({ out: true, style: "gifted", tag: "Gift or payment", tagTone: "gray", amount: "₹500", lead: "You gave · Cash" });
const composer = (a, b, aIcon = "Minus", bIcon = "Plus") => `<div class="composer"><div class="btn secondary">${ic(aIcon, 18)}${a}</div><div class="btn primary">${ic(bIcon, 18)}${b}</div></div>`;
const chat = (body, comp) => `${page(body)}${comp}`;
const priyaBubbles = `${day("Oct 2")}${loanOut({ tag: "Loan, return by Dec 15", amount: "₹10,000", lead: "You lent · Savings account", meta: ["No interest"] })}${day("Oct 10")}${gift}${day("Nov 26")}${bubble({ style: "white", tag: "Repayment", tagTone: "accent", amount: "+₹4,000", tone: "pos", lead: "Priya paid back · Savings account", meta: ["All of it off the loan"] })}`;
const priyaTop = `${chatHead("Priya", "1 loan · since Oct 2")}${chatHero("Priya owes you (loans only)", money(6000), ["No interest"])}${reminder("Due back Dec 15, in 16 days. Reminder the day before.")}`;
const chatPriya = chat(`${priyaTop}${day("Oct 2")}${loanOut({ tag: "Loan, return by Dec 15", amount: "₹10,000", lead: "You lent · Savings account", meta: ["No interest"] })}${day("Oct 10")}${gift}`, composer("I gave", "Priya gave"));
const chatPriyaEnd = chat(`${priyaBubbles}<div class="remind">Reminder set for Dec 14: Priya's ₹6,000.00 is due back Dec 15</div>`, composer("I gave", "Priya gave"));
const chatLate = chat(`${chatHead("Arjun", "1 loan · since Oct 20")}${chatHero("Arjun owes you (loans only)", money(5000), ["No interest"])}${reminder("Was due back Nov 25. 4 days late. Reminder the day before.", true)}${day("Oct 20")}${loanOut({ tag: "Loan, return by Nov 25", amount: "₹5,000", lead: "You lent · Savings account", meta: ["No interest"] })}`, composer("I gave", "Arjun gave"));
const chatBoth = chat(`${chatHead("Ravi", "2 loans · since Sep 29")}${chatHero("Net with Ravi", `+${money(10000 + raviInterest - 2000)}`, [`₹10,000.00 + ${money(raviInterest)} interest`, "2% per month"])}${day("Sep 29")}${loanOut({ tag: "Loan", amount: "₹10,000", lead: "You lent · Savings account", meta: [`2% per month, adds about ${money(raviPerDay)} a day`] })}${day("Nov 3")}${bubble({ style: "white", tag: "You borrowed, repay by Dec 20", tagTone: "accent", amount: "₹2,000", tone: "neg", lead: "Ravi lent you · Cash", meta: ["No interest", "Train tickets"] })}${day("Dec 1")}${bubble({ out: true, style: "green", upcoming: true, amount: "₹300", lead: "You gave · Cash" })}`, composer("I gave", "Ravi gave"));
const chatShop = chat(`${chatHead("BigBasket", "3 payments · since Nov 19")}${day("Nov 19")}${bubble({ out: true, style: "green", amount: "₹1,210", lead: "You paid · Savings account" })}${day("Nov 20")}${bubble({ style: "white", tag: "Refund", tagTone: "accent", amount: "₹120", tone: "pos", lead: "Refund · Savings account", meta: ["Missing item"] })}${day("Nov 29")}${bubble({ out: true, style: "green", amount: "₹640", lead: "You paid · Savings account" })}`, composer("Refund", "I paid", "Plus", "Minus"));
const kinds = ["A person", "A bank", "Shop or merchant"];
const chatBank = chat(`${chatHead("HDFC Bank", "1 payment · since Nov 12")}<div class="pcard"><div class="flex" style="gap:12px;align-items:flex-start"><span class="chead">${ic("Landmark", 20)}</span><div class="g"><b>What is HDFC Bank?</b><small>It decides where this chat is listed. You can change it later from the menu.</small></div></div><div style="display:flex;flex-direction:column;gap:8px;margin-top:12px">${kinds.map((k) => `<div class="opt"><b>${k}</b></div>`).join("")}</div></div>${day("Nov 12")}${bubble({ style: "white", tag: "Received", tagTone: "accent", amount: "₹1,250", tone: "pos", lead: "Received · Savings account", meta: ["Interest credit"] })}`, composer("Money in", "I paid", "Plus", "Minus"));
const chatEmpty = chat(`${chatHead("Meera", "No payments yet")}${note("No payments yet.")}`, composer("I gave", "Meera gave"));
const chatMissing = page(`${backHeader("Chat not found")}${empty("MessageCircle", "Chat not found", "There is nothing under this name.")}`);
const chatError = page(`${backHeader("")}${empty("CircleAlert", "Couldn't load", "No connection. Check your internet and try again.")}`);
const chatLoading = page(`${backHeader("")}${skel(1, 100)}${skel(1, 60)}`);
const menuItem = (icon, t, danger) => `<div class="mitem"><span class="chead tinted" style="border-radius:12px">${ic(icon, 20)}</span><b>${t}</b></div>`;
const behindChat = page(`${priyaTop}`);
const chatMenu = behindChat + autoSheet("Priya", `<div>${[["MessageCircle", "Send a gentle reminder"], ["Share2", "Share a summary"], ["BellOff", "Mute reminders for Priya"], ["CheckCheck", "Mark all square (waive the rest)"], ["GitMerge", "Merge with another name"], ["Undo2", 'Separate out "Priya S"'], ["Pin", "Pin this chat"]].map(([i, t]) => menuItem(i, t)).join("")}</div>`);
const chatMenuMore = behindChat + autoSheet("Priya", `<div>${[["Bell", "Turn reminders back on"], ["PinOff", "Unpin this chat"], ["Landmark", "Treat as a bank"], ["Store", "Treat as a shop or merchant"]].map(([i, t]) => menuItem(i, t)).join("")}</div>`);
const mergeName = behindChat + autoSheet("Merge with another name", `<p class="txt">Choose the name that is really the same person. Its payments move into this chat. Nothing is renamed, and you can separate it again.</p>${select("", "", "Choose a name")}<div class="btn primary" style="opacity:.4">Merge into Priya</div>`);
const allSquare = behindChat + dialog("Mark all square with Priya?", "This waives what is still owed (₹6,000.00) and closes the open loan. The history stays, and you can reopen a loan from the Loans page.", "Mark all square", "secondary");
const chatMuted = chat(`${chatHead("Priya", "1 loan · since Oct 2")}${chatHero("Priya owes you (loans only)", money(6000), ["No interest"])}${reminder("Due back Dec 15, in 16 days. Reminders muted.", false, true)}${priyaBubbles}`, composer("I gave", "Priya gave"));

/* ===================== L. Groups ===================== */
const gcard = (name, members, kind, value, o = {}) => `<div class="card flex" style="gap:13px;padding:13px 14px;${o.dim ? "opacity:.7" : ""}"><span class="gtile">${ic("Users", 24)}</span><div class="g"><b class="cut" style="display:block">${name}</b><small class="cut">${members}</small></div><div style="text-align:right"><small>${kind}</small>${value ? `<b class="${kind === "You owe" ? "neg" : "pos"}">${money(value)}</b>` : ""}</div>${ic("ChevronRight", 18)}</div>`;
const newGroupCard = dashedAdd("Plus", "New group", "Names only. Nobody has to install anything.");
const groups = tabbed(`${partyTop("Groups")}${gcard("Goa trip", PEOPLE.join(", "), "You are owed", net.You)}${gcard("Flat 302", "You, Ravi, Kiran", "You owe", 1200)}${gcard("Office lunch", "You, Sneha, Nikhil", "Settled up")}${gcard("Movie night", "You, Meera", "No expenses")}${label("Archived")}${gcard("Pondy trip", "You, Priya, Arjun", "Settled up", 0, { dim: true })}${newGroupCard}`);
const noGroups = tabbed(`${partyTop("Groups")}${empty("Users", "No groups yet", "Split a trip, a flat or a dinner. Only names are needed.", button("New group", "primary", "Plus"))}`);
const groupsError = tabbed(`${partyTop("Groups")}${empty("CircleAlert", "Couldn't load", "No connection. Check your internet and try again.")}`);
const groupsLoading = tabbed(`${partyTop("Groups")}${skel(4, 76)}`);
const behindGroups = tabbed(`${partyTop("Groups")}${gcard("Goa trip", PEOPLE.join(", "), "You are owed", net.You)}`);
const chipX = (names) => `<div class="chips"><span class="chip on">You</span>${names.map((n) => `<span class="chip">${n}<span class="x">${ic("X", 13, 2.5)}</span></span>`).join("")}</div>`;
const addName = (v, ph, icon = "Plus", dim) => `<div class="flex" style="gap:8px">${field("", v, ph)}<span class="sqbtn" style="${dim ? "opacity:.5" : ""}">${ic(icon, 18)}</span></div>`;
const newGroupBody = (name, cur, names, typed = "") => `${field("Group name", name, "e.g. Goa trip, Flat")}${select("Currency", cur)}<div><div class="flabel">Who is in it</div>${addName(typed, "Add a name")}<div style="margin-top:10px">${chipX(names)}</div></div>`;
const newGroup = behindGroups + sheet("New group", newGroupBody("", "INR — Indian Rupee", []), foot("Create group"));
const newGroupFilled = behindGroups + sheet("New group", newGroupBody("Goa trip", "INR — Indian Rupee", ["Priya", "Arjun", "Meera"]), foot("Create group"));
const newGroupError = behindGroups + sheet("New group", newGroupBody("Goa trip", "INR — Indian Rupee", ["Priya"], "priya"), `<div style="flex:1"><div class="ferr" style="margin:0 0 8px">Each person needs a different name</div><div class="btn primary">Create group</div></div>`);
const curMenu = newGroup + `<div class="menu" style="left:24px;right:24px;top:300px">${["USD — US Dollar", "EUR — Euro", "GBP — British Pound", "INR — Indian Rupee", "JPY — Japanese Yen", "CAD — Canadian Dollar", "AUD — Australian Dollar", "CHF — Swiss Franc"].map((t) => `<div><b>${t}</b></div>`).join("")}</div>`;

const groupHead = backHeader("Goa trip", iconBtn("Ellipsis"));
const groupHero = (title, v, total, mine) => `<div class="hero" style="padding:18px 22px"><small style="font-size:14px">${title}</small><div class="big" style="font-size:30px">${money(v)}</div>${heroStats(["Group spent", money(total, 0)], ["Your share", money(mine, 0)])}</div>`;
const gHero = groupHero("You are owed", net.You, spent, share);
const gActions = two(`<div class="btn primary">${ic("Plus", 18)}Add expense</div>`, `<div class="btn secondary">${ic("HandCoins", 18)}Settle up</div>`);
const gTabs = (on) => `<div class="tabs"><span class="${on === "e" ? "on" : ""}">Expenses</span><span class="${on === "b" ? "on" : ""}">Balances</span></div>`;
const expCard = ([title, payer, total, d]) => { const mine = total / 4, n = payer === "You" ? total - mine : -mine; return `<div class="card flex" style="gap:12px;padding:13px 14px"><span class="chead tinted">${ic("Receipt", 20)}</span><div class="g"><b class="cut" style="display:block">${title}</b><small class="cut">${payer} paid ${money(total)} · ${d}</small></div><div style="text-align:right"><small>${n > 0 ? "You lent" : "You owe"}</small><b class="${n > 0 ? "pos" : "neg"}">${money(Math.abs(n))}</b></div></div>`; };
const settleCard = `<div class="card tint flex" style="gap:12px;padding:13px 14px"><span class="chead">${ic("HandCoins", 20)}</span><div class="g"><b style="display:block">Meera paid You</b><small>Nov 18, 2026 · UPI</small></div><b style="color:var(--accentHover)">₹1,000.00</b></div>`;
const groupExp = page(`${groupHead}${gHero}${gActions}${gTabs("e")}${settleCard}${EXPENSES.map(expCard).join("")}`);
const balRow = (p) => `<div class="row" style="min-height:60px">${av(p, 40)}<b class="g">${p}</b><b class="${net[p] > 0 ? "pos" : net[p] < 0 ? "neg" : ""}" style="font-size:14px">${net[p] > 0 ? `gets back ${money(net[p])}` : net[p] < 0 ? `owes ${money(-net[p])}` : "settled"}</b></div>`;
const pays = transfers.map(([f, t, v]) => `<div class="card flex" style="padding:12px 16px"><div class="g"><div class="flex" style="gap:6px"><b style="font-size:14px">${f}</b>${ic("ArrowRight", 14)}<b style="font-size:14px">${t}</b></div><b style="font-size:16px">${money(v)}</b></div><span class="pill2">Record</span></div>`).join("");
const groupBal = page(`${groupHead}${gHero}${gActions}${gTabs("b")}<div class="card list">${PEOPLE.map(balRow).join("")}</div>`);
const groupPays = page(`${label("Fewest payments to settle")}${pays}`);
const groupSquare = page(`${backHeader("Office lunch", iconBtn("Ellipsis"))}${groupHero("All settled up", 0, 1800, 600)}${gActions}${gTabs("b")}<div class="card list">${["You", "Sneha", "Nikhil"].map((p) => `<div class="row" style="min-height:60px">${av(p, 40)}<b class="g">${p}</b><b style="font-size:14px;color:var(--textSecondary)">settled</b></div>`).join("")}</div>${note("Everyone is square.")}`);
const groupNew = page(`${backHeader("Movie night", iconBtn("Ellipsis"))}${groupHero("Nothing yet", 0, 0, 0)}${gActions}${gTabs("e")}${empty("Receipt", "No expenses yet", "Add the first one and everyone's share is worked out.")}`);
const pondyShare = paise(7400 / 3);
const pondyExpense = `<div class="card flex" style="gap:12px;padding:13px 14px"><span class="chead tinted">${ic("Receipt", 20)}</span><div class="g"><b class="cut" style="display:block">Stay and boat ride</b><small class="cut">Priya paid ${money(7400)} · Aug 9</small></div><div style="text-align:right"><small>You owe</small><b class="neg">${money(pondyShare)}</b></div></div>`;
const pondyPaid = `<div class="card tint flex" style="gap:12px;padding:13px 14px"><span class="chead">${ic("HandCoins", 20)}</span><div class="g"><b style="display:block">You paid Priya</b><small>Aug 12, 2026</small></div><b style="color:var(--accentHover)">${money(pondyShare)}</b></div>`;
const groupArchived = page(`${backHeader("Pondy trip", iconBtn("Ellipsis"))}${groupHero("All settled up", 0, 7400, pondyShare)}<div class="card"><small style="font-weight:600;font-size:13px">This group is archived. Restore it from the menu to add to it.</small></div>${gTabs("e")}${pondyPaid}${pondyExpense}`);
const groupMissing = page(`${backHeader("Group not found")}${empty("Users", "Group not found", "This group does not exist any more.")}`);
const groupError = page(`${backHeader("")}${empty("CircleAlert", "Couldn't load", "No connection. Check your internet and try again.")}`);
const groupLoading = page(`${backHeader("")}${skel(1, 120)}${skel(1, 60)}`);
const behindGroup = page(`${groupHead}${gHero}${gActions}`);

/* ---------- group expense, settle up, manage ---------- */
const member = (name, on, input, value) => `<div class="mrow"><span class="box ${on ? "on" : ""}">${on ? ic("Check", 14, 3) : ""}</span><b class="g" style="${on ? "" : "color:var(--textSecondary)"}">${name}</b>${on && input !== null ? `<span class="mini-in">${input}</span>` : ""}${on && value ? `<b class="mamt">${value}</b>` : ""}</div>`;
const splitTypes = (on) => `<div><div class="flabel">Split</div><div class="four">${["Equally", "Exact", "Percent", "Shares"].map((x) => `<span class="chip ${x === on ? "on" : ""}">${x}</span>`).join("")}</div></div>`;
const paidBy = (on, locked) => `<div><div class="flabel">Paid by</div><div class="chips">${PEOPLE.map((p) => `<span class="chip ${p === on ? "on" : ""}" style="${locked && p !== on ? "opacity:.4" : ""}">${p}</span>`).join("")}</div></div>`;
const head = (title, amount, on = "Today") => `${field("What was it for", title, "e.g. Dinner")}${two(field("Amount (INR)", amount, "0.00"), date("Date", on))}`;
const list = (rows, hint) => `<div class="card" style="padding:0">${rows}</div>${hint ? `<small style="margin-top:-6px;font-weight:600">${hint}</small>` : ""}`;
const fromAccount = (on) => `<div class="card col" style="gap:12px"><div class="flex" style="gap:12px"><span class="chead tinted">${ic("Wallet", 20)}</span><div class="g"><b>Take it from my account</b><small>Only your share counts as spending.</small></div><span class="switch ${on ? "on" : ""}"><i></i></span></div>${on ? two(select("", "Savings account"), select("", "Dining out")) : ""}</div>`;
const linked = `<div class="card flex" style="gap:9px">${ic("Wallet", 16)}<small style="font-weight:600">Paid from your account. Your share is the spending.</small></div>`;
const expSheet = (title, body, f) => behindGroup + sheet(title, body, f);
const addFoot = foot("Add expense", "Receipt");
const equalRows = PEOPLE.map((p) => member(p, true, null, money(500))).join("");
const expEqual = expSheet("Add expense", `${head("Dinner at the beach", "2,000")}${paidBy("You")}${splitTypes("Equally")}${list(equalRows, "Each owes ₹500.00")}`, addFoot);
const expAccount = expSheet("Add expense", `${splitTypes("Equally")}${list(equalRows, "Each owes ₹500.00")}${fromAccount(true)}${field("Note (optional)", "")}`, addFoot);
const expPercent = expSheet("Add expense", `${splitTypes("Percent")}${list(PEOPLE.map((p) => member(p, true, "25", money(500))).join(""), "100% of 100%")}${fromAccount(false)}${field("Note (optional)", "")}`, addFoot);
const shares = [["You", 2], ["Priya", 1], ["Arjun", 1], ["Meera", 1]], units = sum(shares.map((s) => s[1]));
assert.strictEqual((2000 / units) * 2, 800);
const expShares = expSheet("Add expense", `${head("Dinner at the beach", "2,000")}${splitTypes("Shares")}${list(shares.map(([p, n]) => member(p, true, String(n), money((2000 / units) * n))).join(""))}${field("Note (optional)", "")}`, addFoot);
const expExact = expSheet("Add expense", `${splitTypes("Exact")}${list([["You", "800"], ["Priya", "600"], ["Arjun", "700"]].map(([p, v]) => member(p, true, v, "")).join("") + member("Meera", false, null), "₹100.00 too much")}${field("Note (optional)", "")}`, addFoot);
const expErr = (msg, body) => expSheet("Add expense", body, `<div style="flex:1"><div class="ferr" style="margin:0 0 8px">${msg}</div><div class="btn primary">${ic("Receipt", 18)}Add expense</div></div>`);
const expMissing = expErr("Enter what it was for", `${head("", "")}${paidBy("You")}${splitTypes("Equally")}${list(PEOPLE.map((p) => member(p, true, null, "")).join(""))}`);
const editFoot = `<span class="sqbtn">${ic("Trash2", 18)}</span><div class="btn primary grow">${ic("Receipt", 18)}Save changes</div>`;
const expEdit = expSheet("Edit expense", `${head("Villa, night 1", "9,000", "Nov 14, 2026")}${paidBy("You", true)}${splitTypes("Equally")}${list(PEOPLE.map((p) => member(p, true, null, money(2250))).join(""), "Each owes ₹2,250.00")}${linked}`, editFoot);
const expDelete = expEdit + dialog("Delete this expense?", "It is removed from the group and from your account, and balances go back.", "Delete");

const pickWho = (labelText, on, off) => `<div><div class="flabel">${labelText}</div><div class="chips">${PEOPLE.map((p) => `<span class="chip ${p === on ? "on" : ""}" style="${p === off ? "opacity:.4" : ""}">${p}</span>`).join("")}</div></div>`;
const settleBody = (from, to, amount) => `${pickWho("Who paid", from, to)}<div style="display:flex;justify-content:center;margin:-6px 0">${ic("ArrowDown", 18)}</div>${pickWho("Who got it", to, from)}${two(field("Amount (INR)", amount, "0.00"), date("Date", "Today"))}${field("Note (optional)", "", "e.g. UPI")}`;
const settle = behindGroup + sheet("Settle up", settleBody("", "", ""), foot("Record payment"));
const settleFilled = behindGroup + sheet("Settle up", settleBody(transfers[0][0], transfers[0][1], transfers[0][2].toLocaleString("en-IN")), foot("Record payment"));
const settleError = behindGroup + sheet("Settle up", settleBody("", "", ""), `<div style="flex:1"><div class="ferr" style="margin:0 0 8px">Choose who paid and who got paid</div><div class="btn primary">Record payment</div></div>`);
const removeSettle = groupExp + dialog("Remove this payment?", "Meera paid You ₹1,000.00. Balances go back.", "Remove");
const manage = (archived) => behindGroup + autoSheet("Group", `<div><div class="flabel">Name</div><div class="flex" style="gap:8px">${field("", "Goa trip")}<div class="btn secondary" style="height:52px;opacity:.5">Save</div></div></div><div><div class="flabel">People</div><div class="card list">${PEOPLE.map((p) => `<div class="row" style="min-height:54px">${av(p, 36)}<b class="g">${p}</b>${p === "You" ? "" : `<span class="chead round tinted">${ic("UserMinus", 16)}</span>`}</div>`).join("")}</div><div style="margin-top:10px">${addName("", "Add a person", "UserPlus", true)}</div><small style="margin:6px 4px 0">Someone can leave once nothing is owed either way.</small></div>${two(button(archived ? "Restore" : "Archive", "secondary", archived ? "ArchiveRestore" : "Archive"), button("Delete", "secondary", "Trash2"))}`);
const manageDelete = manage() + dialog("Delete this group?", "Only a group with no expenses can be deleted. Archive one that has history.", "Delete");

/* ---------- styles ---------- */
const CSS = `
.two{display:grid;grid-template-columns:1fr 1fr;gap:12px;align-items:start}.two>.card{margin:0}.four{display:grid;grid-template-columns:repeat(4,1fr);gap:7px}.four .chip{justify-content:center;padding:0 4px}
.sheetbody{gap:14px}.sheet.auto:not(:has(.sheetfoot)) .sheetbody{padding-bottom:30px}
.center{text-align:center;color:var(--textSecondary);font-size:14px;padding:14px;line-height:20px}.txt{font-size:14px;color:var(--textSecondary);line-height:20px}
.ferr{color:var(--expense);font-size:13px;font-weight:600;margin:6px 0 0 4px}.field.bad{border-color:var(--expense)}
.card.tint{background:var(--accentSubtle);border-color:var(--accentBorder)}
.badge{white-space:nowrap;display:inline-block;padding:3px 9px;border-radius:99px;font-size:11.5px;font-weight:700}.badge.accent{background:var(--accentSubtle);color:var(--accentHover)}.badge.expense{background:var(--expenseSubtle);color:var(--expense)}.badge.warning{background:var(--warningSubtle);color:var(--warning)}.badge.plain{background:var(--surface2);color:var(--textSecondary)}.hero .badge.accent{background:#ffffff22;color:var(--heroText)}.hero .badge.plain{background:#ffffff22;color:var(--heroText)}
.round{width:36px;height:36px;border-radius:50%;display:flex;align-items:center;justify-content:center;flex:none}.round.income{background:var(--incomeSubtle);color:var(--income)}.round.expense{background:var(--expenseSubtle);color:var(--expense)}.round.accent{background:var(--accentSubtle);color:var(--accentHover)}
.av{border-radius:50%;display:flex;align-items:center;justify-content:center;font-weight:800;flex:none}
.addcard{display:flex;gap:12px;align-items:center;border:2px dashed var(--borderStrong);border-radius:22px;padding:14px 16px}
.chead{width:42px;height:42px;border-radius:14px;background:var(--sheetCard);color:var(--accentHover);display:flex;align-items:center;justify-content:center;flex:none}.chead.tinted{background:var(--surface2)}.chead.round{width:36px;height:36px;border-radius:50%;color:var(--textSecondary)}
.kv{padding:0}.kv>div{display:flex;justify-content:space-between;gap:12px;padding:11px 16px}.kv>div+div{border-top:1px solid var(--divider)}.kv span{font-size:14px;color:var(--textSecondary);font-weight:600;white-space:nowrap}.kv b{font-size:14px;min-width:0}.kv .more{justify-content:center;gap:4px;color:var(--accentHover);font-size:14px;font-weight:700;align-items:center}
.settle{display:flex;gap:12px;align-items:center;background:var(--surface2);border-radius:16px;padding:11px 13px}
.done{width:40px;height:40px;border-radius:14px;background:var(--accent);color:var(--textOnAccent);display:flex;align-items:center;justify-content:center;flex:none}
.dchips{display:flex;gap:8px}.dc{flex:1;height:46px;border-radius:99px;background:var(--sheetCard);border:2px solid var(--border);display:flex;align-items:center;justify-content:center;gap:6px;font-size:13px;font-weight:600}.dc.on{background:var(--accentSubtle);border-color:var(--accent);color:var(--accentHover)}
.glass{background:#ffffff17;border-radius:18px;padding:8px 10px;text-align:center}.glass b{display:block;font-size:15px}
.hpill{display:inline-block;margin-top:8px;padding:5px 11px;border-radius:99px;background:#ffffff1f;font-size:12px;font-weight:700}
.radio{display:flex;align-items:center;gap:12px;border-radius:18px;background:var(--sheetCard);padding:11px 14px;border:2px solid transparent}.radio.on{border-color:var(--accent);background:var(--accentSubtle)}.dotr{width:22px;height:22px;border-radius:50%;border:2px solid var(--borderStrong);flex:none}.radio.on .dotr{border-color:var(--accent);background:radial-gradient(circle,var(--accent) 45%,transparent 50%)}
.cday{text-align:center;font-size:11.5px;font-weight:700;color:var(--textSecondary);text-transform:uppercase;letter-spacing:.4px;margin:2px 0 -4px}
.bwrap{display:flex}.bwrap.out{justify-content:flex-end}.bubble{max-width:80%;border-radius:20px 20px 20px 6px;padding:10px 14px}.out .bubble{border-radius:20px 20px 6px 20px}.bubble.green{background:var(--accent);color:var(--textOnAccent)}.bubble.white{background:var(--surface);border:1px solid var(--border)}.bubble.gifted{background:var(--surface2);border:2px dashed var(--borderStrong)}
.bubble .amt{font-size:20px;font-weight:800;letter-spacing:-.4px;line-height:27px}.bubble .lead{font-size:13.5px;line-height:19px}.bubble .meta{font-size:12px;font-weight:600;opacity:.85;margin-top:2px;line-height:16px}.amt.pos{color:var(--income)}.amt.neg{color:var(--expense)}
.tag{display:inline-block;margin-bottom:4px;padding:2px 8px;border-radius:99px;font-size:10px;font-weight:800;text-transform:uppercase;letter-spacing:.3px}.tag.ongreen{background:#ffffff30;color:var(--textOnAccent)}.tag.accent{background:var(--accentSubtle);color:var(--accentHover)}.tag.gray{background:var(--surface3);color:var(--textSecondary)}
.remind{align-self:center;text-align:center;background:var(--warningSubtle);color:var(--warning);border-radius:16px;padding:8px 16px;font-size:12px;font-weight:700;line-height:16px}
.composer{position:absolute;left:0;right:0;bottom:0;display:grid;grid-template-columns:1fr 1fr;gap:10px;padding:12px 16px 26px;background:var(--bg);border-top:1px solid var(--divider);z-index:4}
.mitem{display:flex;align-items:center;gap:14px;padding:9px 2px;border-bottom:1px solid var(--divider)}
.opt{min-height:44px;border-radius:99px;background:var(--sheetCard);display:flex;align-items:center;padding:0 16px}.opt b{font-size:13px}.pcard{border-radius:22px;padding:15px;border:1px solid var(--accentBorder);background:var(--accentSubtle)}
.gtile{width:52px;height:52px;border-radius:17px;background:linear-gradient(135deg,var(--accent),var(--sw-violet-fg));color:var(--textOnAccent);display:flex;align-items:center;justify-content:center;flex:none}
.x{width:22px;height:22px;border-radius:50%;background:var(--surface2);display:flex;align-items:center;justify-content:center;margin-right:-8px}
.sqbtn{width:52px;height:52px;border-radius:18px;background:var(--sheetCard);border:1px solid var(--borderStrong);display:flex;align-items:center;justify-content:center;flex:none}
.pill2{height:40px;border-radius:99px;background:var(--surface2);display:flex;align-items:center;padding:0 16px;font-size:14px;font-weight:700}
.mrow{display:flex;align-items:center;gap:12px;padding:9px 14px;min-height:50px}.mrow+.mrow{border-top:1px solid var(--divider)}.mamt{width:82px;text-align:right;font-size:14px}.mini-in{width:92px;height:36px;border-radius:13px;background:var(--surface2);display:flex;align-items:center;justify-content:flex-end;padding:0 12px;font-size:14px;font-weight:600}
.box{width:24px;height:24px;border-radius:8px;border:2px solid var(--borderStrong);display:flex;align-items:center;justify-content:center;flex:none}.box.on{background:var(--accent);border-color:var(--accent);color:var(--textOnAccent)}
.menu{position:absolute;z-index:9;background:var(--sheetCard);border:1px solid var(--borderStrong);border-radius:18px;padding:6px;box-shadow:0 20px 34px -18px var(--overlay)}.menu>div{padding:10px 12px}.menu b{font-size:14px}
.card b{font-size:15px}.card b+small,.card small{line-height:17px}
`;

U.render([
  ["71-loans", "Loans", [["I lent", lent], ["I borrowed", borrowed], ["Closed", closed], ["Another currency", otherCurrency]]],
  ["72-loans-states", "Loans: empty and loading", [["Nothing open", noLoans], ["No closed loans", noBorrow], ["Loading", loansLoading]]],
  ["73-loan-details", "A loan", [["Overview", loanSheet], ["History and actions", loanActions], ["Close out", loanClose], ["With interest", loanInterest]]],
  ["74-loan-more", "Loan states", [["Interest history", loanInterestHistory], ["Outside Spent", loanStandalone], ["Waived", waived], ["Interest stopped", stopped]]],
  ["75-loan-edit", "Payments and terms", [["Payment received", payReceived], ["Missing amount", payError], ["Edit terms", editTerms], ["Edit, outside Spent", editStandalone]]],
  ["76-loan-add", "Add an existing loan", [["Empty", addEmpty], ["Bank loan, scrolled", addBank], ["Repay by and currency", addMore], ["Missing details", addErrors]]],
  ["77-loan-confirm", "Loan confirmations", [["Remove a payment", removePayment], ["Delete a loan", deleteLoan]]],
  ["81-people", "People", [["People", people1], ["People, scrolled", people2], ["Search", peopleSearch], ["Same person?", mergeSheet]]],
  ["82-people-states", "People: states", [["No match", peopleNone], ["Nothing yet", peopleEmpty], ["Could not load", peopleError], ["Loading", peopleLoading]]],
  ["83-chat", "Chat with a person", [["Chat", chatPriya], ["Latest", chatPriyaEnd], ["Overdue", chatLate], ["Both directions", chatBoth]]],
  ["84-chat-kinds", "Shops, banks and empty", [["Shop", chatShop], ["Bank, first visit", chatBank], ["No payments", chatEmpty], ["Reminders muted", chatMuted]]],
  ["85-chat-options", "Chat options", [["Options", chatMenu], ["More options", chatMenuMore], ["Merge names", mergeName], ["Mark all square", allSquare]]],
  ["86-chat-states", "Chat: states", [["Not found", chatMissing], ["Could not load", chatError], ["Loading", chatLoading]]],
  ["91-groups", "Groups", [["Groups", groups], ["No groups", noGroups], ["Could not load", groupsError], ["Loading", groupsLoading]]],
  ["92-new-group", "New group", [["Empty", newGroup], ["Filled", newGroupFilled], ["Same name twice", newGroupError], ["Currency list", curMenu]]],
  ["93-group", "A group", [["Expenses", groupExp], ["Balances", groupBal], ["Fewest payments", groupPays], ["All square", groupSquare]]],
  ["94-group-states", "Group: states", [["No expenses", groupNew], ["Archived", groupArchived], ["Not found", groupMissing], ["Loading", groupLoading]]],
  ["95-group-expense", "Add a group expense", [["Equally", expEqual], ["From my account", expAccount], ["Percent", expPercent], ["Shares", expShares]]],
  ["96-group-expense-more", "Group expense", [["Exact, too much", expExact], ["Missing title", expMissing], ["Edit", expEdit], ["Delete", expDelete]]],
  ["97-settle", "Settle up", [["Settle up", settle], ["Suggested payment", settleFilled], ["Missing people", settleError], ["Remove a payment", removeSettle]]],
  ["98-manage", "Manage a group", [["Manage", manage()], ["Archived group", manage(true)], ["Delete", manageDelete], ["Could not load", groupError]]],
], path.join(__dirname, "images", "people"), CSS);
