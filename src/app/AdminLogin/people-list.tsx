"use client";

import { useMemo, useState } from "react";

export interface Person {
  id: string;
  name: string;
  email: string;
  phone: string | null;
  birthday: string | null;
  joined: string;
  last: string;
  lastTone: "now" | "week" | "old" | "never";
  entries: number;
  accounts: number;
  currency: string;
  alerts: boolean;
  backup: string | null;
  verified: boolean;
  deleting: boolean;
  active7: boolean;
}

const FILTERS = [
  ["all", "Everyone"],
  ["active", "Active this week"],
  ["phone", "Shared a phone"],
  ["alerts", "Alerts on"],
  ["backup", "Has a backup"],
] as const;
const SORTS = [
  ["new", "Newest"],
  ["entries", "Most entries"],
] as const;

const HUES = [222, 262, 158, 28, 340, 190, 290, 45];
const hue = (s: string) => HUES[[...s].reduce((a, c) => a + c.charCodeAt(0), 0) % HUES.length];
const initials = (name: string) => name.split(/\s+/).filter(Boolean).slice(0, 2).map((w) => w[0]?.toUpperCase()).join("") || "?";

function Chip({ on, children, onClick }: { on: boolean; children: React.ReactNode; onClick: () => void }) {
  return (
    <button type="button" onClick={onClick} className={`h-9 shrink-0 rounded-full px-4 text-[0.8125rem] font-bold transition ${on ? "bg-accent text-text-on-accent shadow-[0_10px_20px_-12px_var(--accent)]" : "bg-surface-3 text-text-secondary hover:text-text-primary"}`}>
      {children}
    </button>
  );
}

const Fact = ({ label, value, muted }: { label: string; value: string; muted?: boolean }) => (
  <div className="min-w-0">
    <p className="text-[0.6875rem] font-bold uppercase tracking-wider text-text-secondary">{label}</p>
    <p className={`mt-0.5 truncate text-sm font-semibold ${muted ? "text-text-secondary" : "text-text-primary"}`}>{value}</p>
  </div>
);

export function PeopleList({ people }: { people: Person[] }) {
  const [q, setQ] = useState("");
  const [filter, setFilter] = useState<(typeof FILTERS)[number][0]>("all");
  const [sort, setSort] = useState<(typeof SORTS)[number][0]>("new");

  const shown = useMemo(() => {
    const term = q.trim().toLowerCase();
    const list = people.filter((p) => {
      if (term && !`${p.name} ${p.email} ${p.phone ?? ""}`.toLowerCase().includes(term)) return false;
      if (filter === "active") return p.active7;
      if (filter === "phone") return !!p.phone;
      if (filter === "alerts") return p.alerts;
      if (filter === "backup") return !!p.backup;
      return true;
    });
    return sort === "entries" ? [...list].sort((a, b) => b.entries - a.entries) : list;
  }, [people, q, filter, sort]);

  return (
    <div>
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center">
        <label className="relative block flex-1">
          <svg className="pointer-events-none absolute left-4 top-1/2 -translate-y-1/2 text-text-secondary" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round"><circle cx="11" cy="11" r="7" /><path d="m20 20-3.5-3.5" /></svg>
          <input value={q} onChange={(e) => setQ(e.target.value)} placeholder="Search name, email or phone" className="h-12 w-full rounded-full border border-border bg-surface-2 pl-11 pr-4 text-sm font-medium text-text-primary outline-none transition focus:border-accent focus:ring-4 focus:ring-accent-subtle" />
        </label>
        <div className="flex gap-1.5 rounded-full bg-surface-3 p-1">
          {SORTS.map(([k, l]) => (
            <button key={k} type="button" onClick={() => setSort(k)} className={`h-9 rounded-full px-4 text-[0.8125rem] font-bold transition ${sort === k ? "bg-surface text-text-primary shadow-sm" : "text-text-secondary"}`}>{l}</button>
          ))}
        </div>
      </div>
      <div className="-mx-1 mt-3 flex gap-2 overflow-x-auto px-1 pb-1">
        {FILTERS.map(([k, l]) => <Chip key={k} on={filter === k} onClick={() => setFilter(k)}>{l}</Chip>)}
      </div>
      <p className="mt-4 text-[0.8125rem] text-text-secondary">{shown.length} of {people.length} people</p>

      <ul className="mt-3 space-y-3">
        {shown.map((p) => (
          <li key={p.id} className="rounded-3xl border border-border bg-surface-2 p-4 transition hover:border-accent-border sm:p-5">
            <div className="flex items-start gap-3.5">
              <div className="grid h-12 w-12 shrink-0 place-items-center rounded-2xl text-base font-extrabold text-white shadow-[0_10px_18px_-10px_rgba(15,18,32,0.6)]" style={{ background: `linear-gradient(145deg, hsl(${hue(p.email)} 78% 58%), hsl(${hue(p.email) + 28} 70% 42%))` }}>{initials(p.name)}</div>
              <div className="min-w-0 flex-1">
                <div className="flex flex-wrap items-center gap-x-2 gap-y-1">
                  <p className="truncate text-base font-extrabold tracking-tight text-text-primary">{p.name}</p>
                  {p.deleting && <span className="rounded-full bg-error-subtle px-2.5 py-0.5 text-[0.6875rem] font-bold text-error">Being deleted</span>}
                  {!p.verified && <span className="rounded-full bg-warning-subtle px-2.5 py-0.5 text-[0.6875rem] font-bold text-warning">Unverified</span>}
                </div>
                <p className="truncate text-sm text-text-secondary">{p.email}</p>
              </div>
              <div className="flex shrink-0 items-center gap-2 pt-1 text-[0.75rem] font-semibold text-text-secondary">
                <span className={`h-2.5 w-2.5 rounded-full ${p.lastTone === "now" ? "bg-income shadow-[0_0_0_4px_rgba(18,163,109,0.18)]" : p.lastTone === "week" ? "bg-accent" : p.lastTone === "old" ? "bg-warning" : "bg-surface-3 ring-1 ring-border-strong"}`} />
                <span className="hidden sm:inline">{p.lastTone === "never" ? "Never opened" : p.last}</span>
              </div>
            </div>

            <dl className="mt-4 grid grid-cols-2 gap-x-4 gap-y-3 border-t border-divider pt-4 sm:grid-cols-4 lg:grid-cols-6">
              <Fact label="Phone" value={p.phone ?? "Not given"} muted={!p.phone} />
              <Fact label="Birthday" value={p.birthday ?? "Not given"} muted={!p.birthday} />
              <Fact label="Joined" value={p.joined} />
              <Fact label="Last seen" value={p.lastTone === "never" ? "Never" : p.last} muted={p.lastTone === "never"} />
              <Fact label="Entries · accounts" value={`${p.entries.toLocaleString("en-IN")} · ${p.accounts}`} />
              <Fact label="Currency" value={p.currency} />
            </dl>

            <div className="mt-3.5 flex flex-wrap gap-2">
              <span className={`inline-flex h-7 items-center gap-1.5 rounded-full px-3 text-[0.75rem] font-bold ${p.alerts ? "bg-accent-subtle text-accent-text" : "bg-surface-3 text-text-secondary"}`}>{p.alerts ? "Alerts on" : "Alerts off"}</span>
              <span className={`inline-flex h-7 items-center rounded-full px-3 text-[0.75rem] font-bold ${p.backup ? "bg-accent-subtle text-accent-text" : "bg-surface-3 text-text-secondary"}`}>{p.backup ? `Backed up ${p.backup}` : "No backup"}</span>
              {p.verified && <span className="inline-flex h-7 items-center rounded-full bg-surface-3 px-3 text-[0.75rem] font-bold text-text-secondary">Email verified</span>}
            </div>
          </li>
        ))}
        {!shown.length && <li className="rounded-3xl bg-surface-2 p-8 text-center text-sm text-text-secondary">Nobody matches that.</li>}
      </ul>
    </div>
  );
}
