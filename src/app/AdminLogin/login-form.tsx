"use client";

import { useActionState } from "react";
import { adminLoginAction } from "@/actions/admin";

export function LoginForm({ secret }: { secret: string }) {
  const [state, action, pending] = useActionState(adminLoginAction, undefined);
  return (
    <form action={action} className="mt-8 space-y-4">
      <input type="hidden" name="key" value={secret} />
      <label className="block">
        <span className="text-[0.8125rem] font-bold uppercase tracking-wider text-text-secondary">Password</span>
        <input
          name="password" type="password" autoComplete="off" autoFocus required
          className="mt-2 h-14 w-full rounded-2xl border border-border-strong bg-surface px-4 text-base text-text-primary outline-none transition focus:border-accent focus:ring-4 focus:ring-accent-subtle"
        />
      </label>
      <label className="block">
        <span className="text-[0.8125rem] font-bold uppercase tracking-wider text-text-secondary">6-digit code</span>
        <input
          name="code" inputMode="numeric" pattern="[0-9]{6}" maxLength={6} autoComplete="one-time-code" required placeholder="From your authenticator app"
          className="mt-2 h-14 w-full rounded-2xl border border-border-strong bg-surface px-4 text-base tracking-[0.3em] text-text-primary outline-none transition placeholder:tracking-normal focus:border-accent focus:ring-4 focus:ring-accent-subtle"
        />
      </label>
      {state?.error && <p role="alert" className="rounded-2xl bg-error-subtle px-4 py-3 text-sm font-semibold text-error">{state.error}</p>}
      <button type="submit" disabled={pending} className="h-14 w-full rounded-full bg-accent text-base font-bold text-text-on-accent shadow-[0_16px_30px_-14px_var(--accent)] transition hover:bg-accent-hover disabled:opacity-60">
        {pending ? "Checking…" : "Sign in"}
      </button>
    </form>
  );
}
