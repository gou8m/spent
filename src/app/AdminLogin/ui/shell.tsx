import Link from "next/link";
import type { ReactNode } from "react";
import { LayoutGrid, LogOut, Mail, ShieldCheck, Smartphone, Users } from "lucide-react";
import { adminLogoutAction } from "@/actions/admin";

export type View = "overview" | "people" | "email" | "app" | "security";
export const VIEWS: { id: View; label: string; Icon: typeof LayoutGrid }[] = [
  { id: "overview", label: "Overview", Icon: LayoutGrid },
  { id: "people", label: "People", Icon: Users },
  { id: "email", label: "Email", Icon: Mail },
  { id: "app", label: "App", Icon: Smartphone },
  { id: "security", label: "Security", Icon: ShieldCheck },
];

export const viewHref = (secret: string, view: View, extra = "") => `/AdminLogin/${secret}?view=${view}${extra}`;

const left = (expiresAt: number, now: number) => {
  const mins = Math.max(0, Math.round((expiresAt - now) / 60000));
  return mins >= 60 ? `${Math.floor(mins / 60)} h ${mins % 60} min` : `${mins} min`;
};

/** The frame around every screen: a sidebar on wide screens, a bottom tab bar on phones. */
export function Shell({ secret, view, expiresAt, now, peopleCount, children }: { secret: string; view: View; expiresAt: number; now: number; peopleCount: number; children: ReactNode }) {
  const signOut = (
    <form action={adminLogoutAction}>
      <input type="hidden" name="key" value={secret} />
      <button type="submit" className="ad-btn sm ghost" style={{ paddingLeft: 0 }}><LogOut size={16} strokeWidth={2} /> Sign out</button>
    </form>
  );
  return (
    <div className="ad-app">
      <aside className="ad-side" aria-label="Dashboard sections">
        <div className="ad-brand"><b>Spent.</b><span>Admin</span></div>
        <nav className="ad-nav">
          {VIEWS.map(({ id, label, Icon }) => (
            <Link key={id} href={viewHref(secret, id)} aria-current={view === id ? "page" : undefined} prefetch={false}>
              <Icon size={18} strokeWidth={2} />{label}{id === "people" ? <span className="ad-count">{peopleCount}</span> : null}
            </Link>
          ))}
        </nav>
        <div className="ad-side-foot">
          <div className="ad-sess"><span className="ad-dot" />Signed in · {left(expiresAt, now)} left</div>
          {signOut}
        </div>
      </aside>
      <div style={{ minWidth: 0 }}>
        <div className="ad-phone-top"><b>Spent.</b><span className="ad-chip ok"><span className="ad-dot" style={{ boxShadow: "none" }} />{left(expiresAt, now)}</span></div>
        <main className="ad-main">{children}</main>
      </div>
      <nav className="ad-tabs" aria-label="Dashboard sections">
        {VIEWS.map(({ id, label, Icon }) => (
          <Link key={id} href={viewHref(secret, id)} aria-current={view === id ? "page" : undefined} prefetch={false}>
            <Icon size={20} strokeWidth={2} />{label}
          </Link>
        ))}
      </nav>
    </div>
  );
}
