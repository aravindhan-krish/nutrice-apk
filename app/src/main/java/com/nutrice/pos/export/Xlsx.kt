package com.nutrice.pos.export

import java.io.OutputStream
import java.math.BigDecimal
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** One worksheet. The first row is the header and is written bold. Cells: String, Number, or null (empty). */
class Sheet(val name: String, val rows: List<List<Any?>>)

/**
 * Minimal .xlsx writer: inline strings, plain numbers, a bold header. Opens in Excel, Google Sheets and
 * LibreOffice. shortcut: no column widths, formulas or dates as dates; switch to a library if those are needed.
 */
object Xlsx {
    private const val MAIN = "http://schemas.openxmlformats.org/spreadsheetml/2006/main"
    private const val REL = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"
    private const val HEAD = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"

    fun write(out: OutputStream, sheets: List<Sheet>) {
        require(sheets.isNotEmpty()) { "Nothing to export" }
        ZipOutputStream(out).use { zip ->
            fun put(path: String, xml: String) {
                zip.putNextEntry(ZipEntry(path))
                zip.write(xml.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            val n = sheets.indices
            put(
                "[Content_Types].xml",
                HEAD + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">" +
                    "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>" +
                    "<Default Extension=\"xml\" ContentType=\"application/xml\"/>" +
                    "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>" +
                    "<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>" +
                    n.joinToString("") { "<Override PartName=\"/xl/worksheets/sheet${it + 1}.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>" } +
                    "</Types>",
            )
            put(
                "_rels/.rels",
                HEAD + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
                    "<Relationship Id=\"rId1\" Type=\"$REL/officeDocument\" Target=\"xl/workbook.xml\"/></Relationships>",
            )
            put(
                "xl/workbook.xml",
                HEAD + "<workbook xmlns=\"$MAIN\" xmlns:r=\"$REL\"><sheets>" +
                    n.joinToString("") { "<sheet name=\"${esc(sheetName(sheets[it].name))}\" sheetId=\"${it + 1}\" r:id=\"rId${it + 1}\"/>" } +
                    "</sheets></workbook>",
            )
            put(
                "xl/_rels/workbook.xml.rels",
                HEAD + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
                    n.joinToString("") { "<Relationship Id=\"rId${it + 1}\" Type=\"$REL/worksheet\" Target=\"worksheets/sheet${it + 1}.xml\"/>" } +
                    "<Relationship Id=\"rId${sheets.size + 1}\" Type=\"$REL/styles\" Target=\"styles.xml\"/></Relationships>",
            )
            put(
                "xl/styles.xml",
                HEAD + "<styleSheet xmlns=\"$MAIN\">" +
                    "<fonts count=\"2\"><font><sz val=\"11\"/><name val=\"Calibri\"/></font><font><b/><sz val=\"11\"/><name val=\"Calibri\"/></font></fonts>" +
                    "<fills count=\"2\"><fill><patternFill patternType=\"none\"/></fill><fill><patternFill patternType=\"gray125\"/></fill></fills>" +
                    "<borders count=\"1\"><border><left/><right/><top/><bottom/><diagonal/></border></borders>" +
                    "<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>" +
                    "<cellXfs count=\"2\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/>" +
                    "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\"/></cellXfs></styleSheet>",
            )
            sheets.forEachIndexed { i, s -> put("xl/worksheets/sheet${i + 1}.xml", sheetXml(s)) }
        }
    }

    internal fun sheetXml(sheet: Sheet): String = buildString {
        append(HEAD).append("<worksheet xmlns=\"$MAIN\"><sheetData>")
        sheet.rows.forEachIndexed { r, row ->
            append("<row r=\"${r + 1}\">")
            row.forEachIndexed { c, v ->
                val ref = column(c) + (r + 1)
                val style = if (r == 0) " s=\"1\"" else ""
                when (v) {
                    null -> Unit
                    is Number -> append("<c r=\"$ref\"$style><v>${number(v)}</v></c>")
                    else -> append("<c r=\"$ref\" t=\"inlineStr\"$style><is><t xml:space=\"preserve\">${esc(v.toString())}</t></is></c>")
                }
            }
            append("</row>")
        }
        append("</sheetData></worksheet>")
    }

    /** 0 → A, 25 → Z, 26 → AA. */
    internal fun column(index: Int): String {
        var i = index + 1
        val sb = StringBuilder()
        while (i > 0) {
            val m = (i - 1) % 26
            sb.insert(0, 'A' + m)
            i = (i - 1) / 26
        }
        return sb.toString()
    }

    internal fun number(v: Number): String = when (v) {
        is BigDecimal -> v.stripTrailingZeros().toPlainString()
        is Double, is Float -> BigDecimal(v.toString()).stripTrailingZeros().toPlainString()
        else -> v.toString()
    }

    /** Excel refuses sheet names over 31 characters or with []:*?/\ in them. */
    private fun sheetName(name: String) = name.replace(Regex("[\\[\\]:*?/\\\\]"), " ").take(31)

    internal fun esc(s: String): String = buildString {
        s.forEach { ch ->
            when {
                ch == '&' -> append("&amp;")
                ch == '<' -> append("&lt;")
                ch == '>' -> append("&gt;")
                ch == '"' -> append("&quot;")
                ch < ' ' && ch != '\t' && ch != '\n' && ch != '\r' -> Unit // not allowed in XML
                else -> append(ch)
            }
        }
    }
}
