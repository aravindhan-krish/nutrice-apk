package com.nutrice.pos.domain

import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale

private val inr = NumberFormat.getIntegerInstance(Locale.forLanguageTag("en-IN"))

/** Whole rupees as "₹1,234". */
fun rupees(amount: Long): String = (if (amount < 0) "−₹" else "₹") + inr.format(kotlin.math.abs(amount))

data class CartLine(val itemId: Long, val name: String, val unitPrice: Long, val qty: Int) {
    val amount: Long get() = unitPrice * qty
}

enum class PayMethod(val label: String) { CASH("Cash"), GPAY("GPay"), SPLIT("Split") }

/** How a bill was paid. Cash + GPay always equals the bill total. */
data class Payment(val method: PayMethod, val cash: Long, val gpay: Long) {
    companion object {
        /** Returns null when a split does not add up to [total] or either part is not positive. */
        fun of(method: PayMethod, total: Long, splitCash: Long? = null): Payment? = when (method) {
            PayMethod.CASH -> Payment(method, total, 0)
            PayMethod.GPAY -> Payment(method, 0, total)
            PayMethod.SPLIT -> splitCash
                ?.takeIf { it in 1 until total }
                ?.let { Payment(method, it, total - it) }
        }
    }
}

/** Bill numbers restart every Indian financial year (April to March): NP-2026-000123. */
object BillNumber {
    fun fiscalYearStart(date: LocalDate): Int = if (date.monthValue >= 4) date.year else date.year - 1

    fun counterName(fiscalYear: Int): String = "bill-fy$fiscalYear"

    fun format(fiscalYear: Int, seq: Long): String = "NP-$fiscalYear-" + seq.toString().padStart(6, '0')
}

/** Day totals over paid bills only; cancelled bills are listed but never counted. */
data class DayTotals(val total: Long, val cash: Long, val gpay: Long, val bills: Int)
