import { cookies, headers } from "next/headers";
import { buildXlsx } from "@/lib/xlsx";
import { ADMIN_COOKIE, audit, checkAdminCode, exportRows, isAdminKey, verifyAdminSession } from "@/lib/admin";
import { ipFromHeaders, withinRateLimit } from "@/lib/rate-limit";

export const dynamic = "force-dynamic";
export const runtime = "nodejs";

const notFound = () => new Response("Not found", { status: 404 });

/**
 * The full list of people (name, email, phone, date of birth) as an Excel file. The only place whole addresses and numbers
 * leave the server. Needs the secret address, a signed-in session AND a fresh authenticator code, entered for this download.
 */
export async function POST(req: Request, { params }: { params: Promise<{ key: string }> }) {
  const { key } = await params;
  const h = await headers();
  const ip = ipFromHeaders(h);
  const agent = h.get("user-agent") ?? "";
  if (!(await withinRateLimit(`admin-export:${ip}`, 5, 900))) return notFound();
  if (!(await isAdminKey(key)) || !(await verifyAdminSession((await cookies()).get(ADMIN_COOKIE)?.value, agent))) return notFound();
  // Same origin only: a form on another site cannot start a download.
  const origin = req.headers.get("origin");
  if (origin && new URL(origin).host !== h.get("host")) return notFound();
  const code = String((await req.formData()).get("code") ?? "");
  if (!(await checkAdminCode(code))) {
    await audit("download refused (wrong code)", ip, agent);
    return new Response("That code is not right. Go back and try the next one.", { status: 403, headers: { "Cache-Control": "no-store" } });
  }

  const people = await exportRows();
  const day = (d: Date | null) => (d ? d.toISOString().slice(0, 10) : "");
  const file = buildXlsx(
    "People",
    [
      { header: "Name", width: 26 }, { header: "Email", width: 36 }, { header: "Phone", width: 18 }, { header: "Date of birth", width: 16 },
      { header: "Joined", width: 16 }, { header: "Currency", width: 10 }, { header: "Email verified", width: 14 },
    ],
    people.map((p) => [p.name, p.email, p.phone ?? "", day(p.dateOfBirth), day(p.createdAt), p.currency, p.emailVerified ? "Yes" : "No"]),
  );

  await audit(`downloaded the list (${people.length} people)`, ip, agent);
  const buffer = Buffer.from(file);
  return new Response(buffer, {
    headers: {
      "Content-Type": "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
      "Content-Disposition": `attachment; filename="spent-people-${new Date().toISOString().slice(0, 10)}.xlsx"`,
      "Cache-Control": "no-store",
    },
  });
}
