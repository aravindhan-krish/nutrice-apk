package com.nutrice.pos.ui.billing

import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.nutrice.pos.data.AppDatabase
import com.nutrice.pos.data.BillRepository
import com.nutrice.pos.domain.CartLine
import com.nutrice.pos.domain.PayMethod
import java.io.ByteArrayOutputStream
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CartRestoreTest {

    private val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
        .allowMainThreadQueries().build().also { runBlocking { it.seedMenuIfEmpty() } }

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
    fun cartCaughtMidSaveIsDroppedSoItCannotBeChargedTwice() {
        val midSave = CartState(category = "Kulfi · ₹40", lines = listOf(CartLine(1, "Mango", 25, 2)), saving = true)

        val after = vm(SavedStateHandle(mapOf("cart" to midSave))).cart.value

        assertEquals(emptyList<CartLine>(), after.lines)
        assertEquals("Kulfi · ₹40", after.category)
    }

    @Test
    fun oldSnackbarDoesNotReturn() {
        val cleared = CartState(lines = emptyList(), message = "Bill cleared", undoLines = listOf(CartLine(1, "Mango", 25, 2)))

        val after = vm(SavedStateHandle(mapOf("cart" to cleared))).cart.value

        assertNull(after.message)
        assertNull(after.undoLines)
    }
}
