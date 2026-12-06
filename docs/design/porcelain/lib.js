// Shared drawing helpers for the screen boards. All colours come from tokens.json.
const fs = require("fs"), path = require("path"), os = require("os");
const { execFileSync } = require("child_process"), { pathToFileURL } = require("url");
const React = require("react"), { renderToStaticMarkup } = require("react-dom/server"), L = require("lucide-react");
const T = require("./tokens.json");
const CHROME = process.env.CHROME || "C:/Program Files/Google/Chrome/Application/chrome.exe";

const ic = (n, s = 20, w = 1.8) => { if (!L[n]) throw new Error("no icon " + n); return renderToStaticMarkup(React.createElement(L[n], { size: s, strokeWidth: w })); };
const tile = (icon, sw, s = 44) => `<span class="tile" style="width:${s}px;height:${s}px;color:var(--sw-${sw}-fg);background:var(--sw-${sw}-bg)">${ic(icon, Math.round(s * 0.48))}</span>`;

/** Indian grouping, as the app prints it. */
function money(v, decimals = 2, signed = false) {
  const [int, frac] = Math.abs(v).toFixed(decimals).split(".");
  const head = int.length > 3 ? int.slice(0, -3).replace(/\B(?=(\d{2})+(?!\d))/g, ",") + "," + int.slice(-3) : int;
  return (v < 0 ? "-" : signed ? "+" : "") + "₹" + head + (frac ? "." + frac : "");
}

/* ---------- shared pieces ---------- */
const statusBar = `<div class="status"><span>9:41</span><i class="cam"></i><span>${ic("Wifi", 15, 2.4)}${ic("SignalHigh", 16, 2.4)}${ic("BatteryFull", 18, 2)}</span></div>`;
const iconBtn = (i, filled) => `<span class="icon ${filled ? "filled" : ""}">${ic(i, 21, filled ? 2.4 : 1.9)}</span>`;
const backHeader = (title, actions = "") => `<div class="head">${iconBtn("ChevronLeft")}<h2>${title}</h2>${actions}</div>`;
const nav = (on) => `<nav>${[["House", "Home"], ["ArrowUpDown", "Transactions"], ["CreditCard", "Accounts"], ["SlidersHorizontal", "Settings"]].map(([i, n]) => `<a class="${n === on ? "on" : ""}">${ic(i, 21)}<span>${n}</span></a>`).join("")}</nav>`;
const fab = (home) => `<div class="fab ${home ? "lg" : ""}">${ic("Plus", home ? 26 : 24, 2.5)}</div>`;
const tabs = (items, on) => `<div class="tabs">${items.map((x) => `<span class="${x === on ? "on" : ""}">${x}</span>`).join("")}</div>`;
const label = (t) => `<div class="label">${t}</div>`;
const progress = (pct, kind = "accent") => `<div class="bar"><i style="width:${Math.min(pct, 100)}%;background:var(--${kind})"></i></div>`;
const empty = (icon, title, text, action = "") => `<div class="empty"><span>${ic(icon, 38, 1.7)}</span><h3>${title}</h3><p>${text}</p>${action}</div>`;
const button = (text, kind = "primary", icon = "") => `<div class="btn ${kind}">${icon ? ic(icon, 18) : ""}${text}</div>`;
const sheet = (title, body, foot = "") => `<div class="scrim"></div><div class="sheet auto"><div class="grab"></div><div class="sheethead"><h3>${title}</h3>${iconBtn("X")}</div><div class="sheetbody">${body}</div>${foot ? `<div class="sheetfoot">${foot}</div>` : ""}</div>`;
const autoSheet = (title, body, foot = "") => `<div class="scrim"></div><div class="sheet auto"><div class="grab"></div>${title ? `<div class="sheethead"><h3>${title}</h3>${iconBtn("X")}</div>` : ""}<div class="sheetbody">${body}</div>${foot ? `<div class="sheetfoot">${foot}</div>` : ""}</div>`;

const vars = (mode) => Object.entries(T.colors[mode]).map(([k, v]) => `--${k}:${v}`).join(";") + ";" + Object.entries(T.swatches[mode]).map(([n, [f, b]]) => `--sw-${n}-fg:${f};--sw-${n}-bg:${b}`).join(";");
const R = T.radius;

const CSS = `
*{box-sizing:border-box;margin:0;padding:0}
body{width:1792px;height:1012px;overflow:hidden;padding:36px 56px;background:var(--surface3);color:var(--textPrimary);font-family:'${T.font}',sans-serif;font-variant-numeric:tabular-nums;-webkit-font-smoothing:antialiased}
header{height:44px;margin-bottom:28px;display:flex;align-items:baseline;gap:18px;white-space:nowrap}header h1{font-size:26px;font-weight:700;letter-spacing:-.5px}header p{font-size:15px;color:var(--textSecondary)}
.board{display:flex;gap:40px}figcaption{margin-top:20px;text-align:center;font-size:13px;font-weight:600;color:var(--textSecondary)}
.phone{width:390px;height:844px;border-radius:46px;overflow:hidden;position:relative;background:var(--bg);box-shadow:0 0 0 7px #0c0c0e,0 0 0 8.5px #6a6c72,0 34px 60px -26px #000a}
.status{height:44px;display:flex;justify-content:space-between;align-items:center;padding:4px 28px 0;font-size:14px;font-weight:700;position:relative;z-index:3}.status span:last-child{display:flex;gap:6px}.status .cam{position:absolute;left:183px;top:12px;width:24px;height:24px;border-radius:50%;background:#000}
.gesture{position:absolute;left:135px;bottom:6px;width:120px;height:4px;border-radius:4px;background:var(--textPrimary);opacity:.6;z-index:9}
.pad{padding:12px 20px 0}.col{display:flex;flex-direction:column;gap:12px}
h2{font-size:24px;font-weight:700;letter-spacing:-.6px;flex:1;min-width:0}h3{font-size:19px;font-weight:700;letter-spacing:-.3px}
b{font-size:15px;font-weight:600}small{display:block;font-size:12.5px;font-weight:500;color:var(--textMuted);line-height:17px}
.sb{display:flex;justify-content:space-between;align-items:center;gap:10px}.g{flex:1;min-width:0}.flex{display:flex;align-items:center;gap:10px}svg{flex:none}
.cut{white-space:nowrap;overflow:hidden;text-overflow:ellipsis}.pos{color:var(--income)}.neg{color:var(--expense)}.link{color:var(--accent);font-size:13px;font-weight:600}
.icon{width:44px;height:44px;border-radius:50%;background:var(--surface);border:1px solid var(--border);display:flex;align-items:center;justify-content:center;flex:none;position:relative}.icon.filled{background:var(--accent);border:0;color:var(--textOnAccent)}
.dot{position:absolute;right:-5px;top:-5px;min-width:20px;height:20px;border-radius:99px;background:var(--expense);color:var(--surface);border:2px solid var(--bg);font-size:11px;font-weight:700;display:flex;align-items:center;justify-content:center}
.head{display:flex;align-items:center;gap:12px;height:44px}
.logo{font-size:30px;font-weight:800;letter-spacing:-1.2px;flex:1;color:var(--accent)}.logo i{font-style:normal;color:var(--accent)}
.greet{font-size:21px;font-weight:700;letter-spacing:-.5px;margin-top:10px}
.card{background:var(--surface);border:1px solid var(--border);border-radius:${R.card}px;padding:16px;box-shadow:0 14px 26px -22px var(--overlay)}
.list{padding:4px 16px}.row{display:flex;align-items:center;gap:12px;padding:11px 0;min-height:66px}.row+.row{border-top:1px solid var(--divider)}.row .r{text-align:right;flex:none}.row .r b{display:block}
.tile{border-radius:${R.tile}px;display:flex;align-items:center;justify-content:center;flex:none}
.hero{border-radius:${R.hero}px;padding:22px;color:var(--heroText);background:radial-gradient(100% 90% at 100% 0%,var(--heroGlow),transparent 60%),var(--heroStart);box-shadow:0 22px 34px -24px var(--heroStart)}
.hero small{color:var(--heroTextSecondary)}.big{font-size:38px;font-weight:700;letter-spacing:-1.4px;line-height:1.2;white-space:nowrap}
.stats{display:flex;margin-top:14px;padding-top:12px;border-top:1px solid #ffffff1f}.stats>div{flex:1;text-align:center}.stats>div+div{border-left:1px solid #ffffff1f}.stats b{display:block;margin-top:2px}
.banner{display:flex;align-items:center;gap:12px;border-radius:18px;padding:13px 16px;font-size:14px;font-weight:600;line-height:19px}
.banner.accent{background:var(--accentSubtle);color:var(--accentHover)}.banner.warning{background:var(--warningSubtle);color:var(--warning)}.banner.expense{background:var(--expenseSubtle);color:var(--expense)}
.sectitle{display:flex;justify-content:space-between;align-items:flex-end;margin:8px 2px 0}.sectitle h3{font-size:19px}
.label{font-size:12px;font-weight:700;letter-spacing:.5px;color:var(--textSecondary);text-transform:uppercase;margin:6px 4px -4px}
.day{display:flex;justify-content:space-between;font-size:12px;font-weight:700;letter-spacing:.4px;color:var(--textSecondary);padding:4px 6px 0;margin-bottom:-4px}
.bar{height:8px;border-radius:9px;background:var(--surface2);overflow:hidden}.bar i{display:block;height:100%;border-radius:9px}
.legend{display:flex;align-items:center;gap:5px;font-size:12px;color:var(--textSecondary)}.legend i{width:9px;height:9px;border-radius:9px;margin-left:7px}
.goal{width:150px;height:96px;flex:none;padding:14px;display:flex;flex-direction:column;justify-content:space-between}
.dashed{border:2px dashed var(--borderStrong);border-radius:22px;height:64px;display:flex;align-items:center;justify-content:center;gap:8px;color:var(--textSecondary);font-size:14px;font-weight:600}
.check{display:flex;align-items:center;gap:12px;padding:10px 12px;border-radius:18px;background:var(--surface2)}.check.done{background:var(--accentSubtle);color:var(--accentHover)}.check>span{width:28px;height:28px;border-radius:50%;background:var(--surface3);display:flex;align-items:center;justify-content:center;flex:none}.check.done>span{background:var(--accent);color:var(--textOnAccent)}
.skel{background:var(--surface2);border-radius:${R.card}px}
.empty{text-align:center;padding:36px 28px;display:flex;flex-direction:column;align-items:center;gap:13px}.empty>span{width:84px;height:84px;border-radius:26px;background:var(--accentSubtle);color:var(--accentHover);display:flex;align-items:center;justify-content:center}.empty p{font-size:14px;color:var(--textSecondary);line-height:20px}.empty .btn{align-self:stretch}
.mini{padding:14px 8px 4px}.mini>span{width:60px;height:60px;border-radius:20px}
nav{position:absolute;left:16px;right:16px;bottom:16px;height:66px;border-radius:99px;background:var(--nav);border:1px solid var(--border);display:flex;padding:5px;box-shadow:0 16px 30px -16px var(--overlay);z-index:4}nav a{flex:1;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:2px;border-radius:99px;color:var(--textSecondary);font-size:11px;font-weight:600}nav a.on{background:var(--accent);color:var(--textOnAccent)}
.fab{position:absolute;right:24px;bottom:96px;width:56px;height:56px;border-radius:20px;background:var(--accent);color:var(--textOnAccent);display:flex;align-items:center;justify-content:center;box-shadow:0 14px 24px -10px var(--accent);z-index:4}.fab.lg{width:64px;height:64px}
.tabs{display:inline-flex;align-self:flex-start;gap:4px;background:var(--surface2);border-radius:99px;padding:4px}.tabs span{height:36px;display:flex;align-items:center;padding:0 15px;border-radius:99px;font-size:14px;font-weight:600;color:var(--textSecondary)}.tabs .on{background:var(--segmentOn);color:var(--textPrimary);box-shadow:0 4px 12px -6px var(--overlay)}
.search{height:48px;border-radius:99px;background:var(--surface);border:1px solid var(--border);display:flex;align-items:center;gap:10px;padding:0 16px;color:var(--textMuted);font-size:14px;white-space:nowrap}
.btn{height:54px;border-radius:99px;display:flex;align-items:center;justify-content:center;gap:8px;font-weight:600;font-size:15px;white-space:nowrap;padding:0 18px}
.btn.primary{background:var(--accent);color:var(--textOnAccent);box-shadow:0 12px 22px -14px var(--accent)}.btn.secondary{background:var(--sheetCard);border:1px solid var(--borderStrong)}.btn.danger{background:var(--expenseSubtle);color:var(--expense)}
.scrim{position:absolute;inset:0;background:var(--overlay);z-index:6}
.sheet{position:absolute;left:0;right:0;bottom:0;border-radius:${R.sheet}px ${R.sheet}px 0 0;background:var(--sheet);box-shadow:0 -1px 0 var(--borderStrong);z-index:7;display:flex;flex-direction:column}
.sheet.auto{max-height:784px}.sheet.auto .sheetbody{flex:0 1 auto}.grab{width:40px;height:5px;border-radius:9px;background:var(--borderStrong);margin:10px auto 6px;flex:none}
.sheethead{display:flex;justify-content:space-between;align-items:center;padding:4px 24px 0}
.sheetbody{flex:1;min-height:0;overflow:hidden;padding:18px 24px 16px;display:flex;flex-direction:column;gap:16px}.sheetfoot{border-top:1px solid var(--divider);padding:12px 24px 24px;display:flex;gap:12px;align-items:center}.sheetfoot .btn.grow{flex:1}
.sheetbody>*{flex:none}
.sheet .card,.sheet .icon:not(.filled){background:var(--sheetCard)}
.field{height:52px;border-radius:${R.field}px;background:var(--sheetCard);border:2px solid var(--border);display:flex;align-items:center;justify-content:space-between;gap:8px;padding:0 16px;font-size:15px}.field em{font-style:normal;color:var(--textMuted)}.field.focus{border-color:var(--accent)}
.flabel{font-size:12px;font-weight:700;letter-spacing:.5px;color:var(--textSecondary);text-transform:uppercase;margin:0 0 7px 4px}
.chips{display:flex;flex-wrap:wrap;gap:8px}.chip{display:inline-flex;align-items:center;gap:6px;height:40px;padding:0 14px;border-radius:99px;background:var(--sheetCard);border:2px solid var(--border);font-size:14px;font-weight:600;white-space:nowrap}.chip.on{background:var(--accentSubtle);border-color:var(--accent);color:var(--accentHover)}
.seg{display:flex;background:var(--surface2);border-radius:99px;padding:4px}.seg span{flex:1;height:40px;display:flex;align-items:center;justify-content:center;border-radius:99px;font-size:14px;font-weight:600;color:var(--textSecondary)}.seg .on{background:var(--segmentOn);color:var(--textPrimary);box-shadow:0 4px 12px -6px var(--overlay)}
.switch{width:48px;height:28px;border-radius:99px;background:var(--surface3);position:relative;flex:none}.switch i{position:absolute;left:3px;top:3px;width:22px;height:22px;border-radius:50%;background:var(--textSecondary)}.switch.on{background:var(--accent)}.switch.on i{left:23px;background:var(--textOnAccent)}
.picker{background:var(--sheetCard);border-radius:22px;padding:14px;display:flex;flex-direction:column;gap:10px;border:1px solid var(--border)}.picker .flabel{margin:0}
.sw{width:40px;height:40px;border-radius:50%;display:flex;align-items:center;justify-content:center}.sw i{width:15px;height:15px;border-radius:50%}.sw.on{box-shadow:0 0 0 3px var(--accent) inset}
.ipick{width:44px;height:44px;border-radius:15px;background:var(--surface2);color:var(--textSecondary);display:flex;align-items:center;justify-content:center}.ipick.on{box-shadow:0 0 0 2px var(--accent) inset}
.quick{flex:1;height:76px;padding:0;white-space:nowrap;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:6px;color:var(--accent)}.quick b{font-size:13px;color:var(--textPrimary)}
.modal{position:absolute;left:24px;right:24px;top:310px;z-index:8;background:var(--sheet);border:1px solid var(--borderStrong);border-radius:28px;padding:24px}.modal p{font-size:14px;color:var(--textSecondary);line-height:20px;margin-top:8px}.modal .flex{margin-top:18px}.modal .btn{flex:1}.scrim.top{z-index:7;position:absolute}
.noti{display:flex;gap:12px;border-radius:22px;padding:14px;background:var(--surface);border:1px solid var(--border)}.noti.rose{background:var(--expenseSubtle)}.noti.rose b,.noti.rose small{color:var(--expense)}.noti u{width:9px;height:9px;border-radius:9px;background:var(--accent);flex:none;margin-top:5px}.noti.rose u{background:var(--expense)}
.tiles{display:grid;grid-template-columns:repeat(3,1fr);gap:10px}.tiles div{aspect-ratio:1;border-radius:22px;background:var(--sheetCard);border:1px solid var(--border);display:flex;flex-direction:column;align-items:center;justify-content:center;gap:10px;font-size:13px;font-weight:600}.tiles span{width:48px;height:48px;border-radius:16px;background:var(--accentSubtle);color:var(--accentHover);display:flex;align-items:center;justify-content:center}
.pill{height:40px;border-radius:99px;background:var(--accentSubtle);color:var(--accentHover);font-size:13px;font-weight:700;display:flex;align-items:center;padding:0 14px;white-space:nowrap}
`;

/** Draws each board of four screens in light and dark. boards: [slug, subtitle, [[caption, html], ...]] */
function render(boards, outDir, extraCss = "") {
  fs.mkdirSync(outDir, { recursive: true });
  const work = fs.mkdtempSync(path.join(os.tmpdir(), "porcelain-"));
  for (const [slug, subtitle, screens] of boards) for (const mode of ["light", "dark"]) {
    const html = `<!doctype html><meta charset="utf-8"><link href="https://fonts.googleapis.com/css2?family=${T.font}:wght@400;500;600;700;800&display=block" rel="stylesheet"><style>:root{${vars(mode)}}${CSS}${extraCss}</style>
<header><h1>${subtitle}</h1><p>Porcelain, ${mode}. Sample data.</p></header><div class="board">${screens.map(([caption, body]) => `<figure><div class="phone">${statusBar}${body}<div class="gesture"></div></div><figcaption>${caption}</figcaption></figure>`).join("")}</div>`;
    const file = path.join(work, `${slug}-${mode}.html`), png = path.join(outDir, `${slug}-${mode}.png`);
    fs.writeFileSync(file, html);
    execFileSync(CHROME, ["--headless=new", "--disable-gpu", "--hide-scrollbars", "--force-device-scale-factor=2", "--window-size=1792,1012", "--virtual-time-budget=15000", `--screenshot=${png}`, pathToFileURL(file).href], { stdio: "ignore" });
    console.log("wrote", path.relative(process.cwd(), png));
  }
  fs.rmSync(work, { recursive: true, force: true });
}

module.exports = { T, ic, tile, money, iconBtn, backHeader, nav, fab, tabs, label, progress, empty, button, sheet, autoSheet, render };
