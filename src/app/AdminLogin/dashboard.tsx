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

function Card({ title, sub, children, className = "" }: { title: string; sub?: string; children: React.ReactNode; className?: string }) {
  return (
    <section className={`rounded-[28px] border border-border bg-surface p-5 shadow-[0_24px_40px_-32px_rgba(15,18,32,0.35)] sm:p-6 ${className}`}>
      <h2 className="text-base font-bold tracking-tight text-text-primary">{title}</h2>
      {sub && <p className="mt-0.5 text-[0.8125rem] leading-snug text-text-secondary">{sub}</p>}
      <div className="mt-5">{children}</div>
    </section>
  );
}

/** A soft filled line chart. The y axis always starts at zero so the shape tells the truth. */
function Area({ values, id, labels }: { values: number[]; id: string; labels?: [string, string] }) {
  const w = 600, h = 170, pad = 6;
  const max = Math.max(1, ...values);
  const x = (i: number) => (values.length < 2 ? w / 2 : (i / (values.length - 1)) * w);
  const y = (v: number) => h - pad - (v / max) * (h - pad * 2);
  const line = values.map((v, i) => `${i ? "L" : "M"}${x(i).toFixed(1)},${y(v).toFixed(1)}`).join(" ");
  return (
    <div>
      <svg viewBox={`0 0 ${w} ${h}`} preserveAspectRatio="none" className="h-40 w-full overflow-visible" role="img">
        <defs>
          <linearGradient id={id} x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stopColor="#2654F0" stopOpacity="0.32" />
            <stop offset="100%" stopColor="#2654F0" stopOpacity="0" />
          </linearGradient>
        </defs>
        {[0.25, 0.5, 0.75].map((g) => <line key={g} x1="0" x2={w} y1={h * g} y2={h * g} stroke="currentColor" strokeOpacity="0.07" strokeDasharray="4 6" />)}
        <path d={`${line} L${w},${h} L0,${h} Z`} fill={`url(#${id})`} />
        <path d={line} fill="none" stroke="#2654F0" strokeWidth="2.5" strokeLinejoin="round" strokeLinecap="round" vectorEffect="non-scaling-stroke" />
      </svg>
      <div className="mt-2 flex justify-between text-[0.75rem] text-text-secondary">
        <span>{labels?.[0]}</span>
        <span className="font-semibold text-text-primary">peak {n(max)}</span>
        <span>{labels?.[1]}</span>
      </div>
    </div>
  );
}

function Bars({ data }: { data: AdminStats["signups"] }) {
  const max = Math.max(1, ...data.map((d) => d.count));
  return (
    <div className="flex h-24 items-end gap-[3px]">
      {data.map((d) => (
        <div key={d.day} title={`${d.day}: ${d.count} new`} className="flex h-full flex-1 items-end">
          <div className="w-full rounded-t-[4px] bg-accent" style={{ height: `${Math.max(d.count ? 10 : 3, (d.count / max) * 100)}%`, opacity: d.count ? 1 : 0.15 }} />
        </div>
      ))}
    </div>
  );
}

/** Horizontal bars, one row each: a label, a track and the count. */
function HBars({ items, total }: { items: { label: string; count: number }[]; total?: number }) {
  const max = Math.max(1, ...items.map((i) => i.count));
  if (!items.length) return <p className="text-sm text-text-secondary">Nothing yet.</p>;
  return (
    <ul className="space-y-3">
      {items.map((it, i) => (
        <li key={it.label}>
          <div className="flex items-baseline justify-between gap-3 text-sm">
            <span className="truncate font-semibold text-text-primary">{it.label}</span>
            <span className="shrink-0 text-text-secondary">{n(it.count)}{total ? ` · ${Math.round((it.count / total) * 100)}%` : ""}</span>
          </div>
          <div className="mt-1.5 h-2 overflow-hidden rounded-full bg-surface-3">
            <div className="h-full rounded-full" style={{ width: `${Math.max(3, (it.count / max) * 100)}%`, background: PALETTE[i % PALETTE.length] }} />
          </div>
        </li>
      ))}
    </ul>
  );
}

function Donut({ items }: { items: { label: string; count: number }[] }) {
  const total = items.reduce((s, i) => s + i.count, 0);
  const stops = items.map((it, i) => {
    const from = (items.slice(0, i).reduce((s, x) => s + x.count, 0) / (total || 1)) * 100;
    const to = (items.slice(0, i + 1).reduce((s, x) => s + x.count, 0) / (total || 1)) * 100;
    return `${PALETTE[i % PALETTE.length]} ${from}% ${to}%`;
  });
  return (
    <div className="flex items-center gap-5">
      <div className="relative h-28 w-28 shrink-0 rounded-full" style={{ background: `conic-gradient(${stops.join(",") || "#E3E6EE 0 100%"})` }}>
        <div className="absolute inset-[24%] flex items-center justify-center rounded-full bg-surface text-lg font-extrabold text-text-primary">{total}</div>
      </div>
      <ul className="min-w-0 flex-1 space-y-1.5 text-sm">
        {items.map((it, i) => (
          <li key={it.label} className="flex items-center gap-2">
            <span className="h-2.5 w-2.5 shrink-0 rounded-full" style={{ background: PALETTE[i % PALETTE.length] }} />
            <span className="flex-1 truncate font-semibold text-text-primary">{it.label}</span>
            <span className="text-text-secondary">{it.count}</span>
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

const Stat = ({ label, value, hint }: { label: string; value: string; hint?: string }) => (
  <div className="min-w-0 rounded-2xl bg-white/[0.07] p-4 ring-1 ring-white/10">
    <p className="text-[0.6875rem] font-bold uppercase tracking-[0.14em] text-[#9FB4FF]">{label}</p>
    <p className="mt-2 text-[2rem] font-extrabold leading-none tracking-tight text-white sm:text-[2.25rem]">{value}</p>
    {hint && <p className="mt-2 text-[0.75rem] leading-snug text-[#B9BFD8]">{hint}</p>}
  </div>
);

export async function Dashboard({ secret }: { secret: string }) {
  const s = await adminStats();
  const t = s.totals;
  const gh = s.github;
  const now = s.generatedAt.getTime();
  const retPct = s.retention.eligible ? Math.round((s.retention.kept / s.retention.eligible) * 100) : 0;
  const mail = (st: string) => s.emails.byStatus.find((x) => x.status === st)?.count ?? 0;

  return (
    <main className="mx-auto max-w-6xl px-4 pb-20 pt-6 sm:px-6">
      <header className="flex flex-wrap items-center justify-between gap-3">
        <p className="text-[1.75rem] font-extrabold tracking-[-1px] text-accent-text">Spent.</p>
        <div className="flex items-center gap-2">
          <a href={`/AdminLogin/${secret}/export`} className="inline-flex h-10 items-center gap-2 rounded-full bg-accent px-4 text-sm font-bold text-text-on-accent shadow-[0_12px_24px_-12px_var(--accent)] transition hover:bg-accent-hover">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.4" strokeLinecap="round" strokeLinejoin="round"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4M7 10l5 5 5-5M12 15V3" /></svg>
            Excel
          </a>
          <form action={adminLogoutAction}><input type="hidden" name="key" value={secret} /><button type="submit" className="h-10 rounded-full bg-surface-3 px-4 text-sm font-bold text-text-primary transition hover:bg-border">Sign out</button></form>
        </div>
      </header>

      <section className="relative mt-5 overflow-hidden rounded-[32px] p-5 sm:p-7" style={{ background: "radial-gradient(120% 140% at 100% 0%, #2654F066, transparent 55%), linear-gradient(160deg, #161A2E, #0B0E1C)" }}>
        <div className="flex flex-wrap items-end justify-between gap-2">
          <div>
            <p className="text-[0.75rem] font-bold uppercase tracking-[0.18em] text-[#8CA6FF]">Overview</p>
            <h1 className="mt-1 text-2xl font-extrabold tracking-tight text-white sm:text-3xl">How Spent is doing</h1>
          </div>
          <p className="text-[0.75rem] text-[#B9BFD8]">Updated {s.generatedAt.toLocaleString("en-IN", { dateStyle: "medium", timeStyle: "short", timeZone: IST })} IST · reload to refresh</p>
        </div>
        <div className="mt-5 grid grid-cols-2 gap-3 lg:grid-cols-4">
          <Stat label="App downloads" value={gh ? n(gh.totalDownloads) : "n/a"} hint={gh?.releases[0] ? `${gh.releases[0].tag} on GitHub` : "GitHub did not answer"} />
          <Stat label="Users" value={n(t.users)} hint={`${t.verified} verified · ${t.new7} new this week`} />
          <Stat label="Active, 7 days" value={n(t.active7)} hint={`${t.active1} in 24 h · ${t.active30} in 30 days`} />
          <Stat label="Entries made" value={n(t.entries)} hint={`about ${t.avgEntries} per person`} />
        </div>
      </section>

      <div className="mt-4 grid gap-4 lg:grid-cols-3">
        <Card title="Users over time" sub="Total accounts, last 30 days" className="lg:col-span-2">
          <Area values={s.cumulative} id="g1" labels={[s.signups[0]?.day.slice(5) ?? "", s.signups[29]?.day.slice(5) ?? ""]} />
          <p className="mt-5 text-[0.75rem] font-bold uppercase tracking-wider text-text-secondary">New sign-ups each day</p>
          <div className="mt-2"><Bars data={s.signups} /></div>
        </Card>
        <Card title="Entries each day" sub="Transactions saved, last 30 days">
          <Area values={s.activity.map((a) => a.count)} id="g2" labels={[s.activity[0]?.day.slice(5) ?? "", s.activity[29]?.day.slice(5) ?? ""]} />
        </Card>
      </div>

      <div className="mt-4 grid gap-4 md:grid-cols-2 lg:grid-cols-3">
        <Card title="Currencies" sub="By account owner"><Donut items={s.currencies} /></Card>
        <Card title="Ages" sub={`${t.withBirthday} of ${t.users} shared a birthday`}><HBars items={s.ages} total={t.users} /></Card>
        <Card title="Look" sub="Light, dark or the phone's choice"><Donut items={s.themes} /></Card>
        <Card title="Phones" sub="By sign-in, top 8"><HBars items={s.devices} /></Card>
        <Card title="Account types" sub="Everything people track"><HBars items={s.accountTypes} /></Card>
        <Card title="Kinds of entries" sub="Spent, income, transfers"><HBars items={s.entryTypes} total={t.entries} /></Card>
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
        <Card title="Stickiness" sub="Do people come back, and can we reach them">
          <div className="space-y-4">
            <Meter label="Came back this week" value={s.retention.kept} of={s.retention.eligible} />
            <Meter label="Phone alerts on" value={t.pushDevices} of={t.users} />
            <Meter label="Has a backup" value={t.withBackup} of={t.users} />
            <Meter label="Shared a phone number" value={t.withPhone} of={t.users} />
            <p className="text-[0.8125rem] text-text-secondary">{retPct}% of people who joined over a week ago were active in the last 7 days · {t.sessions} phone sign-ins · {t.pendingDeletion} waiting to be deleted</p>
          </div>
        </Card>
      </div>

      <div className="mt-4 grid gap-4 lg:grid-cols-3">
        <Card title="Alert choices" sub="Who has each kind switched on" className="lg:col-span-1"><HBars items={s.prefs} total={t.users} /></Card>
        <Card title="Emails" sub="Everything handed to the mail service. Delivered and bounced come back by webhook." className="lg:col-span-2">
          <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
            {([["Sent, all time", s.emails.total], ["Last 30 days", s.emails.last30], ["Delivered", mail("delivered")], ["Bounced or spam", mail("bounced") + mail("complained")]] as [string, number][]).map(([label, value]) => (
              <div key={label} className="rounded-2xl bg-surface-2 p-4 text-center">
                <p className="text-2xl font-extrabold tracking-tight text-text-primary">{n(value)}</p>
                <p className="mt-0.5 text-[0.75rem] font-semibold text-text-secondary">{label}</p>
              </div>
            ))}
          </div>
          {s.emails.total === 0 ? (
            <p className="mt-4 text-sm text-text-secondary">No emails logged yet. From now on every email is recorded here.</p>
          ) : (
            <div className="mt-5 grid gap-5 xl:grid-cols-2">
              <div>
                <p className="text-[0.75rem] font-bold uppercase tracking-wider text-text-secondary">By kind, last 30 days</p>
                <ul className="mt-2 divide-y divide-divider text-sm">
                  {s.emails.byKind.map((k) => (
                    <li key={k.kind} className="flex items-center justify-between gap-3 py-2"><span className="font-semibold capitalize text-text-primary">{k.kind}</span><span className="text-text-secondary">{k.count} sent · {k.delivered} delivered</span></li>
                  ))}
                </ul>
              </div>
              <div>
                <p className="text-[0.75rem] font-bold uppercase tracking-wider text-text-secondary">Latest</p>
                <ul className="mt-2 divide-y divide-divider text-sm">
                  {s.emails.recent.map((r, i) => (
                    <li key={i} className="flex items-center justify-between gap-3 py-2">
                      <span className="min-w-0 flex-1 truncate"><span className="font-semibold capitalize text-text-primary">{r.kind}</span> <span className="text-text-secondary">· {r.to}</span></span>
                      <span className={`shrink-0 rounded-full px-2.5 py-0.5 text-[0.6875rem] font-bold ${r.status === "delivered" ? "bg-accent-subtle text-accent-text" : ["bounced", "complained", "failed"].includes(r.status) ? "bg-error-subtle text-error" : "bg-surface-3 text-text-secondary"}`}>{r.status}</span>
                      <span className="hidden shrink-0 text-text-secondary sm:inline">{when(r.at, now)}</span>
                    </li>
                  ))}
                </ul>
              </div>
            </div>
          )}
        </Card>
      </div>

      <Card title="Releases" sub={gh ? `GitHub · ${gh.stars} stars · ${gh.forks} forks · ${gh.openIssues} open issues` : "GitHub did not answer"} className="mt-4">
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

      <Card title="Everyone" sub={`${s.users.length} accounts, newest first. Names, emails, phones and birthdays only: no amounts or entries are shown. Use Excel above to download the list.`} className="mt-4">
        <div className="-mx-2 overflow-x-auto">
          <table className="w-full min-w-[1000px] text-left text-sm">
            <thead>
              <tr className="text-[0.75rem] font-bold uppercase tracking-wider text-text-secondary">
                {["Name", "Email", "Phone", "Birthday", "Joined", "Last active", "Entries", "Accts", "Cur.", "Alerts", "Backup"].map((h) => <th key={h} className="px-2 pb-3 font-bold">{h}</th>)}
              </tr>
            </thead>
            <tbody className="divide-y divide-divider">
              {s.users.map((u) => (
                <tr key={u.id} className="align-middle">
                  <td className="px-2 py-3 font-bold text-text-primary">{u.name}{u.pendingDeletion && <span className="ml-2 rounded-full bg-error-subtle px-2 py-0.5 text-[0.6875rem] font-bold text-error">deleting</span>}</td>
                  <td className="px-2 py-3 text-text-secondary">{u.email}{!u.verified && <span className="ml-2 text-[0.6875rem] font-bold text-warning">unverified</span>}</td>
                  <td className="whitespace-nowrap px-2 py-3 text-text-secondary">{u.phone ?? "—"}</td>
                  <td className="whitespace-nowrap px-2 py-3 text-text-secondary">{u.birthday ? date(u.birthday) : "—"}</td>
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
