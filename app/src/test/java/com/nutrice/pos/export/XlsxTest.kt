package com.nutrice.pos.export

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.math.BigDecimal
import java.util.zip.ZipInputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class XlsxTest {

    private fun entries(bytes: ByteArray): Map<String, String> =
        ZipInputStream(ByteArrayInputStream(bytes)).use { z ->
            generateSequence { z.nextEntry }.associate { it.name to z.readBytes().toString(Charsets.UTF_8) }
        }

    @Test
    fun writesAValidPackageWithOneFilePerSheet() {
        val out = ByteArrayOutputStream()
        Xlsx.write(out, listOf(Sheet("Sales", listOf(listOf("Date", "Total ₹"), listOf("2026-10-04", 5345))), Sheet("Bills", listOf(listOf("Bill no")))))
        val files = entries(out.toByteArray())
        assertTrue(files.keys.containsAll(listOf("[Content_Types].xml", "_rels/.rels", "xl/workbook.xml", "xl/_rels/workbook.xml.rels", "xl/styles.xml", "xl/worksheets/sheet1.xml", "xl/worksheets/sheet2.xml")))
        assertTrue(files.getValue("xl/workbook.xml").contains("<sheet name=\"Bills\" sheetId=\"2\" r:id=\"rId2\"/>"))
        assertTrue(files.getValue("xl/worksheets/sheet1.xml").contains("<c r=\"B2\"><v>5345</v></c>"))
    }

    @Test
    fun cellsAreTypedAndEscaped() {
        val xml = Xlsx.sheetXml(Sheet("S", listOf(listOf("Head"), listOf("Tom & <Jerry>", BigDecimal.valueOf(160_350, 2), null, -20))))
        assertTrue(xml.contains("<c r=\"A1\" t=\"inlineStr\" s=\"1\">")) // header is bold
        assertTrue(xml.contains("Tom &amp; &lt;Jerry&gt;"))
        assertTrue(xml.contains("<c r=\"B2\"><v>1603.5</v></c>"))
        assertFalse(xml.contains("r=\"C2\"")) // empty cell is skipped
        assertTrue(xml.contains("<c r=\"D2\"><v>-20</v></c>"))
    }

    @Test
    fun columnLettersRollOver() {
        assertEquals("A", Xlsx.column(0))
        assertEquals("Z", Xlsx.column(25))
        assertEquals("AA", Xlsx.column(26))
        assertEquals("AZ", Xlsx.column(51))
        assertEquals("BA", Xlsx.column(52))
    }

    @Test
    fun badSheetNamesAreCleaned() {
        val out = ByteArrayOutputStream()
        Xlsx.write(out, listOf(Sheet("Oct/Nov: sales [draft] and a very long name indeed", listOf(listOf("x")))))
        val name = Regex("<sheet name=\"([^\"]+)\"").find(entries(out.toByteArray()).getValue("xl/workbook.xml"))!!.groupValues[1]
        assertEquals(31, name.length)
        assertFalse(name.any { it in "[]:*?/\\" })
    }
}
