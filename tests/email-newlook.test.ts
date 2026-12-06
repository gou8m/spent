import { describe, expect, it } from "vitest";
import { writeFileSync } from "node:fs";
import { newLookEmail } from "@/lib/email-newlook";

describe("new look email", () => {
  const mail = newLookEmail("Alex Morgan <b>", "https://example.com/spent.apk", "https://example.com/new-look.png");

  it("is real text with one picture, and has a plain-text version", () => {
    expect(mail.html).toContain("Safe to spend");
    expect(mail.html.match(/<img /g)?.length).toBe(1);
    expect(mail.text).toContain("Safe to spend");
    expect(mail.text).toContain("https://example.com/spent.apk");
  });

  it("escapes the name and never mentions amounts", () => {
    expect(mail.html).not.toContain("Morgan <b>");
    expect(mail.html).toContain("Hi Alex,");
    expect(mail.html).not.toMatch(/₹|\$\d/);
  });

  it("can write a preview file for a look at the real HTML", () => {
    if (process.env.EMAIL_PREVIEW) writeFileSync(process.env.EMAIL_PREVIEW, mail.html.replace("https://example.com/new-look.png", "file:///C:/Users/gouth/OneDrive/Desktop/spent/public/email/new-look.png"));
  });
});
