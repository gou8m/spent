// Calendar: only the main card redesigned; the rest of the screen stays as the app has it. Images only.
// Run from the repository root: node docs/design/porcelain/screens-calendar-card.js
// Every card shows the same six figures as today's: spent, money in, net, a day, biggest day, no-spend days.
const path = require("path");
const U = require("./lib");
const { ic, money, iconBtn, backHeader } = U;

const SPENT = 79161, IN = 115000, NET = 35839, A_DAY = 2730, BIG = 22000, NONE = 9;
const share = Math.round((SPENT / IN) * 100);

/* the rest of the screen, as the app draws it */
const screen = (card) => `<div class="pad col">${backHeader("Calendar", '<span class="tbtn">Today</span>')}
  <div class="sb">${iconBtn("ChevronLeft")}<span class="tbtn flex" style="gap:8px">November ${ic("ChevronDown", 16)}</span>${iconBtn("ChevronRight")}</div>
  ${card}
  <div class="tabs"><span class="on">All</span><span>Spent</span><span>Income</span><span>Bills</span></div>
  <div class="field" style="height:48px">All accounts ${ic("ChevronDown", 18)}</div>
  <div class="card cal"><div class="dow">${["S", "M", "T", "W", "T", "F", "S"].map((d) => `<span>${d}</span>`).join("")}</div><div class="grid">${Array.from({ length: 30 }, (_, k) => `<div class="${k === 28 ? "now" : ""}">${k + 1}</div>`).join("")}</div></div></div>`;

const today = `<div class="hero"><small style="font-size:14px">Spent in November</small><div class="big">${money(SPENT)}</div>
  <div class="stats"><div><small>Money in</small><b>${money(IN, 2, true)}</b></div><div><small>Net</small><b>${money(NET, 2, true)}</b></div></div>
  <div class="minis"><div><small>A day</small><b>${money(A_DAY, 0)}</b></div><div><small>Biggest, Nov 5</small><b>${money(BIG, 0)}</b></div><div><small>No-spend days</small><b>${NONE}</b></div></div></div>`;

/* 1. how much of what came in has gone out */
const bar = `<div class="hero" style="padding:20px"><div class="sb"><small style="font-size:13px">Spent in November</small><small>${share}% of money in</small></div><div class="big">${money(SPENT, 0)}</div>
  <div class="meter"><i style="width:${share}%"></i></div>
  <div class="sb" style="margin-top:10px"><small>In <b class="ib">${money(IN, 0)}</b></small><small>Left <b class="ib" style="color:var(--heroIncome)">${money(NET, 0)}</b></small></div></div>
  <div class="trio"><div><b>${money(A_DAY, 0)}</b><small>a day</small></div><div><b>${money(BIG, 0)}</b><small>biggest, Nov 5</small></div><div><b>${NONE}</b><small>no-spend days</small></div></div>`;

/* 2. a white card, quiet, same weight as the rest of the screen */
const white = `<div class="card" style="padding:18px 20px"><small>Spent in November</small><div class="big" style="font-size:34px">${money(SPENT, 0)}</div>
  <div class="two"><div><span class="ico in">${ic("ArrowDownLeft", 16, 2.4)}</span><div><small>Money in</small><b>${money(IN, 0)}</b></div></div><div><span class="ico net">${ic("PiggyBank", 16, 2.2)}</span><div><small>Net</small><b class="pos">${money(NET, 0, true)}</b></div></div></div>
  <p class="foot">${money(A_DAY, 0)} a day · biggest ${money(BIG, 0)} on Nov 5 · ${NONE} no-spend days</p></div>`;

/* 3. a slim dark strip */
const slim = `<div class="hero" style="padding:16px 20px;border-radius:26px"><div class="sb" style="align-items:flex-end"><div><small>Spent in November</small><div class="big" style="font-size:30px">${money(SPENT, 0)}</div></div>
  <div style="text-align:right"><small>Net</small><b style="color:var(--heroIncome);font-size:18px">${money(NET, 0, true)}</b></div></div>
  <div class="line"><span>In ${money(IN, 0)}</span><span>${money(A_DAY, 0)} a day</span><span>${NONE} no-spend</span></div>
  <div class="line" style="border:0;margin-top:2px;padding-top:0;justify-content:center"><span>Biggest day: ${money(BIG, 0)} on Nov 5</span></div></div>`;

/* 4. six equal tiles */
const cell = (l, v, cls = "") => `<div class="tl ${cls}"><small>${l}</small><b>${v}</b></div>`;
const tiles = `<div class="tiles6"><div class="tl lead"><small>Spent in November</small><b>${money(SPENT, 0)}</b></div>${cell("Money in", money(IN, 0))}${cell("Net", money(NET, 0, true))}${cell("A day", money(A_DAY, 0))}${cell("Biggest, Nov 5", money(BIG, 0))}${cell("No-spend", `${NONE} days`)}</div>`;

/* 5. a ring for the share of money in that was spent */
const R = 38, C = 2 * Math.PI * R;
const ring = `<div class="hero" style="padding:18px 20px"><div class="flex" style="gap:18px">
  <svg width="96" height="96" viewBox="0 0 96 96"><circle cx="48" cy="48" r="${R}" fill="none" stroke="#ffffff1f" stroke-width="10"/><circle cx="48" cy="48" r="${R}" fill="none" stroke="var(--chartOnHero)" stroke-width="10" stroke-linecap="round" stroke-dasharray="${(C * share) / 100} ${C}" transform="rotate(-90 48 48)"/><text x="48" y="54" text-anchor="middle" fill="#fff" font-size="18" font-weight="700">${share}%</text></svg>
  <div class="g"><small>Spent in November</small><div class="big" style="font-size:30px">${money(SPENT, 0)}</div><small>of ${money(IN, 0)} in · <span style="color:var(--heroIncome)">${money(NET, 0)} left</span></small></div></div>
  <div class="minis" style="border-top:1px solid #ffffff1f;padding-top:12px"><div><small>A day</small><b>${money(A_DAY, 0)}</b></div><div><small>Biggest, Nov 5</small><b>${money(BIG, 0)}</b></div><div><small>No-spend days</small><b>${NONE}</b></div></div></div>`;

/* 6. three numbers up front, the rest as chips */
const chips = `<div class="hero" style="padding:20px"><small style="font-size:13px">Spent in November</small><div class="big">${money(SPENT, 0)}</div>
  <div class="hchips"><span>${ic("ArrowDownLeft", 14, 2.4)} ${money(IN, 0)} in</span><span class="g1">${money(NET, 0, true)} net</span><span>${money(A_DAY, 0)} a day</span><span>${ic("Flame", 14, 2.2)} ${money(BIG, 0)} on Nov 5</span><span>${NONE} no-spend days</span></div></div>`;

const CSS = `
.tbtn{height:44px;padding:0 16px;border-radius:16px;background:var(--surface);border:1px solid var(--border);display:flex;align-items:center;font-size:14px;font-weight:700}
.cal{padding:12px 10px}.dow,.grid{display:grid;grid-template-columns:repeat(7,1fr);gap:4px}.dow span{text-align:center;font-size:11px;font-weight:700;color:var(--textSecondary);padding-bottom:4px}.grid div{height:52px;border-radius:14px;background:var(--surface3);text-align:center;font-size:13px;font-weight:700;padding-top:7px}.grid .now{box-shadow:0 0 0 2px var(--accent) inset}
.minis{display:flex;margin-top:14px;text-align:center}.minis>div{flex:1}.minis small{font-size:11px}.minis b{display:block;font-size:13px}
.meter{height:10px;border-radius:9px;background:#ffffff1f;margin-top:12px;overflow:hidden}.meter i{display:block;height:100%;border-radius:9px;background:var(--chartOnHero)}.ib{font-size:15px;color:var(--heroText);margin-left:4px;display:inline}
.trio{display:grid;grid-template-columns:repeat(3,1fr);gap:8px}.trio>div{background:var(--surface);border:1px solid var(--border);border-radius:18px;padding:10px 4px;text-align:center}.trio b{display:block;font-size:15px}.trio small{font-size:11px}
.two{display:flex;gap:10px;margin-top:14px}.two>div{flex:1;display:flex;gap:10px;align-items:center;background:var(--surface2);border-radius:18px;padding:10px 12px}.ico{width:30px;height:30px;border-radius:11px;display:flex;align-items:center;justify-content:center;flex:none}.ico.in{background:var(--incomeSubtle);color:var(--income)}.ico.net{background:var(--accentSubtle);color:var(--accentHover)}.two b{display:block}
.foot{margin-top:12px;font-size:12px;color:var(--textSecondary);text-align:center;font-weight:600}
.line{display:flex;justify-content:space-between;margin-top:10px;padding-top:10px;border-top:1px solid #ffffff1f;font-size:12.5px;font-weight:600;color:var(--heroTextSecondary)}
.tiles6{display:grid;grid-template-columns:repeat(3,1fr);gap:8px}.tl{background:var(--surface);border:1px solid var(--border);border-radius:20px;padding:11px 12px}.tl small{font-size:11px}.tl b{display:block;font-size:15px;margin-top:2px}.tl.lead{grid-column:1/-1;background:radial-gradient(100% 120% at 100% 0%,var(--heroGlow),transparent 60%),var(--heroStart);color:var(--heroText);padding:16px 18px}.tl.lead small{color:var(--heroTextSecondary);font-size:13px}.tl.lead b{font-size:32px;letter-spacing:-1px}
.hchips{display:flex;flex-wrap:wrap;gap:7px;margin-top:12px}.hchips span{display:flex;align-items:center;gap:5px;height:30px;padding:0 11px;border-radius:99px;background:#ffffff17;font-size:12.5px;font-weight:600}.hchips .g1{color:var(--heroIncome)}
`;

U.render([
  ["172-calendar-card", "Calendar: the main card only (1 to 3)", [["Today", screen(today)], ["1. Spend bar", screen(bar)], ["2. White card", screen(white)], ["3. Slim strip", screen(slim)]]],
  ["173-calendar-card-more", "Calendar: the main card only (4 to 6)", [["Today", screen(today)], ["4. Tiles", screen(tiles)], ["5. Ring", screen(ring)], ["6. Chips", screen(chips)]]],
], path.join(__dirname, "images", "calendar"), CSS);
