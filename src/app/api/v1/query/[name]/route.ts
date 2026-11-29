import { authedRoute, json, readJson } from "@/lib/api/route";
import { QUERIES, reviveDates } from "@/lib/api/registry";

export const dynamic = "force-dynamic";
export const maxDuration = 30;

/** POST /api/v1/query/<name> with a JSON arguments object -> the query's result. */
export const POST = authedRoute<{ name: string }>(async (req, { userId, params }) => {
  const query = QUERIES[params.name];
  if (!query) return json({ error: "Unknown query" }, 404);
  const args = reviveDates(await readJson<Record<string, unknown>>(req));
  return json(await query(userId, args));
});
