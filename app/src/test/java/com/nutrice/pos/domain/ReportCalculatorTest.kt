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
        DaySales(d(4), 3130, 2215, 34, marginPaise = 180_000),
    )
    private val costs = listOf(
        FixedCost(FixedCostKind.RENT, 8_333, d(1)),
        FixedCost(FixedCostKind.RENT, 5_000, d(5)),
        FixedCost(FixedCostKind.EB, 13_000, d(1)),
    )

    @Test
    fun avgChangeComparesPerOpenDay() {
        val sep = YearMonth.of(2026, 9)
        val before = ReportCalculator.month(sep, d(4), listOf(DaySales(LocalDate.of(2026, 9, 1), 1000, 0, 1), DaySales(LocalDate.of(2026, 9, 2), 3000, 0, 1)), costs, 0)
        val now = ReportCalculator.month(oct, d(4), listOf(DaySales(d(1), 2500, 0, 1)), costs, 0)
        assertEquals(2000L, before.avgPerDay)
        assertEquals(25L, now.avgChangePercent(before))
        assertNull(before.avgChangePercent(ReportCalculator.month(YearMonth.of(2026, 8), d(4), emptyList(), costs, 0)))
    }

    @Test
    fun dashboardWeekCrossesIntoLastMonthAndMatchesMonthReports() {
        // Sat 3 Oct 2026: the week started Mon 28 Sep
        val sep30 = DaySales(LocalDate.of(2026, 9, 30), 500, 0, 5, marginPaise = 20_000)
        val all = sales + sep30
        val dash = ReportCalculator.dashboard(d(3), all, costs, mapOf(oct to 100L), monthsBack = 3)

        assertEquals(LocalDate.of(2026, 9, 28), dash.week.first().day)
        assertEquals(d(3), dash.week.last().day)
        assertEquals(6, dash.week.size)
        assertEquals(sep30, dash.week[2].sales)
        assertEquals(dash.week.last(), dash.today)
        assertEquals(listOf(YearMonth.of(2026, 8), YearMonth.of(2026, 9), oct), dash.months.map { it.month })
        assertEquals(ReportCalculator.month(oct, d(3), sales, costs, 100).netPaise, dash.months.last().netPaise)
    }

    @Test
    fun dayProfitIsMarginMinusRentAndEb() {
        val r = ReportCalculator.month(oct, today = d(4), sales, costs, expenses = 0)
        val oct4 = r.days.last()
        assertEquals(180_000L, oct4.marginPaise)
        assertEquals(26_881L, oct4.rentPaise) // ₹8,333 / 31 days
        assertEquals(41_935L, oct4.ebPaise) // ₹13,000 / 31 days
        assertEquals(180_000L - 26_881 - 41_935, oct4.profitPaise)
        assertEquals(16_795L, r.sales)
        assertEquals(4, r.openDays)
    }

    @Test
    fun rentChangeAppliesFromItsDateAndFutureDaysAreNotCharged() {
        val r = ReportCalculator.month(oct, today = d(10), sales, costs, expenses = 0)
        assertEquals(10, r.days.size)
        assertEquals(26_881L, r.days[3].rentPaise)
        assertEquals(16_129L, r.days[4].rentPaise) // 5 Oct: ₹5,000 / 31
        assertNull(r.days[6].sales)
        assertEquals(-(16_129L + 41_936), r.days[6].profitPaise) // closed day still owes rent and EB
    }

    @Test
    fun fullMonthRentAddsUpToTheMonthlyAmount() {
        val flat = listOf(FixedCost(FixedCostKind.RENT, 5_000, d(1)))
        val r = ReportCalculator.month(oct, today = LocalDate.of(2026, 11, 3), emptyList(), flat, expenses = 0)
        assertEquals(31, r.days.size)
        assertEquals(500_000L, r.rentPaise)
    }

    @Test
    fun netTakesOffExpensesFromMargin() {
        val r = ReportCalculator.month(oct, today = d(4), sales, emptyList(), expenses = 1_000)
        assertEquals(180_000L, r.marginPaise)
        assertEquals(180_000L - 100_000, r.netPaise)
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
