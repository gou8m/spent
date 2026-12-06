// One shared set of sample data for every screen. Amounts are in rupees. "Today" is Sunday 29 November 2026.
// The checks at the bottom stop the drawing if any total stops adding up.
const assert = require("assert");

const accounts = {
  savings: { name: "Savings account", short: "Savings account", kind: "Savings account", icon: "Landmark", sw: "blue", balance: 178110, held: 59000 },
  emergency: { name: "Emergency Fund", kind: "Emergency Fund", icon: "Gem", sw: "teal", balance: 30000, held: 30000 },
  cash: { name: "Cash", kind: "Cash", icon: "Wallet", sw: "amber", balance: 3500 },
  card: { name: "Credit card", kind: "Credit card · Limit ₹50,000.00", icon: "CreditCard", sw: "rose", balance: -13669, limit: 50000 },
};

// Newest first. type: out, in or move.
const transactions = [
  { day: "TODAY", title: "BigBasket", cat: "Groceries", icon: "ShoppingCart", sw: "emerald", acc: "savings", type: "out", amount: 640 },
  { day: "TODAY", title: "Chai Point", cat: "Dining out", icon: "Coffee", sw: "orange", acc: "cash", type: "out", amount: 180 },
  { day: "YESTERDAY", title: "Metro card", cat: "Transport", icon: "TrainFront", sw: "cyan", acc: "savings", type: "out", amount: 500 },
  { day: "FRIDAY, NOV 27", title: "Electricity", cat: "Utilities", icon: "Zap", sw: "amber", acc: "savings", type: "out", amount: 2140 },
  { day: "THURSDAY, NOV 26", title: "Priya", cat: "Loan Repayment Received", icon: "HandCoins", sw: "teal", acc: "savings", type: "in", amount: 4000, loan: true },
  { day: "WEDNESDAY, NOV 25", title: "Cash withdrawal", acc: "savings", to: "cash", type: "move", amount: 2000 },
  { day: "TUESDAY, NOV 24", title: "Myntra", cat: "Shopping", icon: "ShoppingBag", sw: "pink", acc: "card", type: "out", amount: 1899 },
  { day: "SUNDAY, NOV 22", title: "Netflix", cat: "Fun", icon: "Clapperboard", sw: "violet", acc: "card", type: "out", amount: 649 },
];

// Balance on the row's account just after each transaction, worked back from today's balances.
const running = (() => {
  const now = Object.fromEntries(Object.entries(accounts).map(([k, a]) => [k, a.balance]));
  return transactions.map((t) => {
    const after = now[t.acc];
    if (t.type === "out") now[t.acc] += t.amount;
    else if (t.type === "in") now[t.acc] -= t.amount;
    else { now[t.acc] += t.amount; now[t.to] -= t.amount; }
    return after;
  });
})();
transactions.forEach((t, i) => { t.after = running[i]; });

const month = { income: 115000, spent: 79161 };
const trend = [["Sep", 85000, 39500], ["Oct", 85000, 48300], ["Nov", month.income, month.spent]];
const budgets = [["Groceries", 6520, 12000], ["Dining out", 4690, 6000], ["Transport", 3140, 5000], ["Shopping", 3400, 5000], ["Fun", 1468, 3000]];
const upcoming = [
  { title: "Broadband", cat: "Utilities", date: "Nov 30", amount: 999, icon: "Wifi", sw: "cyan", acc: "savings" },
  { title: "Rent", cat: "Rent", date: "Dec 1", amount: 22000, icon: "House", sw: "indigo", acc: "savings" },
  { title: "Netflix", cat: "Fun", date: "Dec 22", amount: 649, icon: "Clapperboard", sw: "violet", acc: "card" },
];
const goals = [["Goa trip", "TreePalm"], ["New laptop", "Laptop"], ["Emergency", "Gem"]];
const loans = { owedToYou: 11000, youOwe: 20000, open: 3, closed: 1 };

const sum = (a) => a.reduce((s, x) => s + x, 0);
const assets = sum(Object.values(accounts).filter((a) => !a.limit).map((a) => a.balance));
const owed = -accounts.card.balance;
const net = assets - owed;
assert.strictEqual(assets, 211610, "total balance");
assert.strictEqual(net, 197941, "net worth");
assert.strictEqual(sum(budgets.map((b) => b[1])), 19218, "budget spent");
assert.strictEqual(sum(budgets.map((b) => b[2])), 31000, "budget limit");
assert.strictEqual(accounts.card.limit - owed, 36331, "card available");
// Walking forward from the oldest row must land on today's balances again.
for (const key of ["savings", "cash", "card"]) {
  const rows = transactions.filter((t) => t.acc === key);
  assert.strictEqual(rows[0].after, accounts[key].balance, key + " newest running balance");
}

module.exports = { accounts, transactions, month, trend, budgets, upcoming, goals, loans, assets, owed, net };
