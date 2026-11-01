package com.nutrice.pos.domain

import java.text.NumberFormat
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val inr = NumberFormat.getIntegerInstance(Locale.forLanguageTag("en-IN"))

/** Whole rupees as "₹1,234". */
fun rupees(amount: Long): String = (if (amount < 0) "−₹" else "₹") + inr.format(kotlin.math.abs(amount))

/** [costPaise] is the buying price per piece, saved on the bill for profit. Serializable so an unsaved cart outlives the process. */
data class CartLine(val itemId: Long, val name: String, val unitPrice: Long, val qty: Int, val costPaise: Long = 0) : java.io.Serializable {
    val amount: Long get() = unitPrice * qty
}

enum class PayMethod(val label: String) { CASH("Cash"), GPAY("GPay"), SPLIT("Split") }

/** How a bill was paid. Cash + GPay always equals the bill total. */
data class Payment(val method: PayMethod, val cash: Long, val gpay: Long) {
    companion object {
        /**
         * A split takes the GPay part; cash is the rest, so change handed back from the drawer is never counted as sales.
         * Returns null when either part is not positive.
         */
        fun of(method: PayMethod, total: Long, splitGpay: Long? = null): Payment? = when (method) {
            PayMethod.CASH -> Payment(method, total, 0)
            PayMethod.GPAY -> Payment(method, 0, total)
            PayMethod.SPLIT -> splitGpay
                ?.takeIf { it in 1 until total }
                ?.let { Payment(method, total - it, it) }
        }
    }
}

/**
 * Bill numbers are date, shift and the day's running count: 26OCT26-E014.
 * M before 3 PM, E from 3 PM; the count runs across both shifts and restarts each day.
 */
object BillNumber {
    private val dateFormat = DateTimeFormatter.ofPattern("ddMMMyy", Locale.ENGLISH)

    fun counterName(day: LocalDate): String = "bill-$day"

    fun shift(at: LocalDateTime): Char = if (at.hour < 15) 'M' else 'E'

    fun format(at: LocalDateTime, seq: Long): String =
        at.format(dateFormat).uppercase(Locale.ENGLISH) + "-" + shift(at) + seq.toString().padStart(3, '0')
}

/** Day totals over paid bills only; cancelled bills are listed but never counted. */
data class DayTotals(val total: Long, val cash: Long, val gpay: Long, val bills: Int)
