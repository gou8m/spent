import { describe, expect, it } from "vitest";
import { strFromU8, unzipSync } from "fflate";
import { buildXlsx } from "@/lib/xlsx";

describe("Excel writer", () => {
  const file = buildXlsx("People", [{ header: "Name", width: 20 }, { header: "Phone", width: 14 }], [["=HYPERLINK(\"x\")", "+91 98765 43210"], ["A & B <c>", ""]]);
  const parts = unzipSync(file);
  const sheet = strFromU8(parts["xl/worksheets/sheet1.xml"]);

  it("is a real workbook package", () => {
    for (const f of ["[Content_Types].xml", "_rels/.rels", "xl/workbook.xml", "xl/_rels/workbook.xml.rels", "xl/styles.xml", "xl/worksheets/sheet1.xml"]) expect(parts[f]).toBeDefined();
  });

  it("writes every value as text, so nothing runs as a formula", () => {
    expect(sheet).not.toContain("<f>");
    expect(sheet).toContain('t="inlineStr"');
    expect(sheet).toContain("=HYPERLINK(&quot;x&quot;)");
    expect(sheet).toContain("+91 98765 43210");
  });

  it("escapes special characters and keeps the header frozen with filters", () => {
    expect(sheet).toContain("A &amp; B &lt;c&gt;");
    expect(sheet).toContain('state="frozen"');
    expect(sheet).toContain('<autoFilter ref="A1:B3"/>');
  });
});
