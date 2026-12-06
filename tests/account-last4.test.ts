import { describe, expect, it } from "vitest";
import { accountSchema } from "@/lib/validations/account";

const base = { name: "HDFC Savings", type: "BANK", currency: "INR", startingBalance: 100, icon: "landmark", color: "blue" };

describe("account last four digits", () => {
  it("accepts four digits, nothing, or leaving it out", () => {
    expect(accountSchema.safeParse({ ...base, last4: "1234" }).success).toBe(true);
    expect(accountSchema.safeParse({ ...base, last4: "" }).success).toBe(true);
    expect(accountSchema.safeParse(base).success).toBe(true);
  });

  it("rejects anything else", () => {
    for (const bad of ["123", "12345", "12a4", " 123", "１２３４"]) expect(accountSchema.safeParse({ ...base, last4: bad }).success).toBe(false);
  });
});
