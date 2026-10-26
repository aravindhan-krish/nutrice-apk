package com.nutrice.pos.ui.reports

import com.nutrice.pos.ui.theme.LocalReduceMotion
import kotlinx.coroutines.delay
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.SideEffect
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Animatable
import com.nutrice.pos.domain.profitByRate
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nutrice.pos.NutriceApp
import com.nutrice.pos.data.ItemSalesRow
import com.nutrice.pos.data.SettingKey
import com.nutrice.pos.domain.DayReport
import com.nutrice.pos.domain.DaySales
import com.nutrice.pos.domain.MonthReport
import com.nutrice.pos.domain.ReportCalculator
import com.nutrice.pos.domain.rupees
import com.nutrice.pos.domain.rupeesPaise
import com.nutrice.pos.export.Xlsx
import com.nutrice.pos.export.monthSheets
import com.nutrice.pos.ui.DatePickText
import com.nutrice.pos.ui.ScreenFrame
import com.nutrice.pos.ui.StatCard
import com.nutrice.pos.ui.dayclose.toCosts
import com.nutrice.pos.ui.theme.Nutrice
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ReportsUi(val report: MonthReport, val top: List<ItemSalesRow>)

@OptIn(ExperimentalCoroutinesApi::class)
class ReportsViewModel(app: NutriceApp) : ViewModel() {
    private val _month = MutableStateFlow(YearMonth.now())
    val month = _month.asStateFlow()

    private fun <T> perMonth(f: (String) -> Flow<T>): Flow<T> = _month.flatMapLatest { f(it.toString()) }

    val ui: StateFlow<ReportsUi?> = combine(
        perMonth(app.days::observeSales),
        perMonth(app.expenses::observeMonth),
        app.db.settingsDao().observeFixedCosts(),
        app.settings,
        perMonth(app.days::observeItemSales),
    ) { sales, expenses, costs, settings, top ->
        val report = ReportCalculator.month(
            _month.value, LocalDate.now(),
            sales.map { DaySales(LocalDate.parse(it.day), it.cash, it.gpay, it.bills, it.margin) },
            costs.toCosts(), expenses.sumOf { it.amount },
        )
        ReportsUi(report, top)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun shiftMonth(by: Long) = _month.update { it.plusMonths(by) }
    fun setMonth(day: LocalDate) { _month.value = YearMonth.from(day) }
}

private val monthFormat = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
private val rowDayFormat = DateTimeFormatter.ofPattern("EEE d", Locale.ENGLISH)
private fun DayReport.isWeekend() = day.dayOfWeek == DayOfWeek.SATURDAY || day.dayOfWeek == DayOfWeek.SUNDAY

@Composable
fun ReportsScreen(modifier: Modifier = Modifier) {
    val app = LocalContext.current.applicationContext as NutriceApp
    val vm: ReportsViewModel = viewModel { ReportsViewModel(app) }
    val month by vm.month.collectAsStateWithLifecycle()
    val ui by vm.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(XLSX_MIME)) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val sheets = monthSheets(app.db, month)
                    context.contentResolver.openOutputStream(uri)!!.use { Xlsx.write(it, sheets) }
                }
            }
            snackbar.showSnackbar(result.fold({ "Excel file saved" }, { "Export failed: ${it.message}" }))
        }
    }

    Box(modifier.fillMaxSize()) {
        ScreenFrame("Reports", actions = {
            TextButton(onClick = { vm.shiftMonth(-1) }) { Text("‹", color = Color.White, fontSize = 22.sp) }
            DatePickText(month.atDay(1), month.format(monthFormat), vm::setMonth)
            TextButton(onClick = { vm.shiftMonth(1) }, enabled = month < YearMonth.now()) {
                Text("›", color = if (month < YearMonth.now()) Color.White else Color.White.copy(alpha = 0.4f), fontSize = 22.sp)
            }
        }) {
            val u = ui ?: return@ScreenFrame
            val r = u.report
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val wide = maxWidth >= 840.dp
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Kpis(r, wide)
                    Button(
                        onClick = { export.launch("nutrice-$month.xlsx") },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Nutrice.Mango, contentColor = Nutrice.Plum),
                    ) { Text("Export ${month.format(monthFormat)} to Excel", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
                    DailyChart(r)
                    if (wide) {
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            DayTable(r, Modifier.weight(1.6f))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) { Lists(u) }
                        }
                    } else {
                        DayTable(r, Modifier.fillMaxWidth())
                        Lists(u)
                    }
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(24.dp))
    }
}

private const val XLSX_MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

@Composable
private fun Kpis(r: MonthReport, wide: Boolean) {
    val avg = if (r.openDays == 0) 0 else r.sales / r.openDays
    val cards: List<@Composable (Modifier) -> Unit> = listOf(
        { m -> StatCard("Sales", rupees(r.sales), m, dark = true, note = "${r.openDays} ${if (r.openDays == 1) "day" else "days"} with sales") },
        { m -> StatCard("Average per day", rupees(avg), m) },
        { m -> StatCard("Margin", rupeesPaise(r.marginPaise), m, note = "selling − buying price") },
        { m -> StatCard("Rent + EB so far", rupeesPaise(r.rentPaise + r.ebPaise), m) },
        { m -> StatCard("Expenses", rupees(r.expenses), m) },
        { m -> StatCard("Net profit", rupeesPaise(r.netPaise), m, note = "margin − rent − EB − expenses") },
    )
    if (wide) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { cards.forEach { it(Modifier.weight(1f)) } }
    } else {
        cards.chunked(2).forEach { pair -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { pair.forEach { it(Modifier.weight(1f)) } } }
    }
}

@Composable
private fun Card(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = RoundedCornerShape(24.dp), color = Color.White, border = BorderStroke(1.5.dp, Nutrice.Lilac), modifier = modifier) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

@Composable
private fun DailyChart(r: MonthReport) {
    val withSales = r.days.filter { it.sales != null }
    val max = (withSales.maxOfOrNull { it.sales!!.total } ?: 0).coerceAtLeast(1)
    val wkend = withSales.filter { it.isWeekend() }
    val wkday = withSales.filterNot { it.isWeekend() }
    val avg = { xs: List<DayReport> -> if (xs.isEmpty()) 0L else xs.sumOf { it.sales!!.total } / xs.size }
    Card {
        Text(
            if (wkend.isNotEmpty() && wkday.isNotEmpty() && avg(wkday) > 0) "Weekends sell %.1f× a weekday".format(avg(wkend).toDouble() / avg(wkday)) else "Daily sales",
            fontSize = 19.sp, fontWeight = FontWeight.ExtraBold,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Legend(Nutrice.Mango, "Sat, Sun · avg ${rupees(avg(wkend))}")
            Legend(Nutrice.Purple, "Weekdays · avg ${rupees(avg(wkday))}")
        }
        if (withSales.isEmpty()) {
            Text("No sales this month yet", color = Nutrice.Muted)
        } else {
            val scroll = rememberScrollState()
            // open on the latest days; the 1st of the month is a scroll away
            LaunchedEffect(scroll.maxValue) { scroll.scrollTo(scroll.maxValue) }
            Row(
                Modifier.fillMaxWidth().height(180.dp).horizontalScroll(scroll),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                r.days.forEach { d ->
                    val total = d.sales?.total ?: 0
                    Column(
                        Modifier.width(26.dp).fillMaxHeight().semantics { contentDescription = "${d.day.dayOfMonth}: ${rupees(total)}" },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                    ) {
                        Box(
                            Modifier.width(22.dp).fillMaxHeight(0.85f * total / max + 0.005f)
                                .background(if (d.isWeekend()) Nutrice.Mango else Nutrice.Purple, RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)),
                        )
                        Text("${d.day.dayOfMonth}", fontSize = 11.sp, color = Nutrice.Muted)
                    }
                }
            }
        }
    }
}

@Composable
private fun Legend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.width(10.dp).height(10.dp).background(color, RoundedCornerShape(3.dp)))
        Text(label, fontSize = 13.sp, color = Nutrice.Muted)
    }
}

@Composable
private fun DayTable(r: MonthReport, modifier: Modifier) {
    val cols = listOf("Day" to 64.dp, "Cash" to 72.dp, "GPay" to 72.dp, "Total" to 80.dp, "Margin" to 88.dp, "Rent+EB" to 88.dp, "Profit" to 96.dp)
    Card(modifier) {
        Text("Day by day", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
        Column(Modifier.horizontalScroll(rememberScrollState())) {
            Row { cols.forEachIndexed { i, (h, w) -> Text(h, Modifier.width(w), fontSize = 12.sp, color = Nutrice.Muted, textAlign = if (i == 0) TextAlign.Start else TextAlign.End) } }
            HorizontalDivider(color = Nutrice.Lilac)
            r.days.asReversed().forEach { d ->
                val s = d.sales
                val cells = listOf(
                    d.day.format(rowDayFormat), s?.let { rupees(it.cash) } ?: "—", s?.let { rupees(it.gpay) } ?: "—", s?.let { rupees(it.total) } ?: "—",
                    rupeesPaise(d.marginPaise), rupeesPaise(d.rentPaise + d.ebPaise), rupeesPaise(d.profitPaise),
                )
                Row(Modifier.padding(vertical = 6.dp)) {
                    cells.forEachIndexed { i, c ->
                        Text(
                            c, Modifier.width(cols[i].second), fontSize = 13.sp,
                            fontWeight = if (i == 0 || i == 6) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (i == 6 && d.profitPaise < 0) Nutrice.Danger else Nutrice.Ink,
                            textAlign = if (i == 0) TextAlign.Start else TextAlign.End,
                        )
                    }
                }
            }
            HorizontalDivider(color = Nutrice.Lilac)
            Row(Modifier.padding(vertical = 6.dp)) {
                listOf("Total", rupees(r.cash), rupees(r.gpay), rupees(r.sales), rupeesPaise(r.marginPaise), rupeesPaise(r.rentPaise + r.ebPaise), rupeesPaise(r.profitPaise))
                    .forEachIndexed { i, c -> Text(c, Modifier.width(cols[i].second), fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = if (i == 0) TextAlign.Start else TextAlign.End) }
            }
        }
    }
}

@Composable
private fun Lists(u: ReportsUi) {
    Card {
        Text("Top flavours", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
        if (u.top.isEmpty()) Text("No sales yet", color = Nutrice.Muted)
        u.top.take(10).forEach { RowLine("${it.name} × ${it.pcs}", "${rupees(it.amount)} · ${rupeesPaise(it.margin)} profit") }
    }
    ProfitTable()
}

// the rows animate in once per app run; after that the table is just there
private var profitTablePlayed = false

/** The owner's buying-price sheet that every margin above is worked out from. */
@Composable
private fun ProfitTable() {
    val cols = listOf("S. No." to 0.7f, "Rate of ice" to 1f, "Buying price" to 1.1f, "Percentage" to 1f, "Profit" to 0.9f)
    Card {
        Text("Profit by rate", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
        Row {
            cols.forEachIndexed { i, (h, w) ->
                Text(h, Modifier.weight(w), fontSize = 12.sp, color = Nutrice.Muted, textAlign = if (i == 0) TextAlign.Start else TextAlign.End)
            }
        }
        HorizontalDivider(color = Nutrice.Lilac)
        val reduce = LocalReduceMotion.current
        profitByRate.forEachIndexed { n, c ->
            val shown = remember { Animatable(if (profitTablePlayed || reduce) 1f else 0f) }
            LaunchedEffect(Unit) {
                if (shown.value < 1f) { delay(n * 100L); shown.animateTo(1f, tween(300, easing = FastOutSlowInEasing)) }
            }
            val cells = listOf("${n + 1}", rupees(c.price), rupeesPaise(c.costPaise), "${c.costPaise / c.price}%", rupeesPaise(c.price * 100 - c.costPaise))
            Row(Modifier.graphicsLayer { alpha = shown.value; translationY = (1 - shown.value) * 12.dp.toPx() }.padding(vertical = 6.dp)) {
                cells.forEachIndexed { i, v ->
                    Text(
                        v, Modifier.weight(cols[i].second), fontSize = 14.sp, textAlign = if (i == 0) TextAlign.Start else TextAlign.End,
                        fontWeight = if (i == 4) FontWeight.Bold else FontWeight.Normal, color = if (i == 4) Nutrice.Purple else Nutrice.Ink,
                    )
                }
            }
        }
        SideEffect { profitTablePlayed = true }
        Text("Percentage is the buying price as a share of the rate. Kulfi sells at ₹40 and uses the ₹40 row.", fontSize = 12.sp, color = Nutrice.Muted)
    }
}

@Composable
private fun RowLine(label: String, value: String, bold: Boolean = false) {
    Row {
        Text(label, Modifier.weight(1f), fontSize = 14.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)
        Text(value, fontSize = 14.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold)
    }
}
