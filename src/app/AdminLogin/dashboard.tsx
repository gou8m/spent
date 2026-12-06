import { adminStats, type AdminStats } from "@/lib/admin";
import { adminLogoutAction } from "@/actions/admin";

const IST = "Asia/Kolkata";
const date = (d: Date | string | null) => (d ? new Date(d).toLocaleDateString("en-IN", { day: "numeric", month: "short", year: "numeric", timeZone: IST }) : "Never");
const when = (d: Date | null, now: number) => {
  if (!d) return "Never";
  const mins = Math.round((now - d.getTime()) / 60000);
  if (mins < 1) return "Just now";
  if (mins < 60) return `${mins} min ago`;
  if (mins < 1440) return `${Math.round(mins / 60)} h ago`;
  if (mins < 43200) return `${Math.round(mins / 1440)} d ago`;
  return date(d);
};
const n = (v: number) => v.toLocaleString("en-IN");
const PALETTE = ["#2654F0", "#7C9BFF", "#0E9F6E", "#D97706", "#E11D48", "#7C3AED", "#0891B2", "#94A3B8"];

function Kpi({ label, value, hint, tone }: { label: string; value: string; hint?: string; tone?: "accent" }) {
  return (
    <div className="rounded-3xl border border-border bg-surface p-4 shadow-sm sm:p-5">
      <p className="text-[0.6875rem] font-bold uppercase tracking-wider text-text-secondary sm:text-[0.75rem]">{label}</p>
      <p className={`mt-2 text-[1.75rem] font-extrabold leading-none tracking-tight sm:text-[2rem] ${tone === "accent" ? "text-accent-text" : "text-text-primary"}`}>{value}</p>
      {hint && <p className="mt-2 text-[0.75rem] leading-snug text-text-secondary sm:text-[0.8125rem]">{hint}</p>}
    </div>
  );
}

function Card({ title, sub, children, className = "" }: { title: string; sub?: string; children: React.ReactNode; className?: string }) {
  return (
    <section className={`rounded-3xl border border-border bg-surface p-5 shadow-sm sm:p-6 ${className}`}>
      <h2 className="text-base font-bold tracking-tight text-text-primary">{title}</h2>
      {sub && <p className="mt-0.5 text-[0.8125rem] text-text-secondary">{sub}</p>}
      <div className="mt-5">{children}</div>
    </section>
  );
}

function SignupBars({ data }: { data: AdminStats["signups"] }) {
  const max = Math.max(1, ...data.map((d) => d.count));
  return (
    <div>
      <div className="flex h-40 items-end gap-[3px]">
        {data.map((d) => (
          <div key={d.day} title={`${d.day}: ${d.count} new`} className="group relative flex h-full flex-1 items-end">
            <div className="w-full rounded-t-[5px] bg-accent transition-opacity group-hover:opacity-70" style={{ height: `${Math.max(d.count ? 8 : 2, (d.count / max) * 100)}%`, opacity: d.count ? 1 : 0.18 }} />
          </div>
        ))}
      </div>
      <div className="mt-2 flex justify-between text-[0.75rem] text-text-secondary">
        <span>{data[0]?.day.slice(5)}</span>
        <span>{data[data.length - 1]?.day.slice(5)}</span>
      </div>
    </div>
  );
}

function Donut({ items }: { items: { label: string; value: number }[] }) {
  const total = items.reduce((s, i) => s + i.value, 0);
  const stops = items.map((it, i) => {
    const from = (items.slice(0, i).reduce((s, x) => s + x.value, 0) / (total || 1)) * 100;
    const to = ((items.slice(0, i + 1).reduce((s, x) => s + x.value, 0)) / (total || 1)) * 100;
    return `${PALETTE[i % PALETTE.length]} ${from}% ${to}%`;
  });
  return (
    <div className="flex items-center gap-5">
      <div className="relative h-28 w-28 shrink-0 rounded-full sm:h-32 sm:w-32" style={{ background: `conic-gradient(${stops.join(",") || "#E3E6EE 0 100%"})` }}>
        <div className="absolute inset-[22%] flex items-center justify-center rounded-full bg-surface text-lg font-extrabold text-text-primary">{total}</div>
      </div>
      <ul className="min-w-0 flex-1 space-y-1.5 text-sm">
        {items.map((it, i) => (
          <li key={it.label} className="flex items-center gap-2">
            <span className="h-2.5 w-2.5 shrink-0 rounded-full" style={{ background: PALETTE[i % PALETTE.length] }} />
            <span className="flex-1 truncate font-semibold text-text-primary">{it.label}</span>
            <span className="text-text-secondary">{it.value}</span>
          </li>
        ))}
      </ul>
    </div>
  );
}

function Meter({ label, value, of }: { label: string; value: number; of: number }) {
  const pct = of ? Math.round((value / of) * 100) : 0;
  return (
    <div>
      <div className="flex justify-between gap-3 text-sm"><span className="font-semibold text-text-primary">{label}</span><span className="text-text-secondary">{value} of {of} · {pct}%</span></div>
      <div className="mt-1.5 h-2 overflow-hidden rounded-full bg-surface-3"><div className="h-full rounded-full bg-accent" style={{ width: `${pct}%` }} /></div>
    </div>
  );
}

export async function Dashboard({ secret }: { secret: string }) {
  const s = await adminStats();
  const t = s.totals;
  const gh = s.github;
  const latest = gh?.releases[0];
  const now = s.generatedAt.getTime();

  return (
    <main className="mx-auto max-w-6xl px-4 pb-16 pt-8 sm:px-6">
      <header className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <p className="text-[1.75rem] font-extrabold tracking-[-1px] text-accent-text">Spent.</p>
          <h1 className="mt-1 text-2xl font-extrabold tracking-tight text-text-primary sm:text-3xl">Dashboard</h1>
        </div>
        <div className="flex items-center gap-4">
          <p className="hidden text-[0.8125rem] text-text-secondary sm:block">Updated {s.generatedAt.toLocaleString("en-IN", { dateStyle: "medium", timeStyle: "short", timeZone: IST })} IST · reload to refresh</p>
          <form action={adminLogoutAction}><input type="hidden" name="key" value={secret} /><button type="submit" className="h-10 rounded-full bg-surface-3 px-4 text-sm font-bold text-text-primary transition hover:bg-border">Sign out</button></form>
        </div>
      </header>

      <div className="mt-6 grid grid-cols-2 gap-3 sm:gap-4 lg:grid-cols-4">
        <Kpi label="App downloads" value={gh ? n(gh.totalDownloads) : "n/a"} hint={latest ? `${latest.tag}: ${n(latest.downloads)}` : "GitHub did not answer"} tone="accent" />
        <Kpi label="Users" value={n(t.users)} hint={`${t.verified} verified`} />
        <Kpi label="New this week" value={n(t.new7)} hint={`${t.newToday} today · ${t.new30} in 30 days`} />
        <Kpi label="Active (7 days)" value={n(t.active7)} hint={`${t.active1} in 24 h · ${t.active30} in 30 days`} />
      </div>

      <div className="mt-4 grid gap-4 lg:grid-cols-3">
        <Card title="New sign-ups" sub="Last 30 days" className="lg:col-span-2"><SignupBars data={s.signups} /></Card>
        <Card title="Currencies" sub="By account owner"><Donut items={s.currencies.map((c) => ({ label: c.currency, value: c.count }))} /></Card>
      </div>

      <div className="mt-4 grid gap-4 lg:grid-cols-3">
        <Card title="What people have made" sub="Totals across everyone" className="lg:col-span-2">
          <div className="grid grid-cols-3 gap-3 sm:grid-cols-5">
            {s.content.map((c) => (
              <div key={c.label} className="rounded-2xl bg-surface-2 p-3 text-center">
                <p className="text-xl font-extrabold tracking-tight text-text-primary">{n(c.value)}</p>
                <p className="mt-0.5 text-[0.75rem] font-semibold text-text-secondary">{c.label}</p>
              </div>
            ))}
          </div>
        </Card>
        <Card title="Reach" sub="Who can be notified or is backed up">
          <div className="space-y-4">
            <Meter label="Phone alerts on" value={t.pushDevices} of={t.users} />
            <Meter label="Has a backup" value={t.withBackup} of={t.users} />
            <Meter label="Signed in on a phone" value={s.users.filter((u) => u.lastActive).length} of={t.users} />
            <p className="text-[0.8125rem] text-text-secondary">{t.sessions} phone sign-ins · {t.pendingDeletion} waiting to be deleted</p>
          </div>
        </Card>
      </div>

      <Card title="Releases" sub={gh ? `GitHub · ${gh.stars} stars · ${gh.forks} forks` : "GitHub did not answer"} className="mt-4">
        {gh && gh.releases.length ? (
          <ul className="divide-y divide-divider">
            {gh.releases.map((r) => (
              <li key={r.tag} className="flex flex-wrap items-center justify-between gap-x-3 gap-y-1 py-3 text-sm">
                <span className="font-bold text-text-primary">{r.tag}</span>
                <span className="text-text-secondary">{date(r.published)} · {(r.size / 1048576).toFixed(1)} MB</span>
                <span className="rounded-full bg-accent-subtle px-3 py-1 font-bold text-accent-text">{n(r.downloads)} downloads</span>
              </li>
            ))}
          </ul>
        ) : (
          <p className="text-sm text-text-secondary">No release information right now.</p>
        )}
      </Card>

      <Card title="Everyone" sub={`${s.users.length} accounts, newest first. Names and emails only: no amounts or entries are shown.`} className="mt-4">
        <div className="-mx-2 overflow-x-auto">
          <table className="w-full min-w-[820px] text-left text-sm">
            <thead>
              <tr className="text-[0.75rem] font-bold uppercase tracking-wider text-text-secondary">
                {["Name", "Email", "Joined", "Last active", "Entries", "Accounts", "Currency", "Alerts", "Backup"].map((h) => (
                  <th key={h} className="px-2 pb-3 font-bold">{h}</th>
                ))}
              </tr>
            </thead>
            <tbody className="divide-y divide-divider">
              {s.users.map((u) => (
                <tr key={u.id} className="align-middle">
                  <td className="px-2 py-3 font-bold text-text-primary">{u.name}{u.pendingDeletion && <span className="ml-2 rounded-full bg-error-subtle px-2 py-0.5 text-[0.6875rem] font-bold text-error">deleting</span>}</td>
                  <td className="px-2 py-3 text-text-secondary">{u.email}{!u.verified && <span className="ml-2 text-[0.6875rem] font-bold text-warning">unverified</span>}</td>
                  <td className="whitespace-nowrap px-2 py-3 text-text-secondary">{date(u.joined)}</td>
                  <td className="whitespace-nowrap px-2 py-3 text-text-secondary">{when(u.lastActive, now)}</td>
                  <td className="px-2 py-3 font-semibold text-text-primary">{n(u.transactions)}</td>
                  <td className="px-2 py-3 font-semibold text-text-primary">{u.accounts}</td>
                  <td className="px-2 py-3 text-text-secondary">{u.currency}</td>
                  <td className="px-2 py-3">{u.hasPush ? <span className="font-bold text-income">On</span> : <span className="text-text-secondary">Off</span>}</td>
                  <td className="whitespace-nowrap px-2 py-3 text-text-secondary">{u.lastBackupAt ? date(u.lastBackupAt) : "None"}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </Card>

      <p className="mt-8 text-center text-[0.75rem] text-text-secondary">Private. Read only.</p>
    </main>
  );
}
