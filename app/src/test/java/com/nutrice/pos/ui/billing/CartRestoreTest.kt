package com.nutrice.pos.ui.billing

import androidx.lifecycle.SavedStateHandle
import android.os.Looper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.nutrice.pos.data.AppDatabase
import com.nutrice.pos.data.BillRepository
import com.nutrice.pos.data.DayRepository
import com.nutrice.pos.data.MoveType
import com.nutrice.pos.data.StockMoveEntity
import com.nutrice.pos.domain.CartLine
import com.nutrice.pos.domain.PayMethod
import com.nutrice.pos.domain.Payment
import java.io.ByteArrayOutputStream
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.flow.first
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.Shadows.shadowOf
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CartRestoreTest {

    private val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
        .allowMainThreadQueries().build().also { room -> runBlocking {
            room.seedMenuIfEmpty()
            DayRepository(room).open(0, "Owner")
            room.itemDao().observeVisible().first().forEach { room.stockDao().insert(StockMoveEntity(itemId = it.item.id, day = "2026-11-09", qty = 100, type = MoveType.IN, createdAt = 0)) }
        } }

    private fun vm(saved: SavedStateHandle) = BillingViewModel(db.itemDao(), BillRepository(db), saved) { "Owner" }

    /** What Android does with the saved cart when it kills the app in the background: serialize it, start fresh, read it back. */
    private fun afterProcessDeath(saved: SavedStateHandle): SavedStateHandle {
        val bytes = ByteArrayOutputStream().also { ObjectOutputStream(it).use { out -> out.writeObject(saved.get<CartState>("cart")) } }.toByteArray()
        return SavedStateHandle(mapOf("cart" to ObjectInputStream(bytes.inputStream()).readObject()))
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun openCartComesBackAfterProcessDeath() {
        val saved = SavedStateHandle()
        val before = vm(saved).apply {
            change(1, "Mango", 25, +2)
            change(2, "Grape", 25, +1)
            pickMethod(PayMethod.SPLIT)
            setSplitGpay("30")
        }.cart.value

        val after = vm(afterProcessDeath(saved)).cart.value

        assertEquals(before.lines, after.lines)
        assertEquals(PayMethod.SPLIT, after.method)
        assertEquals("30", after.splitGpay)
    }

    @Test
    fun legacyInterruptedCartKeepsItsLinesWithVerificationWarning() {
        val midSave = CartState(category = "Kulfi · ₹40", lines = listOf(CartLine(1, "Mango", 25, 2)), saving = true)

        val after = vm(SavedStateHandle(mapOf("cart" to midSave))).cart.value

        assertEquals(midSave.lines, after.lines)
        assertEquals("Kulfi · ₹40", after.category)
        assertTrue(after.message!!.contains("Check recent bills"))
        assertFalse(after.saving)
    }

    @Test
    fun oldSnackbarDoesNotReturn() {
        val cleared = CartState(lines = emptyList(), message = "Bill cleared", undoLines = listOf(CartLine(1, "Mango", 25, 2)))

        val after = vm(SavedStateHandle(mapOf("cart" to cleared))).cart.value

        assertNull(after.message)
        assertNull(after.undoLines)
    }

    private fun awaitSave(vm: BillingViewModel) = runBlocking {
        withTimeout(10_000) {
            while (vm.cart.value.saving) {
                shadowOf(Looper.getMainLooper()).idle()
                delay(10)
            }
        }
    }

    @Test
    fun restoredCommittedAttemptFindsTheOriginalBill() = runBlocking {
        val lines = listOf(CartLine(1, "Mango", 25, 2))
        val bill = BillRepository(db).save(lines, Payment(PayMethod.CASH, 50, 0), "Owner", "committed-attempt")
        val cart = CartState(lines = lines, saving = true, checkoutId = "committed-attempt")

        val restored = vm(SavedStateHandle(mapOf("cart" to cart)))
        awaitSave(restored)

        assertTrue(restored.cart.value.savedOk)
        assertEquals(bill.id, restored.cart.value.savedBillId)
        assertEquals(bill.day, restored.cart.value.savedBillDay)
        assertTrue(restored.cart.value.lines.isEmpty())
        assertEquals(98, db.billDao().stockOf(1))
    }

    @Test
    fun restoredUncommittedAttemptRetainsInputsAndCanSaveOnce() = runBlocking {
        val original = CartState(lines = listOf(CartLine(1, "Mango", 25, 2)), method = PayMethod.SPLIT, splitGpay = "20", received = 100, saving = true, checkoutId = "uncommitted-attempt")
        val restored = vm(SavedStateHandle(mapOf("cart" to original)))
        awaitSave(restored)
        assertEquals(original.lines, restored.cart.value.lines)
        assertEquals("20", restored.cart.value.splitGpay)
        assertEquals(100L, restored.cart.value.received)
        assertNull(restored.cart.value.checkoutId)
        assertTrue(restored.cart.value.editable)

        restored.charge()
        restored.charge()
        awaitSave(restored)

        assertTrue(restored.cart.value.savedOk)
        assertEquals(1, db.billDao().billsIn("").size)
        assertEquals(98, db.billDao().stockOf(1))
    }

    @Test
    fun savingPersistsIdentityImmediatelyAndRejectsEveryMutation() {
        val executor = Executors.newSingleThreadExecutor()
        val blocked = CountDownLatch(1)
        val release = CountDownLatch(1)
        val delayedDb = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .allowMainThreadQueries().setTransactionExecutor(executor).build()
        try {
            runBlocking {
                delayedDb.seedMenuIfEmpty()
                DayRepository(delayedDb).open(0, "Owner")
                delayedDb.stockDao().insert(StockMoveEntity(itemId = 1, day = "2026-11-09", qty = 10, type = MoveType.IN, createdAt = 0))
            }
            executor.execute { blocked.countDown(); release.await(10, TimeUnit.SECONDS) }
            assertTrue(blocked.await(5, TimeUnit.SECONDS))
            val handle = SavedStateHandle()
            val model = BillingViewModel(delayedDb.itemDao(), BillRepository(delayedDb), handle) { "Owner" }
            model.change(1, "Mango", 25, 2)
            model.pickMethod(PayMethod.SPLIT)
            model.setSplitGpay("20")
            model.setReceived(100)
            model.charge()
            val frozen = model.cart.value
            assertTrue(frozen.saving)
            assertFalse(frozen.editable)
            assertEquals(frozen.checkoutId, handle.get<CartState>("cart")!!.checkoutId)
            model.change(1, "Mango", 25, 1)
            model.clear()
            model.undoClear()
            model.pickMethod(PayMethod.CASH)
            model.setSplitGpay("45")
            model.setReceived(200)
            model.pickCategory("Kulfi · ₹40")
            model.charge()
            assertEquals(frozen, model.cart.value)
            release.countDown()
            awaitSave(model)
            assertTrue(model.cart.value.savedOk)
            runBlocking {
                assertEquals(1, delayedDb.billDao().billsIn("").size)
                assertEquals(8, delayedDb.billDao().stockOf(1))
            }
        } finally {
            release.countDown()
            delayedDb.close()
            executor.shutdownNow()
        }
    }
}
