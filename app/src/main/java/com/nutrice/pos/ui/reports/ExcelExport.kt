package com.nutrice.pos.ui.reports

import android.content.ActivityNotFoundException
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nutrice.pos.NutriceApp
import com.nutrice.pos.data.SettingKey
import com.nutrice.pos.export.ReportWorkbook
import com.nutrice.pos.export.Statement
import com.nutrice.pos.export.statement
import com.nutrice.pos.export.stageForSheets
import com.nutrice.sheetdata.TransferContract
import com.nutrice.pos.domain.rupees
import com.nutrice.pos.domain.rupeesPaise
import com.nutrice.pos.ui.DatePickText
import com.nutrice.pos.ui.ActionLabel
import com.nutrice.pos.ui.theme.Nutrice
import java.time.LocalDate
import java.io.File
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val XLSX_MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
private val statementDateFormat = DateTimeFormatter.ofPattern("d MMM uuuu", Locale.ENGLISH)

@Composable
internal fun rememberExcelExport(month: YearMonth, snackbar: SnackbarHostState): () -> Unit {
    val context = LocalContext.current
    val app = context.applicationContext as NutriceApp
    val scope = rememberCoroutineScope()
    var open by rememberSaveable { mutableStateOf(false) }
    var fromText by rememberSaveable { mutableStateOf(LocalDate.now().withDayOfMonth(1).toString()) }
    var toText by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var requested by rememberSaveable { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var preparingSheets by remember { mutableStateOf(false) }
    var stagedName by rememberSaveable { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val from = LocalDate.parse(fromText)
    val to = LocalDate.parse(toText)
    val today = LocalDate.now()
    val valid = from <= to && to <= today
    var preview by remember(from, to, open) { mutableStateOf<Statement?>(null) }
    var downloadSnapshot by remember { mutableStateOf<Statement?>(null) }
    val sheets = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        stagedName?.let { File(File(app.cacheDir, TransferContract.TRANSFER_DIR), it).delete() }
        stagedName = null
        if (result.resultCode == Activity.RESULT_OK) {
            open = false
        } else {
            error = result.data?.getStringExtra(TransferContract.ERROR) ?: "Statement wasn’t imported. You can try again."
        }
    }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(XLSX_MIME)) { uri ->
        val range = requested?.split('/') ?: return@rememberLauncherForActivityResult
        requested = null
        val snapshot = downloadSnapshot
        downloadSnapshot = null
        if (uri == null) return@rememberLauncherForActivityResult
        val first = LocalDate.parse(range[0])
        val last = LocalDate.parse(range[1])
        saving = true
        scope.launch {
            val message = try {
                withContext(Dispatchers.IO) {
                    val report = snapshot ?: statement(app.db, first, last)
                    val shop = app.settings.value?.get(SettingKey.SHOP_NAME)?.takeIf { it.isNotBlank() } ?: "Nutrice Panagudi"
                    val exportedAt = ZonedDateTime.now(ZoneId.of("Asia/Kolkata"))
                    context.assets.open(ReportWorkbook.TEMPLATE).use { template ->
                        checkNotNull(context.contentResolver.openOutputStream(uri, "wt")).use { output ->
                            ReportWorkbook.write(output, template, report.sheets, first, last, exportedAt, shop, report.drawers)
                        }
                    }
                }
                "Excel file saved"
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                "Export failed: ${failure.message}"
            } finally {
                saving = false
            }
            if (message == "Excel file saved") {
                open = false
                snackbar.showSnackbar(message)
            } else error = message
        }
    }
    fun pick(first: LocalDate, last: LocalDate) {
        error = null
        fromText = first.toString()
        toText = last.toString()
    }

    fun download() {
        error = null
        requested = "$from/$to"
        downloadSnapshot = preview
        try {
            export.launch("nutrice-statement-${from}_to_${to}.xlsx")
        } catch (_: ActivityNotFoundException) {
            requested = null
            downloadSnapshot = null
            error = "No file picker is available to save the Excel file."
        }
    }

    fun openInSheets() {
        error = null
        preparingSheets = true
        scope.launch {
            var staged: File? = null
            try {
                val intent = withContext(Dispatchers.IO) {
                    val (handoff, file) = stageForSheets(app, from, to)
                    staged = file
                    handoff
                }
                stagedName = checkNotNull(staged).name
                sheets.launch(intent)
            } catch (cancelled: CancellationException) {
                staged?.delete()
                throw cancelled
            } catch (failure: Exception) {
                staged?.delete()
                stagedName = null
                error = failure.message ?: "Couldn’t open Nutrice Sheets."
            } finally {
                preparingSheets = false
            }
        }
    }

    if (open) {
        val busy = loading || saving || requested != null || preparingSheets || stagedName != null
        AlertDialog(
            onDismissRequest = { if (!busy) open = false },
            title = { Text("Statement") },
            text = {
                Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                    val priorMonth = YearMonth.from(today).minusMonths(1)
                    val presets = listOf(
                        "Today" to (today to today),
                        "Yesterday" to today.minusDays(1).let { it to it },
                        "Last 7 days" to (today.minusDays(6) to today),
                        "Last 30 days" to (today.minusDays(29) to today),
                        "This month" to (today.withDayOfMonth(1) to today),
                        "Last month" to (priorMonth.atDay(1) to priorMonth.atEndOfMonth()),
                    )
                    var presetsOpen by rememberSaveable { mutableStateOf(false) }
                    Box {
                        TextButton(onClick = { presetsOpen = true }, enabled = !busy) { Text("Quick date ranges") }
                        DropdownMenu(expanded = presetsOpen, onDismissRequest = { presetsOpen = false }) {
                            presets.forEach { (label, dates) ->
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    onClick = {
                                        pick(dates.first, dates.second)
                                        presetsOpen = false
                                    },
                                )
                            }
                        }
                    }
                    DatePickText(from, "From ${from.format(statementDateFormat)}", { pick(it, to) }, color = Nutrice.Plum, enabled = !busy)
                    DatePickText(to, "To ${to.format(statementDateFormat)}", { pick(from, it) }, color = Nutrice.Plum, enabled = !busy)
                    if (!valid) Text("Choose dates in order, up to today.")
                    error?.let { Text(it) }
                    TextButton(onClick = ::download, enabled = valid && !busy) {
                        ActionLabel(if (saving) "Saving Excel…" else "Download Excel", saving)
                    }
                    preview?.let { data ->
                        val report = data.report
                        if (!data.hasTransactions) Text("No transactions in this period.")
                        Text("Sales ${rupees(report.sales)}")
                        Text("Cash ${rupees(report.cash)}  ·  GPay ${rupees(report.gpay)}")
                        Text("Paid bills ${data.paidBills}")
                        Text("Expenses ${rupees(report.expenses)}")
                        Text("Net profit ${rupeesPaise(report.netPaise)}")
                        data.drawers.forEach { drawer ->
                            val counted = drawer.counted
                            Text("${LocalDate.parse(drawer.day).format(statementDateFormat)} · ${if (counted == null) "Day still open" else "Day closed"}")
                            Text("Opening ${rupees(drawer.opening)}  ·  Expected ${rupees(drawer.expected)}")
                            if (counted != null) Text("Counted ${rupees(counted)}  ·  Difference ${rupees(checkNotNull(drawer.difference))}")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = ::openInSheets, enabled = valid && !busy) {
                    ActionLabel(if (preparingSheets) "Preparing Sheets…" else "Open in Nutrice Sheets", preparingSheets)
                }
            },
            dismissButton = {
                TextButton(enabled = valid && !busy, onClick = {
                    error = null
                    loading = true
                    scope.launch {
                        try {
                            preview = statement(app.db, from, to)
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            error = "Couldn’t load the statement."
                        } finally {
                            loading = false
                        }
                    }
                }) { ActionLabel(if (loading) "Loading statement…" else "View Statement", loading) }
            },
        )
    }
    return {
        if (!saving) {
            pick(month.atDay(1), minOf(month.atEndOfMonth(), today))
            open = true
        }
    }
}
