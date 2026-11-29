import { authedRoute, json, readJson } from "@/lib/api/route";
import { ACTIONS, reviveDates } from "@/lib/api/registry";

export const dynamic = "force-dynamic";
export const maxDuration = 30;

/** POST /api/v1/action/<name> with { args: [...] } -> the server action's result (the same ones the website's forms call). */
export const POST = authedRoute<{ name: string }>(async (req, { params }) => {
  const action = ACTIONS[params.name];
  if (!action) return json({ error: "Unknown action" }, 404);
  const { args } = await readJson<{ args?: unknown[] }>(req);
  const result = await action(...reviveDates(Array.isArray(args) ? args : []));
  return json(result ?? {});
});
