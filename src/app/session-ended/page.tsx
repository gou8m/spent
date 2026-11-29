"use client";

import { useEffect, useState } from "react";
import { LogOut } from "lucide-react";
import { clearSessionAction } from "@/actions/session";
import { AuthStatus } from "@/components/auth/auth-shell";

const primary = "flex h-14.5 w-full items-center justify-center rounded-[20px] bg-accent text-[1.0625rem] font-bold text-text-on-accent shadow-[0_8px_20px_rgba(27,107,51,0.28)] transition-colors hover:bg-accent-hover";
const secondary = "flex h-13 w-full items-center justify-center rounded-[18px] bg-surface-2 text-[0.9375rem] font-bold text-text-primary transition-colors hover:bg-surface-3";

/**
 * Where a session that points at nothing (the account was deleted) or a stuck screen ends up. It clears the
 * sign-in, then offers the ways out. Plain links, so each opens as a fresh page.
 */
export default function SessionEndedPage() {
  const [cleared, setCleared] = useState(false);
  useEffect(() => {
    let live = true;
    clearSessionAction()
      .catch(() => undefined)
      .finally(() => live && setCleared(true));
    return () => {
      live = false;
    };
  }, []);

  return (
    <AuthStatus
      icon={<LogOut size={44} strokeWidth={2} />}
      title="You are signed out"
      actions={
        <div className={cleared ? "space-y-2.5" : "pointer-events-none space-y-2.5 opacity-60"} aria-busy={!cleared}>
          {/* A full page load, so the cleared session is picked up. */}
          {/* eslint-disable-next-line @next/next/no-html-link-for-pages */}
          <a href="/" className={primary}>
            Go to Home
          </a>
          <a href="/login" className={secondary}>
            Sign in
          </a>
          <a href="/register" className={secondary}>
            Create an account
          </a>
        </div>
      }
    >
      Your session ended, or this account no longer exists.
    </AuthStatus>
  );
}
