"use client";

/** The Excel download asks for a fresh authenticator code every time. The file is the only place whole emails and phones leave the server. */
export function ExportForm({ secret }: { secret: string }) {
  return (
    <form action={`/AdminLogin/${secret}/export`} method="post" className="flex items-center gap-2">
      <input name="code" inputMode="numeric" pattern="[0-9]{6}" maxLength={6} required autoComplete="one-time-code" placeholder="Code" aria-label="6-digit code for the download"
        className="h-10 w-24 rounded-full border border-border bg-surface px-4 text-center text-sm font-semibold tracking-[0.2em] text-text-primary outline-none placeholder:tracking-normal focus:border-accent" />
      <button type="submit" className="inline-flex h-10 items-center gap-2 rounded-full bg-accent px-4 text-sm font-bold text-text-on-accent shadow-[0_12px_24px_-12px_var(--accent)] transition hover:bg-accent-hover">
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.4" strokeLinecap="round" strokeLinejoin="round"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4M7 10l5 5 5-5M12 15V3" /></svg>
        Excel
      </button>
    </form>
  );
}
