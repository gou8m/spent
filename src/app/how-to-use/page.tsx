import type { Metadata } from "next";
import Link from "next/link";
import type { LucideIcon } from "lucide-react";
import { CalendarDays, CreditCard, Download, Handshake, Landmark, PenLine, Mail, PieChart, Repeat, Target, TriangleAlert, UserRound, Users, Wallet } from "lucide-react";
import { BackHeader } from "@/components/layout/back-header";
import { LegalPageFooter } from "@/components/legal-page-footer";

export const metadata: Metadata = {
  title: "How to use Spent",
  description: "How Spent works: no permissions, no bank login. You add your accounts and every transaction yourself.",
};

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

export default function HowToUsePage() {
  return (
    <main className="mx-auto max-w-2xl px-5 pb-12 pt-7 sm:px-6">
      <BackHeader href="/" title="How to use Spent" />

      <div className="mt-5 rounded-[26px] px-6 py-6 text-hero-text" style={{ background: "var(--hero-gradient)" }}>
        <p className="text-[1.625rem] font-extrabold leading-tight tracking-tight">Simple, private and fully manual.</p>
        <p className="mt-2 text-[0.9375rem] font-semibold leading-snug text-hero-text-secondary">Nothing to connect and nothing to allow. You add your accounts and your transactions yourself.</p>
      </div>

      <section className="mt-8">
        <h2 className={heading}>What Spent asks for</h2>
        <div className="grid gap-2.5 sm:grid-cols-2">
          <Tile icon={UserRound} title="Name">So Spent can greet you.</Tile>
          <Tile icon={Mail} title="Email">To sign in and to reach you.</Tile>
          <Tile icon={CalendarDays} title="Date of birth">Spent is for people aged 18 or over, and it can wish you a happy birthday.</Tile>
          <Tile icon={PenLine} title="Phone (optional)">Only if you want to add it.</Tile>
        </div>
        <p className="mt-3 rounded-[18px] bg-accent-subtle px-4 py-3 text-sm font-semibold leading-snug text-accent-hover">
          No bank login. No access to your SMS, contacts, location, camera or card numbers. Spent never asks for a permission on your phone to track your spending.
        </p>
      </section>

      <section className="mt-8">
        <h2 className={heading}>Set up in three steps</h2>
        <div className="space-y-2.5">
          <Tile icon={Landmark} title="1. Bank account">
            Add the account name and what is in it today. From then on, every payment you make or receive goes in as a transaction.
          </Tile>
          <Tile icon={CreditCard} title="2. Credit card">
            Add the card name, its limit and how much of the limit you have already used. Spent works out what is left.
          </Tile>
          <Tile icon={Wallet} title="3. Cash">
            Add the cash you have in hand. Spend it, and add each spend like any other.
          </Tile>
        </div>
      </section>

      <section className="mt-8">
        <div className="flex items-start gap-3.5 rounded-[22px] bg-warning-subtle p-4">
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

      <section className="mt-8">
        <h2 className={heading}>Everything else you can do</h2>
        <div className="grid gap-2.5 sm:grid-cols-2">
          <Tile icon={Target} title="Budgets and goals">
            Set a limit for a category, or save towards something.
          </Tile>
          <Tile icon={PieChart} title="Reports">
            See where your money went, by week, month or year.
          </Tile>
          <Tile icon={Repeat} title="Repeating bills">
            Rent, salary and subscriptions are added on their day.
          </Tile>
          <Tile icon={CalendarDays} title="Calendar">
            Bills, due dates and holidays in one place.
          </Tile>
          <Tile icon={Handshake} title="Loans">
            Money you lent or borrowed, with or without interest. Loans from long ago, or outside Spent, can be added too.
          </Tile>
          <Tile icon={Users} title="People">
            A separate chat for each person, shop or bank, with every payment between you.
          </Tile>
          <Tile icon={Users} title="Groups (split)">
            Split a trip or a dinner. See who owes whom and settle up.
          </Tile>
          <Tile icon={Download} title="Your data">
            Download a backup or a PDF statement any time, and restore from a file.
          </Tile>
        </div>
      </section>

      <section className="mt-8">
        <h2 className={heading}>Manual, for now</h2>
        <p className="rounded-[22px] bg-surface-2 p-4 text-sm leading-relaxed text-text-secondary">
          Spent is not connected to any bank, card, UPI app or account aggregator. Everything you see is what you entered. If connecting to banks is ever added, it would be optional and would ask you first.
        </p>
      </section>

      <div className="mt-8 grid gap-2.5 sm:grid-cols-2">
        <Link href="/register" className="flex h-13 items-center justify-center rounded-full bg-accent text-base font-bold text-text-on-accent">
          Get started
        </Link>
        <a href="/how-to-use.png" download="how-spent-works.png" className="flex h-13 items-center justify-center gap-2 rounded-full bg-surface-2 text-base font-bold text-text-primary hover:bg-surface-3">
          <Download size={18} strokeWidth={2} />
          Save as image
        </a>
      </div>

      <LegalPageFooter current="/how-to-use" />
    </main>
  );
}
