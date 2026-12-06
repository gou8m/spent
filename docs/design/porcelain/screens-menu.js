// Menu button redesign: different kinds of menu to choose from. Images only, nothing is built.
// Run from the repository root: node docs/design/porcelain/screens-menu.js (types A to G), or add "more" (H to O).
// The six places are the app's own: Budgets, Calendar, Categories, Goals, Recurring, Reports.
const path = require("path");
const U = require("./lib");
const { ic, tile, money, iconBtn, nav, fab, autoSheet } = U;

const PLACES = [
  ["Calculator", "blue", "Budgets", "₹19,218 of ₹31,000"],
  ["CalendarDays", "amber", "Calendar", "Broadband tomorrow"],
  ["Tags", "violet", "Categories", "Where money goes"],
  ["Target", "emerald", "Goals", "3 in progress"],
  ["Repeat", "cyan", "Recurring", "4 bills"],
  ["FileText", "rose", "Reports", "November"],
];

/* ---------- the Home screen behind every menu ---------- */
const head = (button = iconBtn("Menu")) => `<div class="head"><span class="logo">Spent<i>.</i></span><span class="icon">${ic("Bell", 21)}<span class="dot">3</span></span>${button}</div><div class="greet">Good evening, Alex</div>`;
const balance = `<div class="hero"><small style="font-size:14px">Total Balance</small><div class="big">${money(211610)}</div><div class="stats"><div><small>Income</small><b>${money(115000, 2, true)}</b></div><div><small>Spent</small><b>-${money(79161)}</b></div></div></div>`;
const recent = `<div class="sectitle"><h3>Recent Transactions</h3><span class="link">See all</span></div><div class="card list">${[["ShoppingCart", "emerald", "BigBasket", "Groceries", 640], ["Coffee", "orange", "Chai Point", "Dining out", 180], ["TrainFront", "cyan", "Metro card", "Transport", 500], ["Zap", "amber", "Electricity", "Utilities", 2140]].map(([i, s, n, c, a]) => `<div class="row">${tile(i, s)}<div class="g"><b>${n}</b><small>${c}</small></div><b>${money(-a)}</b></div>`).join("")}</div>`;
const home = (button) => `<div class="pad col">${head(button)}${balance}${recent}</div>`;
const closeBtn = `<span class="icon filled">${ic("X", 21, 2.4)}</span>`;

/* A. tiles with a live figure each */
const bento = home() + fab(true) + nav("Home") + autoSheet("Menu", `<div class="bento">${PLACES.map(([i, s, n, sub], k) => `<div class="bt ${k === 0 ? "wide" : ""}">${tile(i, s, 40)}<div><b>${n}</b><small>${sub}</small></div>${k === 0 ? `<div class="bar" style="width:100%"><i style="width:62%;background:var(--accent)"></i></div>` : ""}</div>`).join("")}</div>`);

/* B. a calm list */
const list = home() + nav("Home") + autoSheet("Menu", `<div class="card list">${PLACES.map(([i, s, n, sub]) => `<div class="row" style="min-height:60px">${tile(i, s, 40)}<div class="g"><b>${n}</b><small>${sub}</small></div>${ic("ChevronRight", 18)}</div>`).join("")}</div>`);

/* C. side drawer */
const drawer = home(closeBtn) + `<div class="scrim"></div><div class="drawer">
  <div class="flex" style="gap:12px"><span class="avatar">A</span><div class="g"><b>Alex</b><small>Personal</small></div></div>
  <div class="dl">${[["House", "Home", true], ...PLACES.map(([i, , n]) => [i, n])].map(([i, n, on]) => `<div class="di ${on ? "on" : ""}">${ic(i, 20)}<span>${n}</span></div>`).join("")}</div>
  <div class="dl foot">${[["SlidersHorizontal", "Settings"], ["CircleHelp", "How to use"]].map(([i, n]) => `<div class="di">${ic(i, 20)}<span>${n}</span></div>`).join("")}</div></div>`;

/* D. a small panel that grows out of the button */
const popover = home(closeBtn) + fab(true) + nav("Home") + `<div class="scrim soft"></div><div class="pop">${PLACES.map(([i, s, n]) => `<div class="pi">${tile(i, s, 36)}<b>${n}</b></div>`).join("")}</div>`;

/* E. full screen, large words */
const full = `<div class="pad col full"><div class="head"><span class="logo">Spent<i>.</i></span>${closeBtn}</div>
  <div class="words">${PLACES.map(([i, , n, sub]) => `<div class="w"><div class="g"><h4>${n}</h4><small>${sub}</small></div>${ic(i, 24)}</div>`).join("")}</div></div>`;

/* F. a dock that rises above the tab bar */
const dock = home(closeBtn) + `<div class="scrim soft"></div><div class="dock">${PLACES.map(([i, s, n]) => `<div class="dk">${tile(i, s, 50)}<span>${n}</span></div>`).join("")}</div>` + nav("Home");

/* G. grouped by what you came to do */
const SHORT = ["₹19,218", "Bill tomorrow", "Spending", "3 active", "4 bills", "November"];
const sec = (title, rows) => `<div><div class="flabel">${title}</div><div class="trio">${rows.map((k) => { const [i, s, n, sub] = PLACES[k]; return `<div class="tr">${tile(i, s, 44)}<b>${n}</b><small>${SHORT[k]}</small></div>`; }).join("")}</div></div>`;
const grouped = home() + nav("Home") + autoSheet("Menu", `${sec("Plan", [0, 3, 4])}${sec("Look back", [5, 1, 2])}<div class="flex" style="gap:10px"><div class="btn secondary g">${ic("SlidersHorizontal", 18)} Settings</div><div class="btn secondary g">${ic("Share2", 18)} Share app</div></div>`);

/* for comparison: the menu as it is today */
const today = home() + nav("Home") + autoSheet("Menu", `<div class="tiles">${PLACES.map(([i, , n]) => `<div><span>${ic(i, 23)}</span>${n}</div>`).join("")}</div>`);

const CSS = `
.bento{display:grid;grid-template-columns:1fr 1fr;gap:10px;padding-bottom:16px}.bt{background:var(--sheetCard);border:1px solid var(--border);border-radius:22px;padding:14px;display:flex;flex-direction:column;gap:12px}.bt.wide{grid-column:1/-1;flex-direction:row;flex-wrap:wrap;align-items:center}
.drawer{position:absolute;top:0;bottom:0;right:0;width:292px;background:var(--sheet);border-radius:32px 0 0 32px;z-index:7;padding:62px 18px 28px;display:flex;flex-direction:column;gap:20px}
.avatar{width:46px;height:46px;border-radius:50%;background:var(--accent);color:var(--textOnAccent);display:flex;align-items:center;justify-content:center;font-weight:700;font-size:18px}
.dl{display:flex;flex-direction:column;gap:4px}.dl.foot{margin-top:auto;border-top:1px solid var(--divider);padding-top:12px}.di{height:48px;border-radius:99px;display:flex;align-items:center;gap:14px;padding:0 16px;font-size:15px;font-weight:600}.di.on{background:var(--accentSubtle);color:var(--accentHover)}
.scrim.soft{opacity:.7}
.pop{position:absolute;right:20px;top:112px;width:236px;background:var(--sheet);border:1px solid var(--borderStrong);border-radius:26px;padding:8px;z-index:7;box-shadow:0 26px 40px -18px #0007}.pi{display:flex;align-items:center;gap:12px;padding:8px;border-radius:18px}.pi+.pi{margin-top:2px}
.full{height:800px}.words{display:flex;flex-direction:column;margin-top:18px}.w{display:flex;align-items:center;gap:12px;padding:17px 4px}.w+.w{border-top:1px solid var(--divider)}.w h4{font-size:30px;font-weight:700;letter-spacing:-.9px;line-height:36px}
.dock{position:absolute;left:16px;right:16px;bottom:94px;background:var(--sheet);border:1px solid var(--borderStrong);border-radius:30px;padding:18px 8px;display:grid;grid-template-columns:repeat(3,1fr);row-gap:16px;z-index:7;box-shadow:0 26px 40px -18px #0007}.dk{display:flex;flex-direction:column;align-items:center;gap:8px;font-size:12.5px;font-weight:600}
.trio{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:10px}.tr{background:var(--sheetCard);border:1px solid var(--border);border-radius:22px;padding:14px 6px;display:flex;flex-direction:column;align-items:center;gap:7px;text-align:center}.tr b{font-size:13px}.tr small{font-size:11px;line-height:14px}
`;


/* ===== second set: H to O ===== */
const plain = PLACES.map(([i, s, n]) => ({ i, s, n }));
const menuBtn = iconBtn("Menu");

/* H. a panel that drops from the top, balance still in view below */
const curtain = home(closeBtn) + `<div class="scrim soft"></div><div class="curtain"><div class="head"><span class="logo">Spent<i>.</i></span>${closeBtn}</div>
  <div class="cgrid">${plain.map(({ i, s, n }) => `<div class="ci">${tile(i, s, 46)}<span>${n}</span></div>`).join("")}</div><div class="grab" style="margin:6px auto 0"></div></div>`;

/* I. type to jump anywhere */
const search = home() + nav("Home") + autoSheet("", `<div class="field focus"><span class="flex">${ic("Search", 18)}<em>Go to, or find a payment</em></span></div>
  <div class="chips">${plain.map(({ i, n }) => `<span class="chip">${ic(i, 16)}${n}</span>`).join("")}</div>
  <div class="flabel" style="margin:0 0 -8px 4px">Recent</div><div class="card list">${[["ShoppingCart", "emerald", "BigBasket", "Groceries · ₹640"], ["Calculator", "blue", "Dining out budget", "85% used"], ["Target", "emerald", "New phone goal", "92% funded"]].map(([i, s, n, t]) => `<div class="row" style="min-height:58px">${tile(i, s, 38)}<div class="g"><b>${n}</b><small>${t}</small></div>${ic("ArrowUpRight", 17)}</div>`).join("")}</div>`).replace('class="sheetbody"', 'class="sheetbody" style="padding-top:8px"');

/* J. one big card per place, swiped sideways */
const deckCard = (k, big, line, cls = "") => { const [i, s, n] = PLACES[k]; return `<div class="deck ${cls}">${tile(i, s, 52)}<div class="dbig">${big}</div><b>${n}</b><small>${line}</small></div>`; };
const deck = home() + nav("Home") + autoSheet("Menu", `<div class="decks">${deckCard(0, "62%", "₹11,782 left this month")}${deckCard(3, "92%", "New phone is nearly there")}${deckCard(4, "4", "bills each month")}</div>
  <div class="pips"><i class="on"></i><i></i><i></i><i></i><i></i><i></i></div>
  <div class="chips" style="justify-content:center">${plain.map(({ n }, k) => `<span class="chip ${k === 0 ? "on" : ""}" style="height:34px;font-size:13px">${n}</span>`).join("")}</div>`);

/* K. a thin rail of icons on the side */
const rail = home(closeBtn) + fab(true).replace('class="fab lg"', 'class="fab lg" style="opacity:.0"') + nav("Home") + `<div class="scrim soft"></div><div class="rail">${plain.map(({ i, s, n }) => `<div class="ri">${tile(i, s, 46)}<small>${n}</small></div>`).join("")}</div>`;

/* L. the menu moves to the middle of the bottom bar and fans out */
const midNav = `<nav>${[["House", "Home", true], ["ArrowUpDown", "Transactions"]].map(([i, n, on]) => `<a class="${on ? "on" : ""}">${ic(i, 21)}<span>${n}</span></a>`).join("")}<a style="flex:0 0 64px"></a>${[["CreditCard", "Accounts"], ["SlidersHorizontal", "Settings"]].map(([i, n]) => `<a>${ic(i, 21)}<span>${n}</span></a>`).join("")}</nav>`;
const FAN = [[26, 628], [52, 538], [118, 478], [216, 478], [282, 538], [308, 628]];
const fan = `<div class="pad col">${`<div class="head"><span class="logo">Spent<i>.</i></span><span class="icon">${ic("Bell", 21)}<span class="dot">3</span></span></div><div class="greet">Good evening, Alex</div>`}${balance}${recent}</div><div class="scrim deep"></div>${plain.map(({ i, s, n }, k) => `<div class="petal" style="left:${FAN[k][0]}px;top:${FAN[k][1]}px">${tile(i, s, 56)}<span>${n}</span></div>`).join("")}${midNav}<div class="mid">${ic("X", 26, 2.4)}</div>`;

/* M. a dark hub: this month first, places under it */
const hub = home() + autoSheet("", `<div class="hero"><small style="font-size:13px">November so far</small><div class="big" style="font-size:32px">${money(79161)} spent</div><div class="hubgrid">${plain.map(({ i, n }) => `<div>${ic(i, 22)}<span>${n}</span></div>`).join("")}</div></div>
  <div class="flex" style="gap:10px"><div class="btn primary g">${ic("Plus", 18)} Add transaction</div><div class="btn secondary" style="width:54px;padding:0">${ic("X", 20)}</div></div>`).replace('class="sheetbody"', 'class="sheetbody" style="padding:8px 16px 26px"');

/* N. the two used most are large, the rest are small */
const two = home() + nav("Home") + autoSheet("Menu", `<div class="bento">${[[0, "₹11,782 left"], [4, "4 bills"]].map(([k, line]) => { const [i, s, n] = PLACES[k]; return `<div class="bt tall">${tile(i, s, 46)}<div><b style="font-size:17px">${n}</b><small>${line}</small></div></div>`; }).join("")}</div>
  <div class="four">${[1, 2, 3, 5].map((k) => { const [i, s, n] = PLACES[k]; return `<div>${tile(i, s, 48)}<span>${n}</span></div>`; }).join("")}</div>`);

/* O. no menu at all: the six places sit on Home */
const inline = `<div class="pad col"><div class="head"><span class="logo">Spent<i>.</i></span><span class="icon">${ic("Bell", 21)}<span class="dot">3</span></span></div><div class="greet">Good evening, Alex</div>${balance}
  <div class="card shelf">${plain.map(({ i, s, n }) => `<div>${tile(i, s, 46)}<span>${n}</span></div>`).join("")}</div>${recent}</div>${fab(true)}${nav("Home")}`;

const CSS2 = `
.curtain{position:absolute;left:0;right:0;top:0;background:var(--sheet);border-radius:0 0 34px 34px;z-index:7;padding:56px 20px 8px;box-shadow:0 26px 40px -18px #0007}
.cgrid{display:grid;grid-template-columns:repeat(3,1fr);row-gap:18px;padding:22px 0 12px}.ci{display:flex;flex-direction:column;align-items:center;gap:8px;font-size:12.5px;font-weight:600}
.decks{display:flex;gap:12px;margin-right:-24px;overflow:hidden}.deck{flex:0 0 214px;height:232px;border-radius:28px;background:var(--sheetCard);border:1px solid var(--border);padding:20px;display:flex;flex-direction:column;gap:6px}.dbig{font-size:46px;font-weight:700;letter-spacing:-2px;margin-top:auto;line-height:1.1}
.pips{display:flex;justify-content:center;gap:6px}.pips i{width:6px;height:6px;border-radius:9px;background:var(--borderStrong)}.pips i.on{width:20px;background:var(--accent)}
.rail{position:absolute;right:14px;top:112px;width:82px;background:var(--sheet);border:1px solid var(--borderStrong);border-radius:99px;padding:18px 0;display:flex;flex-direction:column;align-items:center;gap:13px;z-index:7;box-shadow:0 26px 40px -18px #0007}.ri{display:flex;flex-direction:column;align-items:center;gap:3px}.ri small{font-size:10px;font-weight:600;color:var(--textPrimary)}
.phone:has(.curtain) .status{z-index:8}.scrim.deep{background:#0b0d16e0}
.petal{position:absolute;width:62px;display:flex;flex-direction:column;align-items:center;gap:6px;z-index:8;font-size:11.5px;font-weight:600;color:#fff;white-space:nowrap}
.mid{position:absolute;left:163px;bottom:30px;width:64px;height:64px;border-radius:50%;background:var(--accent);color:var(--textOnAccent);display:flex;align-items:center;justify-content:center;z-index:9;box-shadow:0 12px 22px -10px var(--accent)}
.hubgrid{display:grid;grid-template-columns:repeat(3,1fr);gap:8px;margin-top:16px}.hubgrid div{height:76px;border-radius:20px;background:#ffffff14;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:7px;font-size:12.5px;font-weight:600}
.bt.tall{height:140px;justify-content:space-between}
.four{display:grid;grid-template-columns:repeat(4,1fr);padding-bottom:18px}.four div,.shelf div{display:flex;flex-direction:column;align-items:center;gap:7px;font-size:11.5px;font-weight:600}
.shelf{display:grid;grid-template-columns:repeat(3,1fr);row-gap:14px;padding:16px 8px}
`;


/* ===== the present menu, restyled: same sheet, same six, nothing added ===== */
const sheetOf = (body) => home() + nav("Home") + autoSheet("Menu", body).replace('class="sheetbody"', 'class="sheetbody" style="padding-bottom:30px"');
/* 1. each place gets its own colour, tinting the whole tile */
const tinted = sheetOf(`<div class="r3">${PLACES.map(([i, s, n]) => `<div class="tint" style="background:var(--sw-${s}-bg);color:var(--sw-${s}-fg)">${ic(i, 28, 2)}<span>${n}</span></div>`).join("")}</div>`);
/* 2. one white panel, hairlines instead of six boxes */
const panel = sheetOf(`<div class="one">${PLACES.map(([i, , n]) => `<div>${ic(i, 26, 1.7)}<span>${n}</span></div>`).join("")}</div>`);
/* 3. wider tiles, two to a row, icon beside the name */
const pairs = sheetOf(`<div class="r2">${PLACES.map(([i, s, n]) => `<div class="wide">${tile(i, s, 42)}<span>${n}</span></div>`).join("")}</div>`);
/* 4. round blue-black buttons, no boxes */
const rounds = sheetOf(`<div class="r3 loose">${PLACES.map(([i, , n]) => `<div class="rnd"><i>${ic(i, 26, 1.8)}</i><span>${n}</span></div>`).join("")}</div>`);
/* 5. the balance card's dark glow carried into the tiles */
const night = sheetOf(`<div class="r3">${PLACES.map(([i, , n]) => `<div class="night">${ic(i, 26, 1.8)}<span>${n}</span></div>`).join("")}</div>`);
/* 6. a large soft icon in the corner of each tile */
const corner = sheetOf(`<div class="r3">${PLACES.map(([i, s, n]) => `<div class="corner"><span>${n}</span><i style="color:var(--sw-${s}-fg)">${ic(i, 46, 1.4)}</i></div>`).join("")}</div>`);

const CSS3 = `
.r3{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:10px}.r3.loose{row-gap:20px;padding-top:4px}.r2{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:10px}
.tint,.night{height:104px;border-radius:26px;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:12px;font-size:13px;font-weight:600}.tint span{color:var(--textPrimary)}
.one{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));background:var(--sheetCard);border:1px solid var(--border);border-radius:28px;overflow:hidden}.one div{height:104px;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:12px;font-size:13px;font-weight:600;color:var(--accent)}.one div span{color:var(--textPrimary)}.one div:not(:nth-child(3n)){border-right:1px solid var(--divider)}.one div:nth-child(-n+3){border-bottom:1px solid var(--divider)}
.wide{height:72px;border-radius:24px;background:var(--sheetCard);border:1px solid var(--border);display:flex;align-items:center;gap:12px;padding:0 14px;font-size:14.5px;font-weight:600}
.rnd{display:flex;flex-direction:column;align-items:center;gap:10px;font-size:13px;font-weight:600}.rnd i{width:66px;height:66px;border-radius:50%;background:var(--accentSubtle);color:var(--accentHover);display:flex;align-items:center;justify-content:center}
.night{color:var(--heroText);background:radial-gradient(120% 100% at 100% 0%,var(--heroGlow),transparent 65%),var(--heroStart);border:1px solid #ffffff14}
.corner{height:104px;border-radius:26px;background:var(--sheetCard);border:1px solid var(--border);position:relative;overflow:hidden;padding:14px;font-size:13px;font-weight:700}.corner i{position:absolute;right:8px;bottom:6px;opacity:.9}
`;

if (process.argv[2] === "restyle") {
  U.render([
    ["167-menu-restyle", "Today's menu, restyled (1 to 3)", [["Today", today], ["1. Colour tiles", tinted], ["2. One panel", panel], ["3. Two to a row", pairs]]],
    ["168-menu-restyle-more", "Today's menu, restyled (4 to 6)", [["Today", today], ["4. Round buttons", rounds], ["5. Night tiles", night], ["6. Corner icons", corner]]],
  ], path.join(__dirname, "images", "menu"), CSS + CSS3);
} else if (process.argv[2] === "more") {
  U.render([
    ["165-menu-h-k", "Menu: types H to K", [["H. Drops from top", curtain], ["I. Search first", search], ["J. Card deck", deck], ["K. Side rail", rail]]],
    ["166-menu-l-o", "Menu: types L to O", [["L. Fan from the middle", fan], ["M. Dark hub", hub], ["N. Two big, four small", two], ["O. No menu, on Home", inline]]],
  ], path.join(__dirname, "images", "menu"), CSS + CSS2);
} else {
U.render([
  ["163-menu-types", "Menu: types A to D", [["A. Live tiles", bento], ["B. List", list], ["C. Side drawer", drawer], ["D. Pop from button", popover]]],
  ["164-menu-more", "Menu: types E to G, and today", [["E. Full screen", full], ["F. Dock", dock], ["G. Grouped", grouped], ["Today, for comparison", today]]],
], path.join(__dirname, "images", "menu"), CSS);
}
