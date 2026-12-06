// Screens for the next work (docs/NEXT_WORK.md): Google Drive backup (daily, weekly, monthly), the 30-day deletion hold,
// and the emails. Images only; nothing is built. Run from the repository root:
//   node docs/design/porcelain/screens-backup-delete-mail.js
// "Today" is Sunday 6 December 2026, so a deletion asked for today is final on 5 January 2027.
const path = require("path");
const U = require("./lib");
const { ic, tile, button, backHeader, iconBtn, label, autoSheet, progress } = U;

const sw = (on) => `<span class="switch ${on ? "on" : ""}"><i></i></span>`;
const group = (rows) => `<div class="card list">${rows.join("")}</div>`;
const row = (icon, sw_, title, sub, right = ic("ChevronRight", 18)) => `<div class="row">${tile(icon, sw_, 42)}<div class="g"><b class="cut">${title}</b><small>${sub}</small></div>${right}</div>`;
const page = (body) => `<div class="pad col">${body}</div>`;
const note = (icon, text, kind = "accent") => `<div class="banner ${kind}">${ic(icon, 20)}<span class="g">${text}</span></div>`;

/* ---------- Backup and restore ---------- */
const fileRows = group([
  row("Download", "blue", "Download a backup file", "Saves one file on this phone"),
  row("Upload", "teal", "Restore from a file", "Replaces all your data"),
  row("FileUp", "violet", "Import from a CSV file", "Add transactions after a preview"),
]);
const danger = `<div class="card" style="background:var(--expenseSubtle);border-color:transparent"><div class="flex" style="align-items:center"><div class="g"><b style="color:var(--expense)">Clear all data</b><small style="color:var(--expense)">Starts again from nothing. Back up first.</small></div><span style="display:flex;align-items:center;justify-content:center;width:40px;height:40px;color:var(--expense)">${ic("Trash2", 20)}</span></div></div>`;

const homeOff = page(`${backHeader("Backup & restore")}
  <div class="hero"><div class="flex" style="gap:12px">${tile("HardDrive", "blue", 44)}<div><b style="font-size:17px">Back up to Google Drive</b><small>Copies go in your own Drive</small></div></div>
  <p style="margin:14px 0 16px;font-size:14px;line-height:20px;color:var(--heroTextSecondary)">One copy a day, one a week and one a month, kept for you automatically. Spent can only see the files it makes.</p><div class="btn" style="background:#fff;color:#101320">Connect Google Drive</div></div>
  ${label("From a file")}${fileRows}${danger}`);

const kinds = [["CalendarDays", "blue", "Daily", "Closes at 23:59 · keeps 7 days", "Last: today, 00:12", true], ["CalendarRange", "emerald", "Weekly", "Sundays at 23:59 · keeps 8 weeks", "Last: Sunday 29 Nov", true], ["Calendar", "violet", "Monthly", "Last day at 23:59 · keeps 12 months", "Last: 30 Nov", true]];
const homeOn = page(`${backHeader("Backup & restore")}
  <div class="hero"><div class="flex"><div class="g"><small style="font-size:13px">Google Drive</small><div style="font-size:20px;font-weight:700;margin-top:2px">Connected</div><small>reddy•••@gmail.com</small></div><span class="pill" style="background:#ffffff1f;color:#6EE7B7">${ic("Check", 14, 3)} Up to date</span></div>
  <div class="stats"><div><small>Last backup</small><b>Today 00:12</b></div><div><small>Files in Drive</small><b>27</b></div></div></div>
  <div class="btn primary">${ic("RefreshCw", 18)} Back up now</div>
  ${label("Schedule")}${group(kinds.map(([i, s, t, sub, last, on]) => `<div class="row" style="min-height:74px">${tile(i, s, 42)}<div class="g"><b>${t}</b><small>${sub}</small><small style="color:var(--accentHover)">${last}</small></div>${sw(on)}</div>`))}
  ${group([`<div class="row" style="min-height:58px"><div class="g"><b>Only on Wi-Fi</b></div>${sw(false)}</div>`])}
  ${note("ShieldCheck", "Entries after the latest backup stay safe on our servers and come back when you sign in.")}`);

const homeOn2 = page(`${group([row("History", "blue", "Restore from Drive", "Choose a day, week or month"), row("Unplug", "slate", "Turn off Drive backup", "Your files stay in Drive")])}
  ${label("From a file")}${fileRows}${danger}`);

const files = (kind, list) => `${label(kind)}<div class="card list">${list.map(([d, t, size]) => `<div class="row" style="min-height:62px">${tile("FileJson", kind === "Daily" ? "blue" : kind === "Weekly" ? "emerald" : "violet", 40)}<div class="g"><b>${d}</b><small>${t} · ${size}</small></div>${ic("ChevronRight", 18)}</div>`).join("")}</div>`;
const restoreList = page(`${backHeader("Restore from Drive")}<div class="tabs"><span class="on">All</span><span>Daily</span><span>Weekly</span><span>Monthly</span></div>
  ${files("Daily", [["Sat 5 Dec", "up to 23:59", "142 KB"], ["Fri 4 Dec", "up to 23:59", "141 KB"], ["Thu 3 Dec", "up to 23:59", "139 KB"]])}
  ${files("Weekly", [["Week 48", "ended Sun 29 Nov, 23:59", "138 KB"], ["Week 47", "ended Sun 22 Nov, 23:59", "130 KB"]])}
  ${files("Monthly", [["November 2026", "ended 30 Nov, 23:59", "137 KB"]])}`);

const restoreConfirm = restoreList + autoSheet("Replace all current data?", `<div class="card" style="padding:14px">${row("FileJson", "blue", "Daily · Sat 5 Dec", "Everything up to 23:59", "").replace('class="row"', 'class="flex" style="gap:12px"')}</div>
  <p style="font-size:14px;line-height:20px;color:var(--textSecondary)">Everything you have now is replaced by this copy. Anything you entered <b style="font-size:14px;color:var(--textPrimary)">after Saturday 23:59</b> will not be in it.</p>
  <div class="banner warning">${ic("TriangleAlert", 20)}<span class="g">This cannot be undone. Download a backup file first if you want to keep today's entries.</span></div>`, `<div class="btn secondary grow">Cancel</div><div class="btn primary grow">Restore</div>`);

const consent = homeOff + autoSheet("Back up to your Google Drive", `<div class="card list">${["Spent makes a folder called <b style='font-size:14px'>Spent</b> in your Drive", "It can see only the files it makes, nothing else in Drive", "Copies are the same backup file you can download today", "Turn it off any time; your files stay in Drive"].map((t) => `<div class="row" style="min-height:52px">${ic("Check", 18, 2.6)}<div class="g" style="font-size:14px;line-height:19px">${t}</div></div>`).join("")}</div>`, `<div class="btn primary grow">Continue to Google</div>`);

const driveFull = page(`${backHeader("Backup & restore")}${note("TriangleAlert", "Your Google Drive is full, so the last 2 backups were not saved. Free some space in Drive, then tap Back up now.", "warning")}
  <div class="hero"><div class="flex"><div class="g"><small style="font-size:13px">Google Drive</small><div style="font-size:20px;font-weight:700;margin-top:2px">Connected</div></div><span class="pill" style="background:#ffffff1f;color:#FFB4A1">${ic("TriangleAlert", 14, 2.4)} Not saving</span></div><div class="stats"><div><small>Last saved</small><b>Thu 3 Dec, 00:10</b></div><div><small>Files in Drive</small><b>27</b></div></div></div>
  <div class="btn primary">${ic("RefreshCw", 18)} Back up now</div>${label("Schedule")}${group(kinds.slice(0, 2).map(([i, s, t, sub, , on]) => `<div class="row" style="min-height:62px">${tile(i, s, 42)}<div class="g"><b>${t}</b><small>${sub}</small></div>${sw(on)}</div>`))}`);
const accessGone = page(`${backHeader("Backup & restore")}${note("CircleAlert", "Spent can't reach your Google Drive any more. You may have removed its access. Connect again to carry on. Your old files are still in Drive.", "expense")}
  <div class="card" style="padding:18px"><div class="flex" style="gap:12px">${tile("HardDrive", "slate", 44)}<div class="g"><b>Google Drive</b><small>Disconnected since Fri 4 Dec</small></div></div><div class="btn primary" style="margin-top:16px">Connect again</div></div>${label("From a file")}${fileRows}`);
const running = page(`${backHeader("Backup & restore")}
  <div class="hero"><small style="font-size:13px">Google Drive</small><div style="font-size:20px;font-weight:700;margin:2px 0 16px">Backing up…</div>${progress(62, "accent").replace("var(--surface2)", "#ffffff22")}<small style="display:block;margin-top:10px">Saving today's daily copy</small></div>
  ${label("Schedule")}${group(kinds.map(([i, s, t, sub, , on]) => `<div class="row" style="min-height:62px">${tile(i, s, 42)}<div class="g"><b>${t}</b><small>${sub}</small></div>${sw(on)}</div>`))}`);

/* ---------- Deleting an account: 30 days ---------- */
const settingsBehind = page(`${backHeader("Profile")}<div class="card list">${row("UserRound", "blue", "Name", "Alex Morgan", "")}${row("Mail", "violet", "Email", "alex@example.com", "")}</div>${danger.replace("Clear all data", "Delete account")}`);
const deleteSheet = settingsBehind + autoSheet("Delete account?", `<div class="card list">${[["EyeOff", "It is hidden and signed out everywhere at once"], ["Clock", "We keep it for <b style='font-size:14px'>30 days</b>, until <b style='font-size:14px'>5 January 2027</b>, then delete it for good"], ["Undo2", "Sign in before then and tap Restore to get everything back"], ["HardDrive", "Your Drive backups and downloaded files stay yours"]].map(([i, t]) => `<div class="row" style="min-height:54px;align-items:flex-start;padding-top:12px">${ic(i, 20)}<div class="g" style="font-size:14px;line-height:19px">${t}</div></div>`).join("")}</div>
  <div><div class="flabel">Type your email to confirm</div><div class="field"><em>alex@example.com</em></div></div>`, `<div class="btn danger grow">Delete in 30 days</div><div class="btn secondary grow">Cancel</div>`);
const deleteNow = deleteSheet.replace(`<div class="btn danger grow">Delete in 30 days</div><div class="btn secondary grow">Cancel</div>`, `<div style="width:100%;display:flex;flex-direction:column;gap:10px"><div class="btn danger" style="width:100%">Delete in 30 days</div><div class="btn secondary" style="width:100%;color:var(--expense)">Delete now, for good</div></div>`);
const deleteNowConfirm = settingsBehind + `<div class="scrim"></div><div class="modal"><h3>Delete everything now?</h3><p>All your accounts, transactions and settings are removed straight away. There is no 30 days and no restore.</p><div class="field" style="margin-top:16px"><em>Type your email</em></div><div class="flex"><div class="btn secondary">Cancel</div><div class="btn danger">Delete now</div></div></div>`;
const pending = `<div class="pad col" style="padding-top:60px"><div class="empty" style="padding-top:30px"><span style="background:var(--warningSubtle);color:var(--warning)">${ic("Clock", 38, 1.7)}</span><h3>Your account is scheduled for deletion</h3><p>It will be deleted for good on <b style="font-size:14px;color:var(--textPrimary)">5 January 2027</b>, in 30 days. Until then you can bring it back, exactly as you left it.</p></div>
  <div class="btn primary">${ic("Undo2", 18)} Restore my account</div><div class="btn secondary" style="color:var(--expense)">Delete now, for good</div><div class="btn secondary">Sign out</div></div>`;
const blocked = `<div class="pad col" style="padding-top:60px"><div class="logo" style="text-align:center;font-size:36px">Spent<i>.</i></div><h2 style="text-align:center;margin-top:8px">Create account</h2>
  <div class="field"><em>alex@example.com</em></div>${note("CircleAlert", "This email has an account waiting to be deleted on 5 January 2027. Restore it instead of starting again.", "warning")}<div class="btn primary">Restore that account</div><div class="btn secondary">Use another email</div></div>`;
const restoredToast = page(`${backHeader("Home")}<div class="hero"><small style="font-size:13px">Total Balance</small><div class="big">₹2,11,610.00</div></div>`) + `<div class="toast" style="position:absolute;left:20px;right:20px;bottom:110px;background:var(--textPrimary);color:var(--bg);border-radius:20px;padding:16px 18px;font-weight:600;z-index:9;display:flex;gap:10px;align-items:center">${ic("Check", 20, 2.6)} Welcome back. Your account is restored.</div>`;

/* ---------- Emails (what arrives in the inbox) ---------- */
const mail = (subject, title, body, btn, foot) => `<div class="mailbar"><span>${ic("ChevronLeft", 22)}</span><small>${subject}</small></div><div class="mail"><div class="mlogo">Spent<i>.</i></div><h4>${title}</h4>${body.map((p) => `<p>${p}</p>`).join("")}${btn ? `<div class="mbtn">${btn}</div>` : ""}<p class="mfoot">${foot}</p></div>`;
const FOOT = "Spent. · spentonline.in · help@spentonline.in";
const mails = {
  pw: mail("Your password was changed", "Your Spent password was changed", ["Hi Alex, the password for your Spent account was changed on 6 December 2026.", "If that was you, there is nothing to do. If it was not, reset your password now and tell us."], "Reset password", FOOT),
  changed: mail("Your email was changed", "Your Spent email was changed", ["Hi Alex, the email on your Spent account was changed to <b>n•••@example.com</b> on 6 December 2026.", "If you did not do this, contact us straight away and we will help you get back in."], "Contact support", FOOT),
  req: mail("We'll delete your account on 5 January", "We'll delete your account on 5 January 2027", ["Hi Alex, you asked to delete your Spent account. It is hidden and signed out now. After <b>30 days</b>, on <b>5 January 2027</b>, everything is deleted for good.", "Changed your mind? Sign in before then and tap Restore. Your Google Drive backups and any files you downloaded stay yours."], "Restore my account", FOOT),
  week: mail("Your account is deleted in 7 days", "Your account will be deleted in 7 days", ["Hi Alex, on <b>5 January 2027</b> your Spent account and everything in it will be deleted for good.", "If you still want it, sign in and tap Restore before then. After that it cannot be brought back."], "Restore my account", FOOT),
  back: mail("Your account is back", "Your account is back", ["Hi Alex, your Spent account is restored, with everything as you left it. You can sign in as usual."], "Open Spent", FOOT),
  gone: mail("Your Spent account is deleted", "Your Spent account is deleted", ["Hi Alex, as you asked, we have deleted your Spent account and all the data in it from our servers.", "Backups you downloaded and copies in your Google Drive are not touched; they are yours. Thank you for using Spent."], "", FOOT),
  data: mail("Your data was restored from a backup", "Your data was restored from a backup", ["Hi Alex, on 6 December 2026 the data in your Spent account was replaced with a backup from <b>5 December 2026</b>.", "If that was you, nothing to do. If not, reset your password now."], "Reset password", FOOT),
  clear: mail("All your data was cleared", "All your data was cleared", ["Hi Alex, on 6 December 2026 all the data in your Spent account was cleared. Your account is still open.", "If you did not do this, reset your password now and contact us."], "Reset password", FOOT),
};
const mailScreen = (m) => `<div class="mailwrap">${m}</div>`;

const CSS = `
.mailwrap{position:absolute;inset:44px 0 0;background:var(--surface2);padding:0 0 20px}.mailbar{display:flex;align-items:center;gap:10px;padding:14px 16px;background:var(--surface);border-bottom:1px solid var(--divider)}.mailbar small{font-size:13px;font-weight:600;color:var(--textSecondary)}
.mail{margin:16px;background:var(--surface);border:1px solid var(--border);border-radius:24px;padding:26px 22px}.mlogo{font-size:26px;font-weight:800;letter-spacing:-1px;color:var(--accent);margin-bottom:18px}.mail h4{font-size:22px;line-height:27px;letter-spacing:-.5px;margin-bottom:12px}.mail p{font-size:14.5px;line-height:21px;color:var(--textSecondary);margin-bottom:12px}.mail p b{font-size:inherit;color:var(--textPrimary)}
.mbtn{display:inline-flex;align-items:center;justify-content:center;height:50px;padding:0 26px;border-radius:99px;background:var(--accent);color:var(--textOnAccent);font-weight:700;font-size:15px;margin:8px 0 18px}.mail .mfoot{font-size:12px;color:var(--textMuted);border-top:1px solid var(--divider);padding-top:14px;margin:6px 0 0}
`;

U.render([
  ["191-drive-backup", "Backup and restore, with Google Drive", [["Not connected", homeOff], ["Connected: daily, weekly, monthly", homeOn], ["Connected, lower down", homeOn2], ["Before connecting", consent]]],
  ["192-drive-restore", "Restore from Drive, and when something is wrong", [["Choose a copy", restoreList], ["Confirm the restore", restoreConfirm], ["Drive is full", driveFull], ["Access removed", accessGone]]],
  ["193-delete-account", "Deleting an account: 30 days, or now", [["Delete account", deleteSheet], ["Delete in 30 days or now", deleteNow], ["Delete now: confirm", deleteNowConfirm], ["Signing in while waiting", pending]]],
  ["194-delete-more", "Around deletion", [["Same email again", blocked], ["Restored", restoredToast], ["Backing up", running]]],
  ["195-emails-account", "Emails: account", [["Password changed", mailScreen(mails.pw)], ["Email changed", mailScreen(mails.changed)], ["Data restored", mailScreen(mails.data)], ["Data cleared", mailScreen(mails.clear)]]],
  ["196-emails-deletion", "Emails: deletion", [["Deletion requested", mailScreen(mails.req)], ["7 days left", mailScreen(mails.week)], ["Restored", mailScreen(mails.back)], ["Deleted", mailScreen(mails.gone)]]],
], path.join(__dirname, "images", "next"), CSS);
