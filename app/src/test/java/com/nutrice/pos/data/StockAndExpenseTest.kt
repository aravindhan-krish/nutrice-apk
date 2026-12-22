package com.nutrice.pos.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.nutrice.pos.domain.CartLine
import com.nutrice.pos.domain.ExpenseCategory
import com.nutrice.pos.domain.PayMethod
import com.nutrice.pos.domain.Payment
import com.nutrice.pos.export.monthSheets
import com.nutrice.pos.export.statement
import com.nutrice.pos.ui.expenses.byCategory
import java.time.LocalDateTime
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class StockAndExpenseTest {

    private lateinit var db: AppDatabase
    private val clock = LocalDateTime.of(2026, 10, 4, 20, 0)
    private lateinit var stock: StockRepository
    private lateinit var expenses: ExpenseRepository
    private lateinit var mango: ItemEntity

    @Before
    fun setUp() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .allowMainThreadQueries().build()
        db.seedMenuIfEmpty()
        stock = StockRepository(db) { clock }
        expenses = ExpenseRepository(db) { clock }
        mango = db.itemDao().observeVisible().first().first { it.item.name == "Mango" }.item
    }

    @After
    fun tearDown() = db.close()

    private suspend fun mangoRow() = stock.observeRows().first().first { it.item.id == mango.id }

    @Test
    fun ledgerAddsUpStockInSalesAndCount() = runBlocking {
        DayRepository(db) { clock }.open(0, "Staff")
        stock.stockIn(mango.id, 40, "Nutrice depot")
        BillRepository(db) { clock }.save(listOf(CartLine(mango.id, mango.name, mango.price, 3)), Payment(PayMethod.CASH, 75, 0), "Staff")

        val row = mangoRow()
        assertEquals(37, row.stock)
        assertEquals(3, row.soldToday)

        assertEquals(-3, stock.adjustTo(mango.id, 34))
        assertEquals(34, mangoRow().stock)
        assertEquals(0, stock.adjustTo(mango.id, 34))
    }

    @Test
    fun cancellingAnOlderBillDoesNotLowerTodaysSoldCount() = runBlocking {
        suspend fun sell(at: LocalDateTime, qty: Int) = BillRepository(db) { at }
            .save(listOf(CartLine(mango.id, mango.name, mango.price, qty)), Payment(PayMethod.CASH, mango.price * qty, 0), "Staff")
        stock.stockIn(mango.id, 40, null)
        val yesterday = clock.minusDays(1)
        for (at in listOf(yesterday, clock)) DayRepository(db) { at }.open(0, "Staff")
        val old = sell(yesterday, 2)
        sell(clock, 5)
        val wrong = sell(clock, 1)

        BillRepository(db) { clock }.cancel(old.id, "returned")
        assertEquals(6, mangoRow().soldToday)
        assertEquals(34, mangoRow().stock)

        BillRepository(db) { clock }.cancel(wrong.id, "wrong item")
        assertEquals(5, mangoRow().soldToday)
        assertEquals(35, mangoRow().stock)
    }

    @Test
    fun badStockEntriesAreRejected() = runBlocking {
        assertTrue(runCatching { stock.stockIn(mango.id, 0, null) }.isFailure)
        assertTrue(runCatching { stock.adjustTo(mango.id, -5) }.isFailure)
        assertEquals(0, mangoRow().stock)
    }

    @Test
    fun expensesTotalByCategoryForTheMonth() = runBlocking {
        expenses.add(10_000, ExpenseCategory.SALARY, "dhanush", PayMethod.CASH, null)
        expenses.add(500, ExpenseCategory.SELAVU, "s. muthu", PayMethod.CASH, "tea")
        expenses.add(235, ExpenseCategory.SELAVU, "dhanush", PayMethod.GPAY, null)

        val month = expenses.observeMonth("2026-10").first()
        assertEquals(3, month.size)
        assertEquals(listOf(ExpenseCategory.SALARY to 10_000L, ExpenseCategory.SELAVU to 735L), month.byCategory())
        assertEquals(0, expenses.observeMonth("2026-11").first().size)
    }

    @Test
    fun expensesSaveIndependentlyOfAnEmptyDrawer() = runBlocking {
        val days = DayRepository(db) { clock }
        days.open(0, "Staff")
        expenses.add(501, ExpenseCategory.OTHER, "x", PayMethod.CASH, null)
        expenses.add(1_000, ExpenseCategory.SUPPLIER, "depot", PayMethod.GPAY, null)

        val month = expenses.observeMonth("2026-10").first()
        assertEquals(mapOf("x" to ("CASH" to 501L), "depot" to ("GPAY" to 1_000L)), month.associate { it.paidTo to (it.method to it.amount) })
        val sheets = monthSheets(db, YearMonth.from(clock), clock.toLocalDate())
        assertEquals(setOf("Cash", "GPay"), sheets.single { it.name == "Expenses" }.rows.drop(1).map { it[3] }.toSet())
        assertEquals(1_501L, sheets.single { it.name == "Sales" }.rows.single { it.firstOrNull() == "Expenses ₹" }.last())

        val closed = days.close("2026-10-04", 0, "Owner")
        assertEquals(0L, closed.cashExpenses)
        assertEquals(0L, expectedCash(closed.openingCash, closed.cashSales!!, closed.cashExpenses!!))
    }

    @Test
    fun statementIncludesBothEndsAcrossMonthsAndReconcilesEachDrawer() = runBlocking {
        val from = LocalDate.of(2026, 10, 31)
        val to = LocalDate.of(2026, 11, 1)
        for (day in listOf(from.minusDays(1), from, to, to.plusDays(1))) {
            val at = day.atTime(12, 0)
            ExpenseRepository(db) { at }.add(50, ExpenseCategory.OTHER, "Shop", PayMethod.CASH, null)
            val drawer = DayRepository(db) { at }
            drawer.open(100, "Owner")
            if (day == from) drawer.close(day.toString(), 98, "Owner")
        }
        val selected = statement(db, from, to)
        assertEquals(listOf(from, to), selected.report.days.map { it.day })
        assertEquals(100L, selected.report.expenses)
        assertEquals(listOf(from.toString(), to.toString()), selected.sheets[3].rows.drop(1).map { it.first() })
        assertEquals(listOf(-2L, null), selected.drawers.map { it.difference })
        assertTrue(selected.hasTransactions)
    }

    @Test
    fun expenseCanBeDeletedUntilTheDayCloses() = runBlocking {
        val days = DayRepository(db) { clock }
        days.open(500, "Staff")
        expenses.add(100, ExpenseCategory.SELAVU, "typo", PayMethod.CASH, null)
        expenses.add(50, ExpenseCategory.SELAVU, "s. muthu", PayMethod.CASH, null)
        val month = expenses.observeMonth("2026-10").first()
        expenses.delete(month.first { it.paidTo == "typo" })
        assertEquals(listOf("s. muthu"), expenses.observeMonth("2026-10").first().map { it.paidTo })

        val closed = days.close("2026-10-04", 500, "Owner")
        assertEquals(0L, closed.cashExpenses)
        assertEquals(500L, expectedCash(closed.openingCash, closed.cashSales!!, closed.cashExpenses!!))
        assertTrue(runCatching { expenses.delete(month.first { it.paidTo == "s. muthu" }) }.isFailure)
        assertEquals(1, expenses.observeMonth("2026-10").first().size)
    }

    @Test
    fun badExpensesAreRejected() = runBlocking {
        assertTrue(runCatching { expenses.add(0, ExpenseCategory.OTHER, "x", PayMethod.CASH, null) }.isFailure)
        assertTrue(runCatching { expenses.add(100, ExpenseCategory.OTHER, " ", PayMethod.CASH, null) }.isFailure)
        assertTrue(runCatching { expenses.add(100, ExpenseCategory.OTHER, "x", PayMethod.SPLIT, null) }.isFailure)
    }
}
