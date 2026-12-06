import { format } from "date-fns";
import { authedRoute, json } from "@/lib/api/route";
import { getStatementData } from "@/lib/statement";
import { resolveStatementRange } from "@/lib/statement-range";
import { renderStatementPdf } from "@/lib/pdf/statement-pdf";

export const dynamic = "force-dynamic";
export const maxDuration = 60;

/** GET /api/v1/statement?range=last-month|3-months|6-months|custom[&from=&to=] -> the PDF statement (the website's builder, in the app's look). */
export const GET = authedRoute(async (req, { userId }) => {
  const params = req.nextUrl.searchParams;
  const resolved = resolveStatementRange(params.get("range") ?? "", params.get("from"), params.get("to"));
  if ("error" in resolved) return json({ error: resolved.error }, 400);

  const data = await getStatementData(userId, resolved.start, resolved.end);
  const pdf = await renderStatementPdf(data, "porcelain");
  const filename = `spent-statement-${format(resolved.start, "yyyy-MM-dd")}-to-${format(resolved.end, "yyyy-MM-dd")}.pdf`;
  return new Response(new Uint8Array(pdf), {
    headers: {
      "Content-Type": "application/pdf",
      "Content-Disposition": `attachment; filename="${filename}"`,
      "Cache-Control": "private, no-store",
    },
  });
});
