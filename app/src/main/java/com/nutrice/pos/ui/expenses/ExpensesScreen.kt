package com.nutrice.pos.ui.expenses

import com.nutrice.pos.ui.SoftDialogMotion
import androidx.compose.animation.core.animateFloatAsState
import com.nutrice.pos.ui.theme.Motion
import com.nutrice.pos.ui.theme.enter
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.clickable
import com.nutrice.pos.NutriceApp
import com.nutrice.pos.data.DayRepository
import com.nutrice.pos.data.ExpenseEntity
import com.nutrice.pos.data.ExpenseRepository
import com.nutrice.pos.data.expectedCash
import com.nutrice.pos.ui.rememberOwnerGate
import kotlinx.coroutines.flow.combine
import com.nutrice.pos.domain.ExpenseCategory
import com.nutrice.pos.domain.PayMethod
import com.nutrice.pos.domain.rupees
import com.nutrice.pos.ui.ChoicePills
import com.nutrice.pos.ui.DatePickText
import com.nutrice.pos.ui.NumberField
import com.nutrice.pos.ui.ScreenFrame
import com.nutrice.pos.ui.StatCard
import com.nutrice.pos.ui.theme.Nutrice
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Sum per category, largest first; categories with nothing spent are left out. */
fun List<ExpenseEntity>.byCategory(): List<Pair<ExpenseCategory, Long>> =
    groupBy { ExpenseCategory.valueOf(it.category) }
        .map { (c, rows) -> c to rows.sumOf { it.amount } }
        .sortedByDescending { it.second }

@OptIn(ExperimentalCoroutinesApi::class)
class ExpensesViewModel(private val repo: ExpenseRepository, days: DayRepository) : ViewModel() {
    private val _month = MutableStateFlow(YearMonth.now())
    val month = _month.asStateFlow()
    val rows: StateFlow<List<ExpenseEntity>> = _month
        .flatMapLatest { repo.observeMonth(it.toString()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    // shortcut: "today" is fixed when the screen opens, like Stock; reopen Expenses after midnight
    private val today = days.today()
    /** Cash today's drawer should hold; null until the day is opened. */
    val drawer: StateFlow<Long?> = combine(days.observe(today), days.observeSales(today), days.observeCashExpenses(today)) { row, sales, spent ->
        row?.let { expectedCash(it.openingCash, sales.firstOrNull()?.cash ?: 0, spent) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()

    fun shiftMonth(by: Long) = _month.update { it.plusMonths(by) }
    fun setMonth(day: LocalDate) { _month.value = YearMonth.from(day) }
    fun dismissMessage() { _message.value = null }

    fun add(amount: Long, category: ExpenseCategory, paidTo: String, method: PayMethod, note: String) = viewModelScope.launch {
        _message.value = runCatching { repo.add(amount, category, paidTo, method, note) }
            .fold({ "Expense saved: ${rupees(amount)} ${category.label}" }, { "Not saved: ${it.message}" })
    }

    fun delete(e: ExpenseEntity) = viewModelScope.launch {
        _message.value = runCatching { repo.delete(e) }.fold({ "Expense deleted: ${rupees(e.amount)} to ${e.paidTo}" }, { "Not deleted: ${it.message}" })
    }
}

private val monthFormat = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
private val dayFormat = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH)

@Composable
fun ExpensesScreen(modifier: Modifier = Modifier) {
    val app = LocalContext.current.applicationContext as NutriceApp
    val vm: ExpensesViewModel = viewModel { ExpensesViewModel(app.expenses, app.days) }
    val month by vm.month.collectAsStateWithLifecycle()
    val rows by vm.rows.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val drawer by vm.drawer.collectAsStateWithLifecycle()
    var adding by rememberSaveable { mutableStateOf(false) }
    var removing by remember { mutableStateOf<ExpenseEntity?>(null) }
    val gate = rememberOwnerGate()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(message) { message?.let { snackbar.showSnackbar(it); vm.dismissMessage() } }
    val total = rows.sumOf { it.amount }
    val cats = rows.byCategory()

    Box(modifier.fillMaxSize()) {
        ScreenFrame("Expenses", actions = {
            TextButton(onClick = { vm.shiftMonth(-1) }) { Text("‹", color = Color.White, fontSize = 22.sp) }
            DatePickText(month.atDay(1), month.format(monthFormat), vm::setMonth)
            TextButton(onClick = { vm.shiftMonth(1) }, enabled = month < YearMonth.now()) {
                Text("›", color = if (month < YearMonth.now()) Color.White else Color.White.copy(alpha = 0.4f), fontSize = 22.sp)
            }
        }) {
            Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                val spent: @Composable (Modifier) -> Unit = { m ->
                    StatCard("Spent in ${month.format(monthFormat)}", rupees(total), m, dark = true, note = "${rows.size} ${if (rows.size == 1) "entry" else "entries"} · rent and EB not included")
                }
                val byCategory: @Composable (Modifier) -> Unit = { m ->
                    Surface(shape = RoundedCornerShape(20.dp), color = Color.White, border = BorderStroke(1.5.dp, Nutrice.Lilac), modifier = m) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (cats.isEmpty()) Text("No expenses this month", color = Nutrice.Muted)
                            cats.forEach { (c, amount) ->
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(c.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(80.dp))
                                    Box(Modifier.weight(1f).height(10.dp).background(Nutrice.Lilac, RoundedCornerShape(50))) {
                                        val fill by animateFloatAsState(amount.toFloat() / total, enter(Motion.SCREEN), label = "expenseBar")
                                        Box(Modifier.fillMaxHeight().fillMaxWidth(fill).background(Nutrice.Purple, RoundedCornerShape(50)))
                                    }
                                    Text(rupees(amount), fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(80.dp))
                                }
                            }
                        }
                    }
                }
                if (LocalConfiguration.current.screenWidthDp < 600) {
                    spent(Modifier.fillMaxWidth())
                    byCategory(Modifier.fillMaxWidth())
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        spent(Modifier.width(260.dp))
                        byCategory(Modifier.weight(1f))
                    }
                }
                Button(
                    onClick = { adding = true },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Nutrice.Mango, contentColor = Nutrice.Plum),
                ) { Text("+ Add expense", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
                Surface(shape = RoundedCornerShape(20.dp), color = Color.White, border = BorderStroke(1.5.dp, Nutrice.Lilac), modifier = Modifier.weight(1f).fillMaxWidth()) {
                    LazyColumn {
                        items(rows, key = { it.id }) { e ->
                            Row(
                                Modifier.fillMaxWidth().clickable(onClickLabel = "Delete expense") { removing = e }.padding(horizontal = 16.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(LocalDate.parse(e.day).format(dayFormat), fontSize = 14.sp, color = Nutrice.Muted, modifier = Modifier.width(96.dp))
                                Text(
                                    ExpenseCategory.valueOf(e.category).label,
                                    Modifier.background(Nutrice.Lilac, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 4.dp),
                                    fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Nutrice.PurpleDeep,
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(e.paidTo, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                    if (e.note != null) Text(e.note, fontSize = 12.sp, color = Nutrice.Muted)
                                }
                                Text(if (e.method == PayMethod.GPAY.name) "GPay" else "Cash", fontSize = 13.sp, color = Nutrice.Muted)
                                Text(rupees(e.amount), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            }
                            HorizontalDivider(color = Nutrice.Lilac)
                        }
                    }
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(24.dp))
    }

    if (adding) AddExpenseDialog(drawer, onDismiss = { adding = false }) { a, c, to, m, note -> vm.add(a, c, to, m, note); adding = false }
    removing?.let { e ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { SoftDialogMotion(); Text("Delete this expense?") },
            text = { Text("${rupees(e.amount)} ${ExpenseCategory.valueOf(e.category).label} to ${e.paidTo} on ${LocalDate.parse(e.day).format(dayFormat)}. Owner only; a closed day keeps its expenses.") },
            confirmButton = {
                Button(onClick = { removing = null; gate.run { vm.delete(e) } }, colors = ButtonDefaults.buttonColors(containerColor = Nutrice.Danger)) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { removing = null }) { Text("Keep") } },
        )
    }
}

// shortcut: expenses are always dated today; back-dating needs a date picker, add it if the owner enters late
/** [drawer] is the cash today's drawer should hold, null before the day is opened. */
@Composable
private fun AddExpenseDialog(drawer: Long?, onDismiss: () -> Unit, onSave: (Long, ExpenseCategory, String, PayMethod, String) -> Unit) {
    var amount by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(ExpenseCategory.SELAVU) }
    var paidTo by rememberSaveable { mutableStateOf("") }
    var method by rememberSaveable { mutableStateOf(PayMethod.CASH) }
    var note by rememberSaveable { mutableStateOf("") }
    val value = amount.toLongOrNull()
    val overDrawer = method == PayMethod.CASH && drawer != null && value != null && value > drawer
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { SoftDialogMotion(); Text("Add expense") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                NumberField(amount, { amount = it }, "Amount ₹", Modifier.fillMaxWidth())
                ChoicePills(ExpenseCategory.entries, category, { it.label }, { category = it })
                OutlinedTextField(paidTo, { paidTo = it }, label = { Text("Paid to") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                ChoicePills(listOf(PayMethod.CASH, PayMethod.GPAY), method, { if (it == PayMethod.CASH) "Cash drawer" else "GPay" }, { method = it })
                if (method == PayMethod.CASH && drawer != null) {
                    Text(
                        if (overDrawer) "More than the ${rupees(drawer)} in the drawer. Pay by GPay or check the amount." else "${rupees(drawer)} in the drawer",
                        fontSize = 12.sp, color = if (overDrawer) Nutrice.Danger else Nutrice.Muted,
                    )
                }
                OutlinedTextField(note, { note = it }, label = { Text("Note (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(enabled = value != null && value > 0 && paidTo.isNotBlank() && !overDrawer, onClick = { onSave(value ?: 0, category, paidTo, method, note) }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
