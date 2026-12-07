import { describe, expect, it } from "vitest";
import { adminMessage } from "@/lib/email-admin-message";

describe("owner-written email", () => {
  it("fills in each person's first name and keeps paragraphs", () => {
    const m = adminMessage("Hello", "Hi {first name},\n\nSecond paragraph.\nSame paragraph.", "Aarav Mehta");
    expect(m.html).toContain("Hi Aarav,");
    expect(m.html).toContain("Second paragraph.<br>Same paragraph.");
    expect(m.text).toContain("Hi Aarav,");
  });

  it("escapes anything typed, so it can never inject markup", () => {
    const m = adminMessage("<b>x</b>", "<script>alert(1)</script>", "<img src=x>");
    expect(m.html).not.toContain("<script>");
    expect(m.html).not.toContain("<b>x</b>");
    expect(m.html).not.toContain("<img src=x>");
    expect(m.html).toContain("&lt;script&gt;");
  });

  it("falls back to a friendly greeting when there is no name", () => {
    expect(adminMessage("s", "Hi {first name}", "  ").text).toContain("Hi there");
  });
});
