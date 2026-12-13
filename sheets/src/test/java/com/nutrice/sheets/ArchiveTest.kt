package com.nutrice.sheets

import androidx.test.core.app.ApplicationProvider
import com.nutrice.sheetdata.Figures
import com.nutrice.sheetdata.SheetDay
import com.nutrice.sheetdata.Tab
import com.nutrice.sheetdata.Transfer
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ArchiveTest {
    private val source = UUID.randomUUID()
    private val monday = LocalDate.of(2026, 11, 9)
    private val tuesday = monday.plusDays(1)
    private val month = YearMonth.from(monday)

    @Test fun `overlapping and repeated exports replace one day and preserve latest revision`() {
        Archive(ApplicationProvider.getApplicationContext()).use { archive ->
            val first = Transfer(source, 1, listOf(day(monday, 2000), day(tuesday, 3000)))
            archive.save(Transfer.read(first.encode().inputStream()))
            archive.save(first)
            archive.save(Transfer(source, 2, listOf(day(monday, 0))))
            archive.save(first)

            assertEquals(listOf(tuesday, monday), archive.days(month).map { it.date })
            assertEquals(3000L, archive.days(month).sumOf { it.figures.sales })
            assertEquals(emptyList<List<Any?>>(), archive.day(monday)?.tables?.get(Tab.BILLS))
            assertEquals(3000L, archive.day(tuesday)?.tables?.getValue(Tab.BILLS)?.single()?.get(7))
        }
    }

    @Test fun `changing POS installation requires matching confirmation before replacing the archive`() {
        Archive(ApplicationProvider.getApplicationContext()).use { archive ->
            archive.save(Transfer(source, 1, listOf(day(monday, 2000))))
            val replacement = Transfer(UUID.randomUUID(), 1, listOf(day(tuesday, 3000)))
            assertThrows(IllegalStateException::class.java) { archive.save(replacement) }
            assertEquals(listOf(monday), archive.days(month).map { it.date })

            archive.save(replacement, source)
            assertNull(archive.day(monday))
            assertEquals(replacement.source, archive.source())
            assertEquals(listOf(tuesday), archive.days(month).map { it.date })
        }
    }

    @Test fun `transfer rejects duplicate or missing dates`() {
        val invalid = Transfer(source, 1, listOf(day(monday, 2000), day(monday.plusDays(2), 3000)))
        assertThrows(IllegalArgumentException::class.java) { Transfer.read(invalid.encode().inputStream()) }
    }

    private fun day(date: LocalDate, cash: Long): SheetDay {
        val bills = if (cash == 0L) emptyList() else listOf(listOf("1", date.toString(), "10:00 AM", "Vanilla", "Cash", cash, 0L, cash, "Paid", null, "Owner"))
        return SheetDay(date, Figures(cash, 0, bills.size.toLong(), 0, 0), mapOf(Tab.BILLS to bills))
    }
}
