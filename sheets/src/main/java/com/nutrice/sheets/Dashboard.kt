package com.nutrice.sheets

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nutrice.sheetdata.Figures
import com.nutrice.sheetdata.Tab
import java.math.BigDecimal
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val monthFormat = DateTimeFormatter.ofPattern("MMMM uuuu", Locale.ENGLISH)
private val dayFormat = DateTimeFormatter.ofPattern("EEE, d MMM uuuu", Locale.ENGLISH)
private val currency = Locale.forLanguageTag("en-IN")
private fun money(paise: Long) = NumberFormat.getCurrencyInstance(currency).format(BigDecimal.valueOf(paise, 2))

@Composable
internal fun Dashboard(archive: Archive, imported: LocalDate?) {
    var selectedMonth by remember(imported) { mutableStateOf(imported?.let(YearMonth::from)) }
    var selectedDay by remember(imported) { mutableStateOf(imported) }
    var tab by remember(selectedDay) { mutableStateOf(Tab.SALES) }
    var monthMenu by remember { mutableStateOf(false) }
    BackHandler(enabled = selectedDay != null) { selectedDay = null }
    val months by loadArchive(archive) { archive.months() }
    val month = selectedMonth ?: months?.getOrNull()?.firstOrNull()
    val days by loadArchive(month) { month?.let(archive::days).orEmpty() }
    val detail by loadArchive(selectedDay) { selectedDay?.let(archive::day) }
    val day = selectedDay?.let { date -> detail?.getOrNull()?.takeIf { it.date == date } }

    Column {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Nutrice Sheets", modifier = Modifier.weight(1f).padding(top = 8.dp), style = MaterialTheme.typography.headlineSmall)
        }
        when {
            months?.isFailure == true || days?.isFailure == true || detail?.isFailure == true -> Text("Couldn’t load saved reports. Reopen Nutrice Sheets to try again.", Modifier.padding(16.dp))
            months == null -> Text("Loading saved reports…", Modifier.padding(16.dp))
            month == null -> Text("No saved reports. Send a statement from Nutrice POS to get started.", Modifier.padding(16.dp))
            else -> {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        TextButton(onClick = { monthMenu = true }) { Text(month.format(monthFormat) + " ▾") }
                        DropdownMenu(expanded = monthMenu, onDismissRequest = { monthMenu = false }) {
                            months?.getOrNull().orEmpty().forEach { option ->
                                DropdownMenuItem(text = { Text(option.format(monthFormat)) }, onClick = {
                                    selectedMonth = option
                                    selectedDay = null
                                    monthMenu = false
                                })
                            }
                        }
                    }
                    if (selectedDay != null) TextButton(onClick = { selectedDay = null }) { Text("All days") }
                }
                if (selectedDay == null) {
                    val rows = days?.getOrNull().orEmpty().filter { YearMonth.from(it.date) == month }
                    LazyColumn {
                        item {
                            Summary(rows.fold(Figures.Zero) { total, row -> total + row.figures }, "${rows.size} of ${month.lengthOfMonth()} days imported")
                            Text("Saved days", Modifier.padding(start = 16.dp, top = 12.dp, bottom = 8.dp), style = MaterialTheme.typography.titleMedium)
                        }
                        items(rows, key = { it.date.toString() }) { row ->
                            Row(Modifier.fillMaxWidth().clickable { selectedDay = row.date }.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Column(Modifier.weight(1f)) {
                                    Text(row.date.format(dayFormat), fontWeight = FontWeight.SemiBold)
                                    Text("${row.figures.bills} paid bills", style = MaterialTheme.typography.bodySmall)
                                }
                                Text(money(row.figures.sales), fontWeight = FontWeight.SemiBold)
                            }
                            HorizontalDivider()
                        }
                    }
                } else if (day != null) {
                    val horizontal = rememberScrollState()
                    LazyColumn {
                        item {
                            Summary(day.figures, day.date.format(dayFormat))
                            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Tab.entries.forEach { option ->
                                    FilterChip(selected = tab == option, onClick = { tab = option }, label = { Text(option.label) })
                                }
                            }
                        }
                        item { TableRow(tab.headers, tab, horizontal, header = true) }
                        val rows = day.tables[tab].orEmpty()
                        if (rows.isEmpty()) item { Text("No ${tab.label.lowercase(Locale.ENGLISH)} entries for this day.", Modifier.padding(16.dp)) }
                        items(rows.size) { row ->
                            TableRow(rows[row].mapIndexed { column, value ->
                                when {
                                    value == null -> "—"
                                    column in tab.moneyColumns -> money(value as Long)
                                    else -> value.toString()
                                }
                            }, tab, horizontal, stripe = row % 2 != 0)
                        }
                    }
                } else Text(if (detail == null) "Loading day…" else "No report for this day.", Modifier.padding(16.dp))
            }
        }
    }
}

@Composable
private fun Summary(figures: Figures, label: String) {
    SurfaceSummary(label) {
        Text(money(figures.sales), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Total sales · ${figures.bills} paid bills", style = MaterialTheme.typography.bodyMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) { Metric("Cash", figures.cash); Metric("Expenses", figures.expenses) }
            Column(Modifier.weight(1f)) { Metric("GPay", figures.gpay); Metric("Net profit", figures.net) }
        }
    }
}

@Composable
private fun SurfaceSummary(label: String, content: @Composable () -> Unit) {
    Column(Modifier.padding(16.dp).fillMaxWidth().background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(20.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        content()
    }
}

@Composable
private fun Metric(label: String, paise: Long) {
    Text(label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 8.dp))
    Text(money(paise), fontWeight = FontWeight.SemiBold)
}

@Composable
private fun TableRow(cells: List<String>, tab: Tab, scroll: androidx.compose.foundation.ScrollState, header: Boolean = false, stripe: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    val fill = if (header) colors.secondaryContainer else if (stripe) colors.surfaceContainer else Color.Transparent
    Row(Modifier.fillMaxWidth().background(fill).horizontalScroll(scroll).padding(horizontal = 8.dp)) {
        cells.forEachIndexed { column, text ->
            val wide = tab.headers[column] in listOf("Items", "Flavour", "Cancel reason", "Note", "Profit before expenses")
            Text(text, Modifier.width(if (wide) 180.dp else 116.dp).padding(horizontal = 8.dp, vertical = 10.dp),
                style = MaterialTheme.typography.bodyMedium, fontWeight = if (header) FontWeight.SemiBold else FontWeight.Normal)
        }
    }
    HorizontalDivider()
}

@Composable
private fun <T> loadArchive(key: Any?, read: () -> T) = produceState<Result<T>?>(null, key) {
    value = null
    value = try {
        Result.success(withContext(Dispatchers.IO) { read() })
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failure: Exception) {
        Result.failure(failure)
    }
}
