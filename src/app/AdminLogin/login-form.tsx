"use client";

import { useActionState, useState } from "react";
import { adminLoginAction } from "@/actions/admin";
import { CodeBoxes } from "./ui/kit";

/** Password plus a code from the authenticator app. The server checks both, plus the private link in the address. */
export function LoginForm({ secret }: { secret: string }) {
  const [state, action, pending] = useActionState(adminLoginAction, undefined);
  const [code, setCode] = useState("");
  return (
    <form action={action} style={{ display: "grid", gap: 16, marginTop: 28 }}>
      <input type="hidden" name="key" value={secret} />
      <input type="hidden" name="code" value={code} />
      <label className="ad-field">
        <span>Password</span>
        <input name="password" type="password" autoComplete="off" autoFocus required className="ad-input" style={{ height: 48 }} />
      </label>
      <div className="ad-field">
        <span>6-digit code</span>
        <CodeBoxes value={code} onChange={setCode} autoFocus={false} />
      </div>
      {state?.error && <p role="alert" className="ad-error" style={{ margin: 0 }}>{state.error}</p>}
      <button type="submit" disabled={pending || code.length !== 6} className="ad-btn primary" style={{ height: 48, marginTop: 4 }}>
        {pending ? "Checking…" : "Sign in"}
      </button>
    </form>
  );
}
