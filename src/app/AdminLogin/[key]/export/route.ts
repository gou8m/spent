import { cookies, headers } from "next/headers";
import ExcelJS from "exceljs";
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
  const book = new ExcelJS.Workbook();
  book.creator = "Spent.";
  const sheet = book.addWorksheet("People", { views: [{ state: "frozen", ySplit: 1 }] });
  sheet.columns = [
    { header: "Name", key: "name", width: 26 },
    { header: "Email", key: "email", width: 36 },
    { header: "Phone", key: "phone", width: 18 },
    { header: "Date of birth", key: "dob", width: 16 },
    { header: "Joined", key: "joined", width: 16 },
    { header: "Currency", key: "currency", width: 10 },
    { header: "Email verified", key: "verified", width: 14 },
  ];
  const day = (d: Date | null) => (d ? d.toISOString().slice(0, 10) : "");
  // Text cells, so a name or phone that starts with "=" or "+" is never run as a formula.
  for (const p of people) sheet.addRow({ name: p.name, email: p.email, phone: p.phone ?? "", dob: day(p.dateOfBirth), joined: day(p.createdAt), currency: p.currency, verified: p.emailVerified ? "Yes" : "No" });
  sheet.getColumn("phone").numFmt = "@";
  const head = sheet.getRow(1);
  head.height = 24;
  head.eachCell((c) => {
    c.font = { bold: true, color: { argb: "FFFFFFFF" } };
    c.fill = { type: "pattern", pattern: "solid", fgColor: { argb: "FF2654F0" } };
    c.alignment = { vertical: "middle" };
  });
  sheet.autoFilter = { from: "A1", to: "G1" };

  await audit(`downloaded the list (${people.length} people)`, ip, agent);
  const buffer = Buffer.from(await book.xlsx.writeBuffer());
  return new Response(buffer, {
    headers: {
      "Content-Type": "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
      "Content-Disposition": `attachment; filename="spent-people-${new Date().toISOString().slice(0, 10)}.xlsx"`,
      "Cache-Control": "no-store",
    },
  });
}
