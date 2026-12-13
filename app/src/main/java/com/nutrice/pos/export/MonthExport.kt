package com.nutrice.pos.export

import androidx.room.withTransaction
import com.nutrice.pos.data.AppDatabase
import com.nutrice.pos.data.BillStatus
import com.nutrice.pos.data.ItemSalesRow
import com.nutrice.pos.data.expectedCash
import com.nutrice.pos.domain.DaySales
import com.nutrice.pos.domain.ExpenseCategory
import com.nutrice.pos.domain.FixedCost
import com.nutrice.pos.domain.FixedCostKind
import com.nutrice.pos.domain.MonthReport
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

internal data class DrawerStatement(val day: String, val opening: Long, val expected: Long, val counted: Long?) {
    val difference: Long? get() = counted?.minus(expected)
}

internal data class Statement(
    val report: MonthReport,
    val sheets: List<Sheet>,
    val drawers: List<DrawerStatement>,
) {
    val paidBills get() = report.days.sumOf { it.sales?.bills ?: 0 }
    val hasTransactions get() = sheets[1].rows.size > 1 || sheets[3].rows.size > 1
}

suspend fun monthSheets(db: AppDatabase, month: YearMonth, today: LocalDate = LocalDate.now()): List<Sheet> =
    statement(db, month.atDay(1), minOf(month.atEndOfMonth(), today)).sheets

/** Keep the preview, workbook and cash drawer figures on the same Room snapshot. */
internal suspend fun statement(db: AppDatabase, from: LocalDate, to: LocalDate): Statement = db.withTransaction {
    val months = generateSequence(YearMonth.from(from)) { it.plusMonths(1) }
        .takeWhile { it <= YearMonth.from(to) && from <= to }.toList()
    val selectedDays = from.toString()..to.toString()
    val dayDao = db.dayDao()
    val costs = db.settingsDao().observeFixedCosts().first()
        .map { FixedCost(FixedCostKind.valueOf(it.kind), it.monthlyAmount, LocalDate.parse(it.fromDate)) }
    val expenses = months.flatMap { db.expenseDao().observeMonth(it.toString()).first() }.filter { it.day in selectedDays }
    val billDao = db.billDao()
    val register = months.flatMap { billDao.billsIn(it.toString()) }.filter { it.bill.day in selectedDays }
    val billsById = register.associate { it.bill.id to it.bill }
    val lines = months.flatMap { billDao.linesIn(it.toString()) }.filter { it.billId in billsById }
    val days = months.flatMap { month ->
        val sales = dayDao.observeSales(month.toString()).first()
            .map { DaySales(LocalDate.parse(it.day), it.cash, it.gpay, it.bills, it.margin) }
        ReportCalculator.month(month, to, sales, costs, 0).days.filter { it.day >= from }
    }
    val report = MonthReport(YearMonth.from(from), days, expenses.sumOf { it.amount })
    val salesByDay = days.associateBy { it.day.toString() }
    val drawers = dayDao.between(from.toString(), to.toString()).map { day ->
        val cash = day.cashSales ?: salesByDay[day.day]?.sales?.cash ?: 0
        DrawerStatement(day.day, day.openingCash, expectedCash(day.openingCash, cash, day.cashExpenses ?: 0), day.countedCash)
    }

    val sales = Sheet(
        "Sales",
        listOf(listOf("Date", "Day", "Bills", "Cash ₹", "GPay ₹", "Total ₹", "Item margin ₹", "Rent ₹", "Electricity ₹", "Profit before other expenses ₹")) +
            report.days.map { d ->
                listOf(
                    d.day.toString(), d.day.dayOfWeek.name.lowercase().replaceFirstChar(Char::titlecase),
                    d.sales?.bills ?: 0, d.sales?.cash ?: 0, d.sales?.gpay ?: 0, d.sales?.total ?: 0,
                    paise(d.marginPaise), paise(d.rentPaise), paise(d.ebPaise), paise(d.profitPaise),
                )
            } +
            listOf(
                listOf("Total", null, report.days.sumOf { it.sales?.bills ?: 0 }, report.cash, report.gpay, report.sales, paise(report.marginPaise), paise(report.rentPaise), paise(report.ebPaise), paise(report.profitPaise)),
                emptyList(),
                listOf("Expenses ₹", null, null, null, null, null, null, null, null, report.expenses),
                listOf("Net profit ₹", null, null, null, null, null, null, null, null, paise(report.netPaise)),
            ),
    )

    val bills = Sheet(
        "Bills",
        listOf(listOf("Bill no", "Date", "Time", "Items", "Paid by", "Cash ₹", "GPay ₹", "Total ₹", "Status", "Cancel reason", "Staff")) +
            register.map { (b, items) ->
                listOf(
                    b.billNo, b.day, Instant.ofEpochMilli(b.createdAt).atZone(ZoneId.systemDefault()).format(timeFormat), items.orEmpty(),
                    PayMethod.valueOf(b.method).label, b.cashAmt, b.gpayAmt, b.total,
                    if (b.status == BillStatus.CANCELLED) "Cancelled" else "Paid", b.cancelReason, b.staff,
                )
            },
    )

    val itemTotals = lines.filter { billsById.getValue(it.billId).status == BillStatus.PAID }
        .groupBy { it.name }.map { (name, rows) ->
            ItemSalesRow(name, rows.sumOf { it.qty }, rows.sumOf { it.unitPrice * it.qty },
                rows.sumOf { (it.unitPrice * 100 - it.unitCostPaise) * it.qty })
        }.sortedWith(compareByDescending<ItemSalesRow> { it.pcs }.thenByDescending { it.amount }.thenBy { it.name })
    val items = Sheet(
        "Items sold",
        listOf(listOf("Flavour", "Pieces", "Amount ₹", "Item margin ₹")) + itemTotals.map { listOf(it.name, it.pcs, it.amount, paise(it.margin)) },
    )

    val expenseSheet = Sheet(
        "Expenses",
        listOf(listOf("Date", "Category", "Paid to", "Paid by", "Amount ₹", "Note")) +
            expenses.sortedBy { it.day }.map {
                listOf(it.day, ExpenseCategory.valueOf(it.category).label, it.paidTo, PayMethod.valueOf(it.method).label, it.amount, it.note)
            },
    )

    val billLines = Sheet(
        "Bill Lines",
        listOf(listOf("Bill no", "Date", "Item ID", "Flavour", "Quantity", "Unit price ₹", "Unit cost ₹", "Revenue ₹", "Margin ₹", "Status")) +
            lines.map { line ->
                val bill = billsById.getValue(line.billId)
                listOf(bill.billNo, bill.day, line.itemId.toString(), line.name, line.qty, line.unitPrice,
                    paise(line.unitCostPaise), line.unitPrice * line.qty,
                    paise((line.unitPrice * 100 - line.unitCostPaise) * line.qty),
                    if (bill.status == BillStatus.CANCELLED) "Cancelled" else "Paid")
            },
    )
    Statement(report, listOf(sales, bills, items, expenseSheet, billLines), drawers)
}

