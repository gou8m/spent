import { toMajorUnits } from "@/lib/money";
import { WRAPPED_MIN_ENTRIES, type WrappedData } from "@/lib/wrapped";

/**
 * Builds the Wrapped page for one person: plain HTML, with the look in /wrapped-assets/wrapped.css and the motion in
 * /wrapped-assets/wrapped.js. Everything a person typed (names, places, categories, goals) is escaped.
 */
const esc = (s: string) => s.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;").replace(/'/g, "&#39;");
const MONTHS = ["January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December"];
const localeOf = (currency: string) => (currency === "INR" ? "en-IN" : "en-US");

export function moneyText(minor: number, currency: string): string {
  return new Intl.NumberFormat(localeOf(currency), { style: "currency", currency, maximumFractionDigits: 0, minimumFractionDigits: 0 }).format(toMajorUnits(minor, currency));
}
/** A short figure for tight spots: ₹8.4L, ₹1.2Cr, $12K. */
export function moneyShort(minor: number, currency: string): string {
  const major = toMajorUnits(minor, currency);
  const symbol = new Intl.NumberFormat(localeOf(currency), { style: "currency", currency, maximumFractionDigits: 0 }).formatToParts(0).find((p) => p.type === "currency")?.value ?? "";
  const one = (n: number) => String(Math.round(n * 10) / 10);
  if (currency === "INR") {
    if (major >= 1e7) return `${symbol}${one(major / 1e7)}Cr`;
    if (major >= 1e5) return `${symbol}${one(major / 1e5)}L`;
  } else if (major >= 1e6) return `${symbol}${one(major / 1e6)}M`;
  if (major >= 1e4) return `${symbol}${one(major / 1e3)}K`;
  return moneyText(minor, currency);
}

const plural = (n: number, word: string) => `${n} ${word}${n === 1 ? "" : "s"}`;
const num = (n: number) => n.toLocaleString("en-IN");
const money = (minor: number, c: string) => `<span class="money">${esc(moneyText(minor, c))}</span>`;

const SVG = {
  compass: '<svg width="52" height="52" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><path d="m16.24 7.76-2.12 6.36-6.36 2.12 2.12-6.36z"/></svg>',
  share: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"><path d="M4 12v8a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-8M16 6l-4-4-4 4M12 2v13"/></svg>',
};

const scene = (id: string, ms: number, inner: string, mid = false) => `<section class="scene${mid ? " mid" : ""}" id="${id}" data-ms="${ms}">${inner}</section>`;

function intro(d: WrappedData) {
  return scene("s0", 0, `
    <div class="year" aria-hidden="true"><span>${d.year}${d.year}</span><span>${d.year}</span><span>${d.year}${d.year}</span></div>
    <div class="grow"></div><div class="bigdot"></div>
    <h1 class="up" style="--d:1.4s;margin-top:26px">${esc(d.firstName)}, your year<br>is wrapped.</h1>
    <p class="sub up" style="--d:1.65s;margin-top:14px">A year of money, written down by you.</p>
    <p class="sub fade" style="--d:2.6s;margin-top:24px;font-size:13px">Tap to begin · sound on</p>`, true);
}

function streak(d: WrappedData) {
  return scene("s1", 6500, `
    <div class="kicker up">You showed up</div>
    <div class="big up" style="--d:.15s;margin-top:18px;color:#5fe3b0" data-count="${d.entries}">0</div>
    <h2 class="up" style="--d:.3s">${d.entries === 1 ? "entry" : "entries"}, on ${plural(d.activeDays, "day")} of the year.</h2>
    <div class="heat" id="heat"></div>
    <div class="legend"><span>JAN</span><span>APR</span><span>JUL</span><span>OCT</span><span>DEC</span></div>
    <div class="grow"></div>
    ${d.streak.days >= 3 ? `<div class="glass up" style="--d:2.2s;padding:16px 18px;font-size:15px;font-weight:600;line-height:1.45">Your longest streak: <b style="color:#5fe3b0">${d.streak.days} days in a row</b>, from ${esc(d.streak.from ?? "")}.</div>` : ""}`);
}

function total(d: WrappedData) {
  const text = moneyText(d.spent, d.currency);
  const size = text.length > 12 ? 44 : text.length > 9 ? 54 : 62;
  return scene("s2", 6000, `
    <div class="rain" id="rain"></div><div class="grow"></div>
    <div class="kicker up">All year, you spent</div>
    <div class="total pop money" style="--d:.3s;margin-top:16px;font-size:${size}px" data-count="${Math.round(toMajorUnits(d.spent, d.currency))}" data-money="1">0</div>
    <p class="sub up" style="--d:1.9s;margin-top:14px">That is about <b>${money(d.perDay, d.currency)}</b> a day.</p>
    <div class="grow"></div>
    ${d.income > 0 ? `<div class="glass up" style="--d:2.4s;padding:18px 20px;width:100%;display:flex;justify-content:space-around">
      <div><div style="font-size:12px;opacity:.65;font-weight:600">Money in</div><div class="money" style="font-size:21px;font-weight:800;margin-top:4px">${esc(moneyShort(d.income, d.currency))}</div></div>
      <div style="width:1px;background:#ffffff2a"></div>
      <div><div style="font-size:12px;opacity:.65;font-weight:600">You kept</div><div style="font-size:21px;font-weight:800;margin-top:4px;color:#7fe7b6">${d.keptPercent ?? 0}%</div></div>
    </div>` : ""}`, true);
}

function categories(d: WrappedData) {
  const [a, b] = d.categories;
  const verdict = !b || a.percent >= b.percent * 1.5 ? "By a lot." : "Only just.";
  const dots = ["#ff9f68", "#6ee7b7", "#8fa8ff"];
  return scene("s3", 6500, `
    <div class="kicker up">Where it went</div>
    <h2 class="up" style="--d:.15s;margin-top:12px">${esc(a.name)} won.<br>${verdict}</h2>
    <div class="bubbles" id="bubbles"></div><div class="grow"></div>
    <div class="rank">${d.categories.slice(0, 3).map((c, i) => `<div class="glass up" style="--d:${1.5 + i * 0.15}s"><em style="background:${dots[i]}">${i + 1}</em><i class="nm">${esc(c.name)}</i><span class="money">${esc(moneyText(c.amount, d.currency))}</span></div>`).join("")}</div>`);
}

function favourite(d: WrappedData) {
  const p = d.place!;
  return scene("s4", 6500, `
    <div class="kicker up">Your favourite place</div>
    <h2 class="up" style="--d:.15s;margin-top:12px">You kept going back.</h2>
    <div class="receipt">
      <h3>${esc(p.name.toUpperCase().slice(0, 28))}</h3>
      <div style="text-align:center;font-size:12px;opacity:.6;font-weight:600;margin:4px 0 12px">YOUR ${d.year} TAB</div>
      <div class="line"><span>Visits</span><span data-count="${p.visits}">0</span></div>
      <div class="line"><span>Spent there</span>${money(p.spent, d.currency)}</div>
      <div class="line"><span>Usual day</span><span>${p.weekday}</span></div>
      <div class="line"><span>Biggest visit</span>${money(p.biggest, d.currency)}</div>
      <div class="stamps" id="stamps"></div>
    </div>
    <div class="grow"></div>
    <p class="sub up" style="--d:3s;text-align:center;font-weight:600">That is about ${plural(p.perMonth, "visit")} a month.</p>`);
}

function month(d: WrappedData) {
  const m = d.topMonth!;
  const line = m.index === 9 || m.index === 10 ? "Festival season came for your wallet." : m.index === 11 ? "The year ended big." : "No other month came close.";
  return scene("s5", 6000, `
    <div id="lamps"></div>
    <div class="kicker up" style="color:#ffd66b">Your biggest month</div>
    <h1 class="up" style="--d:.15s;margin-top:12px">${MONTHS[m.index]}.</h1>
    <p class="sub up" style="--d:.3s;margin-top:10px">${m.abovePercent !== null && m.abovePercent < 10 ? "A close call this year." : line}</p>
    <div class="months" id="months"></div><div class="grow"></div>
    <div class="glass up" style="--d:1.9s;padding:18px 20px;display:flex;justify-content:space-between;align-items:center;gap:12px">
      <div><div style="font-size:12px;opacity:.65;font-weight:600">Spent in ${MONTHS[m.index]}</div><div class="money" style="font-size:26px;font-weight:800;letter-spacing:-1px;margin-top:4px">${esc(moneyText(m.amount, d.currency))}</div></div>
      ${m.abovePercent !== null && m.abovePercent >= 5 ? `<div style="text-align:right;font-weight:800;color:#ffd66b;font-size:20px">+${m.abovePercent}%<div style="font-size:11px;font-weight:600;color:#fff;opacity:.65">on a usual month</div></div>` : ""}
    </div>`);
}

function quiet(d: WrappedData) {
  return scene("s6", 6000, `
    <div id="stars"></div>
    <svg class="hills" viewBox="0 0 390 170" preserveAspectRatio="none" aria-hidden="true"><path d="M0 90 Q70 30 150 80 T300 66 T390 76 V170 H0Z" fill="#151e55"/><path d="M0 132 Q90 80 190 124 T390 112 V170 H0Z" fill="#0b1138"/></svg>
    <div class="kicker up">And some days were quiet</div>
    <div class="moon"></div>
    <div class="big up" style="--d:1s;margin-top:40px" data-count="${d.noSpend.days}">0</div>
    <h2 class="up" style="--d:1.15s">${d.noSpend.days === 1 ? "day" : "days"} you spent<br>nothing at all.</h2>
    ${d.noSpend.weekday ? `<p class="sub up" style="--d:1.5s;margin-top:14px">Most of them were ${d.noSpend.weekday}s.</p>` : ""}`, true);
}

function goals(d: WrappedData) {
  const g = d.goals!;
  const colours = ["#6ee7b7", "#8fa8ff", "#ffd66b"];
  const rings = g.list.map((item, i) => {
    const r = 116 - i * 24, c = Math.round(2 * Math.PI * r * 10) / 10, o = Math.round(c * (1 - item.percent / 100) * 10) / 10;
    return `<g stroke="${colours[i]}"><circle class="bg" cx="130" cy="130" r="${r}"/><circle class="fg" cx="130" cy="130" r="${r}" style="--c:${c};--o:${o};--d:${0.5 + i * 0.25}s" stroke-dasharray="${c}" stroke-dashoffset="${o}"/></g>`;
  }).join("");
  const title = g.done > 0 ? `You finished<br>${g.done} of ${plural(g.total, "goal")}.` : `You started<br>${plural(g.total, "goal")}.`;
  return scene("s7", 6500, `
    <div class="kicker up" style="text-align:center;color:#7fe7b6">What you built</div>
    <h2 class="up" style="--d:.15s;margin-top:12px;text-align:center">${title}</h2>
    <div class="rings"><svg viewBox="0 0 260 260" aria-hidden="true">${rings}</svg>
      <div class="core pop money" style="--d:1.8s;font-size:28px">${esc(moneyShort(g.saved, d.currency))}<small>set aside</small></div></div>
    <div class="grow"></div>
    <div class="rank">${g.list.map((item, i) => `<div class="glass goal up" style="--d:${1.9 + i * 0.15}s"><i style="background:${colours[i]}"></i><b class="nm">${esc(item.name)}</b><span>${item.completed ? "Done" : `${item.percent}% there`}</span></div>`).join("")}</div>`);
}

function personality(d: WrappedData) {
  const [first, ...rest] = d.personality.title.split(" ").reverse();
  return scene("s8", 7500, `
    <div class="aurora"></div>
    <div class="kicker up" style="position:relative">Your money personality</div>
    <h2 class="up" style="--d:.2s;position:relative;margin-top:12px">This year, you were…</h2>
    <div class="flip"><div class="card3">
      <div class="face front"><b>?</b></div>
      <div class="face back"><div class="emblem">${SVG.compass}</div><h3>${esc(rest.reverse().join(" "))}<br>${esc(first)}</h3><p>${esc(d.personality.line)}</p>
        <div class="traits">${d.personality.traits.map((t) => `<span>${esc(t)}</span>`).join("")}</div></div>
    </div></div>
    <div class="grow"></div>
    <p class="sub up" style="--d:2.7s;position:relative;font-size:14px">Worked out from your own entries, and shown only to you.</p>`, true);
}

const CREDIT = '<p class="credit">Music: “Life of Riley” by Kevin MacLeod (incompetech.com) · CC&nbsp;BY&nbsp;4.0</p>';

/** For someone without a Wrapped this is the last screen, so it carries the music credit and a fresh-start wish. */
function newYear(d: WrappedData) {
  const next = String(d.year + 1);
  const cols = String(d.year).split("").map((digit, i) => (digit === next[i] ? `<div class="col"><span>${digit}</span></div>` : `<div class="col turn"><span>${digit}</span><span>${next[i]}</span></div>`)).join("");
  return scene("ny", 8500, `
    <div class="grow"></div>
    <div class="roll" aria-label="${next}">${cols}</div>
    <div class="hny up" style="--d:2.2s;margin-top:30px">Happy<em>New Year,</em>${esc(d.firstName)}.</div>
    <p class="sub up" style="--d:2.6s;margin-top:18px;font-size:18px">${d.eligible ? "Here is to a year<br>well spent." : "New year, fresh start.<br>Begin it with Spent."}</p>
    <div class="grow"></div>
    <div class="glass wish up" style="--d:3.1s"><i></i>From all of us at Spent.</div>
    ${d.eligible ? "" : CREDIT}`, true);
}

function share(d: WrappedData) {
  const stats = posterStats(d);
  return scene("s9", 0, `
    <h2 class="up" style="text-align:center">That was your ${d.year}.</h2>
    <div class="poster pop" style="--d:.3s">
      <div class="ph">Spent.<small>${esc(d.firstName)} · ${d.year}</small></div>
      <h3>${esc(d.personality.title)}</h3>
      <div class="stats">${stats.map((s) => `<div><small>${s.label}</small><b${s.money ? ' class="money"' : ""}>${esc(s.value)}</b></div>`).join("")}</div>
    </div>
    <div class="actions">
      <div class="glass hide-row up" style="--d:.8s" id="hide" role="switch" aria-checked="false" tabindex="0"><span>Hide amounts before sharing</span><span class="sw"></span></div>
      <button class="btn white up" style="--d:.95s" id="share" type="button">${SVG.share} Share my year</button>
      <button class="btn clear up" style="--d:1.1s" id="replay" type="button">Watch again</button>
      ${CREDIT}
    </div>`);
}

function posterStats(d: WrappedData): { label: string; value: string; money?: boolean }[] {
  const all: ({ label: string; value: string; money?: boolean } | null)[] = [
    { label: "Entries", value: num(d.entries) },
    d.streak.days >= 2 ? { label: "Longest streak", value: `${d.streak.days} days` } : null,
    d.spent > 0 ? { label: "Spent", value: moneyShort(d.spent, d.currency), money: true } : null,
    d.keptPercent !== null ? { label: "Kept", value: `${d.keptPercent}%` } : null,
    d.categories[0] ? { label: "Top category", value: d.categories[0].name.slice(0, 16) } : null,
    d.place ? { label: "Favourite place", value: d.place.name.slice(0, 16) } : null,
    { label: "Quiet days", value: String(d.noSpend.days) },
    { label: "Days written", value: String(d.activeDays) },
  ];
  return all.filter((s): s is { label: string; value: string; money?: boolean } => !!s).slice(0, 6);
}

/** Under 10 entries there is no story to tell yet: say so kindly, and point at the new year. */
function notEnough(d: WrappedData) {
  const have = d.entries === 0 ? "You have none yet." : `You have ${d.entries}.`;
  return scene("short", 0, `
    <div id="stars"></div><div class="grow"></div>
    <div class="count pop" style="--d:.2s"><b>${d.entries}</b><span>of ${WRAPPED_MIN_ENTRIES}</span></div>
    <h1 class="up" style="--d:.5s;margin-top:34px;font-size:32px">Not enough entries<br>for your Wrapped.</h1>
    <p class="sub up" style="--d:.75s;margin-top:14px">${esc(d.firstName)}, it takes ${WRAPPED_MIN_ENTRIES} entries to tell your year. ${have}</p>
    <div class="glass up" style="--d:1.1s;margin-top:28px;padding:16px 20px;font-size:15px;font-weight:600;line-height:1.5">No worries. A new year is here,<br>so start new with Spent.</div>
    <div class="grow"></div>
    <p class="sub fade" style="--d:1.9s;font-size:13px">Tap to continue · sound on</p>`, true);
}

function shell(title: string, body: string, data: unknown) {
  return `<!doctype html>
<html lang="en"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover">
<meta name="robots" content="noindex,nofollow"><meta name="referrer" content="no-referrer"><meta name="theme-color" content="#05060a">
<title>${esc(title)}</title><link rel="stylesheet" href="/wrapped-assets/wrapped.css">
</head><body>
${body}
<script type="application/json" id="data">${JSON.stringify(data).replace(/</g, "\\u003c")}</script>
<script src="/wrapped-assets/wrapped.js"></script>
</body></html>`;
}

export function renderWrapped(d: WrappedData): string {
  const scenes = d.eligible
    ? [
        intro(d), streak(d),
        d.spent > 0 ? total(d) : "",
        d.categories.length >= 2 ? categories(d) : "",
        d.place ? favourite(d) : "",
        d.topMonth ? month(d) : "",
        d.noSpend.days >= 3 ? quiet(d) : "",
        d.goals ? goals(d) : "",
        personality(d), newYear(d), share(d),
      ]
    : [notEnough(d), newYear(d)];
  const bigMonth = Math.max(1, ...d.months);
  const data = {
    currency: d.currency,
    locale: localeOf(d.currency),
    symbol: moneyText(0, d.currency).replace(/[\d.,\s]/g, "") || d.currency,
    heat: d.heat,
    bubbles: d.categories.map((c) => ({ name: c.name.slice(0, 14), percent: c.percent })),
    stamps: d.place ? Math.min(12, d.place.visits) : 0,
    months: d.months.map((m) => Math.max(4, Math.round((m / bigMonth) * 100))),
    topMonth: d.topMonth?.index ?? -1,
    poster: { name: d.firstName, year: d.year, title: d.personality.title, stats: posterStats(d) },
  };
  return shell(`Spent Wrapped ${d.year}`, `<div id="stage" aria-roledescription="story">
  <div id="bars"></div>
  <div id="head"><span class="brand">Spent.<small>Wrapped ${d.year}</small></span><span class="tools"><button id="sound" aria-label="Sound" type="button"></button><button id="pause" aria-label="Pause" type="button"></button></span></div>
  ${scenes.filter(Boolean).join("\n")}
  <canvas id="confetti" width="390" height="844"></canvas>
</div>
<div id="hint">Tap right for next, left for back · hold to pause · arrow keys work too</div>`, data);
}

/** Shown when the link is old, wrong, or opened before 30 December. */
export function renderWrappedNotice(title: string, text: string): string {
  return `<!doctype html><html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><meta name="robots" content="noindex,nofollow"><title>Spent Wrapped</title><link rel="stylesheet" href="/wrapped-assets/wrapped.css"></head>
<body class="notice"><div><p class="logo">Spent.</p><h1>${esc(title)}</h1><p>${esc(text)}</p><a href="/">Go to spentonline.in</a></div></body></html>`;
}
