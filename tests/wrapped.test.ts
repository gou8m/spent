import { beforeAll, describe, expect, it } from "vitest";
import { computeWrapped, readWrappedToken, signWrappedToken, wrappedOpen, type WrappedTx } from "@/lib/wrapped";
import { renderWrapped } from "@/lib/wrapped-page";
import { wrappedEmail } from "@/lib/email-wrapped";

const now = new Date("2026-12-30T09:00:00+05:30");
const tx = (over: Partial<WrappedTx> & { day: string }): WrappedTx => ({
  type: "EXPENSE", amount: 10_000, currency: "INR", title: "Chai Point", category: "Dining", isLoan: false,
  date: new Date(`${over.day}T12:00:00+05:30`), ...over,
});
const days = (n: number) => Array.from({ length: n }, (_, i) => tx({ day: `2026-03-${String(i + 1).padStart(2, "0")}` }));
const make = (txs: WrappedTx[], name = "Alex Kumar") => computeWrapped({ name, currency: "INR", txs, goals: [], now });

beforeAll(() => { process.env.AUTH_SECRET = "test-secret-for-wrapped"; });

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

describe("wrapped link", () => {
  it("opens for its owner and closes after January", async () => {
    const token = await signWrappedToken("user-1");
    expect(await readWrappedToken(token, now)).toBe("user-1");
    expect(await readWrappedToken(token, new Date("2027-02-02T00:00:00+05:30"))).toBeNull();
    expect(await readWrappedToken(token + "x", now)).toBeNull();
  });
  it("is open from 30 December to 31 January", () => {
    expect(wrappedOpen(new Date("2026-12-29T23:59:00+05:30"))).toBe(false);
    expect(wrappedOpen(now)).toBe(true);
    expect(wrappedOpen(new Date("2027-02-01T00:00:00+05:30"))).toBe(false);
  });
});

describe("wrapped page and email", () => {
  it("shows the story with ten entries, and the not-enough screen with fewer", () => {
    expect(renderWrapped(make(days(10)))).toContain('id="s8"');
    const short = renderWrapped(make(days(3)));
    expect(short).toContain("Not enough entries");
    expect(short).toContain("start new with Spent");
    expect(short).not.toContain('id="s8"');
  });
  it("never lets typed text become markup", () => {
    const bad = '<img src=x onerror=alert(1)></script>';
    const html = renderWrapped(make(days(10).map((t) => ({ ...t, title: bad, category: bad })), bad));
    expect(html).not.toContain("<img src=x");
    expect(wrappedEmail(bad, "https://x.test/w", "https://x.test/i.gif", true).html).not.toContain("<img src=x");
  });
  it("sends a different email to someone without a Wrapped", () => {
    expect(wrappedEmail("Alex", "u", "i", true).subject).toBe("Alex, your 2026 is wrapped");
    expect(wrappedEmail("Alex", "u", "i", false).html).toContain("Not enough entries");
  });
});
