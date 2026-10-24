package com.nutrice.pos.domain

import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

/** Paise (1/100 rupee) as "₹1,603.50", or "₹1,604" style when there are no paise. */
fun rupeesPaise(paise: Long): String {
    val sign = if (paise < 0) "−" else ""
    val abs = kotlin.math.abs(paise)
    val whole = NumberFormat.getIntegerInstance(Locale.forLanguageTag("en-IN")).format(abs / 100)
    val frac = abs % 100
    return sign + "₹" + whole + if (frac == 0L) "" else "." + frac.toString().padStart(2, '0')
}

data class DaySales(val day: LocalDate, val cash: Long, val gpay: Long, val bills: Int) {
    val total: Long get() = cash + gpay
}

data class FixedCost(val kind: FixedCostKind, val monthly: Long, val from: LocalDate)

/** Money in paise so a rent of ₹5,000 over 31 days stays exact. */
data class DayReport(
    val day: LocalDate,
    val sales: DaySales?,
    val sharePaise: Long,
    val rentPaise: Long,
    val ebPaise: Long,
) {
    val profitPaise: Long get() = sharePaise - rentPaise - ebPaise
}

data class MonthReport(
    val month: YearMonth,
    val days: List<DayReport>,
    val sharePct: Int,
    val expenses: Long,
) {
    val sales: Long get() = days.sumOf { it.sales?.total ?: 0 }
    val cash: Long get() = days.sumOf { it.sales?.cash ?: 0 }
    val gpay: Long get() = days.sumOf { it.sales?.gpay ?: 0 }
    val openDays: Int get() = days.count { it.sales != null }
    val sharePaise: Long get() = days.sumOf { it.sharePaise }
    val rentPaise: Long get() = days.sumOf { it.rentPaise }
    val ebPaise: Long get() = days.sumOf { it.ebPaise }
    val profitPaise: Long get() = days.sumOf { it.profitPaise }
    /** Profit after rent and EB, minus other expenses (rent and EB are never entered as expenses). */
    val netPaise: Long get() = profitPaise - expenses * 100
}

object ReportCalculator {

    /** The monthly amount in force on [day]: the latest entry dated on or before it, else 0. */
    fun monthlyOn(kind: FixedCostKind, day: LocalDate, costs: List<FixedCost>): Long =
        costs.filter { it.kind == kind && !it.from.isAfter(day) }.maxByOrNull { it.from }?.monthly ?: 0

    /**
     * One row per calendar day from the 1st up to [today] (or month end). Rent and EB are charged on every
     * elapsed day, sales or not, at monthly / days-in-month, so a full month adds up to exactly the rent.
     * Future days get nothing, unlike the old sheet which pre-charged them.
     */
    fun month(month: YearMonth, today: LocalDate, sales: List<DaySales>, costs: List<FixedCost>, sharePct: Int, expenses: Long): MonthReport {
        val byDay = sales.associateBy { it.day }
        val last = minOf(month.atEndOfMonth(), today)
        val len = month.lengthOfMonth()
        val days = generateSequence(month.atDay(1)) { it.plusDays(1) }
            .takeWhile { !it.isAfter(last) }
            .map { d ->
                val s = byDay[d]
                DayReport(
                    day = d,
                    sales = s,
                    sharePaise = (s?.total ?: 0) * sharePct,
                    rentPaise = perDay(monthlyOn(FixedCostKind.RENT, d, costs), d.dayOfMonth, len),
                    ebPaise = perDay(monthlyOn(FixedCostKind.EB, d, costs), d.dayOfMonth, len),
                )
            }
            .toList()
        return MonthReport(month, days, sharePct, expenses)
    }

    /** Day n's slice of the month: cumulative share to day n minus to day n-1, so the slices sum exactly. */
    private fun perDay(monthlyRupees: Long, dayOfMonth: Int, daysInMonth: Int): Long {
        val paise = monthlyRupees * 100
        return paise * dayOfMonth / daysInMonth - paise * (dayOfMonth - 1) / daysInMonth
    }
}
