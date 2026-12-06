import { createHmac } from "node:crypto";
import { describe, expect, it } from "vitest";
import { verifyWebhook } from "@/lib/email-log";

describe("mail webhook signature", () => {
  const secretBytes = Buffer.from("a-test-signing-secret-value-1234");
  const secret = "whsec_" + secretBytes.toString("base64");
  const body = JSON.stringify({ type: "email.delivered", data: { email_id: "abc" } });
  const now = 1_800_000_000_000;
  const ts = String(Math.floor(now / 1000));
  const sig = "v1," + createHmac("sha256", secretBytes).update(`msg_1.${ts}.${body}`).digest("base64");

  it("accepts a correct signature", () => expect(verifyWebhook(secret, { id: "msg_1", timestamp: ts, signature: sig }, body, now)).toBe(true));
  it("accepts when several signatures are listed", () => expect(verifyWebhook(secret, { id: "msg_1", timestamp: ts, signature: "v1,AAAA " + sig }, body, now)).toBe(true));
  it("rejects a changed body, a wrong secret and an old timestamp", () => {
    expect(verifyWebhook(secret, { id: "msg_1", timestamp: ts, signature: sig }, body + " ", now)).toBe(false);
    expect(verifyWebhook("whsec_" + Buffer.from("other").toString("base64"), { id: "msg_1", timestamp: ts, signature: sig }, body, now)).toBe(false);
    expect(verifyWebhook(secret, { id: "msg_1", timestamp: ts, signature: sig }, body, now + 10 * 60 * 1000)).toBe(false);
    expect(verifyWebhook(secret, { id: null, timestamp: ts, signature: sig }, body, now)).toBe(false);
  });
});
