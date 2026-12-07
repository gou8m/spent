import type { Metadata } from "next";
import { cookies, headers } from "next/headers";
import { notFound } from "next/navigation";
import { prisma } from "@/lib/db";
import { ADMIN_COOKIE, adminFactorDates, adminSessionExpiry, adminStats, isAdminKey, maskEmail, maskPhone } from "@/lib/admin";
import { getMaintenance, getRelease } from "@/lib/admin-settings";
import { CURRENCIES } from "@/lib/constants";
import { ipFromHeaders, withinRateLimit } from "@/lib/rate-limit";
import { LoginForm } from "../login-form";
import { Shell, VIEWS, type View } from "../ui/shell";
import { Overview } from "../ui/overview";
import { PeopleView, type Person } from "../ui/people-view";
import { EmailView } from "../ui/email-view";
import { AppView } from "../ui/app-view";
import { SecurityView } from "../ui/security-view";
import "../admin.css";

export const dynamic = "force-dynamic";
// Sending to everyone can take a little while.
export const maxDuration = 60;
export const metadata: Metadata = { title: "Spent. Admin", robots: { index: false, follow: false, nocache: true }, referrer: "no-referrer" };

const IST = "Asia/Kolkata";
/** The time this request is served; read once, outside rendering. */
const clock = () => Date.now();
const DAY = 86_400_000;
const date = (d: Date | null | undefined) => (d ? d.toLocaleDateString("en-IN", { day: "numeric", month: "short", year: "numeric", timeZone: IST }) : "never");
const ago = (d: Date | null, now: number) => {
  if (!d) return "Never";
  const m = Math.round((now - d.getTime()) / 60000);
  if (m < 1) return "Just now";
  if (m < 60) return `${m} min ago`;
  if (m < 1440) return `${Math.round(m / 60)} h ago`;
  if (m < 43200) return `${Math.round(m / 1440)} days ago`;
  return date(d);
};
const browserOf = (ua: string) => {
  const b = /Edg\//.test(ua) ? "Edge" : /Chrome\//.test(ua) ? "Chrome" : /Firefox\//.test(ua) ? "Firefox" : /Safari\//.test(ua) ? "Safari" : "A browser";
  const os = /Android/.test(ua) ? "Android" : /iPhone|iPad/.test(ua) ? "iOS" : /Windows/.test(ua) ? "Windows" : /Mac OS/.test(ua) ? "macOS" : /Linux/.test(ua) ? "Linux" : "";
  return os ? `${b} on ${os}` : b;
};

async function githubTag(): Promise<string | null> {
  try {
    const r = await fetch("https://api.github.com/repos/gou8m/spent/releases/latest", { headers: { Accept: "application/vnd.github+json", "User-Agent": "spent-admin" }, next: { revalidate: 300 } });
    return r.ok ? ((await r.json()).tag_name as string) : null;
  } catch {
    return null;
  }
}

export default async function AdminPage({ params, searchParams }: { params: Promise<{ key: string }>; searchParams: Promise<{ view?: string; days?: string; to?: string }> }) {
  const { key } = await params;
  const h = await headers();
  // Guessing the address is limited, and a wrong one looks exactly like a page that does not exist.
  if (!(await withinRateLimit(`admin-key:${ipFromHeaders(h)}`, 60, 900))) notFound();
  if (!(await isAdminKey(key))) notFound();

  const agent = h.get("user-agent") ?? "";
  const expiresAt = await adminSessionExpiry((await cookies()).get(ADMIN_COOKIE)?.value, agent);
  if (!expiresAt) {
    return (
      <div className="ad" style={{ display: "grid", placeItems: "center", padding: 24 }}>
        <main style={{ width: "100%", maxWidth: 380 }}>
          <p style={{ fontSize: 30, fontWeight: 800, letterSpacing: -1.2, color: "var(--accent)", margin: 0 }}>Spent.</p>
          <h1 style={{ fontSize: 22, fontWeight: 800, letterSpacing: -0.5, margin: "4px 0 0" }}>Admin</h1>
          <p style={{ color: "var(--muted)", fontSize: 13.5, margin: "6px 0 0" }}>Sign in with your password and the code from your authenticator app.</p>
          <LoginForm secret={key} />
        </main>
      </div>
    );
  }

  const sp = await searchParams;
  const view: View = VIEWS.some((v) => v.id === sp.view) ? (sp.view as View) : "overview";
  const now = clock();
  const peopleCount = await prisma.user.count();
  const left = (() => { const m = Math.max(0, Math.round((expiresAt - now) / 60000)); return m >= 60 ? `${Math.floor(m / 60)} h ${m % 60} min` : `${m} min`; })();

  let body: React.ReactNode;
  if (view === "overview") {
    const days = [7, 30, 90].includes(Number(sp.days)) ? Number(sp.days) : 30;
    body = <Overview s={await adminStats(days)} secret={key} days={days} />;
  } else if (view === "people") {
    const s = await adminStats();
    const people: Person[] = s.users.map((u) => {
      const age = u.lastActive ? now - u.lastActive.getTime() : null;
      return {
        id: u.id, name: u.name, email: maskEmail(u.email), phone: maskPhone(u.phone),
        age: u.birthday ? `${Math.floor((now - u.birthday.getTime()) / (365.25 * DAY))} years` : null,
        joined: date(u.joined), last: ago(u.lastActive, now), tone: age === null ? "never" : age < DAY ? "now" : age < 7 * DAY ? "week" : "old",
        entries: u.transactions, accounts: u.accounts, currency: u.currency, alerts: u.hasPush, backup: u.lastBackupAt ? date(u.lastBackupAt) : null,
        verified: u.verified, deleting: u.pendingDeletion, deletionDue: u.deletionDueAt ? date(u.deletionDueAt) : null, active7: age !== null && age < 7 * DAY,
      };
    });
    body = <PeopleView people={people} secret={key} currencies={CURRENCIES.map((c) => ({ code: c.code, label: c.name }))} />;
  } else if (view === "email") {
    const [recipients, groups, latest] = await Promise.all([
      prisma.user.findMany({ where: { deletionDueAt: null }, orderBy: { name: "asc" }, select: { id: true, name: true, email: true, emailVerified: true } }),
      prisma.emailLog.groupBy({ by: ["kind", "status"], _count: { _all: true } }),
      prisma.emailLog.groupBy({ by: ["kind"], _max: { createdAt: true }, orderBy: { _max: { createdAt: "desc" } }, take: 8 }),
    ]);
    const recent = latest.map((l) => {
      const of = (st: string) => groups.filter((g) => g.kind === l.kind && g.status === st).reduce((a, g) => a + g._count._all, 0);
      const all = groups.filter((g) => g.kind === l.kind).reduce((a, g) => a + g._count._all, 0);
      return { kind: l.kind, sent: all - of("failed"), delivered: of("delivered"), bounced: of("bounced") + of("complained"), when: ago(l._max.createdAt, now) };
    });
    const preselect = sp.to && recipients.some((r) => r.id === sp.to) ? sp.to : null;
    body = (
      <EmailView
        secret={key}
        recipients={recipients.map((r) => ({ id: r.id, name: r.name, email: maskEmail(r.email) }))}
        everyoneCount={recipients.filter((r) => r.emailVerified).length}
        preselect={preselect}
        recent={recent}
      />
    );
  } else if (view === "app") {
    const [maintenance, release, tag] = await Promise.all([getMaintenance(true), getRelease(), githubTag()]);
    body = <AppView secret={key} maintenance={maintenance} release={release} githubTag={tag} />;
  } else {
    const [dates, rows] = await Promise.all([adminFactorDates(), prisma.adminAudit.findMany({ orderBy: { createdAt: "desc" }, take: 30 })]);
    body = (
      <SecurityView
        secret={key}
        dates={{ password: date(dates.password), link: date(dates.link), authenticator: date(dates.authenticator) }}
        sessionLeft={left}
        browser={browserOf(agent)}
        audit={rows.map((r) => ({ event: r.event, ip: r.ip.replace(/(\d+\.\d+)\.\d+\.\d+$/, "$1.x.x"), when: ago(r.createdAt, now), bad: /failed|refused|blocked/.test(r.event) }))}
      />
    );
  }

  return (
    <div className="ad">
      <Shell secret={key} view={view} expiresAt={expiresAt} now={now} peopleCount={peopleCount}>{body}</Shell>
    </div>
  );
}
