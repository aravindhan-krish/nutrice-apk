package com.nutrice.pos.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nutrice.pos.NutriceApp
import com.nutrice.pos.data.SettingKey
import com.nutrice.pos.domain.Dashboard
import com.nutrice.pos.domain.DaySales
import com.nutrice.pos.domain.ReportCalculator
import com.nutrice.pos.domain.costPaiseOf
import com.nutrice.pos.domain.marginCostPaise
import com.nutrice.pos.domain.rupees
import com.nutrice.pos.domain.rupeesPaise
import com.nutrice.pos.ui.StatCard
import com.nutrice.pos.ui.dayclose.toCosts
import com.nutrice.pos.ui.theme.Nutrice
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class ProfileViewModel(app: NutriceApp) : ViewModel() {
    // shortcut: loads every day and expense ever recorded; fine for one shop's few hundred days, query a date range if it slows
    val ui: StateFlow<Dashboard?> = combine(
        app.days.observeSales(""),
        app.expenses.observeMonth(""),
        app.db.settingsDao().observeFixedCosts(),
    ) { sales, expenses, costs ->
        ReportCalculator.dashboard(
            LocalDate.now(),
            sales.map { DaySales(LocalDate.parse(it.day), it.cash, it.gpay, it.bills, it.margin) },
            costs.toCosts(),
            expenses.groupBy { YearMonth.from(LocalDate.parse(it.day)) }.mapValues { (_, xs) -> xs.sumOf { it.amount } },
        )
    }.stateIn(viewModelScope, SharingStarted.Lazily, null)

    /** Pieces in the freezer and what they cost at buying price, in paise. */
    val stock: StateFlow<Pair<Int, Long>> = combine(app.stock.observeRows(), app.settings) { rows, settings ->
        val left = rows.filter { it.stock > 0 }
        left.sumOf { it.stock } to left.sumOf { row ->
            val item = row.item
            val cost = marginCostPaise(item.price, settings?.get(SettingKey.itemMargin(item.id)))
                ?: marginCostPaise(item.price, settings?.get(SettingKey.menuMargin(item.type, item.price)))
                ?: costPaiseOf(item.category)
            row.stock * cost
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, 0 to 0L)
}

private val weekDayFormat = DateTimeFormatter.ofPattern("EEE d", Locale.ENGLISH)
private val monthFormat = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH)

/** Owner dashboard: today's profit, this week day by day, and month by month. Shown at the top of My Nutrice. */
@Composable
fun ProfileOverview(wide: Boolean) {
    val app = LocalContext.current.applicationContext as NutriceApp
    val vm: ProfileViewModel = viewModel { ProfileViewModel(app) }
    val d = vm.ui.collectAsStateWithLifecycle().value ?: return
    val (pcs, stockPaise) = vm.stock.collectAsStateWithLifecycle().value
    Today(d)
    StatCard("Stock in the freezer", rupeesPaise(stockPaise), Modifier.fillMaxWidth(), note = "$pcs ${if (pcs == 1) "piece" else "pieces"} at buying price")
    if (wide) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Week(d, Modifier.weight(1f))
            Months(d, Modifier.weight(1f))
        }
    } else {
        Week(d, Modifier.fillMaxWidth())
        Months(d, Modifier.fillMaxWidth())
    }
    Text("Item margin is sales minus buying cost. Daily and weekly profit deduct rent and electricity, before other expenses. Monthly net profit also deducts other expenses.", fontSize = 12.sp, color = Nutrice.Muted)
}

@Composable
private fun Today(d: Dashboard) {
    val t = d.today
    val bills = t.sales?.bills ?: 0
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        StatCard("Sales today", rupees(t.sales?.total ?: 0), Modifier.weight(1f), dark = true, note = "$bills ${if (bills == 1) "bill" else "bills"}")
        StatCard("Profit before other expenses", rupeesPaise(t.profitPaise), Modifier.weight(1f), note = "today; after rent + electricity")
    }
}

@Composable
private fun Week(d: Dashboard, modifier: Modifier) {
    val max = (d.week.maxOfOrNull { it.sales?.total ?: 0 } ?: 0).coerceAtLeast(1)
    Card(modifier) {
        Text("This week", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
        Header("Day", "Before other expenses")
        d.week.asReversed().forEach { r ->
            val sales = r.sales?.total ?: 0
            BarRow(r.day.format(weekDayFormat), sales.toFloat() / max, rupees(sales), r.profitPaise, highlight = r == d.today)
        }
        HorizontalDivider(color = Nutrice.Lilac)
        TotalRow(rupees(d.week.sumOf { it.sales?.total ?: 0 }), d.week.sumOf { it.profitPaise })
    }
}

@Composable
private fun Months(d: Dashboard, modifier: Modifier) {
    // months before the shop's first sale are all zeros; the current month always shows
    val months = d.months.dropWhile { it.sales == 0L && it != d.months.last() }
    val max = (months.maxOfOrNull { it.sales } ?: 0).coerceAtLeast(1)
    Card(modifier) {
        Text("Monthly", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
        Header("Month", "Net profit")
        months.asReversed().forEach { m ->
            BarRow(m.month.format(monthFormat), m.sales.toFloat() / max, rupees(m.sales), m.netPaise, highlight = m == d.months.last())
        }
        Text("This month runs up to today.", fontSize = 12.sp, color = Nutrice.Muted)
    }
}

@Composable
private fun Card(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = RoundedCornerShape(24.dp), color = Nutrice.Surface, border = BorderStroke(1.5.dp, Nutrice.Lilac), modifier = modifier) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

@Composable
private fun Header(first: String, profitLabel: String) {
    Row {
        Text(first, Modifier.width(72.dp), fontSize = 12.sp, color = Nutrice.Muted)
        Box(Modifier.weight(1f))
        Text("Sales", Modifier.width(72.dp), fontSize = 12.sp, color = Nutrice.Muted, textAlign = TextAlign.End)
        Text(profitLabel, Modifier.width(88.dp), fontSize = 12.sp, color = Nutrice.Muted, textAlign = TextAlign.End)
    }
}

@Composable
private fun BarRow(label: String, fraction: Float, sales: String, profitPaise: Long, highlight: Boolean) {
    val weight = if (highlight) FontWeight.Bold else FontWeight.Normal
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.width(72.dp), fontSize = 14.sp, fontWeight = if (highlight) FontWeight.Bold else FontWeight.SemiBold)
        // the bar repeats the sales number beside it, so screen readers skip it
        Box(Modifier.weight(1f).height(10.dp).background(Nutrice.Lilac, RoundedCornerShape(50)).clearAndSetSemantics {}) {
            if (fraction > 0f) Box(Modifier.fillMaxWidth(fraction).height(10.dp).background(if (highlight) Nutrice.Mango else Nutrice.Purple, RoundedCornerShape(50)))
        }
        Text(sales, Modifier.width(72.dp), fontSize = 14.sp, fontWeight = weight, textAlign = TextAlign.End)
        Text(rupeesPaise(profitPaise), Modifier.width(88.dp), fontSize = 14.sp, fontWeight = weight, color = if (profitPaise < 0) Nutrice.Danger else Nutrice.Ink, textAlign = TextAlign.End)
    }
}

@Composable
private fun TotalRow(sales: String, profitPaise: Long) {
    Row {
        Text("Week total", Modifier.weight(1f), fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Text(sales, Modifier.width(72.dp), fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
        Text(rupeesPaise(profitPaise), Modifier.width(88.dp), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = if (profitPaise < 0) Nutrice.Danger else Nutrice.Ink, textAlign = TextAlign.End)
    }
}


