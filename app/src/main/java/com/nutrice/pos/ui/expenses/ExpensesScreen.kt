package com.nutrice.pos.ui.expenses

import androidx.lifecycle.compose.LifecycleStartEffect
import com.nutrice.pos.ui.rememberOwnerGate
import com.nutrice.pos.ui.SoftDialogMotion
import androidx.compose.animation.core.animateFloatAsState
import com.nutrice.pos.ui.theme.Motion
import com.nutrice.pos.ui.theme.enter
import com.nutrice.pos.ui.theme.exit
import com.nutrice.pos.ui.LoadingContent
import com.nutrice.pos.ui.ActionLabel
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch

/** Sum per category, largest first; categories with nothing spent are left out. */
fun List<ExpenseEntity>.byCategory(): List<Pair<ExpenseCategory, Long>> =
    groupBy { ExpenseCategory.valueOf(it.category) }
        .map { (c, rows) -> c to rows.sumOf { it.amount } }
        .sortedByDescending { it.second }

@OptIn(ExperimentalCoroutinesApi::class)
class ExpensesViewModel(private val repo: ExpenseRepository, private val days: DayRepository) : ViewModel() {
    private val _month = MutableStateFlow(YearMonth.now())
    val month = _month.asStateFlow()
    val rows: StateFlow<List<ExpenseEntity>?> = _month
        .flatMapLatest { month ->
            repo.observeMonth(month.toString()).map<List<ExpenseEntity>, List<ExpenseEntity>?> { it }.onStart { emit(null) }
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, null)
    // the screen stays alive across tabs and nights, so the date is read again each time it is shown
    private val today = MutableStateFlow(days.today())
    fun refreshToday() {
        val now = days.today()
        val old = today.value
        if (now == old) return
        today.value = now
        // a new month: move on only if the owner was looking at the month that just ended
        if (_month.value == YearMonth.from(LocalDate.parse(old))) _month.value = YearMonth.from(LocalDate.parse(now))
    }
    val closed = today.flatMapLatest(days::observe).map { it?.isClosed ?: false }
        .stateIn(viewModelScope, SharingStarted.Lazily, false)
    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()
    private val _saving = MutableStateFlow(false)
    val saving = _saving.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()
    private val _finished = MutableStateFlow(false)
    val finished = _finished.asStateFlow()

    fun shiftMonth(by: Long) = _month.update { it.plusMonths(by) }
    fun setMonth(day: LocalDate) { _month.value = YearMonth.from(day) }
    fun dismissMessage() { _message.value = null }
    fun beginEdit() { _error.value = null; _finished.value = false }
    fun dismissFinished() { _finished.value = false }

    private fun act(done: String, block: suspend () -> Unit) {
        if (_saving.value) return
        _saving.value = true
        _error.value = null
        viewModelScope.launch {
            runCatching { block() }
                .onSuccess { _finished.value = true; _message.value = done }
                .onFailure { _error.value = "Could not save: ${it.message}" }
            _saving.value = false
        }
    }

    fun add(amount: Long, category: ExpenseCategory, paidTo: String, method: PayMethod, note: String) =
        act("Expense saved: ${rupees(amount)} ${category.label}") { repo.add(amount, category, paidTo, method, note) }

    fun delete(e: ExpenseEntity) = act("Expense deleted: ${rupees(e.amount)} to ${e.paidTo}") { repo.delete(e) }
}

private val monthFormat = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
private val dayFormat = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH)

@Composable
fun ExpensesScreen(modifier: Modifier = Modifier) {
    val gate = rememberOwnerGate()
    val app = LocalContext.current.applicationContext as NutriceApp
    val vm: ExpensesViewModel = viewModel { ExpensesViewModel(app.expenses, app.days) }
    LifecycleStartEffect(vm) { vm.refreshToday(); onStopOrDispose {} }
    val month by vm.month.collectAsStateWithLifecycle()
    val loadedRows by vm.rows.collectAsStateWithLifecycle()
    val rows = loadedRows.orEmpty()
    val message by vm.message.collectAsStateWithLifecycle()
    val closed by vm.closed.collectAsStateWithLifecycle()
    val saving by vm.saving.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val finished by vm.finished.collectAsStateWithLifecycle()
    var adding by rememberSaveable { mutableStateOf(false) }
    var removing by remember { mutableStateOf<ExpenseEntity?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(message) { message?.let { snackbar.showSnackbar(it); vm.dismissMessage() } }
    LaunchedEffect(finished) { if (finished) { adding = false; removing = null; confirmDelete = false; vm.dismissFinished() } }
    val total = rows.sumOf { it.amount }
    val cats = rows.byCategory()

    BoxWithConstraints(modifier.fillMaxSize()) {
        val wide = maxWidth >= 600.dp
        ScreenFrame("Expenses", actions = {
            TextButton(onClick = { vm.shiftMonth(-1) }, modifier = Modifier.semantics { contentDescription = "Previous month" }) { Text("‹", color = Color.White, fontSize = 22.sp) }
            DatePickText(month.atDay(1), month.format(monthFormat), vm::setMonth)
            TextButton(onClick = { vm.shiftMonth(1) }, enabled = month < YearMonth.now(), modifier = Modifier.semantics { contentDescription = "Next month" }) {
                Text("›", color = if (month < YearMonth.now()) Color.White else Color.White.copy(alpha = 0.4f), fontSize = 22.sp)
            }
        }) {
            if (loadedRows == null) {
                LoadingContent("Loading expenses…")
                return@ScreenFrame
            }
            Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                val spent: @Composable (Modifier) -> Unit = { m ->
                    StatCard("Spent in ${month.format(monthFormat)}", rupees(total), m, dark = true, note = "${rows.size} ${if (rows.size == 1) "entry" else "entries"} · rent and electricity not included")
                }
                val byCategory: @Composable (Modifier) -> Unit = { m ->
                    Surface(shape = RoundedCornerShape(20.dp), color = Nutrice.Surface, border = BorderStroke(1.5.dp, Nutrice.Lilac), modifier = m) {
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
                if (!wide) {
                    spent(Modifier.fillMaxWidth())
                    byCategory(Modifier.fillMaxWidth())
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        spent(Modifier.width(260.dp))
                        byCategory(Modifier.weight(1f))
                    }
                }
                Button(
                    onClick = { vm.beginEdit(); adding = true },
                    enabled = !closed && !saving,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Nutrice.Mango, contentColor = Nutrice.Plum),
                ) { Text("+ Add expense", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
                Text(
                    if (closed) "Today is closed. New expenses cannot be added."
                    else "New expenses are dated today, ${LocalDate.now().format(dayFormat)}.",
                    color = if (closed) Nutrice.Danger else Nutrice.Muted, fontSize = 14.sp,
                )
                Surface(shape = RoundedCornerShape(20.dp), color = Nutrice.Surface, border = BorderStroke(1.5.dp, Nutrice.Lilac), modifier = Modifier.weight(1f).fillMaxWidth()) {
                    LazyColumn {
                        if (rows.isEmpty()) item {
                            Text("No expenses this month", Modifier.padding(16.dp), color = Nutrice.Muted)
                        }
                        items(rows, key = { it.id }) { e ->
                            Column(Modifier.animateItem(fadeInSpec = enter(), placementSpec = enter(), fadeOutSpec = exit())) {
                                Column(
                                    Modifier.fillMaxWidth().clickable(onClickLabel = "View expense") { vm.beginEdit(); removing = e; confirmDelete = false }.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Text(e.paidTo, Modifier.weight(1f), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                                        Text(rupees(e.amount), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Text(LocalDate.parse(e.day).format(dayFormat), fontSize = 14.sp, color = Nutrice.Muted)
                                        Text(ExpenseCategory.valueOf(e.category).label, Modifier.weight(1f), fontSize = 14.sp, color = Nutrice.Muted)
                                        Text(if (e.method == PayMethod.GPAY.name) "GPay" else "Cash", fontSize = 14.sp, color = Nutrice.Muted)
                                    }
                                }
                                HorizontalDivider(color = Nutrice.Lilac)
                            }
                        }
                    }
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(24.dp))
    }

    if (adding) AddExpenseDialog(saving, error, onDismiss = { adding = false }, onSave = vm::add)
    removing?.let { e ->
        AlertDialog(
            onDismissRequest = { if (!saving) removing = null },
            title = { SoftDialogMotion(); Text(if (confirmDelete) "Delete this expense?" else "Expense details") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("${rupees(e.amount)} · ${ExpenseCategory.valueOf(e.category).label}", fontWeight = FontWeight.Bold)
                    Text("Paid to ${e.paidTo} on ${LocalDate.parse(e.day).format(dayFormat)} by ${PayMethod.valueOf(e.method).label}")
                    e.note?.let { Text(it) }
                    Text("A closed day keeps its expenses.", color = Nutrice.Muted)
                    error?.let { Text(it, color = Nutrice.Danger) }
                }
            },
            confirmButton = {
                Button(enabled = !saving, onClick = {
                    if (confirmDelete) gate.run { vm.delete(e) } else confirmDelete = true
                }, colors = ButtonDefaults.buttonColors(containerColor = Nutrice.Danger)) { ActionLabel(if (saving) "Deleting…" else if (confirmDelete) "Delete expense" else "Delete…", saving) }
            },
            dismissButton = { TextButton(enabled = !saving, onClick = { removing = null }) { Text("Close") } },
        )
    }
}

// shortcut: expenses are always dated today; back-dating needs a date picker, add it if the owner enters late
@Composable
private fun AddExpenseDialog(saving: Boolean, error: String?, onDismiss: () -> Unit, onSave: (Long, ExpenseCategory, String, PayMethod, String) -> Unit) {
    var amount by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(ExpenseCategory.SELAVU) }
    var paidTo by rememberSaveable { mutableStateOf("") }
    var method by rememberSaveable { mutableStateOf(PayMethod.CASH) }
    var note by rememberSaveable { mutableStateOf("") }
    val value = amount.toLongOrNull()
    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { SoftDialogMotion(); Text("Add expense") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Date: Today, ${LocalDate.now().format(dayFormat)}", color = Nutrice.Muted)
                NumberField(amount, { amount = it }, "Amount ₹", Modifier.fillMaxWidth(), enabled = !saving)
                ChoicePills(ExpenseCategory.entries, category, { it.label }, { category = it }, enabled = !saving)
                OutlinedTextField(paidTo, { paidTo = it }, label = { Text("Paid to") }, singleLine = true, modifier = Modifier.fillMaxWidth(), enabled = !saving)
                ChoicePills(listOf(PayMethod.CASH, PayMethod.GPAY), method, { it.label }, { method = it }, enabled = !saving)
                OutlinedTextField(note, { note = it }, label = { Text("Note (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), enabled = !saving)
                error?.let { Text(it, color = Nutrice.Danger) }
            }
        },
        confirmButton = {
            Button(enabled = !saving && value != null && value > 0 && paidTo.isNotBlank(), onClick = { onSave(value ?: 0, category, paidTo, method, note) }) { ActionLabel(if (saving) "Saving…" else "Save expense", saving) }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !saving) { Text("Cancel") } },
    )
}

