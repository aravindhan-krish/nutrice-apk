package com.nutrice.pos.ui.bills

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nutrice.pos.data.BillLineEntity
import com.nutrice.pos.data.BillRepository
import com.nutrice.pos.data.BillStatus
import com.nutrice.pos.data.BillWithItems
import com.nutrice.pos.data.totals
import com.nutrice.pos.domain.DayTotals
import com.nutrice.pos.domain.PayMethod
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class BillFilter(val label: String) { ALL("All"), CASH("Cash"), GPAY("GPay"), SPLIT("Split"), CANCELLED("Cancelled") }

data class BillsControls(
    val day: LocalDate,
    val filter: BillFilter = BillFilter.ALL,
    val query: String = "",
    val selectedId: Long? = null,
    val message: String? = null,
)

data class BillsUi(
    val controls: BillsControls,
    val isToday: Boolean,
    val totals: DayTotals,
    val rows: List<BillWithItems>,
    val selected: BillWithItems?,
    val lines: List<BillLineEntity>,
)

@OptIn(ExperimentalCoroutinesApi::class)
class BillsViewModel(private val bills: BillRepository, private val today: () -> LocalDate = LocalDate::now) : ViewModel() {

    private val controls = MutableStateFlow(BillsControls(day = today()))

    private val dayBills = controls.flatMapLatest { bills.observeDay(it.day.toString()) }
    private val lines = controls.flatMapLatest { c -> c.selectedId?.let(bills::observeLines) ?: flowOf(emptyList()) }

    val ui: StateFlow<BillsUi?> = combine(controls, dayBills, lines) { c, all, ls ->
        BillsUi(
            controls = c,
            isToday = c.day == today(),
            totals = all.map { it.bill }.totals(),
            rows = all.filter { matches(it, c.filter) && it.bill.billNo.contains(c.query.trim(), ignoreCase = true) },
            selected = all.firstOrNull { it.bill.id == c.selectedId },
            lines = ls,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun shiftDay(days: Long) = controls.update { it.copy(day = it.day.plusDays(days), selectedId = null) }
    fun setDay(day: LocalDate) = controls.update { it.copy(day = day, selectedId = null) }
    fun pickFilter(f: BillFilter) = controls.update { it.copy(filter = f) }
    fun search(q: String) = controls.update { it.copy(query = q) }
    fun select(id: Long?) = controls.update { it.copy(selectedId = id) }
    fun dismissMessage() = controls.update { it.copy(message = null) }

    fun cancelSelected(reason: String) {
        val id = controls.value.selectedId ?: return
        viewModelScope.launch {
            val msg = runCatching { bills.cancel(id, reason) }.fold({ "Bill cancelled, stock returned" }, { "Not cancelled: ${it.message}" })
            controls.update { it.copy(message = msg) }
        }
    }

    private fun matches(row: BillWithItems, f: BillFilter): Boolean = when (f) {
        BillFilter.ALL -> true
        BillFilter.CANCELLED -> row.bill.status == BillStatus.CANCELLED
        BillFilter.CASH -> row.bill.status == BillStatus.PAID && row.bill.method == PayMethod.CASH.name
        BillFilter.GPAY -> row.bill.status == BillStatus.PAID && row.bill.method == PayMethod.GPAY.name
        BillFilter.SPLIT -> row.bill.status == BillStatus.PAID && row.bill.method == PayMethod.SPLIT.name
    }
}
