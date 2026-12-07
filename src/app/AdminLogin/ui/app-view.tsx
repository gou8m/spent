"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import { Check, TriangleAlert } from "lucide-react";
import { adminSaveMaintenanceAction, adminSaveReleaseAction } from "@/actions/admin-write";
import type { Maintenance, Release } from "@/lib/admin-settings";
import { CodeDialog, useToast } from "./kit";

function Toggle({ on, onChange, label }: { on: boolean; onChange: (v: boolean) => void; label: string }) {
  return <button type="button" role="switch" aria-checked={on} aria-label={label} className="ad-toggle" onClick={() => onChange(!on)} />;
}

export function AppView({ secret, maintenance, release, githubTag }: { secret: string; maintenance: Maintenance; release: Release; githubTag: string | null }) {
  const router = useRouter();
  const [toast, showToast] = useToast();
  const [site, setSite] = useState(maintenance.site);
  const [app, setApp] = useState(maintenance.app);
  const [message, setMessage] = useState(maintenance.message);
  const [versionName, setVersionName] = useState(release.versionName);
  const [versionCode, setVersionCode] = useState(String(release.versionCode));
  const [notes, setNotes] = useState(release.notes.join("\n"));
  const [asking, setAsking] = useState<"maint" | "release" | null>(null);
  const [error, setError] = useState<{ where: "maint" | "release"; text: string } | null>(null);

  const maintChanged = site !== maintenance.site || app !== maintenance.app || message !== maintenance.message;
  const releaseChanged = versionName !== release.versionName || versionCode !== String(release.versionCode) || notes !== release.notes.join("\n");
  const matches = githubTag ? githubTag.replace(/^v/, "") === versionName.trim() : null;

  const handle = (where: "maint" | "release") => async (code: string) => {
    const r = where === "maint"
      ? await adminSaveMaintenanceAction(secret, code, { site, app, message })
      : await adminSaveReleaseAction(secret, code, { versionName, versionCode: Number(versionCode), notes });
    if (r.error && !/code|session|Too many/i.test(r.error)) { setAsking(null); setError({ where, text: r.error }); return { ok: true as const }; }
    return r;
  };

  return (
    <>
      <div className="ad-top"><div><h1>App</h1><p>Changes here go live without a deploy. Each one asks for a code.</p></div></div>
      <div className="ad-grid2 ad-mt-lg" style={{ alignItems: "start" }}>
        <div className="ad-card">
          <h3>Maintenance</h3><div className="ad-sub">For a big fix, or a release that needs everyone to pause.</div>
          <div style={{ marginTop: 12 }}>
            <div className="ad-setrow"><div><b>Website under construction</b><small>Every page shows the construction page. Legal pages and this dashboard stay open.</small></div><Toggle on={site} onChange={setSite} label="Website under construction" /></div>
            <div className="ad-setrow"><div><b>App says &ldquo;back soon&rdquo;</b><small>The app shows your message instead of loading. Nobody is signed out.</small></div><Toggle on={app} onChange={setApp} label="App paused" /></div>
          </div>
          <label className="ad-field" style={{ marginTop: 6 }}><span>Message</span><input className="ad-input" value={message} onChange={(e) => setMessage(e.target.value)} maxLength={300} /></label>
          {(site || app) && <p className="ad-note" style={{ display: "flex", gap: 8, alignItems: "center", color: "var(--warn)" }}><TriangleAlert size={14} strokeWidth={2} /> While on, people cannot use {site && app ? "the website or the app" : site ? "the website" : "the app"}.</p>}
          <div className="ad-row-end">
            {error?.where === "maint" && <span className="ad-error" role="alert">{error.text}</span>}
            <button type="button" className="ad-btn primary" disabled={!maintChanged} onClick={() => { setError(null); setAsking("maint"); }}>Save with code</button>
          </div>
        </div>

        <div className="ad-card">
          <h3>App update</h3><div className="ad-sub">What phones are told about when they check for updates.</div>
          <div style={{ display: "grid", gap: 14, marginTop: 18 }}>
            <div className="ad-grid2" style={{ gap: 12 }}>
              <label className="ad-field"><span>Version name</span><input className="ad-input" value={versionName} onChange={(e) => setVersionName(e.target.value)} placeholder="4.2.1" /></label>
              <label className="ad-field"><span>Version code</span><input className="ad-input" value={versionCode} onChange={(e) => setVersionCode(e.target.value.replace(/\D/g, ""))} inputMode="numeric" placeholder="109" /></label>
            </div>
            <label className="ad-field"><span>What is new (one line each)</span><textarea className="ad-input" style={{ minHeight: 96 }} value={notes} onChange={(e) => setNotes(e.target.value)} /></label>
            <label className="ad-field"><span>Download link</span><input className="ad-input" value={release.apkUrl} readOnly style={{ color: "var(--muted)" }} /></label>
          </div>
          <div className="ad-row-between">
            {matches === null ? <span className="ad-chip">GitHub did not answer</span> : matches ? <span className="ad-chip ok"><Check size={13} strokeWidth={2.4} /> Matches the latest GitHub release</span> : <span className="ad-chip red">Latest GitHub release is {githubTag}</span>}
            <div style={{ display: "flex", gap: 12, alignItems: "center" }}>
              {error?.where === "release" && <span className="ad-error" role="alert">{error.text}</span>}
              <button type="button" className="ad-btn primary" disabled={!releaseChanged} onClick={() => { setError(null); setAsking("release"); }}>Save with code</button>
            </div>
          </div>
        </div>
      </div>

      {asking && (
        <CodeDialog
          title={asking === "maint" ? "Save maintenance settings?" : "Save app update info?"}
          text={asking === "maint" ? `Website: ${site ? "under construction" : "open"}. App: ${app ? "paused with your message" : "working"}. Takes effect within 30 seconds.` : `Phones will be told ${versionName} (${versionCode}) is the latest.`}
          actionLabel="Save"
          danger={asking === "maint" && (site || app)}
          onCancel={() => setAsking(null)}
          onConfirm={handle(asking)}
          onDone={(r) => { setAsking(null); if (r.message) { showToast(r.message); router.refresh(); } }}
        />
      )}
      {toast}
    </>
  );
}
