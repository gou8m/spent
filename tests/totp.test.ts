import { describe, expect, it } from "vitest";
import { codeAt, matchStep, toBase32 } from "@/lib/totp";

describe("one-time codes", () => {
  const secret = Buffer.from("12345678901234567890");

  it("matches the RFC 6238 test vectors", () => {
    expect(codeAt(secret, Math.floor(59 / 30), 8)).toBe("94287082");
    expect(codeAt(secret, Math.floor(1111111109 / 30), 8)).toBe("07081804");
    expect(codeAt(secret, Math.floor(20000000000 / 30), 8)).toBe("65353130");
  });

  it("accepts the current code and one step either side, nothing else", () => {
    const now = 1_700_000_000_000;
    const step = Math.floor(now / 30000);
    expect(matchStep(secret, codeAt(secret, step), now)).toBe(step);
    expect(matchStep(secret, codeAt(secret, step - 1), now)).toBe(step - 1);
    expect(matchStep(secret, codeAt(secret, step + 2), now)).toBeNull();
    expect(matchStep(secret, "12345", now)).toBeNull();
    expect(matchStep(secret, "abcdef", now)).toBeNull();
  });

  it("encodes in base32 the way authenticator apps expect", () => {
    expect(toBase32(secret)).toBe("GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ");
  });
});
