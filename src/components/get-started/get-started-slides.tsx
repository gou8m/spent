"use client";

import { useEffect, useRef, useState, type CSSProperties, type ReactNode } from "react";
import Link from "next/link";
import {
  ArrowLeftRight,
  Briefcase,
  CalendarDays,
  ChevronDown,
  Coffee,
  CreditCard,
  Handshake,
  Mail,
  Phone,
  Target,
  TriangleAlert,
  UserRound,
  Users,
  UsersRound,
  Wallet,
  X,
} from "lucide-react";
import { cn } from "@/lib/utils";

/**
 * The first-time walk-through, shown full screen. Each slide snaps into place as you scroll; the colour behind
 * it glides into the next slide's (the layers cross-fade), and each slide's content rises in as it arrives.
 * It uses its own fixed palette so it looks the same in every theme.
 */

const INK = "#14231a";
const INK_SOFT = "#4a5d50";
const GREEN = "#1b6b33";
const MINT = "#d3e5d3";
const FIELD = "#e8eee9";

interface SlideDef {
  bg: string;
  fg: string;
}

const SLIDES: SlideDef[] = [
  { bg: "linear-gradient(170deg,#2e8a4a,#1b6b33 55%,#14502a)", fg: "#ffffff" },
  { bg: "linear-gradient(180deg,#d3e5d3,#eaf3e6)", fg: INK },
  { bg: "linear-gradient(180deg,#eaf3e6,#f4faf2)", fg: INK },
  { bg: "linear-gradient(180deg,#f4faf2,#e8eee9)", fg: INK },
  { bg: "linear-gradient(180deg,#e8eee9,#f6e7d3)", fg: INK },
  { bg: "linear-gradient(180deg,#f6e7d3,#d6e4f7)", fg: INK },
  { bg: "linear-gradient(180deg,#2e8a4a,#1b6b33)", fg: "#ffffff" },
];

const card: CSSProperties = { background: "#fff", borderRadius: 26, padding: 20, boxShadow: "0 14px 40px rgba(20,35,26,.14)", color: INK };

function Field({ label, value }: { label: string; value: string }) {
  return (
    <div className="mt-3">
      <p className="mb-1.5 text-[0.6875rem] font-extrabold uppercase tracking-[0.06em]" style={{ color: INK_SOFT }}>
        {label}
      </p>
      <div className="flex h-12 items-center rounded-[15px] px-4 text-[0.9375rem] font-bold" style={{ background: FIELD }}>
        {value}
      </div>
    </div>
  );
}

function Pill({ icon, children, faded, strike }: { icon?: ReactNode; children: ReactNode; faded?: boolean; strike?: boolean }) {
  return (
    <span
      className={cn("inline-flex items-center gap-2 rounded-full font-bold", strike ? "h-9 px-4 text-[0.8125rem] line-through" : "h-[42px] px-4 text-[0.9375rem]")}
      style={strike ? { background: "rgba(20,35,26,.07)", color: INK_SOFT } : { background: "#fff", color: INK, opacity: faded ? 0.8 : 1 }}
    >
      {icon}
      {children}
    </span>
  );
}

function Kicker({ children }: { children: ReactNode }) {
  return <p className="text-xs font-extrabold uppercase tracking-[0.12em] opacity-70">{children}</p>;
}

function Heading({ children, size = 40 }: { children: ReactNode; size?: number }) {
  return (
    <h2 className="mt-3.5 font-extrabold leading-[1.05]" style={{ fontSize: size, letterSpacing: "-0.035em" }}>
      {children}
    </h2>
  );
}

function Lede({ children }: { children: ReactNode }) {
  return <p className="mt-3.5 text-[1.0625rem] font-semibold leading-snug opacity-85">{children}</p>;
}

export function GetStartedSlides({ signedIn }: { signedIn: boolean }) {
  const scroller = useRef<HTMLDivElement>(null);
  const [active, setActive] = useState(0);

  useEffect(() => {
    const root = scroller.current;
    if (!root) return;
    const observer = new IntersectionObserver(
      (entries) => {
        for (const entry of entries) {
          if (entry.isIntersecting) setActive(Number((entry.target as HTMLElement).dataset.slide));
        }
      },
      { root, threshold: 0.55 },
    );
    root.querySelectorAll<HTMLElement>("[data-slide]").forEach((el) => observer.observe(el));
    return () => observer.disconnect();
  }, []);

  function go(i: number) {
    scroller.current?.querySelector<HTMLElement>(`[data-slide="${i}"]`)?.scrollIntoView({ behavior: "smooth" });
  }

  const slide = (i: number, children: ReactNode, opts?: { bottom?: boolean }) => (
    <section
      key={i}
      data-slide={i}
      className="relative flex h-dvh snap-start snap-always flex-col px-6 pb-14 pt-24 sm:px-10"
      style={{ color: SLIDES[i].fg }}
    >
      <div className="mx-auto flex w-full max-w-md flex-1 flex-col">
        <div
          className={cn(
            "flex flex-1 flex-col transition-[opacity,transform] duration-700 ease-out motion-reduce:transition-none",
            opts?.bottom ? "justify-end pb-6" : "justify-center",
            active === i ? "translate-y-0 opacity-100" : "translate-y-6 opacity-0 motion-reduce:translate-y-0 motion-reduce:opacity-100",
          )}
        >
          {children}
        </div>
      </div>
      {i < SLIDES.length - 1 && (
        <button
          type="button"
          onClick={() => go(i + 1)}
          aria-label="Next"
          className={cn("absolute bottom-5 left-1/2 flex -translate-x-1/2 flex-col items-center gap-0.5 text-xs font-bold uppercase tracking-[0.08em] opacity-60 transition-opacity", active === i ? "opacity-60" : "opacity-0")}
        >
          Scroll
          <ChevronDown size={16} strokeWidth={2.5} className="animate-bounce motion-reduce:animate-none" />
        </button>
      )}
    </section>
  );

  const last = SLIDES.length - 1;

  return (
    <div className="fixed inset-0 overflow-hidden bg-[#1b6b33]">
      {/* One colour layer per slide; the one for the current slide fades in over the others. */}
      {SLIDES.map((s, i) => (
        <div key={i} aria-hidden className="absolute inset-0 transition-opacity duration-700 ease-out motion-reduce:transition-none" style={{ background: s.bg, opacity: active === i ? 1 : 0 }} />
      ))}

      <header className="pointer-events-none absolute inset-x-0 top-0 z-20 flex items-center justify-between px-6 pt-6 sm:px-10" style={{ color: SLIDES[active].fg }}>
        <span className="text-[1.75rem] font-extrabold tracking-[-0.06em] transition-colors duration-700">Spent.</span>
        <Link
          href={signedIn ? "/profile" : "/register"}
          aria-label={signedIn ? "Close" : "Skip to sign up"}
          className="pointer-events-auto flex h-10 items-center justify-center rounded-full px-4 text-sm font-bold transition-colors duration-700"
          style={{ background: "rgba(127,127,127,.18)" }}
        >
          {signedIn ? <X size={18} strokeWidth={2.5} /> : "Skip"}
        </Link>
      </header>

      <nav aria-label="Slides" className="absolute right-3 top-1/2 z-20 flex -translate-y-1/2 flex-col gap-2.5" style={{ color: SLIDES[active].fg }}>
        {SLIDES.map((_, i) => (
          <button
            key={i}
            type="button"
            aria-label={`Slide ${i + 1}`}
            aria-current={active === i}
            onClick={() => go(i)}
            className="flex h-5 w-4 items-center justify-center"
          >
            <span className={cn("block w-1.5 rounded-full bg-current transition-all duration-300", active === i ? "h-5 opacity-95" : "h-1.5 opacity-30")} />
          </button>
        ))}
      </nav>

      <div ref={scroller} className="absolute inset-0 snap-y snap-mandatory overflow-y-auto overscroll-contain scroll-smooth motion-reduce:scroll-auto">
        {slide(
          0,
          <>
            <Kicker>How it works</Kicker>
            <Heading size={46}>Your money, written down by you.</Heading>
            <Lede>Simple, private and fully manual. Nothing to connect, nothing to allow.</Lede>
          </>,
          { bottom: true },
        )}

        {slide(
          1,
          <>
            <Kicker>01 · What it asks for</Kicker>
            <Heading>Four details. No permissions.</Heading>
            <div className="mt-7 flex flex-col items-start gap-2.5">
              <Pill icon={<UserRound size={20} strokeWidth={2} />}>Name</Pill>
              <Pill icon={<Mail size={20} strokeWidth={2} />}>Email</Pill>
              <Pill icon={<CalendarDays size={20} strokeWidth={2} />}>Date of birth</Pill>
              <Pill icon={<Phone size={20} strokeWidth={2} />} faded>
                Phone (optional)
              </Pill>
            </div>
            <div className="mt-7 flex flex-wrap gap-2">
              {["Bank login", "SMS", "Contacts", "Location"].map((t) => (
                <Pill key={t} strike>
                  {t}
                </Pill>
              ))}
            </div>
          </>,
        )}

        {slide(
          2,
          <>
            <Kicker>02 · Your bank account</Kicker>
            <Heading>Add it with today&apos;s balance.</Heading>
            <Lede>Just a name and what is in it now.</Lede>
            <div className="mt-6" style={card}>
              <p className="text-[1.0625rem] font-extrabold">New account</p>
              <Field label="Account name" value="HDFC Savings" />
              <Field label="Current balance" value="₹ 48,250.00" />
              <div className="mt-4 flex h-[50px] items-center justify-center rounded-full text-[0.9375rem] font-extrabold text-white" style={{ background: GREEN }}>
                Add account
              </div>
            </div>
          </>,
        )}

        {slide(
          3,
          <>
            <Kicker>03 · Credit card and cash</Kicker>
            <Heading>Card limit. Cash in hand.</Heading>
            <div className="mt-5" style={{ ...card, padding: "16px 18px" }}>
              <p className="flex items-center gap-2 text-[0.9375rem] font-extrabold">
                <CreditCard size={18} strokeWidth={2} /> Credit card
              </p>
              <Field label="Card name" value="Axis Card" />
              <div className="grid grid-cols-2 gap-2.5">
                <Field label="Credit limit" value="₹ 1,00,000" />
                <Field label="Already used" value="₹ 12,400" />
              </div>
            </div>
            <div className="mt-3.5" style={{ ...card, padding: "16px 18px" }}>
              <p className="flex items-center gap-2 text-[0.9375rem] font-extrabold">
                <Wallet size={18} strokeWidth={2} /> Cash
              </p>
              <Field label="Cash in hand" value="₹ 3,500.00" />
            </div>
          </>,
        )}

        {slide(
          4,
          <>
            <Kicker>04 · Then, every transaction</Kicker>
            <Heading>Add every one. Even the small ones.</Heading>
            <div className="mt-6" style={{ ...card, padding: "8px 18px" }}>
              {[
                { icon: <Coffee size={18} strokeWidth={2} />, label: "Coffee", amount: "-₹120", color: INK },
                { icon: <Briefcase size={18} strokeWidth={2} />, label: "Salary", amount: "+₹60,000", color: GREEN },
                { icon: <ArrowLeftRight size={18} strokeWidth={2} />, label: "Savings to Cash", amount: "₹2,000", color: INK },
              ].map((r, i) => (
                <div key={r.label} className={cn("flex items-center gap-3 py-3 text-[0.9375rem] font-bold", i > 0 && "border-t")} style={{ borderColor: "#e3eae5" }}>
                  <span className="flex h-[38px] w-[38px] items-center justify-center rounded-[13px]" style={{ background: MINT, color: GREEN }}>
                    {r.icon}
                  </span>
                  {r.label}
                  <span className="ml-auto" style={{ color: r.color }}>
                    {r.amount}
                  </span>
                </div>
              ))}
            </div>
            <div className="mt-4 flex gap-3 rounded-[22px] bg-white p-4 text-sm font-bold leading-snug" style={{ color: "#6b4a22" }}>
              <TriangleAlert size={22} strokeWidth={2} className="shrink-0" style={{ color: "#8a5a2b" }} />
              One missed payment makes a balance wrong, and that leads to confusion.
            </div>
          </>,
        )}

        {slide(
          5,
          <>
            <Kicker>05 · More than spending</Kicker>
            <Heading>Loans, people and groups.</Heading>
            <div className="mt-6 grid grid-cols-2 gap-3">
              {[
                { icon: <Handshake size={26} strokeWidth={2} />, title: "Loans", text: "Also ones outside Spent, with interest." },
                { icon: <Users size={26} strokeWidth={2} />, title: "People", text: "A chat for every person, shop or bank." },
                { icon: <UsersRound size={26} strokeWidth={2} />, title: "Groups", text: "Split a trip. See who owes whom." },
                { icon: <Target size={26} strokeWidth={2} />, title: "Budgets, goals", text: "Limits and savings, tracked." },
              ].map((t) => (
                <div key={t.title} className="flex min-h-[118px] flex-col justify-between rounded-[22px] bg-white p-4" style={{ color: INK }}>
                  <span style={{ color: GREEN }}>{t.icon}</span>
                  <div>
                    <p className="text-base font-extrabold">{t.title}</p>
                    <p className="mt-0.5 text-xs font-semibold leading-snug" style={{ color: INK_SOFT }}>
                      {t.text}
                    </p>
                  </div>
                </div>
              ))}
            </div>
            <div className="mt-4 flex items-center gap-3 rounded-[22px] bg-white px-4 py-3.5" style={{ color: INK }}>
              <span className="flex h-[38px] w-[38px] items-center justify-center rounded-[13px] text-sm font-extrabold" style={{ background: MINT, color: GREEN }}>
                R
              </span>
              <div className="text-sm font-bold">
                Ravi owes you
                <p className="text-xs font-semibold" style={{ color: INK_SOFT }}>
                  Goa trip
                </p>
              </div>
              <span className="ml-auto font-extrabold" style={{ color: GREEN }}>
                ₹1,000
              </span>
            </div>
          </>,
        )}

        {slide(
          last,
          <>
            <Kicker>06 · Manual, for now</Kicker>
            <Heading size={42}>Everything is what you entered.</Heading>
            <Lede>Not connected to any bank, card, UPI app or aggregator. If that ever changes, it would be optional and ask you first.</Lede>
            <div className="mt-7 space-y-2.5">
              {signedIn ? (
                <Link href="/profile" className="flex h-[54px] items-center justify-center rounded-full bg-white text-base font-extrabold" style={{ color: GREEN }}>
                  Done
                </Link>
              ) : (
                <>
                  <Link href="/register" className="flex h-[54px] items-center justify-center rounded-full bg-white text-base font-extrabold" style={{ color: GREEN }}>
                    Create my account
                  </Link>
                  <Link href="/login" className="flex h-[50px] items-center justify-center rounded-full text-[0.9375rem] font-extrabold text-white" style={{ background: "rgba(255,255,255,.18)" }}>
                    I already have an account
                  </Link>
                </>
              )}
            </div>
          </>,
          { bottom: true },
        )}
      </div>
    </div>
  );
}
