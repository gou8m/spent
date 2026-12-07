"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import type { ReactNode } from "react";
import { KeyRound, TriangleAlert } from "lucide-react";
import type { WriteResult } from "@/actions/admin-write";

/** A small message at the bottom of the screen that fades after a few seconds. */
export function useToast(): [ReactNode, (text: string) => void] {
  const [text, setText] = useState<string | null>(null);
  const timer = useRef<ReturnType<typeof setTimeout> | null>(null);
  const show = useCallback((t: string) => {
    setText(t);
    if (timer.current) clearTimeout(timer.current);
    timer.current = setTimeout(() => setText(null), 3600);
  }, []);
  useEffect(() => () => { if (timer.current) clearTimeout(timer.current); }, []);
  return [text ? <div className="ad-toast" role="status">{text}</div> : null, show];
}

const HUES = [222, 262, 158, 28, 340, 190, 290, 45];
export function Avatar({ name, seed, size = 34 }: { name: string; seed: string; size?: number }) {
  const h = HUES[[...seed].reduce((a, c) => a + c.charCodeAt(0), 0) % HUES.length];
  const initials = name.split(/\s+/).filter(Boolean).slice(0, 2).map((w) => w[0]?.toUpperCase()).join("") || "?";
  return (
    <span className="ad-av" aria-hidden="true" style={{ width: size, height: size, fontSize: Math.round(size * 0.36), background: `linear-gradient(145deg, hsl(${h} 55% 50%), hsl(${h + 24} 50% 38%))` }}>
      {initials}
    </span>
  );
}

/** A modal shell: closes on Escape and on a click outside, and keeps focus inside while open. */
export function Modal({ children, onClose, wide, label }: { children: ReactNode; onClose: () => void; wide?: boolean; label: string }) {
  useEffect(() => {
    const esc = (e: KeyboardEvent) => { if (e.key === "Escape") onClose(); };
    document.addEventListener("keydown", esc);
    return () => document.removeEventListener("keydown", esc);
  }, [onClose]);
  return (
    <div className="ad-scrim" onMouseDown={(e) => { if (e.target === e.currentTarget) onClose(); }}>
      <div className={`ad-modal ${wide ? "wide" : ""}`} role="dialog" aria-modal="true" aria-label={label}>{children}</div>
    </div>
  );
}

/** Six boxes for the authenticator code. Typing moves along, Backspace moves back, and a pasted code fills all six. */
export function CodeBoxes({ value, onChange, onEnter, autoFocus = true }: { value: string; onChange: (v: string) => void; onEnter?: () => void; autoFocus?: boolean }) {
  const refs = useRef<(HTMLInputElement | null)[]>([]);
  useEffect(() => { if (autoFocus) refs.current[0]?.focus(); }, [autoFocus]);
  const digits = value.padEnd(6, " ").slice(0, 6).split("");
  const set = (i: number, d: string) => {
    const next = digits.slice();
    next[i] = d || " ";
    onChange(next.join("").replace(/\s+$/, ""));
  };
  return (
    <div className="ad-otp">
      {digits.map((d, i) => (
        <input
          key={i}
          ref={(el) => { refs.current[i] = el; }}
          value={d.trim()}
          inputMode="numeric"
          autoComplete={i === 0 ? "one-time-code" : "off"}
          aria-label={`Digit ${i + 1} of 6`}
          maxLength={1}
          onChange={(e) => {
            const v = e.target.value.replace(/\D/g, "");
            if (v.length > 1) {
              onChange(v.slice(0, 6));
              refs.current[Math.min(v.length, 6) - 1]?.focus();
              return;
            }
            set(i, v);
            if (v && i < 5) refs.current[i + 1]?.focus();
          }}
          onPaste={(e) => {
            const v = e.clipboardData.getData("text").replace(/\D/g, "").slice(0, 6);
            if (v) {
              e.preventDefault();
              onChange(v);
              refs.current[Math.min(v.length, 6) - 1]?.focus();
            }
          }}
          onKeyDown={(e) => {
            if (e.key === "Backspace" && !d.trim() && i > 0) refs.current[i - 1]?.focus();
            if (e.key === "Enter") onEnter?.();
          }}
        />
      ))}
    </div>
  );
}

/**
 * Asks for a fresh authenticator code before a change. The change itself runs on the server, which checks the code again.
 * Shows the server's error in place, so a wrong code can be retried without starting over.
 */
export function CodeDialog({
  title, text, actionLabel, danger, onCancel, onConfirm, onDone, children,
}: {
  title: string; text: string; actionLabel: string; danger?: boolean; children?: ReactNode;
  onCancel: () => void; onConfirm: (code: string) => Promise<WriteResult>; onDone: (r: WriteResult) => void;
}) {
  const [code, setCode] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const go = async () => {
    if (code.length !== 6 || busy) return;
    setBusy(true);
    setError(null);
    try {
      const r = await onConfirm(code);
      if (r.error) {
        setError(r.error);
        setCode("");
      } else onDone(r);
    } catch {
      setError("Could not reach the server. Try again.");
    } finally {
      setBusy(false);
    }
  };
  return (
    <Modal onClose={busy ? () => {} : onCancel} label={title}>
      <div className={`ico ${danger ? "red" : ""}`}>{danger ? <TriangleAlert size={22} strokeWidth={2} /> : <KeyRound size={22} strokeWidth={2} />}</div>
      <h3>{title}</h3>
      <p>{text}</p>
      {children}
      <CodeBoxes value={code} onChange={setCode} onEnter={go} />
      <p style={{ fontSize: 12, marginTop: 12 }}>{error ? <span className="ad-error" role="alert">{error}</span> : "Enter the 6-digit code from your authenticator app."}</p>
      <div className="ad-mfoot">
        <button type="button" className="ad-btn" onClick={onCancel} disabled={busy}>Cancel</button>
        <button type="button" className={`ad-btn ${danger ? "danger-solid" : "primary"}`} onClick={go} disabled={busy || code.length !== 6}>
          {busy ? "Working…" : actionLabel}
        </button>
      </div>
    </Modal>
  );
}
