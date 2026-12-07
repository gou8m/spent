"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import { Copy, KeyRound, Link2, LogOut, MonitorSmartphone, Smartphone } from "lucide-react";
import { adminChangeLinkAction, adminChangePasswordAction, adminFinishAuthenticatorResetAction, adminStartAuthenticatorResetAction } from "@/actions/admin-write";
import { adminSignOutEverywhereAction } from "@/actions/admin";
import { CodeBoxes, CodeDialog, Modal, useToast } from "./kit";

export interface AuditRow { event: string; ip: string; when: string; bad: boolean }

export function SecurityView({ secret, dates, sessionLeft, browser, audit }: {
  secret: string; dates: { password: string; link: string; authenticator: string }; sessionLeft: string; browser: string; audit: AuditRow[];
}) {
  const router = useRouter();
  const [toast, showToast] = useToast();
  const [step, setStep] = useState<null | "password" | "password-code" | "link" | "link-done" | "auth" | "auth-new">(null);
  const [pw, setPw] = useState({ password: "", confirm: "" });
  const [pwError, setPwError] = useState<string | null>(null);
  const [newUrl, setNewUrl] = useState("");
  const [qr, setQr] = useState<{ svg: string; secret: string } | null>(null);
  const [newCode, setNewCode] = useState("");
  const [authError, setAuthError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const copy = async (text: string) => { try { await navigator.clipboard.writeText(text); showToast("Copied"); } catch { showToast("Could not copy. Select and copy it by hand."); } };

  const finishAuth = async () => {
    if (newCode.length !== 6 || busy) return;
    setBusy(true);
    setAuthError(null);
    const r = await adminFinishAuthenticatorResetAction(secret, newCode);
    setBusy(false);
    if (r.error) { setAuthError(r.error); setNewCode(""); return; }
    setStep(null);
    setQr(null);
    showToast(r.message ?? "Authenticator replaced");
    router.refresh();
  };

  return (
    <>
      <div className="ad-top">
        <div><h1>Security</h1><p>Three locks: the private link, the password and the authenticator code.</p></div>
        <form action={adminSignOutEverywhereAction}><input type="hidden" name="key" value={secret} /><button type="submit" className="ad-btn danger"><LogOut size={15} strokeWidth={2} /> Sign out everywhere</button></form>
      </div>
      <div className="ad-grid2 ad-mt-lg" style={{ alignItems: "start" }}>
        <div className="ad-card">
          <h3>Sign-in</h3>
          <div style={{ marginTop: 6 }}>
            <div className="ad-setrow"><span style={{ color: "var(--accent)", display: "flex" }}><KeyRound size={18} strokeWidth={2} /></span><div><b>Password</b><small>Changed {dates.password}</small></div><button type="button" className="ad-btn sm" onClick={() => { setPw({ password: "", confirm: "" }); setPwError(null); setStep("password"); }}>Change</button></div>
            <div className="ad-setrow"><span style={{ color: "var(--accent)", display: "flex" }}><Link2 size={18} strokeWidth={2} /></span><div><b>Private link</b><small>Changed {dates.link}. A new link makes the old one show &ldquo;not found&rdquo;.</small></div><button type="button" className="ad-btn sm" onClick={() => setStep("link")}>Change</button></div>
            <div className="ad-setrow"><span style={{ color: "var(--accent)", display: "flex" }}><Smartphone size={18} strokeWidth={2} /></span><div><b>Authenticator</b><small>Set {dates.authenticator} · each code works once</small></div><button type="button" className="ad-btn sm" onClick={() => setStep("auth")}>Replace</button></div>
            <div className="ad-setrow"><span style={{ color: "var(--ok)", display: "flex" }}><MonitorSmartphone size={18} strokeWidth={2} /></span><div><b>This browser</b><small>{browser} · {sessionLeft} left of 2 h</small></div><span className="ad-chip ok">Current</span></div>
          </div>
        </div>
        <div className="ad-card">
          <h3>Activity</h3><div className="ad-sub">Every sign-in, change and download</div>
          <div className="ad-log">
            {audit.length === 0 && <p className="ad-note">Nothing yet.</p>}
            {audit.map((a, i) => (
              <div key={i} className="ad-lr">
                <span className="ad-pd" style={{ width: 7, height: 7, background: a.bad ? "var(--danger)" : "var(--ok)" }} />
                <div><b style={a.bad ? { color: "var(--danger)" } : undefined}>{a.event}</b></div>
                <span style={{ textAlign: "right" }}>{a.when}<br />{a.ip}</span>
              </div>
            ))}
          </div>
        </div>
      </div>

      {step === "password" && (
        <Modal onClose={() => setStep(null)} label="Change the dashboard password">
          <div className="ico"><KeyRound size={22} strokeWidth={2} /></div>
          <h3>Change the dashboard password</h3>
          <p>At least 16 characters. A password manager can make one for you.</p>
          <form style={{ display: "grid", gap: 12, marginTop: 18 }} onSubmit={(e) => {
            e.preventDefault();
            if (pw.password.length < 16) return setPwError("Use at least 16 characters.");
            if (pw.password !== pw.confirm) return setPwError("The two passwords are not the same.");
            setPwError(null);
            setStep("password-code");
          }}>
            <label className="ad-field"><span>New password</span><input className="ad-input" type="password" autoComplete="new-password" value={pw.password} onChange={(e) => setPw({ ...pw, password: e.target.value })} autoFocus /></label>
            <label className="ad-field"><span>Type it again</span><input className="ad-input" type="password" autoComplete="new-password" value={pw.confirm} onChange={(e) => setPw({ ...pw, confirm: e.target.value })} /></label>
            {pwError && <p className="ad-error" role="alert" style={{ margin: 0 }}>{pwError}</p>}
            <div className="ad-mfoot" style={{ marginTop: 8 }}><button type="button" className="ad-btn" onClick={() => setStep(null)}>Cancel</button><button type="submit" className="ad-btn primary">Continue</button></div>
          </form>
        </Modal>
      )}
      {step === "password-code" && (
        <CodeDialog title="Save the new password?" text="You will use it the next time you sign in. This session stays signed in." actionLabel="Change password"
          onCancel={() => setStep(null)} onConfirm={(code) => adminChangePasswordAction(secret, code, pw)}
          onDone={(r) => { setStep(null); setPw({ password: "", confirm: "" }); showToast(r.message ?? "Password changed"); router.refresh(); }} />
      )}
      {step === "link" && (
        <CodeDialog title="Make a new private link?" text="The current link stops working at once. You will see the new link once: save it before you close it." actionLabel="Make new link" danger
          onCancel={() => setStep(null)} onConfirm={(code) => adminChangeLinkAction(secret, code)}
          onDone={(r) => { setNewUrl(r.url ?? ""); setStep("link-done"); }} />
      )}
      {step === "link-done" && (
        <Modal onClose={() => {}} label="Your new private link">
          <div className="ico"><Link2 size={22} strokeWidth={2} /></div>
          <h3>Your new private link</h3>
          <p>Save it in your password manager now. This is the only time it is shown, and the old link no longer works.</p>
          <div className="ad-mono">{newUrl}</div>
          <div className="ad-mfoot">
            <button type="button" className="ad-btn" onClick={() => copy(newUrl)}><Copy size={15} strokeWidth={2} /> Copy</button>
            <a className="ad-btn primary" href={newUrl}>I saved it, open it</a>
          </div>
        </Modal>
      )}
      {step === "auth" && (
        <CodeDialog title="Replace the authenticator?" text="Enter a code from your current app first. Your current app keeps working until the new one is confirmed." actionLabel="Continue"
          onCancel={() => setStep(null)} onConfirm={(code) => adminStartAuthenticatorResetAction(secret, code)}
          onDone={(r) => { setQr({ svg: r.svg ?? "", secret: r.secret ?? "" }); setNewCode(""); setAuthError(null); setStep("auth-new"); }} />
      )}
      {step === "auth-new" && qr && (
        <Modal onClose={() => { if (!busy) { setStep(null); setQr(null); } }} label="Set up the new authenticator" wide>
          <div className="ico"><Smartphone size={22} strokeWidth={2} /></div>
          <h3>Scan this with your authenticator app</h3>
          <p>Or add an account by hand with the key below. Then enter the code the new entry shows. Until you do, your old app keeps working.</p>
          {/* The QR image is made on the server from the new key; it holds no script. */}
          <div className="ad-qr" dangerouslySetInnerHTML={{ __html: qr.svg }} />
          <div className="ad-mono" style={{ textAlign: "center", letterSpacing: "0.1em" }}>{qr.secret.match(/.{1,4}/g)?.join(" ")}</div>
          <CodeBoxes value={newCode} onChange={setNewCode} onEnter={finishAuth} />
          <p style={{ fontSize: 12, marginTop: 12 }}>{authError ? <span className="ad-error" role="alert">{authError}</span> : "The code from the NEW entry in your app."}</p>
          <div className="ad-mfoot">
            <button type="button" className="ad-btn" disabled={busy} onClick={() => { setStep(null); setQr(null); }}>Cancel</button>
            <button type="button" className="ad-btn primary" disabled={busy || newCode.length !== 6} onClick={finishAuth}>{busy ? "Checking…" : "Confirm"}</button>
          </div>
        </Modal>
      )}
      {toast}
    </>
  );
}
