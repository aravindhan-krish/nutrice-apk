package com.nutrice.pos.ui

import android.os.Looper
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.nutrice.pos.data.AppDatabase
import com.nutrice.pos.data.DayRepository
import com.nutrice.pos.data.ExpenseEntity
import com.nutrice.pos.data.ExpenseRepository
import com.nutrice.pos.data.StockRepository
import com.nutrice.pos.ui.expenses.ExpensesViewModel
import com.nutrice.pos.ui.stock.StockViewModel
import java.time.YearMonth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LoadingStateTest {
    private val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
        .allowMainThreadQueries().build()
    private val stock = StockViewModel(StockRepository(db), DayRepository(db)::today)
    private val expenses = ExpensesViewModel(ExpenseRepository(db), DayRepository(db))
    private val collection = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)

    @After
    fun tearDown() {
        collection.cancel()
        stock.viewModelScope.cancel()
        expenses.viewModelScope.cancel()
        db.close()
    }

    @Test
    fun emptyDatabaseIsLoadingUntilTheFirstResultArrives() {
        assertNull(stock.rows.value)
        assertNull(expenses.rows.value)
        collection.launch { stock.rows.collect {} }
        collection.launch { expenses.rows.collect {} }
        await { stock.rows.value != null && expenses.rows.value != null }
        assertEquals(emptyList<Any>(), stock.rows.value)
        assertEquals(emptyList<Any>(), expenses.rows.value)
    }

    @Test
    fun changingExpenseMonthReplacesPreviousRowsWithTheEmptyResult() {
        val month = YearMonth.now()
        runBlocking {
            db.expenseDao().insert(ExpenseEntity(day = month.atDay(1).toString(), category = "SELAVU",
                paidTo = "Supplier", amount = 100, method = "CASH", createdAt = 0))
        }
        collection.launch { expenses.rows.collect {} }
        await { expenses.rows.value?.size == 1 }
        expenses.shiftMonth(-1)
        await { expenses.rows.value?.isEmpty() == true }
        assertEquals(month.minusMonths(1), expenses.month.value)
        expenses.shiftMonth(1)
        await { expenses.rows.value?.singleOrNull()?.amount == 100L }
    }

    private fun await(ready: () -> Boolean) {
        val deadline = System.nanoTime() + 5_000_000_000L
        while (true) {
            shadowOf(Looper.getMainLooper()).idle()
            if (ready()) return
            check(System.nanoTime() < deadline) { "Loading state did not settle" }
            Thread.sleep(10)
        }
    }
}
