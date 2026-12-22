package com.nutrice.pos.ui.bills

import android.os.Looper
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.nutrice.pos.data.AppDatabase
import com.nutrice.pos.data.BillRepository
import com.nutrice.pos.data.DayRepository
import com.nutrice.pos.data.BillStatus
import com.nutrice.pos.data.MoveType
import com.nutrice.pos.data.StockMoveEntity
import com.nutrice.pos.domain.CartLine
import com.nutrice.pos.domain.PayMethod
import com.nutrice.pos.domain.Payment
import java.time.LocalDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BillsViewModelTest {
    private val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
        .allowMainThreadQueries().build()
    private val at = LocalDateTime.of(2026, 11, 13, 10, 0)
    private val repo = BillRepository(db) { at }
    private val bill = runBlocking {
        db.seedMenuIfEmpty()
        DayRepository(db) { at }.open(0, "Owner")
        val item = db.itemDao().observeVisible().first().first().item
        db.stockDao().insert(StockMoveEntity(itemId = item.id, day = at.toLocalDate().toString(), qty = 4, type = MoveType.IN, createdAt = 0))
        repo.save(listOf(CartLine(item.id, item.name, item.price, 1)), Payment(PayMethod.CASH, item.price, 0), "Owner")
    }
    private val vm = BillsViewModel(repo) { at.toLocalDate() }
    private val collection = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)

    init {
        collection.launch { vm.ui.collect {} }
        vm.select(bill.id)
    }

    private fun awaitState(predicate: (BillsUi) -> Boolean): BillsUi {
        val deadline = System.nanoTime() + 5_000_000_000L
        while (true) {
            shadowOf(Looper.getMainLooper()).idle()
            vm.ui.value?.let { if (predicate(it)) return it }
            check(System.nanoTime() < deadline) { "Bill UI did not reach the expected state: ${vm.ui.value}" }
            Thread.sleep(10)
        }
    }

    @After
    fun tearDown() {
        collection.cancel()
        vm.viewModelScope.cancel()
        db.close()
    }

    @Test
    fun failedCancellationKeepsTheBillAvailableForRetry() {
        awaitState { it.selected?.bill?.id == bill.id && it.lines.isNotEmpty() }
        vm.cancelSelected(" ")
        val failed = awaitState { !it.controls.cancelling && it.controls.cancelError != null }
        assertTrue(failed.controls.cancelError!!.contains("Reason is required"))
        assertEquals(BillStatus.PAID, failed.selected?.bill?.status)
        assertNull(failed.controls.message)
        vm.beginCancel()
        awaitState { it.controls.cancelError == null }
        vm.cancelSelected("Wrong item")
        val saved = awaitState { !it.controls.cancelling && it.selected?.bill?.status == BillStatus.CANCELLED }
        assertEquals("Wrong item", saved.selected?.bill?.cancelReason)
        assertEquals("Bill cancelled, stock returned", saved.controls.message)
    }

    @Test
    fun repeatedConfirmationCancelsOnlyOnce() = runBlocking {
        awaitState { it.selected?.bill?.id == bill.id && it.lines.isNotEmpty() }
        vm.cancelSelected("First confirmation")
        vm.cancelSelected("Duplicate tap")
        val saved = awaitState { !it.controls.cancelling && it.selected?.bill?.status == BillStatus.CANCELLED }
        assertEquals("First confirmation", saved.selected?.bill?.cancelReason)
        assertNull(saved.controls.cancelError)
        val itemId = saved.lines.first().itemId
        assertEquals(4, db.stockDao().stockOf(itemId))
    }
}
