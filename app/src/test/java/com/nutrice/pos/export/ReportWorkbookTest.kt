package com.nutrice.pos.export

import androidx.test.core.app.ApplicationProvider
import android.content.Context
import com.nutrice.pos.domain.DayReport
import com.nutrice.pos.domain.DaySales
import com.nutrice.pos.domain.MonthReport
import com.nutrice.sheetdata.Figures
import com.nutrice.sheetdata.Tab
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZonedDateTime
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReportWorkbookTest {
    private val month = YearMonth.of(2026, 11)
    private val timestamp = ZonedDateTime.parse("2026-11-01T20:00:00+05:30[Asia/Kolkata]")

    @Test
    fun sheetsSnapshotPreservesPaiseAndIncludesEmptyDaysAndCancelledBills() {
        val date = month.atDay(1)
        val empty = date.plusDays(1)
        val statement = Statement(
            MonthReport(month, listOf(
                DayReport(date, DaySales(date, 10, 15, 1, 1025), 1025, 301, 100),
                DayReport(empty, null, 0, 301, 100),
            ), 2),
            listOf(
                Sheet("Sales", emptyList()),
                Sheet("Bills", listOf(emptyList(), listOf("B1", date.toString(), "1:00 PM", "Mango", "Split", 10, 15, 25,
                    "Paid", null, "Owner"), listOf("B2", date.toString(), "2:00 PM", "Mango", "Cash", 25, 0, 25,
                    "Cancelled", "Wrong item", "Owner"))),
                Sheet("Items sold", emptyList()),
                Sheet("Expenses", listOf(emptyList(), listOf(date.toString(), "Other", "Shop", "Cash", 2, null))),
                Sheet("Bill Lines", listOf(emptyList(), listOf("B1", date.toString(), "7", "Mango", 1, 25, BigDecimal("14.75"), 25, BigDecimal("10.25"), "Paid"),
                    listOf("B2", date.toString(), "7", "Mango", 1, 25, BigDecimal("14.75"), 25, BigDecimal("10.25"), "Cancelled"))),
            ),
            listOf(DrawerStatement(date.toString(), 100, 110, 108)),
        )
        val (first, second) = statement.sheetDays()
        assertEquals(Figures(1000, 1500, 1, 200, 424), first.figures)
        assertEquals(2, first.tables.getValue(Tab.BILLS).size)
        assertEquals(listOf("Mango", 1L, 2500L, 1025L), first.tables.getValue(Tab.ITEMS).single())
        assertEquals(-200L, first.tables.getValue(Tab.DRAWER).single().last())
        assertEquals(empty, second.date)
        assertTrue(second.tables.getValue(Tab.BILLS).isEmpty())
        assertEquals(-401L, second.figures.net)
    }

    @Test
    fun templateUsesLiveRowsAndKeepsFiltersAndStyles() {
        val day = "2026-11-01"
        val sheets = listOf(
            sales(listOf(listOf(day, "Sunday", 1, 10, 15, 25, 10, 3, 1, 6)), 1, 10, 15, 10, 3, 1, 6, 2),
            Sheet("Bills", listOf(emptyList(), listOf("B1", day, "11:30 AM", "Mango ×1", "Split", 10, 15, 25, "Paid", null, "A & B"),
                listOf("B2", day, "1:30 PM", "Mango ×1", "Cash", 25, 0, 25, "Cancelled", "Wrong item", "Staff"))),
            Sheet("Items sold", listOf(emptyList(), listOf("Mango", 1, 25, 10))),
            Sheet("Expenses", listOf(emptyList(), listOf(day, "Other", "Shop", "Cash", 2, null))),
            Sheet("Bill Lines", listOf(emptyList(), listOf("B1", day, "7", "Mango", 1, 25, 15, 25, 10, "Paid"),
                listOf("B2", day, "7", "Mango", 1, 25, 15, 25, 10, "Cancelled"))),
        )
        val files = export(sheets, timestamp.toLocalDate())
        val salesXml = files.getValue("xl/worksheets/sheet1.xml")
        assertTrue(salesXml.contains("""r="J15" s="57"><x:f>ROUND(J12-J14,2)</x:f><x:v>4</x:v>"""))
        assertTrue(salesXml.contains("""ref="G15:I15""""))
        assertTrue(salesXml.contains("""sqref="J20:J22""""))
        assertTrue(salesXml.contains("Shop &amp; Store"))
        assertTrue(files.getValue("xl/worksheets/sheet2.xml").contains("Wrong item"))
        assertTrue(files.getValue("xl/worksheets/sheet5.xml").contains("<x:v>Cancelled</x:v>"))
        assertTrue(files.getValue("xl/tables/table1.xml").contains("""<x:autoFilter ref="A8:K10""""))
        assertTrue(files.getValue("xl/tables/table3.xml").contains("""<x:autoFilter ref="A8:J10""""))
        assertTrue("xl/drawings/drawing5.xml" in files)
        assertFalse(files.values.any { it.contains("SAMPLE DATA") || it.contains("Duplicate entry") })
    }

    @Test
    fun statementLabelsTheCrossYearRangeAndIncludesCashDrawerRows() {
        val from = LocalDate.of(2025, 12, 31)
        val to = LocalDate.of(2026, 1, 1)
        val sheets = listOf(sales(emptyList(), 0, 0, 0, 0, 0, 0, 0, 0)) +
            listOf("Bills", "Items sold", "Expenses", "Bill Lines").map { Sheet(it, listOf(emptyList())) }
        val files = export(sheets, to, from, listOf(DrawerStatement(from.toString(), 100, 100, 98)))
        val salesXml = files.getValue("xl/worksheets/sheet1.xml")
        assertTrue(salesXml.contains("31 Dec 2025 to 1 Jan 2026"))
        assertTrue(salesXml.contains("CASH DRAWER BY DAY"))
        assertTrue(salesXml.contains("<x:v>-2</x:v>"))
        val expenseXml = files.getValue("xl/worksheets/sheet4.xml")
        assertTrue(expenseXml.contains((from.toEpochDay() + 25569).toString()))
        assertTrue(expenseXml.contains((to.plusDays(1).toEpochDay() + 25569).toString()))
    }

    @Test
    fun templateKeepsAFilterableEmptyRegisterAndValidZeroTotals() {
        val sheets = listOf(sales(emptyList(), 0, 0, 0, 0, 0, 0, 0, 0)) +
            listOf("Bills", "Items sold", "Expenses", "Bill Lines").map { Sheet(it, listOf(emptyList())) }
        val files = export(sheets, month.atDay(1).minusDays(1))
        assertTrue(files.getValue("xl/tables/table1.xml").contains("""<x:autoFilter ref="A8:K9""""))
        assertTrue(files.getValue("xl/tables/table2.xml").contains("""<x:autoFilter ref="A8:F9""""))
        assertTrue(files.getValue("xl/tables/table3.xml").contains("""<x:autoFilter ref="A8:J9""""))
        assertTrue(files.getValue("xl/worksheets/sheet1.xml").contains("""r="F11" s="52"><x:f>0</x:f><x:v>0</x:v>"""))
    }

    private fun sales(
        days: List<List<Any?>>, count: Int, cash: Int, gpay: Int, margin: Int, rent: Int,
        electricity: Int, profit: Int, expenses: Int,
    ) = Sheet("Sales", listOf(emptyList<Any?>()) + days + listOf(
        listOf("Total", null, count, cash, gpay, cash + gpay, margin, rent, electricity, profit),
        emptyList(), listOf("Expenses ₹", expenses), listOf("Net profit ₹", BigDecimal(profit - expenses)),
    ))

    private fun export(
        sheets: List<Sheet>,
        today: LocalDate,
        from: LocalDate = month.atDay(1),
        drawers: List<DrawerStatement> = emptyList(),
    ): Map<String, String> {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val output = ByteArrayOutputStream()
        context.assets.open(ReportWorkbook.TEMPLATE).use {
            ReportWorkbook.write(output, it, sheets, from, today, timestamp, "Shop & Store", drawers)
        }
        return ZipInputStream(ByteArrayInputStream(output.toByteArray())).use { zip ->
            generateSequence { zip.nextEntry }.filter { it.name.endsWith(".xml") }.associate { entry ->
                val bytes = zip.readBytes()
                val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(ByteArrayInputStream(bytes))
                assertEquals(true, doc.documentElement != null)
                entry.name to bytes.toString(Charsets.UTF_8)
            }
        }
    }
}
