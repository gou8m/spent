import { createHash, randomBytes, scrypt as scryptCb, timingSafeEqual } from "node:crypto";
import { SignJWT, jwtVerify } from "jose";
import { prisma } from "@/lib/db";
import { matchStep, newSecret } from "@/lib/totp";

/**
 * The owner's private dashboard at /AdminLogin/<secret>. Defence in depth, so a leaked link or a cracked password alone gets nobody in:
 *  1. the address carries a 256-bit secret (only its hash is stored);
 *  2. a long random password (salted scrypt, only the hash is stored);
 *  3. a 6-digit code from an authenticator app, each code usable once;
 *  4. one session at a time, two hours, tied to the browser it started in, revocable from the server;
 *  5. personal details are masked on screen, and the full list only leaves through an Excel download that asks for a fresh code;
 *  6. every sign-in, failure and download is written to a log shown on the dashboard.
 */
const KEY = "admin_password";
const LINK_KEY = "admin_link";
const TOTP_KEY = "admin_totp";
const TOTP_LAST = "admin_totp_last";
const SID_KEY = "admin_sid";
export const ADMIN_COOKIE = "spent_admin";
const SESSION_HOURS = 2;

const sha = (v: string) => createHash("sha256").update(v).digest("hex");
const scrypt = (pw: string, salt: Buffer, len: number, cost: number) =>
  new Promise<Buffer>((resolve, reject) => scryptCb(pw, salt, len, { N: cost, r: 8, p: 1, maxmem: 128 * 1024 * 1024 }, (e, k) => (e ? reject(e) : resolve(k))));

const get = async (key: string) => (await prisma.appSetting.findUnique({ where: { key } }))?.value ?? null;
const put = (key: string, value: string) => prisma.appSetting.upsert({ where: { key }, create: { key, value }, update: { value } });

function secret() {
  const value = process.env.AUTH_SECRET;
  if (!value) throw new Error("AUTH_SECRET is not set");
  return new TextEncoder().encode(value);
}

/** Whether [key], the last part of the address, is the owner's secret. Constant time. */
export async function isAdminKey(key: string): Promise<boolean> {
  if (!/^[a-f0-9]{64}$/.test(key)) return false;
  const stored = await get(LINK_KEY);
  if (!stored) return false;
  const a = Buffer.from(sha(key), "hex");
  const b = Buffer.from(stored, "hex");
  return a.length === b.length && timingSafeEqual(a, b);
}

export const setAdminKey = (key: string) => put(LINK_KEY, sha(key));

export async function setAdminPassword(password: string) {
  const salt = randomBytes(16);
  await put(KEY, `v2:${salt.toString("hex")}:${(await scrypt(password, salt, 64, 32768)).toString("hex")}`);
}

export async function checkAdminPassword(password: string): Promise<boolean> {
  const stored = await get(KEY);
  if (!stored) return false;
  const parts = stored.split(":");
  const v2 = parts[0] === "v2";
  const [saltHex, hashHex] = v2 ? [parts[1], parts[2]] : [parts[0], parts[1]];
  const expected = Buffer.from(hashHex ?? "", "hex");
  const actual = await scrypt(password, Buffer.from(saltHex ?? "", "hex"), 64, v2 ? 32768 : 16384);
  return expected.length === actual.length && timingSafeEqual(expected, actual);
}

/* ---- the authenticator-app secret ----
 * Kept in the database as it is. It does not depend on a server environment variable, so every deployment reads it the same way.
 * It only helps with the other two factors (link and password), whose hashes sit next to it, so a database breach has far bigger
 * consequences than this secret anyway; the factors protect against a leaked link, a guessed password or a stolen session. */
export async function setAdminTotp(totp: Buffer) {
  await put(TOTP_KEY, `plain:${totp.toString("hex")}`);
  await put(TOTP_LAST, "0");
}

async function totpSecret(): Promise<Buffer | null> {
  const stored = await get(TOTP_KEY);
  if (!stored?.startsWith("plain:")) return null;
  const bytes = Buffer.from(stored.slice(6), "hex");
  return bytes.length === 20 ? bytes : null;
}

/**
 * Checks a 6-digit code. With [burn] (the default) a correct code is used up: the same code, or any older one, never works twice.
 * Sign-in first looks without burning, so a mistyped password does not waste the owner's code.
 */
export async function checkAdminCode(code: string, burn = true): Promise<boolean> {
  const secretBytes = await totpSecret();
  if (!secretBytes) return false;
  const step = matchStep(secretBytes, code.trim());
  if (step === null) return false;
  if (step <= Number((await get(TOTP_LAST)) ?? "0")) return false;
  if (burn) await put(TOTP_LAST, String(step));
  return true;
}

export { newSecret };

/* ---- the session: one at a time, two hours, tied to the browser that signed in ---- */
const agentTag = (agent: string) => sha(agent).slice(0, 16);

export async function signAdminSession(agent: string): Promise<{ token: string; maxAge: number }> {
  const sid = randomBytes(24).toString("hex");
  await put(SID_KEY, sha(sid));
  const token = await new SignJWT({ typ: "admin", sid, ua: agentTag(agent) }).setProtectedHeader({ alg: "HS256" }).setSubject("owner").setIssuedAt().setExpirationTime(`${SESSION_HOURS}h`).sign(secret());
  return { token, maxAge: SESSION_HOURS * 3600 };
}

export async function verifyAdminSession(token: string | undefined, agent: string): Promise<boolean> {
  if (!token) return false;
  try {
    const { payload } = await jwtVerify(token, secret(), { algorithms: ["HS256"] });
    if (payload.typ !== "admin" || payload.sub !== "owner" || payload.ua !== agentTag(agent) || typeof payload.sid !== "string") return false;
    const stored = await get(SID_KEY);
    if (!stored) return false;
    const a = Buffer.from(sha(payload.sid), "hex");
    const b = Buffer.from(stored, "hex");
    return a.length === b.length && timingSafeEqual(a, b);
  } catch {
    return false;
  }
}

/** When this browser's session ends (epoch ms), or null if it is not a valid session. */
export async function adminSessionExpiry(token: string | undefined, agent: string): Promise<number | null> {
  if (!token || !(await verifyAdminSession(token, agent))) return null;
  try {
    const { payload } = await jwtVerify(token, secret(), { algorithms: ["HS256"] });
    return typeof payload.exp === "number" ? payload.exp * 1000 : null;
  } catch {
    return null;
  }
}

/** When each sign-in factor was last changed, for the Security screen. */
export async function adminFactorDates() {
  const rows = await prisma.appSetting.findMany({ where: { key: { in: [KEY, LINK_KEY, TOTP_KEY] } }, select: { key: true, updatedAt: true } });
  const at = (k: string) => rows.find((r) => r.key === k)?.updatedAt ?? null;
  return { password: at(KEY), link: at(LINK_KEY), authenticator: at(TOTP_KEY) };
}

/* ---- replacing the authenticator: the new secret waits until a code from it is entered, so nobody is locked out ---- */
const TOTP_PENDING = "admin_totp_pending";

export async function startAdminTotpReset(): Promise<Buffer> {
  const fresh = newSecret();
  await put(TOTP_PENDING, `plain:${fresh.toString("hex")}:${Date.now()}`);
  return fresh;
}

export async function finishAdminTotpReset(code: string): Promise<boolean> {
  const stored = await get(TOTP_PENDING);
  if (!stored?.startsWith("plain:")) return false;
  const [, hex, at] = stored.split(":");
  if (Date.now() - Number(at) > 10 * 60_000) return false;
  const pending = Buffer.from(hex ?? "", "hex");
  if (pending.length !== 20 || matchStep(pending, code.trim()) === null) return false;
  await setAdminTotp(pending);
  await put(TOTP_LAST, String(Math.floor(Date.now() / 30_000)));
  await prisma.appSetting.deleteMany({ where: { key: TOTP_PENDING } });
  return true;
}

/** Ends every dashboard session, wherever it is open. */
export const revokeAdminSessions = () => prisma.appSetting.deleteMany({ where: { key: SID_KEY } });

/* ---- the log ---- */
export async function audit(event: string, ip: string, agent: string) {
  try {
    await prisma.adminAudit.create({ data: { event, ip: ip.slice(0, 64), agent: agent.slice(0, 160) } });
  } catch (err) {
    console.error("[admin-audit]", err);
  }
}

/* ---- masking, so the screen never shows a whole address or number ---- */
export function maskEmail(email: string): string {
  const [local = "", domain = ""] = email.split("@");
  return `${local.slice(0, 1)}${"•".repeat(Math.max(2, Math.min(6, local.length - 1)))}@${domain}`;
}
export function maskPhone(phone: string | null): string | null {
  if (!phone) return null;
  const digits = phone.replace(/\D/g, "");
  return digits.length < 4 ? "••••" : `•••• ${digits.slice(-2)}`;
}

const DAY = 86_400_000;
type Count = { label: string; count: number };

export interface AdminStats {
  generatedAt: Date;
  totals: { users: number; verified: number; pendingDeletion: number; newToday: number; new7: number; new30: number; active1: number; active7: number; active30: number; pushDevices: number; withBackup: number; sessions: number; withPhone: number; withBirthday: number; entries: number; avgEntries: number };
  retention: { eligible: number; kept: number };
  content: { label: string; value: number }[];
  signups: { day: string; count: number }[];
  cumulative: number[];
  activity: { day: string; count: number }[];
  currencies: Count[];
  ages: Count[];
  themes: Count[];
  devices: Count[];
  accountTypes: Count[];
  entryTypes: Count[];
  prefs: Count[];
  users: { id: string; name: string; email: string; phone: string | null; birthday: Date | null; joined: Date; verified: boolean; currency: string; lastActive: Date | null; transactions: number; accounts: number; hasPush: boolean; lastBackupAt: Date | null; pendingDeletion: boolean; deletionDueAt: Date | null }[];
  emails: { total: number; last30: number; byStatus: { status: string; count: number }[]; byKind: { kind: string; count: number; delivered: number }[]; recent: { kind: string; to: string; status: string; at: Date }[] };
  audit: { event: string; ip: string; agent: string; at: Date }[];
  github: { stars: number; forks: number; openIssues: number; sizeKb: number; releases: { tag: string; published: string; downloads: number; size: number }[]; totalDownloads: number } | null;
}

async function github(): Promise<AdminStats["github"]> {
  try {
    const headers = { Accept: "application/vnd.github+json", "User-Agent": "spent-admin" };
    const [repo, rels] = await Promise.all([
      fetch("https://api.github.com/repos/gou8m/spent", { headers, next: { revalidate: 300 } }).then((r) => r.json()),
      fetch("https://api.github.com/repos/gou8m/spent/releases?per_page=30", { headers, next: { revalidate: 300 } }).then((r) => r.json()),
    ]);
    const releases = (Array.isArray(rels) ? rels : []).map((r: { tag_name: string; published_at: string; assets: { name: string; download_count: number; size: number }[] }) => {
      const apk = r.assets.find((a) => a.name.endsWith(".apk"));
      return { tag: r.tag_name, published: r.published_at, downloads: apk?.download_count ?? 0, size: apk?.size ?? 0 };
    });
    return { stars: repo.stargazers_count ?? 0, forks: repo.forks_count ?? 0, openIssues: repo.open_issues_count ?? 0, sizeKb: repo.size ?? 0, releases, totalDownloads: releases.reduce((s: number, r: { downloads: number }) => s + r.downloads, 0) };
  } catch {
    return null;
  }
}

const tally = (items: string[]): Count[] => {
  const m = new Map<string, number>();
  items.forEach((x) => m.set(x, (m.get(x) ?? 0) + 1));
  return [...m.entries()].map(([label, count]) => ({ label, count })).sort((a, b) => b.count - a.count);
};

/** Every person row for the Excel export: name, email, phone and date of birth, plus when they joined. */
export async function exportRows() {
  return prisma.user.findMany({ orderBy: { createdAt: "desc" }, select: { name: true, email: true, phone: true, dateOfBirth: true, createdAt: true, currency: true, emailVerified: true } });
}

/** Everything the dashboard shows. Counts only: no amounts, notes or transaction contents are ever read. */
export async function adminStats(days = 30): Promise<AdminStats> {
  const span = [7, 30, 90].includes(days) ? days : 30;
  const now = new Date();
  const since = (days: number) => new Date(now.getTime() - days * DAY);
  const startOfDay = new Date(now.getFullYear(), now.getMonth(), now.getDate());
  const istDay = (back: number) => new Date(now.getTime() + 5.5 * 3_600_000 - back * DAY).toISOString().slice(0, 10);

  const [users, txByUser, accByUser, sessions, pushUsers, counts, gh, signupRows, activityRows, mailTotal, mailRecent30, mailByStatus, mailByKind, mailRecent, accTypes, txTypes, devices, auditRows] = await Promise.all([
    prisma.user.findMany({
      orderBy: { createdAt: "desc" },
      take: 1000,
      select: { id: true, name: true, email: true, phone: true, dateOfBirth: true, createdAt: true, emailVerified: true, currency: true, lastBackupAt: true, deletionDueAt: true, themePreference: true, notifyBills: true, notifyBudgets: true, notifyGoals: true, notifySubscriptions: true, notifyHolidays: true, notifyLoans: true },
    }),
    prisma.transaction.groupBy({ by: ["userId"], _count: { _all: true } }),
    prisma.account.groupBy({ by: ["userId"], _count: { _all: true } }),
    prisma.apiSession.groupBy({ by: ["userId"], _max: { lastUsedAt: true }, _count: { _all: true } }),
    prisma.pushDevice.groupBy({ by: ["userId"], _count: { _all: true } }),
    Promise.all([
      prisma.account.count(), prisma.transaction.count(), prisma.budget.count(), prisma.goal.count(), prisma.loan.count(),
      prisma.recurringTransaction.count(), prisma.party.count(), prisma.splitGroup.count(), prisma.category.count(),
    ]),
    github(),
    prisma.$queryRaw<{ day: Date; count: bigint }[]>`
      SELECT date_trunc('day', "createdAt" AT TIME ZONE 'Asia/Kolkata') AS day, count(*)::bigint AS count
      FROM "User" WHERE "createdAt" > now() - make_interval(days => ${span}::int) GROUP BY 1 ORDER BY 1`,
    prisma.$queryRaw<{ day: Date; count: bigint }[]>`
      SELECT date_trunc('day', "createdAt" AT TIME ZONE 'Asia/Kolkata') AS day, count(*)::bigint AS count
      FROM "Transaction" WHERE "createdAt" > now() - make_interval(days => ${span}::int) GROUP BY 1 ORDER BY 1`,
    prisma.emailLog.count(),
    prisma.emailLog.count({ where: { createdAt: { gt: since(30) } } }),
    prisma.emailLog.groupBy({ by: ["status"], _count: { _all: true } }),
    prisma.emailLog.groupBy({ by: ["kind", "status"], where: { createdAt: { gt: since(30) } }, _count: { _all: true } }),
    prisma.emailLog.findMany({ orderBy: { createdAt: "desc" }, take: 8, select: { kind: true, toEmail: true, status: true, createdAt: true } }),
    prisma.account.groupBy({ by: ["type"], _count: { _all: true } }),
    prisma.transaction.groupBy({ by: ["type"], _count: { _all: true } }),
    prisma.apiSession.groupBy({ by: ["deviceName"], _count: { _all: true } }),
    prisma.adminAudit.findMany({ orderBy: { createdAt: "desc" }, take: 12 }),
  ]);

  const tx = new Map(txByUser.map((r) => [r.userId, r._count._all]));
  const acc = new Map(accByUser.map((r) => [r.userId, r._count._all]));
  const last = new Map(sessions.map((r) => [r.userId, r._max.lastUsedAt]));
  const push = new Set(pushUsers.map((r) => r.userId));

  const rows = users.map((u) => ({
    id: u.id, name: u.name, email: u.email, phone: u.phone, birthday: u.dateOfBirth, joined: u.createdAt, verified: !!u.emailVerified, currency: u.currency,
    lastActive: last.get(u.id) ?? null, transactions: tx.get(u.id) ?? 0, accounts: acc.get(u.id) ?? 0, hasPush: push.has(u.id),
    lastBackupAt: u.lastBackupAt, pendingDeletion: !!u.deletionDueAt, deletionDueAt: u.deletionDueAt,
  }));
  const active = (days: number) => rows.filter((r) => r.lastActive && r.lastActive > since(days)).length;

  const dayMap = (list: { day: Date; count: bigint }[]) => new Map(list.map((r) => [new Date(r.day).toISOString().slice(0, 10), Number(r.count)]));
  const bySignup = dayMap(signupRows);
  const byActivity = dayMap(activityRows);
  const signups = Array.from({ length: span }, (_, i) => ({ day: istDay(span - 1 - i), count: bySignup.get(istDay(span - 1 - i)) ?? 0 }));
  const activity = Array.from({ length: span }, (_, i) => ({ day: istDay(span - 1 - i), count: byActivity.get(istDay(span - 1 - i)) ?? 0 }));
  const cumulative = Array.from({ length: span }, (_, i) => rows.filter((r) => r.joined.getTime() <= now.getTime() - (span - 1 - i) * DAY).length);

  const age = (b: Date | null) => (b ? Math.floor((now.getTime() - b.getTime()) / (365.25 * DAY)) : null);
  const ageLabel = (a: number | null) => (a === null ? "Not given" : a < 25 ? "18 to 24" : a < 35 ? "25 to 34" : a < 45 ? "35 to 44" : "45 and over");
  const prefCount = (pick: (u: (typeof users)[number]) => boolean) => users.filter(pick).length;
  const retentionPool = rows.filter((r) => r.joined < since(7));
  const [accounts, transactions, budgets, goals, loans, recurring, parties, groups, categories] = counts;

  return {
    generatedAt: now,
    totals: {
      users: rows.length, verified: rows.filter((r) => r.verified).length, pendingDeletion: rows.filter((r) => r.pendingDeletion).length,
      newToday: rows.filter((r) => r.joined >= startOfDay).length, new7: rows.filter((r) => r.joined > since(7)).length, new30: rows.filter((r) => r.joined > since(30)).length,
      active1: active(1), active7: active(7), active30: active(30), pushDevices: push.size, withBackup: rows.filter((r) => r.lastBackupAt).length,
      sessions: sessions.reduce((s, r) => s + r._count._all, 0), withPhone: rows.filter((r) => r.phone).length, withBirthday: rows.filter((r) => r.birthday).length,
      entries: transactions, avgEntries: rows.length ? Math.round(transactions / rows.length) : 0,
    },
    retention: { eligible: retentionPool.length, kept: retentionPool.filter((r) => r.lastActive && r.lastActive > since(7)).length },
    content: [
      { label: "Accounts", value: accounts }, { label: "Transactions", value: transactions }, { label: "Budgets", value: budgets }, { label: "Goals", value: goals },
      { label: "Loans", value: loans }, { label: "Recurring", value: recurring }, { label: "People", value: parties }, { label: "Groups", value: groups }, { label: "Categories", value: categories },
    ],
    signups, cumulative, activity,
    currencies: tally(rows.map((r) => r.currency)),
    ages: tally(rows.map((r) => ageLabel(age(r.birthday)))),
    themes: tally(users.map((u) => (u.themePreference === "dark" ? "Dark" : u.themePreference === "light" ? "Light" : "Follows phone"))),
    devices: devices.map((d) => ({ label: (d.deviceName ?? "Unknown").replace(/\s+/g, " ").trim() || "Unknown", count: d._count._all })).sort((a, b) => b.count - a.count).slice(0, 8),
    accountTypes: accTypes.map((r) => ({ label: r.type.replace("_", " ").toLowerCase().replace(/^./, (c) => c.toUpperCase()), count: r._count._all })).sort((a, b) => b.count - a.count),
    entryTypes: txTypes.map((r) => ({ label: r.type.toLowerCase().replace(/^./, (c) => c.toUpperCase()), count: r._count._all })).sort((a, b) => b.count - a.count),
    prefs: [
      { label: "Bill reminders", count: prefCount((u) => u.notifyBills) }, { label: "Budget warnings", count: prefCount((u) => u.notifyBudgets) },
      { label: "Goal updates", count: prefCount((u) => u.notifyGoals) }, { label: "Subscription changes", count: prefCount((u) => u.notifySubscriptions) },
      { label: "Holiday alerts", count: prefCount((u) => u.notifyHolidays) }, { label: "Loan reminders", count: prefCount((u) => u.notifyLoans) },
    ],
    users: rows,
    emails: {
      total: mailTotal,
      last30: mailRecent30,
      byStatus: mailByStatus.map((r) => ({ status: r.status, count: r._count._all })),
      byKind: [...mailByKind.reduce((m, r) => m.set(r.kind, { kind: r.kind, count: (m.get(r.kind)?.count ?? 0) + r._count._all, delivered: (m.get(r.kind)?.delivered ?? 0) + (r.status === "delivered" ? r._count._all : 0) }), new Map<string, { kind: string; count: number; delivered: number }>()).values()].sort((a, b) => b.count - a.count),
      recent: mailRecent.map((r) => ({ kind: r.kind, to: r.toEmail, status: r.status, at: r.createdAt })),
    },
    audit: auditRows.map((r) => ({ event: r.event, ip: r.ip, agent: r.agent, at: r.createdAt })),
    github: gh,
  };
}
