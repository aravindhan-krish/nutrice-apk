package com.nutrice.pos.ui.dayclose

import androidx.lifecycle.compose.LifecycleStartEffect
import com.nutrice.pos.ui.rememberOwnerGate
import com.nutrice.pos.ui.SoftDialogMotion
import androidx.compose.animation.animateColorAsState
import com.nutrice.pos.ui.theme.Motion
import com.nutrice.pos.ui.theme.enter
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nutrice.pos.NutriceApp
import com.nutrice.pos.data.BillStatus
import com.nutrice.pos.data.BusinessDayEntity
import com.nutrice.pos.data.FixedCostEntity
import com.nutrice.pos.data.ItemSalesRow
import com.nutrice.pos.data.SettingKey
import com.nutrice.pos.data.expectedCash
import com.nutrice.pos.domain.DaySales
import com.nutrice.pos.domain.FixedCost
import com.nutrice.pos.domain.FixedCostKind
import com.nutrice.pos.domain.ReportCalculator
import com.nutrice.pos.domain.rupees
import com.nutrice.pos.domain.rupeesPaise
import com.nutrice.pos.ui.NumberField
import com.nutrice.pos.ui.ScreenFrame
import com.nutrice.pos.ui.theme.Nutrice
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private val dayFormat = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH)
private val timeFormat = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
private val closedOnFormat = DateTimeFormatter.ofPattern("d MMM 'at' h:mm a", Locale.ENGLISH)

fun List<FixedCostEntity>.toCosts(): List<FixedCost> = map { FixedCost(FixedCostKind.valueOf(it.kind), it.monthlyAmount, LocalDate.parse(it.fromDate)) }

/** Everything the X-report (live) and Z-report (frozen on close) show for one day. */
data class DayUi(
    val day: LocalDate,
    val isToday: Boolean,
    val row: BusinessDayEntity?,
    val cash: Long,
    val gpay: Long,
    val bills: Int,
    val cancelled: Int,
    val cancelledAmount: Long,
    val cashExpenses: Long,
    val items: List<ItemSalesRow>,
    val marginPaise: Long,
    val profitPaise: Long,
    val unclosed: List<String>,
) {
    val total: Long get() = cash + gpay
    val expected: Long get() = expectedCash(row?.openingCash ?: 0, cash, cashExpenses)
}

@OptIn(ExperimentalCoroutinesApi::class)
class DayCloseViewModel(private val app: NutriceApp) : ViewModel() {
    // the screen stays alive across tabs and nights, so the date is read again each time it is shown
    private val today = MutableStateFlow(LocalDate.parse(app.days.today()))
    private val selected = MutableStateFlow(today.value)
    fun refreshToday() {
        val now = LocalDate.parse(app.days.today())
        val old = today.value
        if (now == old) return
        today.value = now
        // yesterday stays on screen if it was picked on purpose; otherwise the new day takes over
        if (selected.value == old) selected.value = now
    }
    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()
    private val _saving = MutableStateFlow(false)
    val saving = _saving.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()
    private val _completed = MutableStateFlow<String?>(null)
    val completed = _completed.asStateFlow()

    private fun <T> perDay(f: (String) -> Flow<T>): Flow<T> = selected.flatMapLatest { f(it.toString()) }

    private val base = combine(
        perDay(app.days::observe),
        perDay(app.days::observeSales),
        perDay(app.bills::observeDay),
        perDay(app.days::observeItemSales),
    ) { row, sales, bills, items ->
        val s = sales.firstOrNull()
        val cancelled = bills.filter { it.bill.status == BillStatus.CANCELLED }
        // a closed day shows its frozen Z numbers, an open one the live X numbers
        DayUi(
            day = selected.value, isToday = selected.value == today.value, row = row,
            cash = row?.cashSales ?: s?.cash ?: 0, gpay = row?.gpaySales ?: s?.gpay ?: 0, bills = row?.bills ?: s?.bills ?: 0,
            cancelled = cancelled.size, cancelledAmount = cancelled.sumOf { it.bill.total },
            cashExpenses = row?.cashExpenses ?: 0, items = items, marginPaise = s?.margin ?: 0, profitPaise = 0, unclosed = emptyList(),
        )
    }

    val ui: StateFlow<DayUi?> = combine(
        base,
        app.db.settingsDao().observeFixedCosts(),
        app.settings,
        today.flatMapLatest { app.days.observeUnclosedBefore(it.toString()) },
    ) { u, costs, settings, unclosed ->
        val oneDay = ReportCalculator.month(
            YearMonth.from(u.day), u.day, listOf(DaySales(u.day, u.cash, u.gpay, u.bills, u.marginPaise)), costs.toCosts(), 0,
        ).days.last()
        u.copy(profitPaise = oneDay.profitPaise, unclosed = unclosed.map { it.day })
    }.stateIn(viewModelScope, SharingStarted.Lazily, null)

    fun select(day: LocalDate) { selected.value = day }
    fun dismissMessage() { _message.value = null }
    fun beginEdit() { _error.value = null; _completed.value = null }
    fun dismissCompleted() { _completed.value = null }

    private fun act(block: suspend () -> Unit) {
        if (_saving.value) return
        _saving.value = true
        _error.value = null
        viewModelScope.launch {
            try { block() } finally { _saving.value = false }
        }
    }

    fun open(float: Long) = act {
        _message.value = runCatching { app.days.open(float, app.signedInLabel()) }.fold({ "Day opened with ${rupees(float)} opening cash" }, { "Not opened: ${it.message}" })
    }

    fun close(counted: Long) = act {
        val closed = runCatching { app.days.close(selected.value.toString(), counted, app.signedInLabel()) }
        if (closed.isFailure) {
            _error.value = "Not closed: ${closed.exceptionOrNull()?.message}"
            return@act
        }
        _completed.value = "closed"
        // the daily backup: a closed day is the moment the data is complete and will not change
        _message.value = runCatching { app.backups.backupNow() }
            .fold({ "Day closed and backed up" }, { "Day closed, but the backup failed: ${it.message}" })
    }

    fun correctCount(counted: Long) = act {
        val fixed = runCatching { app.days.correctCount(selected.value.toString(), counted) }
        if (fixed.isFailure) {
            _error.value = "Not saved: ${fixed.exceptionOrNull()?.message}"
            return@act
        }
        _completed.value = "corrected"
        // the close-time backup still holds the wrong count
        _message.value = runCatching { app.backups.backupNow() }
            .fold({ "Count corrected to ${rupees(counted)} and backed up" }, { "Count corrected, but the backup failed: ${it.message}" })
    }
}

/** Shown on Billing and Day close until today has a float. */
@Composable
fun OpenDayCard(onOpen: (Long) -> Unit, modifier: Modifier = Modifier, saving: Boolean = false) {
    var float by rememberSaveable { mutableStateOf("") }
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Surface(shape = RoundedCornerShape(20.dp), color = Nutrice.Surface, border = BorderStroke(1.dp, Nutrice.Line), modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth().padding(16.dp)) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Open today", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                Text("Count the cash already in the drawer before the first sale. Enter 0 if the drawer is empty.", fontSize = 14.sp, color = Nutrice.Muted)
                NumberField(float, { float = it }, "Opening cash ₹", Modifier.fillMaxWidth(), enabled = !saving)
                Button(
                    onClick = { onOpen(float.toLongOrNull() ?: 0) },
                    enabled = !saving && float.toLongOrNull() != null,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Nutrice.Mango, contentColor = Nutrice.Plum),
                ) { Text(if (saving) "Opening…" else "Open day", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold) }
            }
        }
    }
}

private val notes = listOf(500L, 200L, 100L, 50L, 20L, 10L)

@Composable
fun DayCloseScreen(modifier: Modifier = Modifier) {
    val app = LocalContext.current.applicationContext as NutriceApp
    val vm: DayCloseViewModel = viewModel { DayCloseViewModel(app) }
    LifecycleStartEffect(vm) { vm.refreshToday(); onStopOrDispose {} }
    val ui by vm.ui.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val saving by vm.saving.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(message) { message?.let { snackbar.showSnackbar(it); vm.dismissMessage() } }
    val u = ui

    Box(modifier.fillMaxSize()) {
        ScreenFrame("Day", actions = {
            if (u != null) Text(u.day.format(dayFormat), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }) {
            if (u == null) return@ScreenFrame
            // the day already on screen needs no banner of its own
            u.unclosed.filter { it != u.day.toString() }.forEach { d ->
                Surface(
                    onClick = { vm.select(LocalDate.parse(d)) },
                    color = Nutrice.Warning, shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp).fillMaxWidth(),
                ) {
                    Text("${LocalDate.parse(d).format(dayFormat)} was never closed. Tap to count and close it.", Modifier.padding(14.dp), color = Nutrice.OnWarning, fontWeight = FontWeight.SemiBold)
                }
            }
            if (!u.isToday) {
                TextButton(onClick = { vm.select(LocalDate.parse(app.days.today())) }, modifier = Modifier.padding(horizontal = 16.dp)) { Text("‹ Back to today", color = Nutrice.PurpleDeep) }
            }
            when {
                u.row == null && u.isToday -> OpenDayCard(vm::open, saving = saving)
                u.row == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("This day was never opened", color = Nutrice.Muted) }
                else -> DayBody(u, vm)
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(24.dp))
    }
}

@Composable
private fun Card(modifier: Modifier = Modifier, dark: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = RoundedCornerShape(24.dp), color = if (dark) Nutrice.Plum else Nutrice.Surface, border = if (dark) null else BorderStroke(1.5.dp, Nutrice.Lilac), modifier = modifier) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

@Composable
private fun Line(label: String, value: String, bold: Boolean = false, dark: Boolean = false) {
    Row {
        Text(label, fontSize = if (bold) 16.sp else 14.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, color = if (dark) Nutrice.OnPlum else if (bold) Nutrice.Ink else Nutrice.Muted, modifier = Modifier.weight(1f))
        Text(value, fontSize = if (bold) 16.sp else 14.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold, color = if (dark) Color.White else Nutrice.Ink)
    }
}

@Composable
private fun DayBody(u: DayUi, vm: DayCloseViewModel) {
    val gate = rememberOwnerGate()
    val row = u.row ?: return
    val context = LocalContext.current
    var counts by rememberSaveable(u.day.toString()) { mutableStateOf(List(notes.size + 1) { "" }) }
    val saving by vm.saving.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val completed by vm.completed.collectAsStateWithLifecycle()
    val counted = notes.indices.sumOf { notes[it] * (counts[it].toLongOrNull() ?: 0) } + (counts[notes.size].toLongOrNull() ?: 0)
    val closedCounted = row.countedCash
    val difference = (closedCounted ?: counted) - u.expected
    // nothing typed is a missed count, not an empty drawer: an empty drawer is counted as 0
    val nothingCounted = counts.all { it.isEmpty() }
    var confirm by rememberSaveable { mutableStateOf(false) }
    var correcting by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(completed) { if (completed != null) { confirm = false; correcting = false; vm.dismissCompleted() } }

    val sales: @Composable (Modifier) -> Unit = { m ->
        Card(m) {
            Text(if (row.isClosed) "Closed day summary" else "Today's sales", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(rupees(u.total), fontSize = 44.sp, fontWeight = FontWeight.ExtraBold, color = Nutrice.PurpleDeep)
            if (u.total > 0) {
                Row(Modifier.fillMaxWidth().height(12.dp).background(Color(0xFF4A5BB5), RoundedCornerShape(50))) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(u.cash.toFloat() / u.total).background(Nutrice.Mango, RoundedCornerShape(50)))
                }
            }
            Line("Cash", rupees(u.cash))
            Line("GPay", rupees(u.gpay))
            Line("Bills", "${u.bills}" + if (u.cancelled > 0) " · ${u.cancelled} cancelled (${rupees(u.cancelledAmount)})" else "")
            Spacer(Modifier.height(4.dp))
            Line("Opening cash", rupees(row.openingCash))
            Line("+ Cash sales", rupees(u.cash))
            if (u.cashExpenses != 0L) Line("− Cash expenses", rupees(u.cashExpenses))
            Line("Expected cash in drawer", rupees(u.expected), bold = true)
            Text("Check the GPay app shows ${rupees(u.gpay)} for the day.", fontSize = 13.sp, color = Nutrice.OnInfo, modifier = Modifier.background(Nutrice.Info, RoundedCornerShape(12.dp)).padding(10.dp))
        }
    }
    val drawer: @Composable (Modifier) -> Unit = { m ->
        Card(m) {
            Text(if (row.isClosed) "Drawer at close" else "Count the drawer", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
            if (!row.isClosed) {
                notes.forEachIndexed { i, note ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(rupees(note), Modifier.width(64.dp).background(Nutrice.MangoTint, RoundedCornerShape(10.dp)).padding(vertical = 8.dp), fontWeight = FontWeight.Bold, color = Nutrice.OnWarning, textAlign = TextAlign.Center)
                        Text("×", color = Nutrice.Muted)
                        NumberField(counts[i], { value -> counts = counts.toMutableList().also { it[i] = value } }, "Notes", Modifier.width(110.dp), maxDigits = 4, enabled = !saving)
                        Text(rupees(note * (counts[i].toLongOrNull() ?: 0)), Modifier.weight(1f), fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End)
                    }
                }
                NumberField(counts[notes.size], { value -> counts = counts.toMutableList().also { it[notes.size] = value } }, "Coins ₹", Modifier.fillMaxWidth(), enabled = !saving)
            }
            Line("Counted cash", rupees(closedCounted ?: counted), bold = true)
            val (text, bg, fg) = when {
                difference == 0L -> Triple("Drawer matches", Nutrice.Success, Nutrice.OnSuccess)
                difference < 0 -> Triple("${rupees(-difference)} short of expected", Nutrice.Warning, Nutrice.OnWarning)
                else -> Triple("${rupees(difference)} more than expected", Nutrice.Info, Nutrice.OnInfo)
            }
            // the status blends between matches / short / over as the count is typed
            val bgAnimated by animateColorAsState(bg, enter(Motion.SCREEN), label = "drawerBg")
            val fgAnimated by animateColorAsState(fg, enter(Motion.SCREEN), label = "drawerFg")
            Text(text, Modifier.fillMaxWidth().background(bgAnimated, RoundedCornerShape(12.dp)).padding(12.dp), color = fgAnimated, fontWeight = FontWeight.Bold)
            if (row.isClosed) {
                TextButton(enabled = !saving, onClick = { gate.run { vm.beginEdit(); correcting = true } }) { Text("Correct the count", color = Nutrice.PurpleDeep) }
            }
        }
    }
    val close: @Composable (Modifier) -> Unit = { m ->
        Column(m, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Card(Modifier.fillMaxWidth(), dark = true) {
                Text("Profit before other expenses", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                Text(rupeesPaise(u.profitPaise), fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, color = if (u.profitPaise < 0) Color(0xFFFF9DB8) else Nutrice.Mango)
                Text("Item margin minus the day's rent and electricity. Other expenses are excluded.", fontSize = 14.sp, color = Nutrice.OnPlum)
            }
            Card(Modifier.fillMaxWidth()) {
                Text("Top flavours", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                if (u.items.isEmpty()) Text("No sales yet", color = Nutrice.Muted)
                u.items.take(5).forEach { Line("${it.name} × ${it.pcs}", rupees(it.amount)) }
            }
            if (row.isClosed) {
                val at = Instant.ofEpochMilli(row.closedAt ?: 0).atZone(ZoneId.systemDefault())
                // a day closed late says when, or it reads as closed that evening
                val closedAt = if (at.toLocalDate() == u.day) "at ${at.format(timeFormat)}" else "on ${at.format(closedOnFormat)}"
                Text("Closed $closedAt by ${row.closedBy}. Sales and expenses are final.", fontSize = 13.sp, color = Nutrice.Muted)
            }
            OutlinedButton(onClick = { shareZ(context, u, closedCounted ?: counted, difference) }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                Text(if (row.isClosed) "Share closed summary" else "Share today's sales", fontWeight = FontWeight.Bold)
            }
            if (!row.isClosed) {
                if (nothingCounted) Text("Count the drawer first. Type 0 in Coins if it is empty.", fontSize = 13.sp, color = Nutrice.Muted)
                Button(
                    onClick = { vm.beginEdit(); confirm = true },
                    enabled = !saving && !nothingCounted,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Nutrice.Mango, contentColor = Nutrice.Plum),
                ) { Text("Close day", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold) }
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth >= 840.dp) {
            Row(Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, bottom = 24.dp).verticalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                sales(Modifier.weight(1f))
                drawer(Modifier.weight(1f))
                close(Modifier.weight(1f))
            }
        } else {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                sales(Modifier.fillMaxWidth())
                drawer(Modifier.fillMaxWidth())
                close(Modifier.fillMaxWidth())
            }
        }
    }

    if (confirm) {
        AlertDialog(
            onDismissRequest = { if (!saving) confirm = false },
            title = { SoftDialogMotion(); Text("Close ${u.day.format(dayFormat)}?") },
            text = { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { Text("Counted ${rupees(counted)} against ${rupees(u.expected)} expected. After closing, no bills, cancellations or expenses can be added for this day."); error?.let { Text(it, color = Nutrice.Danger) } } },
            confirmButton = {
                // the button names the gap, so a missed bundle of notes is read before it is locked in
                Button(enabled = !saving, onClick = { vm.close(counted) }) {
                    Text(when {
                        saving -> "Closing…"
                        difference == 0L -> "Close day"
                        difference < 0 -> "Close ${rupees(-difference)} short"
                        else -> "Close ${rupees(difference)} over"
                    })
                }
            },
            dismissButton = { TextButton(enabled = !saving, onClick = { confirm = false }) { Text("Keep open") } },
        )
    }
    if (correcting) {
        var fixed by rememberSaveable { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { if (!saving) correcting = false },
            title = { SoftDialogMotion(); Text("Correct the count") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Counted ${rupees(closedCounted ?: 0)} against ${rupees(u.expected)} expected. Sales and expenses stay final.", fontSize = 14.sp)
                    NumberField(fixed, { fixed = it }, "Counted cash ₹", Modifier.fillMaxWidth(), enabled = !saving)
                    error?.let { Text(it, color = Nutrice.Danger) }
                }
            },
            confirmButton = { Button(enabled = !saving && fixed.toLongOrNull() != null, onClick = { vm.correctCount(fixed.toLong()) }) { Text(if (saving) "Saving…" else "Save count") } },
            dismissButton = { TextButton(enabled = !saving, onClick = { correcting = false }) { Text("Cancel") } },
        )
    }
}

private fun shareZ(context: Context, u: DayUi, counted: Long, difference: Long) {
    val row = u.row ?: return
    val text = buildString {
        val shop = (context.applicationContext as NutriceApp).settings.value?.get(SettingKey.SHOP_NAME)?.takeIf { it.isNotBlank() } ?: "Nutrice Panagudi"
        appendLine("$shop · ${if (row.isClosed) "Closed day summary" else "Today's sales"}")
        appendLine(u.day.format(dayFormat))
        appendLine("Bills: ${u.bills}" + if (u.cancelled > 0) " (${u.cancelled} cancelled, ${rupees(u.cancelledAmount)})" else "")
        appendLine("Cash sales: ${rupees(u.cash)}")
        appendLine("GPay sales: ${rupees(u.gpay)}")
        appendLine("Total: ${rupees(u.total)}")
        appendLine("Opening cash: ${rupees(row.openingCash)}")
        if (u.cashExpenses != 0L) appendLine("Cash expenses: ${rupees(u.cashExpenses)}")
        appendLine("Expected cash: ${rupees(u.expected)}")
        appendLine("Counted cash: ${rupees(counted)}")
        appendLine("Difference: ${rupees(difference)}")
        if (u.items.isNotEmpty()) appendLine("Top: " + u.items.take(5).joinToString { "${it.name} ${it.pcs}" })
        row.closedBy?.let { append("Closed by $it") }
    }
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(Intent.createChooser(send, "Share report"))
}

