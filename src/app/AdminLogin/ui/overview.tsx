import Link from "next/link";
import type { AdminStats } from "@/lib/admin";
import { viewHref } from "./shell";

const n = (v: number) => v.toLocaleString("en-IN");

/** A filled line chart; the y axis starts at zero so the shape tells the truth. */
function Area({ values, id, from, to }: { values: number[]; id: string; from: string; to: string }) {
  const w = 600, h = 150;
  const max = Math.max(1, ...values);
  const x = (i: number) => (values.length < 2 ? w / 2 : (i / (values.length - 1)) * w);
  const y = (v: number) => h - 8 - (v / max) * (h - 16);
  const line = values.map((v, i) => `${i ? "L" : "M"}${x(i).toFixed(1)},${y(v).toFixed(1)}`).join(" ");
  return (
    <>
      <svg className="ad-chart" viewBox={`0 0 ${w} ${h}`} preserveAspectRatio="none" role="img" aria-label={`Peak ${max}`}>
        <defs>
          <linearGradient id={id} x1="0" x2="0" y1="0" y2="1"><stop offset="0" stopColor="#7C97FF" stopOpacity="0.28" /><stop offset="1" stopColor="#7C97FF" stopOpacity="0" /></linearGradient>
        </defs>
        {[0.33, 0.66].map((g) => <line key={g} x1="0" x2={w} y1={h * g} y2={h * g} stroke="#fff" strokeOpacity="0.05" />)}
        <path d={`${line} L${w},${h} L0,${h}Z`} fill={`url(#${id})`} />
        <path d={line} fill="none" stroke="#7C97FF" strokeWidth="2" vectorEffect="non-scaling-stroke" />
      </svg>
      <div className="ad-chart-foot"><span>{from}</span><span>peak {n(max)}</span><span>{to}</span></div>
    </>
  );
}

function Bars({ rows }: { rows: { label: string; count: number; of?: number }[] }) {
  const max = Math.max(1, ...rows.map((r) => r.of ?? r.count));
  if (!rows.length) return <p className="ad-note">Nothing yet.</p>;
  return (
    <div className="ad-bars">
      {rows.map((r) => (
        <div key={r.label}>
          <div className="ad-bar-head"><b>{r.label}</b><span>{r.of !== undefined ? `${r.count} of ${r.of}` : n(r.count)}</span></div>
          <div className="ad-track"><i style={{ width: `${Math.max(3, (r.count / (r.of ?? max)) * 100)}%` }} /></div>
        </div>
      ))}
    </div>
  );
}

export function Overview({ s, secret, days }: { s: AdminStats; secret: string; days: number }) {
  const t = s.totals;
  const gh = s.github;
  const day = (d?: string) => (d ? new Date(d + "T00:00:00").toLocaleDateString("en-IN", { day: "numeric", month: "short" }) : "");
  return (
    <>
      <div className="ad-top">
        <div><h1>Overview</h1><p>Updated {s.generatedAt.toLocaleString("en-IN", { dateStyle: "medium", timeStyle: "short", timeZone: "Asia/Kolkata" })} IST</p></div>
        <div className="ad-seg" role="group" aria-label="Time range">
          {[7, 30, 90].map((d) => (
            <Link key={d} href={viewHref(secret, "overview", `&days=${d}`)} aria-current={days === d ? "page" : undefined} prefetch={false}>{d} days</Link>
          ))}
        </div>
      </div>

      <div className="ad-grid4 ad-mt-lg">
        <div className="ad-card ad-kpi"><small>App downloads</small><b>{gh ? n(gh.totalDownloads) : "–"}</b><em>{gh?.releases[0] ? `${gh.releases[0].tag} on GitHub` : "GitHub did not answer"}</em></div>
        <div className="ad-card ad-kpi"><small>People</small><b>{n(t.users)}</b><em><i>+{t.new7}</i> this week</em></div>
        <div className="ad-card ad-kpi"><small>Active, 7 days</small><b>{n(t.active7)}</b><em>{t.users ? Math.round((t.active7 / t.users) * 100) : 0}% of everyone</em></div>
        <div className="ad-card ad-kpi"><small>Entries made</small><b>{n(t.entries)}</b><em>about {t.avgEntries} per person</em></div>
      </div>

      <div className="ad-grid2 ad-mt">
        <div className="ad-card"><h3>People over time</h3><div className="ad-sub">Total accounts, last {days} days</div><Area values={s.cumulative} id="g-people" from={day(s.signups[0]?.day)} to={day(s.signups.at(-1)?.day)} /></div>
        <div className="ad-card"><h3>Entries each day</h3><div className="ad-sub">Transactions saved, last {days} days</div><Area values={s.activity.map((a) => a.count)} id="g-entries" from={day(s.activity[0]?.day)} to={day(s.activity.at(-1)?.day)} /></div>
      </div>

      <div className="ad-grid3 ad-mt">
        <div className="ad-card"><h3>Currencies</h3><Bars rows={s.currencies} /></div>
        <div className="ad-card"><h3>Ages</h3><Bars rows={s.ages} /></div>
        <div className="ad-card"><h3>Reach</h3><Bars rows={[
          { label: "Phone alerts on", count: t.pushDevices, of: t.users },
          { label: "Has a backup", count: t.withBackup, of: t.users },
          { label: "Came back this week", count: s.retention.kept, of: s.retention.eligible },
        ]} /></div>
      </div>

      <div className="ad-grid3 ad-mt">
        <div className="ad-card"><h3>Phones</h3><div className="ad-sub">By sign-in</div><Bars rows={s.devices.slice(0, 5)} /></div>
        <div className="ad-card"><h3>Kinds of entries</h3><div className="ad-sub">Spent, income, transfers</div><Bars rows={s.entryTypes} /></div>
        <div className="ad-card"><h3>What people track</h3><div className="ad-sub">Account types</div><Bars rows={s.accountTypes.slice(0, 5)} /></div>
      </div>
    </>
  );
}
