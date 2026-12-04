import { describe, expect, it } from "vitest";
import { PUSH_KINDS, pushText } from "@/lib/push-text";

describe("push notification wording", () => {
  it("never carries amounts or names", () => {
    for (const kind of PUSH_KINDS.filter((k) => k !== "holiday:")) {
      const text = pushText({ id: `${kind}abc`, title: "Repay Ravi ₹12,000" });
      expect(`${text.title} ${text.body}`).not.toMatch(/Ravi|₹|\d/);
    }
  });

  it("names the holiday, which says nothing about the person", () => {
    expect(pushText({ id: "holiday:diwali", title: "Diwali is today" }).title).toBe("Diwali is today");
  });

  it("is generic for anything it does not know", () => {
    expect(pushText({ id: "other:1", title: "Secret" }).title).toBe("Spent");
  });
});
