package com.nutrice.pos.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.nutrice.pos.domain.CartLine
import com.nutrice.pos.domain.ExpenseCategory
import com.nutrice.pos.domain.PayMethod
import com.nutrice.pos.domain.Payment
import com.nutrice.pos.ui.expenses.byCategory
import java.time.LocalDateTime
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
    fun cashExpenseCannotTakeMoreThanTheDrawer() = runBlocking {
        DayRepository(db) { clock }.open(500, "Staff")
        assertTrue(runCatching { expenses.add(501, ExpenseCategory.OTHER, "x", PayMethod.CASH, null) }.isFailure)
        expenses.add(1_000, ExpenseCategory.SUPPLIER, "depot", PayMethod.GPAY, null) // GPay never leaves the drawer
        expenses.add(500, ExpenseCategory.SELAVU, "s. muthu", PayMethod.CASH, null)
        assertTrue(runCatching { expenses.add(1, ExpenseCategory.OTHER, "x", PayMethod.CASH, null) }.isFailure)
        assertEquals(2, expenses.observeMonth("2026-10").first().size)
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

        days.close("2026-10-04", 450, "Owner")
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
