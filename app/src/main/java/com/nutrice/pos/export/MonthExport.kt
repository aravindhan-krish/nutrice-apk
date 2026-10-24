package com.nutrice.pos.export

import com.nutrice.pos.data.AppDatabase
import com.nutrice.pos.data.BillStatus
import com.nutrice.pos.domain.DaySales
import com.nutrice.pos.domain.ExpenseCategory
import com.nutrice.pos.domain.FixedCost
import com.nutrice.pos.domain.FixedCostKind
import com.nutrice.pos.domain.PayMethod
import com.nutrice.pos.domain.ReportCalculator
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.flow.first

private val timeFormat = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
private fun paise(p: Long): BigDecimal = BigDecimal.valueOf(p, 2)

/** The month as five sheets: Sales (like the old Excel sheet), Bills, Items sold, Expenses, Wastage. */
suspend fun monthSheets(db: AppDatabase, month: YearMonth, sharePct: Int, today: LocalDate = LocalDate.now()): List<Sheet> {
    val prefix = month.toString()
    val dayDao = db.dayDao()
    val costs = db.settingsDao().observeFixedCosts().first()
        .map { FixedCost(FixedCostKind.valueOf(it.kind), it.monthlyAmount, LocalDate.parse(it.fromDate)) }
    val expenses = db.expenseDao().observeMonth(prefix).first()
    val report = ReportCalculator.month(
        month, today,
        dayDao.observeSales(prefix).first().map { DaySales(LocalDate.parse(it.day), it.cash, it.gpay, it.bills) },
        costs, sharePct, expenses.sumOf { it.amount },
    )

    val sales = Sheet(
        "Sales",
        listOf(listOf("Date", "Day", "Bills", "Cash ₹", "GPay ₹", "Total ₹", "Shop share $sharePct% ₹", "Rent ₹", "EB ₹", "Profit ₹")) +
            report.days.map { d ->
                listOf(
                    d.day.toString(), d.day.dayOfWeek.name.lowercase().replaceFirstChar(Char::titlecase),
                    d.sales?.bills ?: 0, d.sales?.cash ?: 0, d.sales?.gpay ?: 0, d.sales?.total ?: 0,
                    paise(d.sharePaise), paise(d.rentPaise), paise(d.ebPaise), paise(d.profitPaise),
                )
            } +
            listOf(
                listOf("Total", null, report.days.sumOf { it.sales?.bills ?: 0 }, report.cash, report.gpay, report.sales, paise(report.sharePaise), paise(report.rentPaise), paise(report.ebPaise), paise(report.profitPaise)),
                emptyList(),
                listOf("Expenses ₹", null, null, null, null, null, null, null, null, report.expenses),
                listOf("Net profit ₹", null, null, null, null, null, null, null, null, paise(report.netPaise)),
            ),
    )

    val bills = Sheet(
        "Bills",
        listOf(listOf("Bill no", "Date", "Time", "Items", "Paid by", "Cash ₹", "GPay ₹", "Total ₹", "Status", "Cancel reason", "Staff")) +
            db.billDao().billsIn(prefix).map { (b, items) ->
                listOf(
                    b.billNo, b.day, Instant.ofEpochMilli(b.createdAt).atZone(ZoneId.systemDefault()).format(timeFormat), items.orEmpty(),
                    PayMethod.valueOf(b.method).label, b.cashAmt, b.gpayAmt, b.total,
                    if (b.status == BillStatus.CANCELLED) "Cancelled" else "Paid", b.cancelReason, b.staff,
                )
            },
    )

    val items = Sheet(
        "Items sold",
        listOf(listOf("Flavour", "Pieces", "Amount ₹")) + dayDao.observeItemSales(prefix).first().map { listOf(it.name, it.pcs, it.amount) },
    )

    val expenseSheet = Sheet(
        "Expenses",
        listOf(listOf("Date", "Category", "Paid to", "Paid from", "Amount ₹", "Note")) +
            expenses.sortedBy { it.day }.map {
                listOf(it.day, ExpenseCategory.valueOf(it.category).label, it.paidTo, if (it.method == PayMethod.GPAY.name) "GPay" else "Cash drawer", it.amount, it.note)
            },
    )

    val wastage = Sheet(
        "Wastage",
        listOf(listOf("Flavour", "Pieces", "Loss ₹")) + dayDao.observeWastage(prefix).first().map { listOf(it.name, it.pcs, it.amount) },
    )

    return listOf(sales, bills, items, expenseSheet, wastage)
}
