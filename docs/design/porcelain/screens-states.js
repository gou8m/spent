// Phase 7: remaining states (section O) and the surfaces outside the app (section P).
// Android's own parts (launcher, quick settings, notification shade) are drawn as a guide; each phone styles them itself.
// Run from the repository root: node docs/design/porcelain/screens-states.js
const fs = require("fs"), path = require("path"), assert = require("assert");
const U = require("./lib"), D = require("./sample-data");
const { ic, tile, money, iconBtn, backHeader, nav, fab, tabs, button } = U;

const appIcon = "data:image/png;base64," + fs.readFileSync(path.join(__dirname, "icon", "icon-blue.png")).toString("base64");
const page = (body) => `<div class="pad col">${body}</div>`;
const toast = (t, bottom = 176) => `<div class="toast" style="bottom:${bottom}px">${t}</div>`;
const homeHead = `<div class="head"><span class="logo">Spent<i>.</i></span>${iconBtn("Bell")}${iconBtn("Menu")}</div><div class="greet">Good evening, Alex</div>`;
const balance = (total, income, spent, cls = "") => `<div class="hero"><small style="font-size:14px">Total Balance</small><div class="big ${cls}">${money(total)}</div><div class="stats"><div><small>Income</small><b>${money(income, 2, true)}</b></div><div><small>Spent</small><b>-${money(spent)}</b></div></div></div>`;
const row = (icon, sw, name, sub, amount, after = "", pos = false) => `<div class="row">${tile(icon, sw)}<div class="g"><b class="cut" style="display:block">${name}</b><small class="cut">${sub}</small></div><div class="r"><b class="${pos ? "pos" : ""}">${amount}</b>${after ? `<small>${after}</small>` : ""}</div></div>`;
const list = (rows) => `<div class="card list">${rows.join("")}</div>`;
const skel = (n, h) => Array.from({ length: n }, () => `<div class="skel" style="height:${h}px"></div>`).join("");

/* ===================== O. long text, large amounts, currencies ===================== */
const MAX = 21474836.47; // the largest single amount the app accepts (32-bit paise)
assert.strictEqual(Math.round(MAX * 100), 2147483647);
const total = Math.round(MAX * 3 * 100) / 100;
const longName = "Sri Venkateswara Super Market and General Stores";
const bigHome = page(`${homeHead}${balance(total, MAX, MAX, "fit")}<div class="sectitle"><h3>Recent Transactions</h3><span class="link">See all</span></div>${list([
  row("ShoppingCart", "emerald", longName, "Groceries and household supplies · Salary savings account", money(-MAX), money(MAX)),
  row("Briefcase", "teal", "International consulting retainer", "Business · Current account", money(MAX, 2, true), money(total), true),
])}`) + fab(true) + nav("Home");
const accCard = (icon, sw, name, kind, amount) => `<div class="card" style="padding:13px 16px"><div class="flex" style="gap:13px">${tile(icon, sw, 48)}<div class="g"><b class="cut" style="display:block">${name}</b><small class="cut">${kind}</small></div><b style="font-size:16px;white-space:nowrap">${amount}</b></div></div>`;
const bigAccounts = page(`${backHeader("Accounts", iconBtn("Plus", true))}<div class="hero"><small style="font-size:14px">Net worth</small><div class="big fit">${money(total)}</div><div class="stats"><div><small>Assets</small><b>${money(total)}</b></div><div><small>Owed</small><b>${money(0)}</b></div></div></div>${accCard("Landmark", "blue", "Joint household expenses account", "Savings account", money(MAX))}${accCard("TrendingUp", "indigo", "Long term retirement investments", "Investment", money(MAX))}`) + nav("Accounts");
const currencies = page(`${backHeader("Accounts", iconBtn("Plus", true))}<div class="hero"><small style="font-size:14px">Net worth</small><div class="big">${money(D.net)}</div><div class="stats"><div><small>Assets</small><b>${money(D.assets)}</b></div><div><small>Owed</small><b>${money(D.owed)}</b></div></div><small style="margin-top:12px">Other-currency accounts are not included above.</small></div>${accCard("Landmark", "blue", "Savings account", "Savings account", money(D.accounts.savings.balance))}${accCard("Landmark", "indigo", "Travel dollars", "Savings account", "$420.00")}${accCard("Wallet", "violet", "Euro cash", "Cash", "€1,250.00")}${accCard("Wallet", "rose", "Yen wallet", "Wallet", "¥12,000")}`) + nav("Accounts");
const mixed = page(`${backHeader("Transactions")}${tabs(["Timeline", "People", "Groups"], "Timeline")}<div class="day"><span>TODAY</span></div>${list([
  row("ShoppingCart", "emerald", "BigBasket", "Groceries · Savings account", money(-640)),
  row("Coffee", "orange", "Airport coffee", "Dining out · Travel dollars", "-$4.50"),
])}<div class="day"><span>YESTERDAY</span></div>${list([row("ArrowLeftRight", "cyan", "Transfer", "Savings account → Travel dollars", money(5000))])}`) + fab(false) + nav("Transactions");

/* messages the app shows as Android toasts */
const under = page(`${homeHead}${balance(D.assets, D.month.income, D.month.spent)}`) + fab(true) + nav("Home");
const msg = (t) => under + toast(t);

/* ===================== O. proposed: load failures and saved data ===================== */
const fail = (title, active) => page(`${title}<div class="empty"><span>${ic("CircleAlert", 38, 1.7)}</span><h3>Couldn't load</h3><p>No connection. Check your internet and try again.</p>${button("Try again", "primary", "RotateCw")}</div>`) + (active ? nav(active) : "");
const pHome = page(`${homeHead}<div class="empty"><span>${ic("CircleAlert", 38, 1.7)}</span><h3>Couldn't load</h3><p>No connection. Check your internet and try again.</p>${button("Try again", "primary", "RotateCw")}</div>`) + fab(true) + nav("Home");
const pAccounts = fail(backHeader("Accounts", iconBtn("Plus", true)), "Accounts");
const pBanner = page(`${homeHead}<div class="banner warning">${ic("WifiOff", 19)}<span class="g">Offline. These figures may be out of date.</span><b>Retry</b></div>${balance(D.assets, D.month.income, D.month.spent)}<div class="sectitle"><h3>Recent Transactions</h3><span class="link">See all</span></div>${list(D.transactions.slice(0, 3).map((t) => row(t.icon, t.sw, t.title, `${t.cat} · ${D.accounts[t.acc].name}`, money(-t.amount))))}`) + fab(true) + nav("Home");
const pToday = page(`${homeHead}${skel(1, 172)}${skel(1, 250)}${skel(2, 78)}`) + fab(true) + nav("Home");

/* ===================== P. outside the app ===================== */
const wall = (inner) => `<div class="wall">${inner}</div>`;
const appDot = (name, colour) => `<div class="app"><i style="background:${colour}"></i><span>${name}</span></div>`;
const spent = `<div class="app"><img src="${appIcon}" alt=""><span>Spent.</span></div>`;
const others = [["Phone", "#3ba55c"], ["Messages", "#3b7de0"], ["Camera", "#8a8f9c"], ["Photos", "#e0663b"], ["Clock", "#5b5fc7"], ["Maps", "#2f9e8f"], ["Files", "#c78a2b"], ["Music", "#c0457a"], ["Notes", "#d4a72c"], ["Weather", "#4aa8d8"], ["Settings", "#6b7280"]];
const drawer = wall(`<div class="sbar">${ic("Search", 18)} Search apps</div><div class="apps">${others.slice(0, 5).map(([n, c]) => appDot(n, c)).join("")}${spent}${others.slice(5).map(([n, c]) => appDot(n, c)).join("")}</div>`);
const themed = (bg, fg, mode) => `<div class="app"><span class="themed" style="background:${bg}"><b style="color:${fg}">S<i style="background:${fg}"></i></b></span><span>${mode}</span></div>`;
const themedScreen = wall(`<p class="wtitle">Themed icon: takes the phone's wallpaper colours</p><div class="apps" style="grid-template-columns:repeat(3,1fr);margin-top:30px">${themed("#d9e2ff", "#001a43", "Blue theme")}${themed("#cdeccf", "#0b2012", "Green theme")}${themed("#ffd9e2", "#3e001d", "Pink theme")}${themed("#1f2a47", "#d9e2ff", "Blue, dark")}${themed("#1f3524", "#cdeccf", "Green, dark")}${themed("#4a2532", "#ffd9e2", "Pink, dark")}</div>`);
const widget = wall(`<div class="clock">9:41<small>Sunday, Nov 29</small></div><div class="widget">${ic("Plus", 22, 3)}<b>Add expense</b></div><div class="dockrow">${others.slice(0, 3).map(([n, c]) => appDot("", c)).join("")}${spent}</div>`);
const widgetPicker = wall(`<div class="shade" style="top:120px"><p class="wtitle" style="margin:0 0 4px">Spent.</p><small>Widgets</small><div class="widget" style="margin:18px auto 10px">${ic("Plus", 22, 3)}<b>Add expense</b></div><p style="text-align:center;font-size:13px">Add an expense in one tap · 2 × 1</p></div>`);
const shortcuts = wall(`<div class="pop"><div>${ic("Info", 17)}<span class="g">App info</span></div></div><div class="pop second">${["Add expense", "Add income", "Transactions"].map((t) => `<div><img src="${appIcon}" alt=""><span class="g">${t}</span>${ic("GripVertical", 16)}</div>`).join("")}</div><div class="apps lone">${spent}</div>`);
const qs = (icon, name, on) => `<div class="qs ${on ? "on" : ""}">${ic(icon, 19)}<span>${name}</span></div>`;
const tiles = wall(`<div class="shade"><div class="sb"><b style="font-size:28px">9:41</b><small>Sun, Nov 29</small></div><div class="qsgrid">${qs("Wifi", "Internet", true)}${qs("Bluetooth", "Bluetooth")}${qs("Flashlight", "Torch")}${qs("BellOff", "Do not disturb")}${qs("Plus", "Add expense")}${qs("BatteryFull", "Battery saver")}</div></div>`);
const noti = (title, text, big) => `<div class="nt"><span class="nicon">${ic("Bell", 14, 2.6)}</span><div class="g"><small>Spent. · now</small><b>${title}</b>${text ? `<p>${text}</p>` : ""}</div></div>`;
const shade = (inner) => wall(`<div class="shade tall"><div class="sb" style="margin-bottom:14px"><b style="font-size:28px">9:41</b><small>Sun, Nov 29</small></div>${inner}</div>`);
const single = shade(noti("Broadband due Nov 30", "₹999.00 · Savings account") + noti('"Dining out" is almost spent', "82% used — ₹4,920.00 of ₹6,000.00") + noti("Arjun was due to return your money", "Overdue by 4 days · ₹5,000.00"));
const summary = shade(noti("5 new alerts", 'Broadband due Nov 30, "Dining out" is almost spent, Arjun was due to return your money'));
const lockNoti = wall(`<div class="clock" style="margin-top:70px">9:41<small>Sunday, Nov 29</small></div><div style="margin-top:40px">${noti("Rent due Dec 1", "₹22,000.00 · Savings account")}</div>`);
const permission = page(`${homeHead}`) + `<div class="scrim"></div><div class="sysdlg">${ic("Bell", 26)}<p>Allow <b>Spent.</b> to send you notifications?</p><div>Allow</div><div>Don't allow</div></div>`;
const systemSplash = (dark) => `<div class="${dark ? "nightsplash" : "daysplash"}" style="position:absolute;inset:0;background:${dark ? "#000000" : "#F4F5F8"};display:flex;align-items:center;justify-content:center"><img src="${appIcon}" alt="" style="width:112px;height:112px"></div>`;

const CSS = `
.phone:has(.nightsplash) .status{color:#fff}.phone:has(.nightsplash) .gesture{background:#fff}.phone:has(.daysplash) .status{color:#101320}.phone:has(.daysplash) .gesture{background:#101320}
.toast{position:absolute;left:40px;right:40px;background:var(--surface3);border:1px solid var(--border);border-radius:26px;padding:13px 20px;text-align:center;font-size:13.5px;line-height:19px;z-index:6}
.big.fit{font-size:30px;letter-spacing:-1px}.row .r b,.row .r small{white-space:nowrap}
.wall{position:absolute;inset:0;padding:56px 20px 20px;color:#fff;background:radial-gradient(90% 60% at 20% 10%,#5b6cc9,transparent 65%),radial-gradient(80% 50% at 90% 90%,#2c7f93,transparent 65%),#1b2140}
.phone:has(.wall) .status,.phone:has(.wall) .gesture{color:#fff}.phone:has(.wall) .gesture{background:#fff}.wall small{color:#d5d9ee}
.sbar{display:flex;align-items:center;gap:10px;height:46px;border-radius:99px;background:#ffffff26;padding:0 16px;font-size:14px;color:#e8eaf6}
.apps{display:grid;grid-template-columns:repeat(4,1fr);row-gap:24px;margin-top:28px}.app{display:flex;flex-direction:column;align-items:center;gap:7px;font-size:12px}.app i,.app img{width:58px;height:58px;border-radius:50%;display:block}.app img{border-radius:0}
.themed{width:62px;height:62px;border-radius:50%;display:flex;align-items:center;justify-content:center}.themed b{font:800 28px/1 'Plus Jakarta Sans',Inter,sans-serif;display:flex;align-items:flex-end;gap:3px}.themed i{width:7px;height:7px;border-radius:9px;margin-bottom:3px}
.wtitle{font-size:16px;font-weight:700;text-align:center}
.clock{text-align:center;font-size:76px;font-weight:300;letter-spacing:-2px;margin-top:20px}.clock small{display:block;font-size:15px;letter-spacing:0}
.widget{width:176px;height:76px;margin:90px auto 0;border-radius:26px;background:#2654F0;display:flex;align-items:center;justify-content:center;gap:8px;color:#fff}.widget b{font-size:15px}
.dockrow{position:absolute;left:28px;right:28px;bottom:50px;display:flex;justify-content:space-between;align-items:flex-start}.dockrow .app span{display:none}
.apps.lone{position:absolute;left:20px;right:20px;top:520px}
.pop{position:absolute;left:60px;width:250px;top:250px;background:#f4f5f8;color:#101320;border-radius:20px;overflow:hidden}.pop>div{display:flex;align-items:center;gap:12px;padding:12px 14px;font-size:14px;font-weight:600}.pop>div+div{border-top:1px solid #10132014}.pop img{width:30px;height:30px}.pop.second{top:308px}
.shade{position:absolute;left:12px;right:12px;top:60px;background:#10132ae6;border-radius:30px;padding:20px}.shade.tall{bottom:200px}
.qsgrid{display:grid;grid-template-columns:1fr 1fr;gap:10px;margin-top:18px}.qs{height:64px;border-radius:24px;background:#ffffff1c;display:flex;align-items:center;gap:10px;padding:0 16px;font-size:13px;font-weight:600}.qs.on{background:#aebfff;color:#0b1436}
.nt{display:flex;gap:12px;background:#f4f5f8;color:#101320;border-radius:22px;padding:13px 14px;margin-bottom:8px}.nt small{color:#4b5064;font-size:11.5px}.nt b{display:block;font-size:14px;line-height:19px}.nt p{font-size:13px;line-height:18px;color:#4b5064;margin-top:2px}.nicon{width:28px;height:28px;border-radius:50%;background:#2654F0;color:#fff;display:flex;align-items:center;justify-content:center;flex:none}
.sysdlg{position:absolute;left:30px;right:30px;top:270px;z-index:8;background:var(--sheet);border:1px solid var(--borderStrong);border-radius:28px;padding:22px;text-align:center}.sysdlg>svg{margin:0 auto;color:var(--accent)}.sysdlg p{font-size:18px;line-height:25px;margin:12px 0 16px}.sysdlg p b{font-size:18px}.sysdlg div{height:48px;display:flex;align-items:center;justify-content:center;background:var(--surface2);font-weight:600;font-size:14px;margin-top:3px;border-radius:8px}.sysdlg div:first-of-type{border-radius:18px 18px 8px 8px}.sysdlg div:last-of-type{border-radius:8px 8px 18px 18px}
`;

U.render([
  ["131-extremes", "Long names, large amounts, currencies", [["Largest amounts", bigHome], ["Long account names", bigAccounts], ["Several currencies", currencies], ["Mixed day", mixed]]],
  ["132-messages", "Short messages", [["Saved", msg("Saved")], ["Updated", msg("Transaction updated")], ["Deleted", msg("BigBasket deleted")], ["Refused", msg("Something went wrong. Please try again.")]]],
  ["133-offline", "Failures and offline", [["Loading", pToday], ["Could not load", pHome], ["Accounts could not load", pAccounts], ["Figures may be old", pBanner]]],
  ["141-icon", "App icon and splash", [["App drawer", drawer], ["Themed icon", themedScreen], ["Starting, light", systemSplash(false)], ["Starting, dark", systemSplash(true)]]],
  ["142-home-screen", "Widget, shortcuts and tile", [["Widget", widget], ["Widget picker", widgetPicker], ["Long-press shortcuts", shortcuts], ["Quick Settings tile", tiles]]],
  ["143-notifications", "Phone notifications", [["Ask permission", permission], ["Separate alerts", single], ["Many at once", summary], ["Lock screen", lockNoti]]],
], path.join(__dirname, "images", "states"), CSS);
