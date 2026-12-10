import { describe, expect, it } from "vitest";
import { computeWrapped, wrappedOpen, wrappedYear, WRAPPED_LINK, wrappedPush, type WrappedTx } from "@/lib/wrapped";
import { wrappedEmail, wrappedPicture } from "@/lib/email-wrapped";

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
  it("comes back every year, and January still belongs to the year before", () => {
    expect(wrappedOpen(new Date("2027-12-30T08:00:00+05:30"))).toBe(true);
    expect(wrappedOpen(new Date("2030-01-15T08:00:00+05:30"))).toBe(true);
    expect(wrappedOpen(new Date("2028-06-15T08:00:00+05:30"))).toBe(false);
    expect(wrappedYear(new Date("2028-01-31T23:00:00+05:30"))).toBe(2027);
    expect(wrappedYear(new Date("2028-02-01T01:00:00+05:30"))).toBe(2028);
  });
  it("tells next year's story from next year's entries", () => {
    const d = computeWrapped({ name: "Alex", currency: "INR", goals: [], now: new Date("2027-12-30T09:00:00+05:30"), txs: [...days(10), tx({ day: "2027-05-01" })] });
    expect(d).toMatchObject({ year: 2027, entries: 1 });
  });
});

describe("wrapped notification", () => {
  it("has an id the app knows to open Wrapped with, and different words without a story", () => {
    expect(wrappedPush(true, 2027)).toMatchObject({ alertId: "wrapped:2027", title: "Your 2027 is wrapped" });
    expect(wrappedPush(false, 2027).title).toBe("A new year is here");
  });
});

describe("wrapped email", () => {
  it("sends people to the app, and says where to get it", () => {
    const mail = wrappedEmail("Alex", WRAPPED_LINK, "i", true, 2026);
    expect(mail.subject).toBe("Alex, your 2026 is wrapped");
    expect(mail.html).toContain('href="https://www.spentonline.in/wrapped"');
    expect(mail.html).toContain("Watch in the app");
    expect(mail.text).toContain("spentonline.in to get it");
  });
  it("is different for someone without a Wrapped", () => {
    expect(wrappedEmail("Alex", WRAPPED_LINK, "i", false, 2026).html).toContain("Not enough entries");
  });
  it("never lets a typed name become markup", () => {
    expect(wrappedEmail("<img/src=x>", WRAPPED_LINK, "i", true, 2026).html).not.toContain("<img/src=x");
  });
  it("uses a still picture for that year", () => {
    expect(wrappedPicture(2027)).toBe("https://www.spentonline.in/email/wrapped-2027.png");
    expect(wrappedPicture(2040)).toContain("wrapped-any.png");
  });
});
