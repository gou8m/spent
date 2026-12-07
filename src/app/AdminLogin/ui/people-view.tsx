"use client";

import { useEffect, useMemo, useRef, useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { BadgeCheck, Bell, BellOff, ChevronRight, Cloud, Download, KeyRound, Mail, MailCheck, Pencil, RotateCcw, Search, Smartphone, Trash2, X } from "lucide-react";
import { adminEditPersonAction, adminPersonAction, type PersonOp, type WriteResult } from "@/actions/admin-write";
import { Avatar, CodeDialog, Modal, useToast } from "./kit";

export interface Person {
  id: string; name: string; email: string; phone: string | null; age: string | null; joined: string; last: string;
  tone: "now" | "week" | "old" | "never"; entries: number; accounts: number; currency: string; alerts: boolean;
  backup: string | null; verified: boolean; deleting: boolean; deletionDue: string | null; active7: boolean;
}

const FILTERS = [["all", "All"], ["active", "Active"], ["alerts", "Alerts on"], ["backup", "Backed up"], ["deleting", "Deleting"]] as const;
type Filter = (typeof FILTERS)[number][0];
const DOT = { now: "var(--ok)", week: "var(--accent)", old: "var(--warn)", never: "var(--faint)" };

const ACTION_TEXT: Record<PersonOp, { title: (n: string) => string; text: string; label: string; danger?: boolean }> = {
  reset: { title: (n) => `Send ${n} a password reset email?`, text: "They get a link to choose a new password. It works for one hour.", label: "Send" },
  "verify-resend": { title: (n) => `Resend ${n}'s verification email?`, text: "They get a new link to confirm their email address.", label: "Send" },
  "verify-mark": { title: (n) => `Mark ${n}'s email as verified?`, text: "Only do this if you know the address is theirs, for example they wrote to you from it.", label: "Mark verified" },
  "sign-out": { title: (n) => `Sign ${n} out of all phones?`, text: "Every phone signed in to this account is signed out, and its alerts stop until they sign in again.", label: "Sign out" },
  "delete-30": { title: (n) => `Delete ${n} in 30 days?`, text: "The account closes now. Everything is removed after 30 days unless they sign in and restore it. They get an email about it.", label: "Delete in 30 days", danger: true },
  "delete-now": { title: (n) => `Delete ${n} now?`, text: "Everything in this account is removed at once and cannot be brought back. They get a final email.", label: "Delete now", danger: true },
  restore: { title: (n) => `Restore ${n}'s account?`, text: "The deletion is cancelled and they can sign in again. They get an email about it.", label: "Restore" },
};

function Marks({ p }: { p: Person }) {
  return (
    <span className="ad-marks" aria-label={`${p.verified ? "Email verified" : "Email not verified"}, alerts ${p.alerts ? "on" : "off"}, ${p.backup ? `backed up ${p.backup}` : "no backup"}`}>
      <span className={p.verified ? "on" : ""} title={p.verified ? "Email verified" : "Email not verified"}><BadgeCheck size={15} strokeWidth={2} /></span>
      <span className={p.alerts ? "on" : ""} title={p.alerts ? "Phone alerts on" : "Phone alerts off"}>{p.alerts ? <Bell size={15} strokeWidth={2} /> : <BellOff size={15} strokeWidth={2} />}</span>
      <span className={p.backup ? "on" : ""} title={p.backup ? `Backed up ${p.backup}` : "No backup"}><Cloud size={15} strokeWidth={2} /></span>
    </span>
  );
}

export function PeopleView({ people, secret, currencies }: { people: Person[]; secret: string; currencies: { code: string; label: string }[] }) {
  const router = useRouter();
  const [toast, showToast] = useToast();
  const [q, setQ] = useState("");
  const [filter, setFilter] = useState<Filter>("all");
  const [selId, setSelId] = useState<string | null>(people[0]?.id ?? null);
  const [confirm, setConfirm] = useState<PersonOp | null>(null);
  const [editing, setEditing] = useState(false);
  const [exporting, setExporting] = useState(false);
  const panelRef = useRef<HTMLDivElement>(null);

  const shown = useMemo(() => {
    const term = q.trim().toLowerCase();
    return people.filter((p) => {
      if (term && !`${p.name} ${p.email}`.toLowerCase().includes(term)) return false;
      if (filter === "active") return p.active7;
      if (filter === "alerts") return p.alerts;
      if (filter === "backup") return !!p.backup;
      if (filter === "deleting") return p.deleting;
      return true;
    });
  }, [people, q, filter]);
  const sel = people.find((p) => p.id === selId) ?? null;

  const pick = (id: string) => {
    setSelId(id);
    if (window.matchMedia("(max-width: 1180px)").matches) requestAnimationFrame(() => panelRef.current?.scrollIntoView({ behavior: "smooth", block: "start" }));
  };

  const download = async (code: string): Promise<WriteResult> => {
    const body = new FormData();
    body.set("code", code);
    const res = await fetch(`/AdminLogin/${secret}/export`, { method: "POST", body });
    if (res.status === 403) return { error: "That code is not right. Use the next one from your app." };
    if (!res.ok) return { error: "The download did not start. Sign in again if this keeps happening." };
    const blob = await res.blob();
    const a = document.createElement("a");
    a.href = URL.createObjectURL(blob);
    a.download = `spent-people-${new Date().toISOString().slice(0, 10)}.xlsx`;
    a.click();
    URL.revokeObjectURL(a.href);
    return { ok: true, message: "Download started" };
  };

  return (
    <>
      <div className="ad-top">
        <div><h1>People</h1><p>{people.length} accounts · emails and phones are hidden on screen</p></div>
        <button type="button" className="ad-btn" onClick={() => setExporting(true)}><Download size={16} strokeWidth={2} /> Excel</button>
      </div>

      <div className="ad-toolbar">
        <label className="ad-search"><Search size={16} strokeWidth={2} /><input value={q} onChange={(e) => setQ(e.target.value)} placeholder="Search people" aria-label="Search people" /></label>
        <div className="ad-seg" role="group" aria-label="Filter">
          {FILTERS.map(([k, l]) => <button key={k} type="button" aria-pressed={filter === k} onClick={() => setFilter(k)}>{l}</button>)}
        </div>
      </div>

      <div className="ad-split">
        <div className="ad-table" aria-label="People">
          <div className="ad-tr head" aria-hidden="true">
            <span>Person</span><span className="wide-only">Last active</span><span className="wide-only">Joined</span><span className="wide-only">Entries</span><span className="wide-only">Cur.</span><span>Status</span><span />
          </div>
          {shown.map((p) => (
            <button key={p.id} type="button" className={`ad-tr ${p.id === selId ? "sel" : ""}`} onClick={() => pick(p.id)} aria-pressed={p.id === selId}>
              <span className="ad-who"><Avatar name={p.name} seed={p.email} /><span style={{ minWidth: 0 }}><b>{p.name}</b><small>{p.email}</small></span></span>
              <span className="ad-pres wide-only"><span className="ad-pd" style={{ background: DOT[p.tone] }} />{p.last}</span>
              <span className="ad-mut wide-only">{p.joined}</span>
              <span className="ad-num wide-only">{p.entries.toLocaleString("en-IN")}</span>
              <span className="ad-mut wide-only">{p.currency}</span>
              {p.deleting ? <span className="ad-chip red">Deleting</span> : <Marks p={p} />}
              <span style={{ color: "var(--faint)", display: "flex" }}><ChevronRight size={16} strokeWidth={2} /></span>
            </button>
          ))}
          {!shown.length && <div className="ad-empty">Nobody matches that.</div>}
        </div>

        <div ref={panelRef}>
          {sel ? (
            <div className="ad-panel" aria-label={`Details for ${sel.name}`}>
              <div className="ad-ph">
                <Avatar name={sel.name} seed={sel.email} size={48} />
                <div style={{ flex: 1, minWidth: 0 }}><b>{sel.name}</b><small>{sel.email}</small></div>
                <button type="button" className="ad-btn sm ghost" aria-label="Close" onClick={() => setSelId(null)}><X size={16} strokeWidth={2} /></button>
              </div>
              <div className="ad-sec">
                <h4>Details <button type="button" className="ad-btn sm" style={{ textTransform: "none", letterSpacing: 0 }} onClick={() => setEditing(true)} disabled={sel.deleting}><Pencil size={14} strokeWidth={2} /> Edit</button></h4>
                <div className="ad-kv">
                  {[["Phone", sel.phone ?? "Not given"], ["Age", sel.age ?? "Not given"], ["Currency", sel.currency], ["Joined", sel.joined], ["Entries", sel.entries.toLocaleString("en-IN")], ["Accounts", String(sel.accounts)], ["Last active", sel.tone === "never" ? "Never opened" : sel.last], ["Backup", sel.backup ?? "None yet"]].map(([k, v]) => (
                    <div key={k}><small>{k}</small><span>{v}</span></div>
                  ))}
                </div>
              </div>
              {sel.deleting ? (
                <div className="ad-sec">
                  <h4>Being deleted</h4>
                  <p className="ad-note">This account closes for good on {sel.deletionDue}. Until then it can be restored, or removed at once.</p>
                  <div className="ad-grid2" style={{ gap: 10, marginTop: 14 }}>
                    <button type="button" className="ad-btn" onClick={() => setConfirm("restore")}><RotateCcw size={15} strokeWidth={2} /> Restore</button>
                    <button type="button" className="ad-btn danger" onClick={() => setConfirm("delete-now")}><Trash2 size={15} strokeWidth={2} /> Delete now</button>
                  </div>
                </div>
              ) : (
                <>
                  <div className="ad-sec">
                    <h4>Account help <span className="ad-lock">Each asks for a code</span></h4>
                    <div className="ad-acts">
                      <button type="button" className="ad-act" onClick={() => setConfirm("reset")}><KeyRound size={17} strokeWidth={2} />Send a password reset email<span className="end"><ChevronRight size={16} strokeWidth={2} /></span></button>
                      {sel.verified ? (
                        <div className="ad-act" style={{ cursor: "default" }}><MailCheck size={17} strokeWidth={2} />Email is verified<span className="end"><span className="ad-chip ok">Verified</span></span></div>
                      ) : (
                        <>
                          <button type="button" className="ad-act" onClick={() => setConfirm("verify-resend")}><MailCheck size={17} strokeWidth={2} />Resend the verification email<span className="end"><ChevronRight size={16} strokeWidth={2} /></span></button>
                          <button type="button" className="ad-act" onClick={() => setConfirm("verify-mark")}><BadgeCheck size={17} strokeWidth={2} />Mark the email verified<span className="end"><ChevronRight size={16} strokeWidth={2} /></span></button>
                        </>
                      )}
                      <Link className="ad-act" href={`/AdminLogin/${secret}?view=email&to=${sel.id}`} prefetch={false}><Mail size={17} strokeWidth={2} />Write to {sel.name.split(" ")[0]}<span className="end"><ChevronRight size={16} strokeWidth={2} /></span></Link>
                      <button type="button" className="ad-act" onClick={() => setConfirm("sign-out")}><Smartphone size={17} strokeWidth={2} />Sign out of all phones<span className="end"><ChevronRight size={16} strokeWidth={2} /></span></button>
                    </div>
                  </div>
                  <div className="ad-sec">
                    <h4>Delete account</h4>
                    <p className="ad-note">Closes the account now and removes everything after 30 days. The person can restore it by signing in.</p>
                    <div className="ad-grid2" style={{ gap: 10, marginTop: 14 }}>
                      <button type="button" className="ad-btn danger" onClick={() => setConfirm("delete-30")}>Delete in 30 days</button>
                      <button type="button" className="ad-btn danger" onClick={() => setConfirm("delete-now")}><Trash2 size={15} strokeWidth={2} /> Delete now</button>
                    </div>
                  </div>
                </>
              )}
            </div>
          ) : (
            <div className="ad-panel"><div className="ad-empty">Choose a person to see their details and actions.</div></div>
          )}
        </div>
      </div>

      {sel && confirm && (
        <CodeDialog
          title={ACTION_TEXT[confirm].title(sel.name)}
          text={ACTION_TEXT[confirm].text}
          actionLabel={ACTION_TEXT[confirm].label}
          danger={ACTION_TEXT[confirm].danger}
          onCancel={() => setConfirm(null)}
          onConfirm={(code) => adminPersonAction(secret, code, sel.id, confirm)}
          onDone={(r) => {
            if (confirm === "delete-now") setSelId(null);
            setConfirm(null);
            showToast(r.message ?? "Done");
            router.refresh();
          }}
        />
      )}
      {sel && editing && (
        <EditPerson person={sel} secret={secret} currencies={currencies} onClose={() => setEditing(false)} onSaved={() => { setEditing(false); showToast("Saved"); router.refresh(); }} />
      )}
      {exporting && (
        <CodeDialog
          title="Download everyone as Excel?"
          text="The file has full names, emails, phones and dates of birth. Keep it somewhere safe and delete it when you are done."
          actionLabel="Download"
          onCancel={() => setExporting(false)}
          onConfirm={download}
          onDone={(r) => { setExporting(false); showToast(r.message ?? "Done"); }}
        />
      )}
      {toast}
    </>
  );
}

function EditPerson({ person, secret, currencies, onClose, onSaved }: { person: Person; secret: string; currencies: { code: string; label: string }[]; onClose: () => void; onSaved: () => void }) {
  const [name, setName] = useState(person.name);
  const [phone, setPhone] = useState("");
  const [dob, setDob] = useState("");
  const [currency, setCurrency] = useState(person.currency);
  const [asking, setAsking] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const first = useRef<HTMLInputElement>(null);
  useEffect(() => { first.current?.focus(); }, []);

  if (asking) {
    return (
      <CodeDialog
        title={`Save changes to ${person.name}?`}
        text="The new details are saved to their account straight away."
        actionLabel="Save"
        onCancel={() => setAsking(false)}
        onConfirm={async (code) => {
          const r = await adminEditPersonAction(secret, code, person.id, { name, phone, dateOfBirth: dob, currency });
          if (r.error && !/code|session|Too many/i.test(r.error)) { setAsking(false); setError(r.error); return { ok: true, message: "" }; }
          return r;
        }}
        onDone={(r) => { if (r.message) onSaved(); }}
      />
    );
  }
  return (
    <Modal onClose={onClose} label={`Edit ${person.name}`} wide>
      <h3 style={{ marginTop: 0 }}>Edit {person.name}</h3>
      <p>The email stays as it is: it is how they sign in. Leave phone or date of birth empty to keep what is saved.</p>
      <form
        onSubmit={(e) => { e.preventDefault(); setError(null); if (!name.trim()) return setError("Enter a name."); setAsking(true); }}
        style={{ display: "grid", gap: 14, marginTop: 20 }}
      >
        <label className="ad-field"><span>Name</span><input ref={first} className="ad-input" value={name} onChange={(e) => setName(e.target.value)} maxLength={60} required /></label>
        <div className="ad-grid2" style={{ gap: 12 }}>
          <label className="ad-field"><span>Phone</span><input className="ad-input" value={phone} onChange={(e) => setPhone(e.target.value)} placeholder={person.phone ? `Now ${person.phone}` : "Not given"} inputMode="tel" /></label>
          <label className="ad-field"><span>Date of birth</span><input className="ad-input" type="date" value={dob} onChange={(e) => setDob(e.target.value)} aria-describedby="dob-now" /></label>
        </div>
        <p id="dob-now" style={{ margin: "-6px 0 0", fontSize: 12 }}>{person.age ? `Saved now: ${person.age}.` : "No date of birth saved."}</p>
        <label className="ad-field"><span>Currency</span>
          <select className="ad-input" value={currency} onChange={(e) => setCurrency(e.target.value)}>
            {currencies.map((c) => <option key={c.code} value={c.code}>{c.code} · {c.label}</option>)}
          </select>
        </label>
        {error && <p className="ad-error" role="alert" style={{ margin: 0 }}>{error}</p>}
        <div className="ad-mfoot" style={{ marginTop: 6 }}>
          <button type="button" className="ad-btn" onClick={onClose}>Cancel</button>
          <button type="submit" className="ad-btn primary">Save with code</button>
        </div>
      </form>
    </Modal>
  );
}
