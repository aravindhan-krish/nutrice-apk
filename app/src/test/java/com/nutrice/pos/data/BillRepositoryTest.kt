package com.nutrice.pos.data

import com.nutrice.pos.domain.costPaiseOf
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.nutrice.pos.domain.CartLine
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
class BillRepositoryTest {

    private lateinit var db: AppDatabase
    private lateinit var repo: BillRepository
    private var clock = LocalDateTime.of(2026, 10, 4, 20, 42)
    private lateinit var items: Map<String, ItemEntity>

    @Before
    fun setUp() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = BillRepository(db) { clock }
        db.seedMenuIfEmpty()
        DayRepository(db) { clock }.open(0, "Counter")
        items = db.itemDao().observeVisible().first().associate { it.item.name to it.item }
        items.values.forEach { db.stockDao().insert(StockMoveEntity(itemId = it.id, day = "2026-10-04", qty = 100, type = MoveType.IN, createdAt = 0)) }
    }

    @After
    fun tearDown() = db.close()

    private fun line(name: String, qty: Int) = items.getValue(name).let { CartLine(it.id, it.name, it.price, qty, costPaiseOf(it.category)) }

    private fun stockOf(name: String) = runBlocking { db.billDao().stockOf(items.getValue(name).id) }

    private val sampleCart get() = listOf(line("Mango", 2), line("Grape", 3))

    @Test
    fun saveWritesBillLinesAndStock() = runBlocking {
        val bill = repo.save(sampleCart, Payment(PayMethod.CASH, 80, 0), "Counter")

        assertEquals("04OCT26-E001", bill.billNo)
        assertEquals(80L, bill.total)
        assertEquals("2026-10-04", bill.day)
        assertEquals(2, db.billDao().lines(bill.id).size)
        assertEquals(98, stockOf("Mango"))
        assertEquals(97, stockOf("Grape"))
    }

    @Test
    fun profitUsesTheBuyingPriceSavedOnEachLine() = runBlocking {
        repo.save(sampleCart, Payment(PayMethod.CASH, 80, 0), "Counter")
        // 2 Mango at ₹25 (₹10 profit each) + 3 Grape at ₹10 (₹3 each) = ₹29
        assertEquals(2_900L, db.dayDao().salesOn("2026-10-04")?.margin)
        assertEquals(mapOf("Mango" to 2_000L, "Grape" to 900L), db.dayDao().observeItemSales("2026-10").first().associate { it.name to it.margin })
    }

    @Test
    fun categoryMarginAppliesToNewBillsForThatTypeAndPrice() = runBlocking {
        val payment = Payment(PayMethod.CASH, 80, 0)
        val before = repo.save(sampleCart, payment, "Counter")
        db.settingsDao().put(SettingKey.menuMargin("Ice Cream", 10), "400")
        val after = repo.save(sampleCart, payment, "Counter")

        assertEquals(mapOf("Mango" to 1_500L, "Grape" to 700L), db.billDao().lines(before.id).associate { it.name to it.unitCostPaise })
        assertEquals(mapOf("Mango" to 1_500L, "Grape" to 600L), db.billDao().lines(after.id).associate { it.name to it.unitCostPaise })
        assertEquals(6_100L, db.dayDao().salesOn("2026-10-04")?.margin)

        val grape = items.getValue("Grape")
        db.settingsDao().put(SettingKey.itemMargin(grape.id), "500")
        val custom = repo.save(sampleCart, payment, "Counter")
        assertEquals(500L, db.billDao().lines(custom.id).single { it.itemId == grape.id }.unitCostPaise)
        db.settingsDao().remove(SettingKey.itemMargin(grape.id))
        val cleared = repo.save(sampleCart, payment, "Counter")
        assertEquals(600L, db.billDao().lines(cleared.id).single { it.itemId == grape.id }.unitCostPaise)
        assertEquals(500L, db.billDao().lines(custom.id).single { it.itemId == grape.id }.unitCostPaise)

        val kulfi = items.getValue("Mava Kulfi")
        db.itemDao().setPrice(kulfi.id, 10)
        val otherType = repo.save(listOf(line("Mava Kulfi", 1).copy(unitPrice = 10)), Payment(PayMethod.CASH, 10, 0), "Counter")
        assertEquals(2_600L, db.billDao().lines(otherType.id).single().unitCostPaise)
    }

    @Test
    fun numbersAreConsecutiveAcrossShiftsAndRestartEachDay() = runBlocking {
        clock = LocalDateTime.of(2026, 10, 4, 14, 30)
        assertEquals("04OCT26-M001", repo.save(sampleCart, Payment(PayMethod.CASH, 80, 0), "Counter").billNo)
        clock = LocalDateTime.of(2026, 10, 4, 15, 10)
        assertEquals("04OCT26-E002", repo.save(sampleCart, Payment(PayMethod.GPAY, 0, 80), "Counter").billNo)
        clock = LocalDateTime.of(2026, 10, 5, 10, 0)
        DayRepository(db) { clock }.open(0, "Counter")
        assertEquals("05OCT26-M001", repo.save(sampleCart, Payment(PayMethod.CASH, 80, 0), "Counter").billNo)
    }

    @Test
    fun wrongPaymentIsRejectedAndLeavesNoGap() = runBlocking {
        val failed = runCatching { repo.save(sampleCart, Payment(PayMethod.SPLIT, 60, 10), "Counter") }
        assertTrue(failed.isFailure)
        assertEquals(100, stockOf("Mango"))
        assertEquals("04OCT26-E001", repo.save(sampleCart, Payment(PayMethod.SPLIT, 60, 20), "Counter").billNo)
    }

    @Test
    fun cancelReturnsStockAndDropsFromTotals() = runBlocking {
        val kept = repo.save(listOf(line("Kitkat", 1)), Payment(PayMethod.CASH, 30, 0), "Counter")
        val wrong = repo.save(sampleCart, Payment(PayMethod.SPLIT, 50, 30), "Counter")

        repo.cancel(wrong.id, "wrong item")

        assertEquals(100, stockOf("Mango"))
        val day = repo.observeDay("2026-10-04").first()
        assertEquals(2, day.size)
        val totals = day.map { it.bill }.totals()
        assertEquals(30L, totals.total)
        assertEquals(30L, totals.cash)
        assertEquals(0L, totals.gpay)
        assertEquals(1, totals.bills)
        assertEquals(BillStatus.CANCELLED, db.billDao().get(wrong.id)?.status)
        assertEquals(BillStatus.PAID, db.billDao().get(kept.id)?.status)
        assertTrue(runCatching { repo.cancel(wrong.id, "again") }.isFailure)
        assertEquals(100, stockOf("Mango"))
    }

    @Test
    fun priceChangeDoesNotTouchOldBills() = runBlocking {
        val bill = repo.save(listOf(line("Mango", 2)), Payment(PayMethod.CASH, 50, 0), "Counter")
        db.itemDao().setPrice(items.getValue("Mango").id, 30)

        assertEquals(25L, db.billDao().lines(bill.id).single().unitPrice)
        assertEquals(50L, db.billDao().get(bill.id)?.total)
    }

    @Test
    fun billListShowsItemSummary() = runBlocking {
        repo.save(sampleCart, Payment(PayMethod.CASH, 80, 0), "Counter")
        assertEquals("Mango ×2, Grape ×3", repo.observeDay("2026-10-04").first().single().items)
    }

    @Test
    fun replayedCheckoutReturnsTheOriginalWithoutConsumingStockAgain() = runBlocking {
        val first = repo.save(sampleCart, Payment(PayMethod.CASH, 80, 0), "Counter", "attempt-1")
        clock = clock.plusDays(1)
        val replay = repo.save(sampleCart, Payment(PayMethod.CASH, 80, 0), "Counter", "attempt-1")
        assertEquals(first, replay)
        assertEquals(98, stockOf("Mango"))
        assertEquals(1, db.billDao().billsIn("2026").size)
        assertEquals(first.id, repo.byCheckoutId("attempt-1")?.id)
    }

    @Test
    fun stockIsRecheckedInsideCommitAndFailedSaleDoesNotUseANumber() = runBlocking {
        val failed = runCatching { repo.save(listOf(line("Mango", 101)), Payment(PayMethod.CASH, 2525, 0), "Counter") }
        assertTrue(failed.exceptionOrNull()?.message?.contains("only 100 left") == true)
        assertEquals(100, stockOf("Mango"))
        assertEquals(0, db.billDao().billsIn("2026").size)
        assertEquals("04OCT26-E001", repo.save(sampleCart, Payment(PayMethod.CASH, 80, 0), "Counter").billNo)
    }

    @Test
    fun repeatedItemLinesCannotBypassStockLimit() = runBlocking {
        assertTrue(runCatching { repo.save(listOf(line("Mango", 60), line("Mango", 60)), Payment(PayMethod.CASH, 3000, 0), "Counter") }.isFailure)
        assertEquals(100, stockOf("Mango"))
    }
}
