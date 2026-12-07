"use client";

import { useMemo, useState } from "react";
import { useRouter } from "next/navigation";
import { Braces, KeyRound, Mail, Send, Sparkles } from "lucide-react";
import { adminSendEmailAction } from "@/actions/admin-write";
import { adminMessage } from "@/lib/email-admin-message";
import { CodeDialog, useToast } from "./kit";

export interface Recipient { id: string; name: string; email: string }
export interface SentGroup { kind: string; sent: number; delivered: number; bounced: number; when: string }

const ICON = (kind: string) => (kind.startsWith("message:") ? <Send size={16} strokeWidth={2} /> : /reset|password/i.test(kind) ? <KeyRound size={16} strokeWidth={2} /> : /new look/i.test(kind) ? <Sparkles size={16} strokeWidth={2} /> : <Mail size={16} strokeWidth={2} />);

export function EmailView({ secret, recipients, everyoneCount, preselect, recent }: { secret: string; recipients: Recipient[]; everyoneCount: number; preselect: string | null; recent: SentGroup[] }) {
  const router = useRouter();
  const [toast, showToast] = useToast();
  const [mode, setMode] = useState<"one" | "all">(preselect ? "one" : "all");
  const [to, setTo] = useState(preselect ?? recipients[0]?.id ?? "");
  const [subject, setSubject] = useState("");
  const [body, setBody] = useState("Hi {first name},\n\n\n\nThank you for using Spent.");
  const [asking, setAsking] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const person = recipients.find((r) => r.id === to);
  const sampleName = mode === "one" ? person?.name ?? "there" : recipients[0]?.name ?? "there";
  const preview = useMemo(() => adminMessage(subject || "Your subject", body, sampleName).html, [subject, body, sampleName]);
  const count = mode === "all" ? everyoneCount : 1;

  const submit = () => {
    setError(null);
    if (!subject.trim()) return setError("Write a subject.");
    if (!body.trim()) return setError("Write a message.");
    if (mode === "one" && !person) return setError("Choose who to send it to.");
    setAsking(true);
  };

  return (
    <>
      <div className="ad-top"><div><h1>Email</h1><p>Every message is logged, and sending asks for a code.</p></div></div>
      <div className="ad-grid2 ad-mt-lg" style={{ alignItems: "start" }}>
        <form className="ad-card" style={{ display: "grid", gap: 16 }} onSubmit={(e) => { e.preventDefault(); submit(); }}>
          <div className="ad-field"><span>To</span>
            <div className="ad-seg" role="group" aria-label="Recipients" style={{ alignSelf: "flex-start" }}>
              <button type="button" aria-pressed={mode === "one"} onClick={() => setMode("one")}>One person</button>
              <button type="button" aria-pressed={mode === "all"} onClick={() => setMode("all")}>Everyone · {everyoneCount}</button>
            </div>
          </div>
          {mode === "one" && (
            <label className="ad-field"><span>Person</span>
              <select className="ad-input" value={to} onChange={(e) => setTo(e.target.value)}>
                {recipients.map((r) => <option key={r.id} value={r.id}>{r.name} · {r.email}</option>)}
              </select>
            </label>
          )}
          <label className="ad-field"><span>Subject</span><input className="ad-input" value={subject} onChange={(e) => setSubject(e.target.value)} maxLength={120} placeholder="A small update to Spent." /></label>
          <label className="ad-field"><span>Message</span><textarea className="ad-input" value={body} onChange={(e) => setBody(e.target.value)} maxLength={5000} rows={9} /></label>
          {error && <p className="ad-error" role="alert" style={{ margin: 0 }}>{error}</p>}
          <div className="ad-row-between" style={{ marginTop: 0 }}>
            <span className="ad-chip"><Braces size={13} strokeWidth={2} /> {"{first name}"} is filled in for each person</span>
            <button type="submit" className="ad-btn primary"><Send size={15} strokeWidth={2} /> Send to {count} {count === 1 ? "person" : "people"}</button>
          </div>
        </form>
        <div className="ad-card">
          <h3>Preview</h3><div className="ad-sub">As {sampleName.split(" ")[0]} will see it</div>
          <iframe title="Email preview" srcDoc={preview} sandbox="" style={{ width: "100%", height: 520, border: 0, borderRadius: 12, marginTop: 14, background: "#F4F5F8" }} />
        </div>
      </div>

      <div className="ad-card ad-mt">
        <h3>Recently sent</h3><div className="ad-sub">Delivered and bounced come back from the mail service</div>
        <div className="ad-log">
          {recent.length === 0 && <p className="ad-note">Nothing sent yet.</p>}
          {recent.map((g, i) => (
            <div key={i} className="ad-lr">
              <span style={{ color: "var(--accent)", display: "flex" }}>{ICON(g.kind)}</span>
              <div><b>{g.kind.replace(/^message: /, "")}</b><span>{g.sent} sent · {g.delivered} delivered{g.bounced ? ` · ${g.bounced} bounced` : ""}</span></div>
              <span>{g.when}</span>
            </div>
          ))}
        </div>
      </div>

      {asking && (
        <CodeDialog
          title={mode === "all" ? `Send to ${everyoneCount} people?` : `Send to ${person?.name}?`}
          text={`“${subject.trim()}” goes out now. It cannot be called back once sent.`}
          actionLabel="Send"
          onCancel={() => setAsking(false)}
          onConfirm={async (code) => {
            const r = await adminSendEmailAction(secret, code, { to: mode === "all" ? "all" : to, subject, body });
            if (r.error && !/code|session|Too many/i.test(r.error)) { setAsking(false); setError(r.error); return { ok: true }; }
            return r;
          }}
          onDone={(r) => {
            setAsking(false);
            if (r.message) { showToast(r.message); setSubject(""); router.refresh(); }
          }}
        />
      )}
      {toast}
    </>
  );
}
