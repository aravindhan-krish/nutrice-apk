package com.nutrice.pos.ui.billing

import androidx.room.Room
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.nutrice.pos.data.AppDatabase
import com.nutrice.pos.data.BillRepository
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
class ClearUndoTest {

    private val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
        .allowMainThreadQueries().build().also { runBlocking { it.seedMenuIfEmpty() } }
    private val vm = BillingViewModel(db.itemDao(), BillRepository(db), SavedStateHandle()) { "Owner" }

    @After
    fun tearDown() = db.close()

    @Test
    fun undoPutsClearedLinesBack() {
        vm.change(1, "Mango", 25, +2)
        vm.change(2, "Grape", 25, +1)
        val before = vm.cart.value.lines
        vm.clear()
        assertEquals(emptyList<Any>(), vm.cart.value.lines)
        vm.undoClear()
        assertEquals(before, vm.cart.value.lines)
        assertNull(vm.cart.value.undoLines)
    }

    @Test
    fun addingAfterClearDropsTheUndo() {
        vm.change(1, "Mango", 25, +2)
        vm.clear()
        vm.change(2, "Grape", 25, +1)
        vm.undoClear()
        assertEquals(listOf("Grape"), vm.cart.value.lines.map { it.name })
    }
}
