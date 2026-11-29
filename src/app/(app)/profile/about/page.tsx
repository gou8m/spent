import Link from "next/link";
import {
  CalendarDays,
  ChevronRight,
  CreditCard,
  Download,
  FileText,
  Handshake,
  Landmark,
  Mail,
  PenLine,
  PieChart,
  Repeat,
  Scale,
  ShieldCheck,
  Target,
  TriangleAlert,
  UserRound,
  Users,
  Wallet,
  type LucideIcon,
} from "lucide-react";
import { BackHeader } from "@/components/layout/back-header";
import { APP_VERSION, SUPPORT_EMAIL } from "@/lib/constants";

const ROWS: { href: string; icon: LucideIcon; label: string; caption?: string }[] = [
  { href: "/terms", icon: FileText, label: "Terms of service" },
  { href: "/privacy", icon: ShieldCheck, label: "Privacy policy" },
  { href: "/acceptable-use", icon: Scale, label: "Acceptable use" },
  { href: "/contact", icon: Mail, label: "Contact" },
];

const heading = "mb-3 text-[0.8125rem] font-bold uppercase tracking-wide text-text-secondary";

function Tile({ icon: Icon, title, children }: { icon: LucideIcon; title: string; children: React.ReactNode }) {
  return (
    <div className="flex items-start gap-3.5 rounded-[22px] bg-surface-2 p-4">
      <span className="flex h-11 w-11 shrink-0 items-center justify-center rounded-[14px] bg-accent text-text-on-accent">
        <Icon size={22} strokeWidth={2} />
      </span>
      <div className="min-w-0">
        <p className="text-[0.9375rem] font-extrabold text-text-primary">{title}</p>
        <p className="mt-0.5 text-sm leading-snug text-text-secondary">{children}</p>
      </div>
    </div>
  );
}

export default function AboutPage() {
  return (
    <div className="max-w-2xl space-y-3.5">
      <BackHeader href="/profile" title="About" />

      <section className="rounded-[28px] p-6 text-hero-text" style={{ background: "var(--hero-gradient)" }}>
        <div className="flex items-center justify-between gap-3">
          <p className="text-[2.75rem] font-extrabold leading-none tracking-[-1.5px] text-hero-text">Spent.</p>
          <span className="rounded-full bg-white/20 px-3.5 py-1.5 text-sm font-bold text-hero-text">Version {APP_VERSION}</span>
        </div>
        <p className="mt-5 border-t border-white/20 pt-4 text-[0.9375rem] font-semibold leading-snug text-hero-text-secondary">
          Accounts, budgets, goals and bills in one calm place.
        </p>
      </section>

      <ul className="flex flex-col gap-2">
        {ROWS.map(({ href, icon: Icon, label, caption }) => (
          <li key={href}>
            <Link href={href} className="flex items-center gap-3.5 rounded-[22px] bg-surface-2 px-4 py-3 transition-colors hover:bg-surface-3">
              <span className="flex h-11.5 w-11.5 shrink-0 items-center justify-center rounded-[14px] bg-surface text-accent">
                <Icon size={22} strokeWidth={2} />
              </span>
              <span className="min-w-0 flex-1">
                <span className="block text-base font-semibold text-text-primary">{label}</span>
                {caption && <span className="mt-0.5 block text-xs text-text-secondary">{caption}</span>}
              </span>
              <ChevronRight size={20} strokeWidth={2} className="shrink-0 text-text-secondary" />
            </Link>
          </li>
        ))}
      </ul>

      <section className="pt-5">
        <h2 className={heading}>What Spent asks for</h2>
        <div className="grid gap-2.5 sm:grid-cols-2">
          <Tile icon={UserRound} title="Name">So Spent can greet you.</Tile>
          <Tile icon={Mail} title="Email">To sign in and to reach you. If you use Google, Spent gets your name and email from Google, only to sign you in.</Tile>
          <Tile icon={CalendarDays} title="Date of birth">Spent is for people aged 18 or over, and it can wish you a happy birthday.</Tile>
          <Tile icon={PenLine} title="Phone (optional)">Only if you want to add it.</Tile>
        </div>
        <p className="mt-3 rounded-[18px] bg-accent-subtle px-4 py-3 text-sm font-semibold leading-snug text-accent-hover">
          No bank login. No access to your SMS, contacts, location, camera or card numbers. Spent never asks for a permission on your phone to track your spending. The Android app asks only to show alerts, and only if you want them.
        </p>
      </section>

      <section className="pt-5">
        <h2 className={heading}>Set up in three steps</h2>
        <div className="space-y-2.5">
          <Tile icon={Landmark} title="1. Bank account">
            Add the account name and what is in it today. From then on, every payment you make or receive goes in as a transaction.
          </Tile>
          <Tile icon={CreditCard} title="2. Credit card">
            Add the card name, its limit and how much of the limit you have already used. Spent works out what is left.
          </Tile>
          <Tile icon={Wallet} title="3. Cash">Add the cash you have in hand. Spend it, and add each spend like any other.</Tile>
        </div>
        <div className="mt-3 flex items-start gap-3.5 rounded-[22px] bg-warning-subtle p-4">
          <span className="flex h-11 w-11 shrink-0 items-center justify-center rounded-[14px] bg-surface text-warning">
            <TriangleAlert size={22} strokeWidth={2} />
          </span>
          <div>
            <p className="text-[0.9375rem] font-extrabold text-text-primary">Do not miss a transaction</p>
            <p className="mt-0.5 text-sm leading-snug text-text-secondary">
              Spent only knows what you tell it. One missed payment makes a balance wrong, and that leads to confusion. Add each one when it happens: spending, income, and money moved between your own accounts.
            </p>
          </div>
        </div>
      </section>

      <section className="pt-5">
        <h2 className={heading}>Everything else you can do</h2>
        <div className="grid gap-2.5 sm:grid-cols-2">
          <Tile icon={Target} title="Budgets and goals">Set a limit for a category, or save towards something.</Tile>
          <Tile icon={PieChart} title="Reports">See where your money went, by week, month or year.</Tile>
          <Tile icon={Repeat} title="Repeating bills">Rent, salary and subscriptions are added on their day.</Tile>
          <Tile icon={CalendarDays} title="Calendar">Bills, due dates and holidays in one place.</Tile>
          <Tile icon={Handshake} title="Loans">Money you lent or borrowed, with or without interest. Loans from long ago, or outside Spent, can be added too.</Tile>
          <Tile icon={Users} title="People">A separate chat for each person, shop or bank, with every payment between you.</Tile>
          <Tile icon={Users} title="Groups (split)">Split a trip or a dinner. See who owes whom and settle up.</Tile>
          <Tile icon={Download} title="Your data">Download a backup or a PDF statement any time, and restore from a file.</Tile>
        </div>
      </section>

      <section className="pt-5">
        <h2 className={heading}>Manual, for now</h2>
        <p className="rounded-[22px] bg-surface-2 p-4 text-sm leading-relaxed text-text-secondary">
          Spent is not connected to any bank, card, UPI app or account aggregator. Everything you see is what you entered. If connecting to banks is ever added, it would be optional and would ask you first.
        </p>
      </section>

      <p className="px-1 pt-3 text-[0.8125rem] leading-snug text-text-secondary">
        Ideas or problems? Write to{" "}
        <a href={`mailto:${SUPPORT_EMAIL}`} className="font-bold text-accent hover:underline">
          {SUPPORT_EMAIL}
        </a>
        .
      </p>
    </div>
  );
}
