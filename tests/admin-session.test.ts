import { beforeAll, describe, expect, it } from "vitest";

describe("admin session", () => {
  beforeAll(() => { process.env.AUTH_SECRET = "test-secret-for-admin-session-0123456789"; });

  it("accepts a freshly signed session and rejects anything else", async () => {
    const { signAdminSession, verifyAdminSession } = await import("@/lib/admin");
    const { token } = await signAdminSession();
    expect(await verifyAdminSession(token)).toBe(true);
    expect(await verifyAdminSession(token + "x")).toBe(false);
    expect(await verifyAdminSession(undefined)).toBe(false);
    expect(await verifyAdminSession("not-a-token")).toBe(false);
  });
});
