import { prisma } from "@/lib/db";
import { authedRoute, json, readJson } from "@/lib/api/route";
import { ACTIONS, reviveDates } from "@/lib/api/registry";

export const dynamic = "force-dynamic";
export const maxDuration = 30;

/** POST /api/v1/action/<name> with { args: [...] } -> the server action's result (the same ones the website's forms call). */
export const POST = authedRoute<{ name: string }>(async (req, { userId, params }) => {
  const action = ACTIONS[params.name];
  if (!action) return json({ error: "Unknown action" }, 404);
  const { args } = await readJson<{ args?: unknown[] }>(req);

  // A write the phone queued while offline carries a key. If it was already done (the answer was lost on the
  // way back), the stored answer is returned and nothing runs twice.
  const key = req.headers.get("idempotency-key")?.slice(0, 80);
  if (key) {
    const done = await prisma.apiRequest.findUnique({ where: { userId_key: { userId, key } } });
    if (done) return json(done.response ?? {});
  }
  const result = (await action(...reviveDates(Array.isArray(args) ? args : []))) ?? {};
  const failed = typeof result === "object" && result !== null && "error" in result && !!(result as { error?: unknown }).error;
  if (key && !failed) {
    await prisma.apiRequest.create({ data: { userId, key, response: result as object } }).catch(() => undefined);
    // Old keys are not needed for long: a retry comes within days at most.
    await prisma.apiRequest.deleteMany({ where: { createdAt: { lt: new Date(Date.now() - 14 * 86_400_000) } } }).catch(() => undefined);
  }
  return json(result);
});
