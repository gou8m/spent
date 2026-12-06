"use client";

import { useEffect, useMemo, useRef, useState } from "react";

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
  ["all", "All"],
  ["active", "Active this week"],
  ["phone", "Has phone"],
  ["alerts", "Alerts on"],
  ["backup", "Backed up"],
] as const;

/** One column template, shared by the header and every row, so the columns line up on wide screens. */
const TABLE = "xl:grid-cols-[minmax(0,2.3fr)_minmax(0,1.05fr)_minmax(0,1.1fr)_minmax(0,1fr)_minmax(0,1fr)_minmax(0,0.6fr)_minmax(0,0.55fr)_minmax(0,0.5fr)_minmax(0,1.1fr)]";

const HUES = [222, 262, 158, 28, 340, 190, 290, 45];
const hue = (s: string) => HUES[[...s].reduce((a, c) => a + c.charCodeAt(0), 0) % HUES.length];
const initials = (name: string) => name.split(/\s+/).filter(Boolean).slice(0, 2).map((w) => w[0]?.toUpperCase()).join("") || "?";

const Svg = ({ children, size = 14 }: { children: React.ReactNode; size?: number }) => (
  <svg width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">{children}</svg>
);

/** Three small, quiet marks: email verified, alerts, backup. Colour only when something is on. */
function Marks({ p, className = "" }: { p: Person; className?: string }) {
  return (
    <span className={`items-center gap-2.5 ${className}`}>
      <span title={p.verified ? "Email verified" : "Email not verified"} className={p.verified ? "text-accent-text" : "text-warning"}>
        <Svg><path d="M3.85 8.62a4 4 0 0 1 4.78-4.77 4 4 0 0 1 6.74 0 4 4 0 0 1 4.78 4.78 4 4 0 0 1 0 6.74 4 4 0 0 1-4.77 4.78 4 4 0 0 1-6.75 0 4 4 0 0 1-4.78-4.77 4 4 0 0 1 0-6.76Z" />{p.verified ? <path d="m9 12 2 2 4-4" /> : <path d="M12 8v4M12 16h.01" />}</Svg>
        <span className="sr-only">{p.verified ? "Email verified" : "Email not verified"}</span>
      </span>
      <span title={p.alerts ? "Phone alerts on" : "Phone alerts off"} className={p.alerts ? "text-accent-text" : "text-text-secondary/50"}>
        <Svg><path d="M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9M10.3 21a1.94 1.94 0 0 0 3.4 0" />{!p.alerts && <path d="m3 3 18 18" />}</Svg>
        <span className="sr-only">{p.alerts ? "Phone alerts on" : "Phone alerts off"}</span>
      </span>
      <span title={p.backup ? `Backed up ${p.backup}` : "No backup"} className={`inline-flex items-center gap-1 ${p.backup ? "text-text-primary" : "text-text-secondary/50"}`}>
        <Svg><path d="M17.5 19H9a7 7 0 1 1 6.71-9h1.79a4.5 4.5 0 1 1 0 9Z" /></Svg>
        {p.backup ? <span className="text-[0.6875rem] font-medium text-text-secondary">{p.backup}</span> : <span className="sr-only">No backup</span>}
      </span>
    </span>
  );
}

function Presence({ p }: { p: Person }) {
  const dot = p.lastTone === "now" ? "bg-income" : p.lastTone === "week" ? "bg-accent" : p.lastTone === "old" ? "bg-warning/80" : "bg-text-secondary/40";
  return (
    <span className="inline-flex items-center gap-1.5 whitespace-nowrap text-xs text-text-secondary">
      <span className={`h-1.5 w-1.5 rounded-full ${dot}`} />
      {p.lastTone === "never" ? "Never opened" : p.lastTone === "now" ? `Active · ${p.last}` : p.last}
    </span>
  );
}

/** Small label above a value. On wide screens the column header carries the label instead, so rows stay clean. */
const Cell = ({ label, children, muted, className = "" }: { label: string; children: React.ReactNode; muted?: boolean; className?: string }) => (
  <div className={`min-w-0 ${className}`}>
    <p className="text-[0.625rem] font-semibold uppercase tracking-[0.08em] text-text-secondary/70 xl:hidden">{label}</p>
    <p className={`text-[0.75rem] font-medium tabular-nums md:truncate md:text-[0.8125rem] ${muted ? "text-text-secondary/60" : "text-text-primary"}`}>{children}</p>
  </div>
);

function Menu({ p }: { p: Person }) {
  const [open, setOpen] = useState(false);
  const [done, setDone] = useState<string | null>(null);
  const box = useRef<HTMLDivElement>(null);
  useEffect(() => {
    if (!open) return;
    const away = (e: MouseEvent) => { if (!box.current?.contains(e.target as Node)) setOpen(false); };
    const esc = (e: KeyboardEvent) => { if (e.key === "Escape") setOpen(false); };
    document.addEventListener("mousedown", away);
    document.addEventListener("keydown", esc);
    return () => { document.removeEventListener("mousedown", away); document.removeEventListener("keydown", esc); };
  }, [open]);
  const copy = async (label: string, text: string) => {
    try { await navigator.clipboard.writeText(text); setDone(label); setTimeout(() => { setDone(null); setOpen(false); }, 900); } catch { setOpen(false); }
  };
  return (
    <div ref={box} className="absolute right-1.5 top-2.5 xl:top-1/2 xl:-translate-y-1/2">
      <button type="button" aria-label={`Actions for ${p.name}`} aria-haspopup="menu" aria-expanded={open} onClick={() => setOpen((o) => !o)}
        className="grid h-9 w-9 place-items-center rounded-lg text-text-secondary outline-none transition hover:bg-surface-3 hover:text-text-primary focus-visible:ring-2 focus-visible:ring-accent active:scale-95">
        <svg width="16" height="16" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><circle cx="12" cy="5" r="1.7" /><circle cx="12" cy="12" r="1.7" /><circle cx="12" cy="19" r="1.7" /></svg>
      </button>
      {open && (
        <div role="menu" className="absolute right-0 z-20 mt-1 w-48 overflow-hidden rounded-xl border border-border bg-surface p-1 shadow-[0_18px_40px_-16px_rgba(0,0,0,0.6)]">
          {([["Copy name", p.name], ["Copy hidden email", p.email], ["Copy user ID", p.id]] as const).map(([label, text]) => (
            <button key={label} role="menuitem" type="button" onClick={() => copy(label, text)} className="flex h-9 w-full items-center rounded-lg px-3 text-left text-[0.8125rem] font-medium text-text-primary outline-none transition hover:bg-surface-3 focus-visible:bg-surface-3">
              {done === label ? "Copied" : label}
            </button>
          ))}
        </div>
      )}
    </div>
  );
}

function Row({ p }: { p: Person }) {
  const [open, setOpen] = useState(false);
  return (
    <li className="relative border-b border-divider last:border-b-0">
      <button type="button" aria-expanded={open} onClick={() => setOpen((o) => !o)}
        className={`grid w-full grid-cols-[minmax(0,1fr)_auto] items-center gap-x-4 gap-y-3 py-3 pl-3 pr-11 text-left outline-none transition-colors hover:bg-surface-2/70 focus-visible:bg-surface-2 active:bg-surface-2 md:grid-cols-[minmax(0,1fr)_auto] ${TABLE}`}>
        {/* Who */}
        <span className="flex min-w-0 items-center gap-3">
          <span className="grid h-9 w-9 shrink-0 place-items-center rounded-full text-[0.8125rem] font-bold text-white" style={{ background: `linear-gradient(145deg, hsl(${hue(p.email)} 55% 50%), hsl(${hue(p.email) + 24} 50% 38%))` }}>{initials(p.name)}</span>
          <span className="min-w-0">
            <span className="flex items-center gap-2">
              <span className="truncate text-sm font-semibold text-text-primary">{p.name}</span>
              {p.deleting && <span className="shrink-0 rounded px-1.5 py-px text-[0.625rem] font-semibold uppercase tracking-wide text-error ring-1 ring-error/40">Deleting</span>}
              <Marks p={p} className="hidden md:flex xl:hidden" />
            </span>
            <span className="block truncate text-xs text-text-secondary">{p.email}</span>
          </span>
        </span>
        {/* Presence: its own line on phones (with the marks), beside the person on tablets, a column on wide screens */}
        <span className="col-span-full row-start-2 flex items-center justify-between gap-3 md:col-span-1 md:col-start-2 md:row-start-1 md:justify-self-end xl:col-start-auto xl:row-start-auto xl:justify-self-start">
          <Presence p={p} />
          <Marks p={p} className="flex md:hidden" />
        </span>
        {/* Account facts: a 3-column grid on phones, one row of six on tablets, table columns on wide screens */}
        <span className="col-span-full row-start-3 grid grid-cols-3 gap-x-2 gap-y-2.5 md:row-start-2 md:grid-cols-6 md:gap-x-3 xl:row-start-auto xl:contents">
          <Cell label="Phone" muted={!p.phone}>{p.phone ?? "Not given"}</Cell>
          <Cell label="Birthday" muted={!p.birthday}>{p.birthday ?? "Not given"}</Cell>
          <Cell label="Joined">{p.joined}</Cell>
          <Cell label="Entries">{p.entries.toLocaleString("en-IN")}</Cell>
          <Cell label="Accounts">{p.accounts}</Cell>
          <Cell label="Currency">{p.currency}</Cell>
        </span>
        <Marks p={p} className="hidden xl:order-last xl:flex" />
      </button>
      <Menu p={p} />
      {open && (
        <dl className="grid grid-cols-2 gap-x-6 gap-y-3 border-t border-divider bg-surface-2/50 px-4 py-4 text-[0.8125rem] sm:grid-cols-3 lg:grid-cols-4 xl:pl-[3.75rem]">
          {([
            ["Email", p.email], ["Phone", p.phone ?? "Not given"], ["Birthday", p.birthday ?? "Not given"], ["Joined", p.joined],
            ["Last seen", p.lastTone === "never" ? "Never opened the app" : p.last], ["Entries", p.entries.toLocaleString("en-IN")], ["Accounts", String(p.accounts)], ["Currency", p.currency],
            ["Email", p.verified ? "Verified" : "Not verified"], ["Phone alerts", p.alerts ? "On" : "Off"], ["Backup", p.backup ? `Last ${p.backup}` : "None yet"], ["User ID", p.id],
          ] as const).map(([k, v], i) => (
            <div key={i} className="min-w-0">
              <dt className="text-[0.625rem] font-semibold uppercase tracking-[0.08em] text-text-secondary/70">{k === "Email" && i === 8 ? "Email status" : k}</dt>
              <dd className={`mt-0.5 break-words font-medium text-text-primary ${k === "User ID" ? "font-mono text-[0.6875rem] text-text-secondary" : ""}`}>{v}</dd>
            </div>
          ))}
        </dl>
      )}
    </li>
  );
}

export function PeopleList({ people }: { people: Person[] }) {
  const [q, setQ] = useState("");
  const [filter, setFilter] = useState<(typeof FILTERS)[number][0]>("all");
  const [sort, setSort] = useState<"new" | "entries" | "seen">("new");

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
    if (sort === "entries") return [...list].sort((a, b) => b.entries - a.entries);
    if (sort === "seen") return [...list].sort((a, b) => Number(b.lastTone === "now") - Number(a.lastTone === "now") || Number(b.active7) - Number(a.active7));
    return list;
  }, [people, q, filter, sort]);

  return (
    <div>
      <div className="flex flex-col gap-2.5 md:flex-row md:items-center">
        <label className="relative block md:max-w-sm md:flex-1">
          <svg className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-text-secondary" width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" aria-hidden="true"><circle cx="11" cy="11" r="7" /><path d="m20 20-3.5-3.5" /></svg>
          <input value={q} onChange={(e) => setQ(e.target.value)} placeholder="Search people" aria-label="Search people" className="h-10 w-full rounded-lg border border-border bg-surface-2 pl-9 pr-3 text-[0.8125rem] font-medium text-text-primary outline-none transition placeholder:text-text-secondary/70 focus:border-accent focus:ring-2 focus:ring-accent-subtle" />
        </label>
        <div className="-mx-1 flex flex-1 gap-1.5 overflow-x-auto px-1 md:mx-0 md:px-0">
          {FILTERS.map(([k, l]) => (
            <button key={k} type="button" onClick={() => setFilter(k)} aria-pressed={filter === k}
              className={`h-8 shrink-0 rounded-md px-3 text-xs font-semibold outline-none transition focus-visible:ring-2 focus-visible:ring-accent ${filter === k ? "bg-surface-3 text-text-primary ring-1 ring-border-strong" : "text-text-secondary hover:bg-surface-2 hover:text-text-primary"}`}>{l}</button>
          ))}
        </div>
        <select value={sort} onChange={(e) => setSort(e.target.value as typeof sort)} aria-label="Sort people" className="h-10 rounded-lg border border-border bg-surface-2 px-3 text-[0.8125rem] font-medium text-text-primary outline-none focus:border-accent md:h-8 md:text-xs">
          <option value="new">Newest first</option>
          <option value="entries">Most entries</option>
          <option value="seen">Recently active</option>
        </select>
      </div>

      <p className="mt-3 text-xs text-text-secondary">{shown.length} of {people.length} people</p>

      <div className="mt-2 overflow-hidden rounded-xl border border-border">
        <div aria-hidden="true" className={`hidden items-center gap-x-4 border-b border-divider bg-surface-2/60 py-2 pl-3 pr-12 text-[0.625rem] font-semibold uppercase tracking-[0.08em] text-text-secondary/70 xl:grid ${TABLE}`}>
          <span>Person</span><span>Last active</span><span>Phone</span><span>Birthday</span><span>Joined</span><span>Entries</span><span>Accts</span><span>Cur.</span><span>Status</span>
        </div>
        <ul>
          {shown.map((p) => <Row key={p.id} p={p} />)}
          {!shown.length && <li className="px-4 py-10 text-center text-sm text-text-secondary">Nobody matches that.</li>}
        </ul>
      </div>
    </div>
  );
}
