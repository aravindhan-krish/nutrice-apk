package com.nutrice.pos.data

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
        items = db.itemDao().observeVisible().first().associate { it.item.name to it.item }
    }

    @After
    fun tearDown() = db.close()

    private fun line(name: String, qty: Int) = items.getValue(name).let { CartLine(it.id, it.name, it.price, qty) }

    private fun stockOf(name: String) = runBlocking { db.billDao().stockOf(items.getValue(name).id) }

    private val sampleCart get() = listOf(line("Mango", 2), line("Grape", 3))

    @Test
    fun saveWritesBillLinesAndStock() = runBlocking {
        val bill = repo.save(sampleCart, Payment(PayMethod.CASH, 80, 0), "Counter")

        assertEquals("NP-2026-000001", bill.billNo)
        assertEquals(80L, bill.total)
        assertEquals("2026-10-04", bill.day)
        assertEquals(2, db.billDao().lines(bill.id).size)
        assertEquals(-2, stockOf("Mango"))
        assertEquals(-3, stockOf("Grape"))
    }

    @Test
    fun numbersAreConsecutiveAndRestartInNewFinancialYear() = runBlocking {
        assertEquals("NP-2026-000001", repo.save(sampleCart, Payment(PayMethod.CASH, 80, 0), "Counter").billNo)
        assertEquals("NP-2026-000002", repo.save(sampleCart, Payment(PayMethod.GPAY, 0, 80), "Counter").billNo)
        clock = LocalDateTime.of(2027, 4, 1, 10, 0)
        assertEquals("NP-2027-000001", repo.save(sampleCart, Payment(PayMethod.CASH, 80, 0), "Counter").billNo)
    }

    @Test
    fun wrongPaymentIsRejectedAndLeavesNoGap() = runBlocking {
        val failed = runCatching { repo.save(sampleCart, Payment(PayMethod.SPLIT, 60, 10), "Counter") }
        assertTrue(failed.isFailure)
        assertEquals(0, stockOf("Mango"))
        assertEquals("NP-2026-000001", repo.save(sampleCart, Payment(PayMethod.SPLIT, 60, 20), "Counter").billNo)
    }

    @Test
    fun cancelReturnsStockAndDropsFromTotals() = runBlocking {
        val kept = repo.save(listOf(line("Kitkat", 1)), Payment(PayMethod.CASH, 30, 0), "Counter")
        val wrong = repo.save(sampleCart, Payment(PayMethod.SPLIT, 50, 30), "Counter")

        repo.cancel(wrong.id, "wrong item")

        assertEquals(0, stockOf("Mango"))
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
        assertEquals(0, stockOf("Mango"))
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
}
