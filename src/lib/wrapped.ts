/**
 * Spent Wrapped: a person's year, worked out from their own entries. This file is pure (no database), so every figure
 * can be tested. "Spent" matches the app: completed expenses in the person's own currency.
 */
const IST = 5.5 * 3_600_000;

/** Wrapped comes every year. In January it is still about the year that just ended; from February, the new one. */
export function wrappedYear(now: Date): number {
  const india = new Date(now.getTime() + IST);
  return india.getUTCMonth() === 0 ? india.getUTCFullYear() - 1 : india.getUTCFullYear();
}
/** It opens on 30 December and closes at the end of January (India's time). */
export const wrappedFrom = (year: number) => new Date(`${year}-12-30T00:00:00+05:30`);
const wrappedUntil = (year: number) => new Date(`${year + 1}-02-01T00:00:00+05:30`);
/** Fewer entries than this and there is no story worth telling. */
export const WRAPPED_MIN_ENTRIES = 10;

export function wrappedOpen(now: Date): boolean {
  const year = wrappedYear(now);
  return now >= wrappedFrom(year) && now < wrappedUntil(year);
}

export interface WrappedTx {
  type: string;
  amount: number; // minor units
  currency: string;
  title: string;
  date: Date;
  category: string | null;
  /** Lending, borrowing and repayments: real money, but never a "favourite place". */
  isLoan: boolean;
}
export interface WrappedGoal { name: string; target: number; saved: number; completed: boolean }

export interface WrappedData {
  year: number;
  firstName: string;
  currency: string;
  eligible: boolean;
  entries: number;
  activeDays: number;
  streak: { days: number; from: string | null };
  heat: number[]; // 190 cells across the year, each 0 (nothing) to 4
  spent: number;
  income: number;
  keptPercent: number | null;
  perDay: number;
  categories: { name: string; amount: number; percent: number }[];
  place: { name: string; visits: number; spent: number; biggest: number; weekday: string; perMonth: number } | null;
  months: number[]; // spend per month, January first
  topMonth: { index: number; amount: number; abovePercent: number | null } | null;
  noSpend: { days: number; weekday: string | null };
  goals: { done: number; total: number; saved: number; list: { name: string; percent: number; completed: boolean }[] } | null;
  personality: { title: string; line: string; traits: string[] };
}

const DAY = 86_400_000;
const WEEKDAYS = ["Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"];
const MONTHS = ["January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December"];
/** Day number within the year, in India's time. */
const dayOf = (d: Date, year: number) => Math.floor((d.getTime() + IST - Date.UTC(year, 0, 1)) / DAY);
const dayLabel = (n: number, year: number) => {
  const d = new Date(Date.UTC(year, 0, 1) + n * DAY);
  return `${d.getUTCDate()} ${MONTHS[d.getUTCMonth()]}`;
};
const mode = <T>(items: T[]): T | null => {
  const m = new Map<T, number>();
  let best: T | null = null;
  for (const i of items) {
    const n = (m.get(i) ?? 0) + 1;
    m.set(i, n);
    if (best === null || n > (m.get(best) ?? 0)) best = i;
  }
  return best;
};

export function computeWrapped(input: { name: string; currency: string; txs: WrappedTx[]; goals: WrappedGoal[]; now: Date; year?: number }): WrappedData {
  const year = input.year ?? wrappedYear(input.now);
  const yearDays = (Date.UTC(year + 1, 0, 1) - Date.UTC(year, 0, 1)) / DAY;
  const lastDay = Math.min(yearDays - 1, Math.max(0, dayOf(input.now, year)));
  const txs = input.txs.filter((t) => { const d = dayOf(t.date, year); return d >= 0 && d < yearDays; });
  const mine = txs.filter((t) => t.currency === input.currency);
  const expenses = mine.filter((t) => t.type === "EXPENSE");
  const spent = expenses.reduce((s, t) => s + t.amount, 0);
  const income = mine.filter((t) => t.type === "INCOME").reduce((s, t) => s + t.amount, 0);

  // days, streak, heat map
  const perDayCount = new Map<number, number>();
  for (const t of txs) perDayCount.set(dayOf(t.date, year), (perDayCount.get(dayOf(t.date, year)) ?? 0) + 1);
  const days = [...perDayCount.keys()].sort((a, b) => a - b);
  let best = 0, bestFrom: number | null = null, run = 0, from = 0;
  for (let i = 0; i < days.length; i++) {
    if (i > 0 && days[i] === days[i - 1] + 1) run++;
    else { run = 1; from = days[i]; }
    if (run > best) { best = run; bestFrom = from; }
  }
  const cells = Array.from({ length: 190 }, () => 0);
  for (const [d, n] of perDayCount) cells[Math.min(189, Math.floor((d / yearDays) * 190))] += n;
  const peak = Math.max(1, ...cells);
  const heat = cells.map((n) => (n === 0 ? 0 : Math.min(4, 1 + Math.floor((n / peak) * 3.99))));

  // categories
  const byCat = new Map<string, number>();
  for (const t of expenses) byCat.set(t.category ?? "Other", (byCat.get(t.category ?? "Other") ?? 0) + t.amount);
  const categories = [...byCat.entries()].sort((a, b) => b[1] - a[1]).slice(0, 5)
    .map(([name, amount]) => ({ name, amount, percent: spent ? Math.round((amount / spent) * 100) : 0 }));

  // favourite place: the name written most often, leaving out loans and rent-like bills
  const places = new Map<string, WrappedTx[]>();
  for (const t of expenses) {
    const key = t.title.trim().toLowerCase();
    if (!key || t.isLoan || /\b(rent|emi|loan|bill|recharge|salary|transfer)\b/i.test(`${t.title} ${t.category ?? ""}`)) continue;
    places.set(key, [...(places.get(key) ?? []), t]);
  }
  const top = [...places.values()].sort((a, b) => b.length - a.length)[0];
  const monthsElapsed = Math.max(1, new Date(Date.UTC(year, 0, 1) + lastDay * DAY).getUTCMonth() + 1);
  const place = top && top.length >= 3
    ? {
        name: top[top.length - 1].title.trim(),
        visits: top.length,
        spent: top.reduce((s, t) => s + t.amount, 0),
        biggest: Math.max(...top.map((t) => t.amount)),
        weekday: WEEKDAYS[mode(top.map((t) => new Date(t.date.getTime() + IST).getUTCDay())) ?? 0],
        perMonth: Math.max(1, Math.round(top.length / monthsElapsed)),
      }
    : null;

  // months
  const months = Array.from({ length: 12 }, () => 0);
  for (const t of expenses) months[new Date(t.date.getTime() + IST).getUTCMonth()] += t.amount;
  const spending = months.filter((m) => m > 0);
  let topMonth: WrappedData["topMonth"] = null;
  if (spending.length >= 2) {
    const index = months.indexOf(Math.max(...months));
    const others = (spending.reduce((s, m) => s + m, 0) - months[index]) / (spending.length - 1);
    topMonth = { index, amount: months[index], abovePercent: others > 0 ? Math.round(((months[index] - others) / others) * 100) : null };
  }

  // days with nothing spent, counted from the first entry
  const spendDays = new Set(txs.filter((t) => t.type === "EXPENSE").map((t) => dayOf(t.date, year)));
  const quiet: number[] = [];
  if (days.length) for (let d = days[0]; d <= lastDay; d++) if (!spendDays.has(d)) quiet.push(d);
  const quietWeekday = mode(quiet.map((d) => new Date(Date.UTC(year, 0, 1) + d * DAY).getUTCDay()));

  const goals = input.goals.length
    ? {
        done: input.goals.filter((g) => g.completed).length,
        total: input.goals.length,
        saved: input.goals.reduce((s, g) => s + g.saved, 0),
        list: [...input.goals].sort((a, b) => Number(b.completed) - Number(a.completed) || b.saved - a.saved).slice(0, 3)
          .map((g) => ({ name: g.name, completed: g.completed, percent: g.completed ? 100 : g.target > 0 ? Math.min(100, Math.round((g.saved / g.target) * 100)) : 0 })),
      }
    : null;

  const keptPercent = income > 0 ? Math.max(0, Math.round(((income - spent) / income) * 100)) : null;
  const daysSoFar = Math.max(1, lastDay - (days[0] ?? 0) + 1);

  const traits = [
    best >= 3 ? `${best}-day streak` : null,
    goals && goals.done > 0 ? `${goals.done} ${goals.done === 1 ? "goal" : "goals"} done` : null,
    keptPercent !== null && keptPercent > 0 ? `${keptPercent}% saved` : null,
    quiet.length >= 10 ? `${quiet.length} quiet days` : null,
    `${txs.length.toLocaleString("en-IN")} entries`,
  ].filter((t): t is string => !!t).slice(0, 3);
  const foodShare = categories.filter((c) => /food|dining|grocer|restaurant|snack|chai|coffee/i.test(c.name)).reduce((s, c) => s + c.percent, 0);
  const personality =
    keptPercent !== null && keptPercent >= 30 && best >= 7
      ? { title: "The Steady Planner", line: "You write things down, keep a good part of what you earn, and stay the course." }
      : goals && goals.done > 0
        ? { title: "The Goal Getter", line: "You decide what you want, set money aside, and get there." }
        : perDayCount.size >= 120
          ? { title: "The Careful Keeper", line: "Day after day, you wrote it down. Few people know their money this well." }
          : foodShare >= 30
            ? { title: "The Food Lover", line: "Your best money went on good food, and you have the entries to prove it." }
            : quiet.length / daysSoFar >= 0.5
              ? { title: "The Quiet Saver", line: "Many of your days cost nothing at all. That takes something." }
              : { title: "The Fresh Starter", line: "You started writing it down. That is the step most people never take." };

  return {
    year,
    firstName: input.name.trim().split(/\s+/)[0] || "there",
    currency: input.currency,
    eligible: txs.length >= WRAPPED_MIN_ENTRIES,
    entries: txs.length,
    activeDays: perDayCount.size,
    streak: { days: best, from: bestFrom === null ? null : dayLabel(bestFrom, year) },
    heat,
    spent,
    income,
    keptPercent,
    perDay: Math.round(spent / daysSoFar),
    categories,
    place,
    months,
    topMonth,
    noSpend: { days: quiet.length, weekday: quietWeekday === null ? null : WEEKDAYS[quietWeekday] },
    goals,
    personality: { ...personality, traits },
  };
}

/** The phone notification on 30 December. The app opens Wrapped when it is tapped (its id starts with "wrapped:"). */
export const wrappedPush = (ready: boolean, year: number) => ({
  alertId: `wrapped:${year}`,
  title: ready ? `Your ${year} is wrapped` : "A new year is here",
  body: ready ? "Tap to see where your year went." : `Start ${year + 1} fresh with Spent.`,
});

/**
 * The link in the email. On a phone with the app it opens Wrapped inside it; anywhere else the website sends it to
 * the home page, where the app can be downloaded. It carries nothing about the person: the app uses their sign-in.
 */
export const WRAPPED_LINK = "https://www.spentonline.in/wrapped";
