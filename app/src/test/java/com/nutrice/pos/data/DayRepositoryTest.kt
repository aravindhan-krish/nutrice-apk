package com.nutrice.pos.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.nutrice.pos.domain.CartLine
import com.nutrice.pos.domain.ExpenseCategory
import com.nutrice.pos.domain.PayMethod
import com.nutrice.pos.domain.Payment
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
class DayRepositoryTest {

    private lateinit var db: AppDatabase
    private var clock = LocalDateTime.of(2026, 10, 4, 21, 30)
    private lateinit var days: DayRepository
    private lateinit var bills: BillRepository
    private lateinit var expenses: ExpenseRepository
    private lateinit var mango: CartLine
    private lateinit var grape: CartLine

    @Before
    fun setUp() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .allowMainThreadQueries().build()
        db.seedMenuIfEmpty()
        days = DayRepository(db) { clock }
        bills = BillRepository(db) { clock }
        expenses = ExpenseRepository(db) { clock }
        val items = db.itemDao().observeVisible().first().associate { it.item.name to it.item }
        items.values.forEach { db.stockDao().insert(StockMoveEntity(itemId = it.id, day = "2026-10-04", qty = 100, type = MoveType.IN, createdAt = 0)) }
        mango = items.getValue("Mango").let { CartLine(it.id, it.name, it.price, 2) }
        grape = items.getValue("Grape").let { CartLine(it.id, it.name, it.price, 3) }
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun closeFreezesTotalsAndExpectedCash() = runBlocking {
        days.open(500, "Staff")
        bills.save(listOf(mango), Payment(PayMethod.CASH, 50, 0), "Staff")
        bills.save(listOf(grape), Payment(PayMethod.GPAY, 0, 30), "Staff")
        val cancelled = bills.save(listOf(mango), Payment(PayMethod.SPLIT, 20, 30), "Staff")
        bills.cancel(cancelled.id, "wrong")
        expenses.add(100, ExpenseCategory.SELAVU, "s. muthu", PayMethod.CASH, null)
        expenses.add(40, ExpenseCategory.OTHER, "shop", PayMethod.GPAY, null)

        val z = days.close("2026-10-04", countedCash = 540, by = "Owner")

        assertEquals(50L, z.cashSales)
        assertEquals(30L, z.gpaySales)
        assertEquals(2, z.bills)
        assertEquals(0L, z.cashExpenses)
        assertEquals(550L, expectedCash(z.openingCash, z.cashSales!!, z.cashExpenses!!))
        assertEquals(140L, expenses.observeMonth("2026-10").first().sumOf { it.amount })
        assertEquals(540L, z.countedCash)
        assertEquals("Owner", z.closedBy)
    }

    @Test
    fun historicalClosedDrawerKeepsItsFrozenExpenseDeduction() = runBlocking {
        days.open(500, "Staff")
        db.dayDao().close("2026-10-04", 1, "Owner", 440, 50, 30, 2, 100)

        days.correctCount("2026-10-04", 450)

        val z = days.observe("2026-10-04").first()!!
        assertEquals(100L, z.cashExpenses)
        assertEquals(450L, expectedCash(z.openingCash, z.cashSales!!, z.cashExpenses!!))
        assertEquals(450L, z.countedCash)
    }

    @Test
    fun closedDayIsLocked() = runBlocking {
        days.open(0, "Staff")
        val bill = bills.save(listOf(mango), Payment(PayMethod.CASH, 50, 0), "Staff")
        days.close("2026-10-04", 50, "Staff")

        assertTrue(runCatching { bills.save(listOf(grape), Payment(PayMethod.CASH, 30, 0), "Staff") }.isFailure)
        assertTrue(runCatching { bills.cancel(bill.id, "late") }.isFailure)
        assertTrue(runCatching { expenses.add(10, ExpenseCategory.OTHER, "x", PayMethod.CASH, null) }.isFailure)
        assertTrue(runCatching { days.close("2026-10-04", 50, "Staff") }.isFailure)
        assertEquals(BillStatus.PAID, db.billDao().get(bill.id)?.status)
    }

    @Test
    fun closedCountCanBeCorrectedButNothingElse() = runBlocking {
        days.open(1_000, "Staff")
        bills.save(listOf(mango), Payment(PayMethod.CASH, 50, 0), "Staff")
        assertTrue(runCatching { days.correctCount("2026-10-04", 1_050) }.isFailure) // still open: count at close instead
        days.close("2026-10-04", 50, "Staff") // ₹1,000 in notes missed

        days.correctCount("2026-10-04", 1_050)

        val z = db.dayDao().get("2026-10-04")!!
        assertEquals(1_050L, z.countedCash)
        assertEquals(50L, z.cashSales)
        assertTrue(z.isClosed)
        assertTrue(runCatching { days.correctCount("2026-10-04", -1) }.isFailure)
    }

    @Test
    fun dayOpensOnceAndNeedsAFloat() = runBlocking {
        assertTrue(runCatching { days.open(-1, "Staff") }.isFailure)
        days.open(300, "Staff")
        assertTrue(runCatching { days.open(300, "Staff") }.isFailure)
        assertTrue(runCatching { days.close("2026-10-03", 0, "Staff") }.isFailure) // never opened
    }

    @Test
    fun saleAfterMidnightNeedsTheNewDayOpened() = runBlocking {
        days.open(100, "Staff")
        clock = LocalDateTime.of(2026, 10, 5, 0, 5)

        val early = runCatching { bills.save(listOf(mango), Payment(PayMethod.CASH, 50, 0), "Staff") }
        assertTrue(early.exceptionOrNull()?.message?.contains("5 Oct is not opened yet") == true)
        assertEquals(0, db.billDao().billsIn("2026").size)
        assertEquals(100, db.billDao().stockOf(mango.itemId))

        days.open(150, "Staff")
        assertEquals("05OCT26-M001", bills.save(listOf(mango), Payment(PayMethod.CASH, 50, 0), "Staff").billNo)
        val z = days.close("2026-10-05", 200, "Staff")
        assertEquals(200L, expectedCash(z.openingCash, z.cashSales!!, z.cashExpenses!!))
    }

    @Test
    fun timeToTomorrowEndsAtMidnight() {
        clock = LocalDateTime.of(2026, 10, 4, 23, 59, 30)
        assertEquals(30_000L, days.millisToTomorrow())
        clock = LocalDateTime.of(2026, 10, 5, 0, 0)
        assertEquals(24 * 60 * 60 * 1000L, days.millisToTomorrow())
    }

    @Test
    fun itemSalesCountOnlyPaidBills() = runBlocking {
        days.open(0, "Staff")
        bills.save(listOf(mango, grape), Payment(PayMethod.CASH, 80, 0), "Staff")
        val c = bills.save(listOf(mango), Payment(PayMethod.CASH, 50, 0), "Staff")
        bills.cancel(c.id, "test")

        val items = days.observeItemSales("2026-10-04").first().associateBy { it.name }
        assertEquals(2, items.getValue("Mango").pcs)
        assertEquals(3, items.getValue("Grape").pcs)
        assertEquals(80L, days.observeSales("2026-10").first().single().let { it.cash + it.gpay })
    }
}
