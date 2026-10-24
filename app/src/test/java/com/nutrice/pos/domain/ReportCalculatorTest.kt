package com.nutrice.pos.domain

import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReportCalculatorTest {

    private val oct = YearMonth.of(2026, 10)
    private fun d(day: Int) = LocalDate.of(2026, 10, day)

    // daily totals from the Panagudi sheet, 1 to 4 Oct
    private val sales = listOf(
        DaySales(d(1), 2215, 1200, 20),
        DaySales(d(2), 1520, 1525, 18),
        DaySales(d(3), 3185, 1805, 30),
        DaySales(d(4), 3130, 2215, 34),
    )
    private val costs = listOf(
        FixedCost(FixedCostKind.RENT, 8_333, d(1)),
        FixedCost(FixedCostKind.RENT, 5_000, d(5)),
        FixedCost(FixedCostKind.EB, 13_000, d(1)),
    )

    @Test
    fun dayProfitIsShareMinusRentAndEb() {
        val r = ReportCalculator.month(oct, today = d(4), sales, costs, sharePct = 30, expenses = 0)
        val oct4 = r.days.last()
        assertEquals(160_350L, oct4.sharePaise) // 30% of ₹5,345
        assertEquals(26_881L, oct4.rentPaise) // ₹8,333 / 31 days
        assertEquals(41_935L, oct4.ebPaise) // ₹13,000 / 31 days
        assertEquals(160_350L - 26_881 - 41_935, oct4.profitPaise)
        assertEquals(16_795L, r.sales)
        assertEquals(4, r.openDays)
    }

    @Test
    fun rentChangeAppliesFromItsDateAndFutureDaysAreNotCharged() {
        val r = ReportCalculator.month(oct, today = d(10), sales, costs, sharePct = 30, expenses = 0)
        assertEquals(10, r.days.size)
        assertEquals(26_881L, r.days[3].rentPaise)
        assertEquals(16_129L, r.days[4].rentPaise) // 5 Oct: ₹5,000 / 31
        assertNull(r.days[6].sales)
        assertEquals(-(16_129L + 41_936), r.days[6].profitPaise) // closed day still owes rent and EB
    }

    @Test
    fun fullMonthRentAddsUpToTheMonthlyAmount() {
        val flat = listOf(FixedCost(FixedCostKind.RENT, 5_000, d(1)))
        val r = ReportCalculator.month(oct, today = LocalDate.of(2026, 11, 3), emptyList(), flat, sharePct = 30, expenses = 0)
        assertEquals(31, r.days.size)
        assertEquals(500_000L, r.rentPaise)
    }

    @Test
    fun netTakesOffExpensesAndUsesTheShareSetting() {
        val r = ReportCalculator.month(oct, today = d(4), sales, emptyList(), sharePct = 40, expenses = 1_000)
        assertEquals(16_795L * 40, r.sharePaise)
        assertEquals(16_795L * 40 - 100_000, r.netPaise)
    }

    @Test
    fun noCostSetMeansZero() {
        assertEquals(0L, ReportCalculator.monthlyOn(FixedCostKind.EB, d(4), emptyList()))
        assertEquals(0L, ReportCalculator.monthlyOn(FixedCostKind.RENT, LocalDate.of(2026, 9, 30), costs))
    }

    @Test
    fun paiseFormatting() {
        assertEquals("₹1,603.50", rupeesPaise(160_350))
        assertEquals("₹1,603", rupeesPaise(160_300))
        assertEquals("−₹600.05", rupeesPaise(-60_005))
    }
}
