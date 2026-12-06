import { beforeAll, describe, expect, it } from "vitest";

describe("dashboard session and masking", () => {
  beforeAll(() => { process.env.AUTH_SECRET = "test-secret-for-admin-session-0123456789"; });

  it("rejects anything that is not a real session, before touching the database", async () => {
    const { verifyAdminSession } = await import("@/lib/admin");
    expect(await verifyAdminSession(undefined, "agent")).toBe(false);
    expect(await verifyAdminSession("not-a-token", "agent")).toBe(false);
    expect(await verifyAdminSession("a.b.c", "agent")).toBe(false);
  });

  it("hides most of an email and a phone number", async () => {
    const { maskEmail, maskPhone } = await import("@/lib/admin");
    expect(maskEmail("hello.world@gmail.com")).toBe("h••••••@gmail.com");
    expect(maskEmail("ab@x.in")).toBe("a••@x.in");
    expect(maskEmail("hello.world@gmail.com")).not.toContain("world");
    expect(maskPhone("+91 96566 33878")).toBe("•••• 78");
    expect(maskPhone(null)).toBeNull();
    expect(maskPhone("12")).toBe("••••");
  });
});
