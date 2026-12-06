import { createHash, randomBytes, scrypt as scryptCb, timingSafeEqual } from "node:crypto";
import { promisify } from "node:util";
import { SignJWT, jwtVerify } from "jose";
import { prisma } from "@/lib/db";

const scrypt = promisify(scryptCb) as (pw: string, salt: Buffer, len: number) => Promise<Buffer>;

/**
 * The owner's private dashboard at /AdminLogin/<secret>. Two locks: the address carries a long random secret (only its
 * hash is kept, table AppSetting key "admin_link", so the address cannot be read back from the database), and a password.
 * The password is kept only as a salted scrypt hash in the AppSetting table
 * (key "admin_password"); signing in sets a signed, httpOnly cookie that lasts 12 hours. Wrong guesses are rate limited.
 */
const KEY = "admin_password";
const LINK_KEY = "admin_link";

const sha = (v: string) => createHash("sha256").update(v).digest("hex");

/** Whether [key], the last part of the address, is the owner's secret. Constant time. */
export async function isAdminKey(key: string): Promise<boolean> {
  if (!/^[a-f0-9]{64}$/.test(key)) return false;
  const row = await prisma.appSetting.findUnique({ where: { key: LINK_KEY } });
  if (!row) return false;
  const a = Buffer.from(sha(key), "hex");
  const b = Buffer.from(row.value, "hex");
  return a.length === b.length && timingSafeEqual(a, b);
}

export async function setAdminKey(key: string) {
  await prisma.appSetting.upsert({ where: { key: LINK_KEY }, create: { key: LINK_KEY, value: sha(key) }, update: { value: sha(key) } });
}
export const ADMIN_COOKIE = "spent_admin";
const SESSION_HOURS = 12;

function secret() {
  const value = process.env.AUTH_SECRET;
  if (!value) throw new Error("AUTH_SECRET is not set");
  return new TextEncoder().encode(value);
}

export async function setAdminPassword(password: string) {
  const salt = randomBytes(16);
  const hash = await scrypt(password, salt, 64);
  await prisma.appSetting.upsert({ where: { key: KEY }, create: { key: KEY, value: `${salt.toString("hex")}:${hash.toString("hex")}` }, update: { value: `${salt.toString("hex")}:${hash.toString("hex")}` } });
}

export async function checkAdminPassword(password: string): Promise<boolean> {
  const row = await prisma.appSetting.findUnique({ where: { key: KEY } });
  if (!row) return false;
  const [saltHex, hashHex] = row.value.split(":");
  const expected = Buffer.from(hashHex ?? "", "hex");
  const actual = await scrypt(password, Buffer.from(saltHex ?? "", "hex"), 64);
  return expected.length === actual.length && timingSafeEqual(expected, actual);
}

export async function signAdminSession(): Promise<{ token: string; maxAge: number }> {
  const token = await new SignJWT({ typ: "admin" }).setProtectedHeader({ alg: "HS256" }).setSubject("owner").setIssuedAt().setExpirationTime(`${SESSION_HOURS}h`).sign(secret());
  return { token, maxAge: SESSION_HOURS * 3600 };
}

export async function verifyAdminSession(token: string | undefined): Promise<boolean> {
  if (!token) return false;
  try {
    const { payload } = await jwtVerify(token, secret(), { algorithms: ["HS256"] });
    return payload.typ === "admin" && payload.sub === "owner";
  } catch {
    return false;
  }
}

const DAY = 86_400_000;

export interface AdminStats {
  generatedAt: Date;
  totals: { users: number; verified: number; pendingDeletion: number; newToday: number; new7: number; new30: number; active1: number; active7: number; active30: number; pushDevices: number; withBackup: number; sessions: number };
  content: { label: string; value: number }[];
  signups: { day: string; count: number }[];
  currencies: { currency: string; count: number }[];
  users: { id: string; name: string; email: string; joined: Date; verified: boolean; currency: string; lastActive: Date | null; transactions: number; accounts: number; hasPush: boolean; lastBackupAt: Date | null; pendingDeletion: boolean }[];
  github: { stars: number; forks: number; releases: { tag: string; published: string; downloads: number; size: number }[]; totalDownloads: number } | null;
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
    return { stars: repo.stargazers_count ?? 0, forks: repo.forks_count ?? 0, releases, totalDownloads: releases.reduce((s: number, r: { downloads: number }) => s + r.downloads, 0) };
  } catch {
    return null;
  }
}

/** Everything the dashboard shows. Counts only: no amounts, notes or transaction contents are ever read. */
export async function adminStats(): Promise<AdminStats> {
  const now = new Date();
  const since = (days: number) => new Date(now.getTime() - days * DAY);
  const startOfDay = new Date(now.getFullYear(), now.getMonth(), now.getDate());

  const [users, txByUser, accByUser, sessions, pushUsers, counts, gh, signupRows] = await Promise.all([
    prisma.user.findMany({
      orderBy: { createdAt: "desc" },
      take: 500,
      select: { id: true, name: true, email: true, createdAt: true, emailVerified: true, currency: true, lastBackupAt: true, deletionDueAt: true },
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
      FROM "User" WHERE "createdAt" > now() - interval '30 days' GROUP BY 1 ORDER BY 1`,
  ]);

  const tx = new Map(txByUser.map((r) => [r.userId, r._count._all]));
  const acc = new Map(accByUser.map((r) => [r.userId, r._count._all]));
  const last = new Map(sessions.map((r) => [r.userId, r._max.lastUsedAt]));
  const push = new Set(pushUsers.map((r) => r.userId));

  const rows = users.map((u) => ({
    id: u.id, name: u.name, email: u.email, joined: u.createdAt, verified: !!u.emailVerified, currency: u.currency,
    lastActive: last.get(u.id) ?? null, transactions: tx.get(u.id) ?? 0, accounts: acc.get(u.id) ?? 0, hasPush: push.has(u.id),
    lastBackupAt: u.lastBackupAt, pendingDeletion: !!u.deletionDueAt,
  }));
  const active = (days: number) => rows.filter((r) => r.lastActive && r.lastActive > since(days)).length;

  const byDay = new Map(signupRows.map((r) => [new Date(r.day).toISOString().slice(0, 10), Number(r.count)]));
  const signups = Array.from({ length: 30 }, (_, i) => {
    const d = new Date(now.getTime() + 5.5 * 3_600_000 - (29 - i) * DAY).toISOString().slice(0, 10);
    return { day: d, count: byDay.get(d) ?? 0 };
  });
  const cur = new Map<string, number>();
  rows.forEach((r) => cur.set(r.currency, (cur.get(r.currency) ?? 0) + 1));
  const [accounts, transactions, budgets, goals, loans, recurring, parties, groups, categories] = counts;

  return {
    generatedAt: now,
    totals: {
      users: rows.length, verified: rows.filter((r) => r.verified).length, pendingDeletion: rows.filter((r) => r.pendingDeletion).length,
      newToday: rows.filter((r) => r.joined >= startOfDay).length, new7: rows.filter((r) => r.joined > since(7)).length, new30: rows.filter((r) => r.joined > since(30)).length,
      active1: active(1), active7: active(7), active30: active(30), pushDevices: push.size, withBackup: rows.filter((r) => r.lastBackupAt).length,
      sessions: sessions.reduce((s, r) => s + r._count._all, 0),
    },
    content: [
      { label: "Accounts", value: accounts }, { label: "Transactions", value: transactions }, { label: "Budgets", value: budgets }, { label: "Goals", value: goals },
      { label: "Loans", value: loans }, { label: "Recurring", value: recurring }, { label: "People", value: parties }, { label: "Groups", value: groups }, { label: "Categories", value: categories },
    ],
    signups,
    currencies: [...cur.entries()].map(([currency, count]) => ({ currency, count })).sort((a, b) => b.count - a.count),
    users: rows,
    github: gh,
  };
}
