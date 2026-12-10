import { describe, expect, it } from "vitest";
import { computeWrapped, wrappedOpen, WRAPPED_LINK, wrappedPush, type WrappedTx } from "@/lib/wrapped";
import { wrappedEmail } from "@/lib/email-wrapped";

const now = new Date("2026-12-30T09:00:00+05:30");
const tx = (over: Partial<WrappedTx> & { day: string }): WrappedTx => ({
  type: "EXPENSE", amount: 10_000, currency: "INR", title: "Chai Point", category: "Dining", isLoan: false,
  date: new Date(`${over.day}T12:00:00+05:30`), ...over,
});
const days = (n: number) => Array.from({ length: n }, (_, i) => tx({ day: `2026-03-${String(i + 1).padStart(2, "0")}` }));
const make = (txs: WrappedTx[], name = "Alex Kumar") => computeWrapped({ name, currency: "INR", txs, goals: [], now });

describe("wrapped figures", () => {
  it("needs ten entries", () => {
    expect(make(days(9)).eligible).toBe(false);
    expect(make(days(10)).eligible).toBe(true);
  });
  it("counts only this year, in India's time", () => {
    const d = make([...days(10), tx({ day: "2025-12-31" }), { ...tx({ day: "2026-01-01" }), date: new Date("2025-12-31T20:00:00Z") }]);
    expect(d.entries).toBe(11);
  });
  it("adds up spending, the streak and the favourite place", () => {
    const d = make(days(12));
    expect(d.spent).toBe(120_000);
    expect(d.streak.days).toBe(12);
    expect(d.place).toMatchObject({ name: "Chai Point", visits: 12 });
  });
  it("never calls a loan or rent a favourite place", () => {
    const d = make([...days(10).map((t) => ({ ...t, isLoan: true })), tx({ day: "2026-04-01", title: "House rent" })]);
    expect(d.place).toBeNull();
  });
});

describe("wrapped dates", () => {
  it("is open from 30 December to 31 January", () => {
    expect(wrappedOpen(new Date("2026-12-29T23:59:00+05:30"))).toBe(false);
    expect(wrappedOpen(now)).toBe(true);
    expect(wrappedOpen(new Date("2027-02-01T00:00:00+05:30"))).toBe(false);
  });
});

describe("wrapped notification", () => {
  it("has an id the app knows to open Wrapped with, and different words without a story", () => {
    expect(wrappedPush(true)).toMatchObject({ alertId: "wrapped:2026", title: "Your 2026 is wrapped" });
    expect(wrappedPush(false).title).toBe("A new year is here");
  });
});

describe("wrapped email", () => {
  it("sends people to the app, and says where to get it", () => {
    const mail = wrappedEmail("Alex", WRAPPED_LINK, "i", true);
    expect(mail.subject).toBe("Alex, your 2026 is wrapped");
    expect(mail.html).toContain('href="https://www.spentonline.in/wrapped"');
    expect(mail.html).toContain("Watch in the app");
    expect(mail.text).toContain("spentonline.in to get it");
  });
  it("is different for someone without a Wrapped", () => {
    expect(wrappedEmail("Alex", WRAPPED_LINK, "i", false).html).toContain("Not enough entries");
  });
  it("never lets a typed name become markup", () => {
    expect(wrappedEmail("<img/src=x>", WRAPPED_LINK, "i", true).html).not.toContain("<img/src=x");
  });
});
