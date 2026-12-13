package com.nutrice.pos.export

import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.content.FileProvider
import com.nutrice.pos.NutriceApp
import com.nutrice.sheetdata.Figures
import com.nutrice.sheetdata.SheetDay
import com.nutrice.sheetdata.Tab
import com.nutrice.sheetdata.Transfer
import com.nutrice.sheetdata.TransferContract as Contract
import java.io.File
import java.math.BigDecimal
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private val exportLock = Mutex()

internal suspend fun stageForSheets(app: NutriceApp, from: LocalDate, to: LocalDate): Pair<Intent, File> = exportLock.withLock {
    check(ChronoUnit.DAYS.between(from, to) in 0 until Contract.MAX_DAYS) { "Choose up to one year for Nutrice Sheets." }
    val packages = app.packageManager
    val intent = Intent(Contract.ACTION).setClassName(Contract.SHEETS, Contract.IMPORT)
    try {
        packages.getActivityInfo(checkNotNull(intent.component), 0)
    } catch (_: PackageManager.NameNotFoundException) {
        error("Install or update Nutrice Sheets to open this statement.")
    }
    check(packages.checkSignatures(app.packageName, Contract.SHEETS) == PackageManager.SIGNATURE_MATCH) {
        "Install Nutrice POS and Sheets from the same APK build."
    }
    val preferences = app.getSharedPreferences("sheet-export", 0)
    val source = preferences.getString("source", null)?.let(UUID::fromString) ?: UUID.randomUUID()
    val revision = Math.addExact(preferences.getLong("revision", 0), 1)
    val report = statement(app.db, from, to)
    val bytes = Transfer(source, revision, report.sheetDays()).encode()
    check(preferences.edit().putString("source", source.toString()).putLong("revision", revision).commit()) {
        "Couldn’t save the export state."
    }
    val folder = File(app.cacheDir, Contract.TRANSFER_DIR).apply { mkdirs() }
    folder.listFiles()?.filter { System.currentTimeMillis() - it.lastModified() > 24 * 60 * 60 * 1000L }?.forEach { it.delete() }
    val file = File.createTempFile("statement-", ".json", folder)
    try {
        file.writeBytes(bytes)
        val uri = FileProvider.getUriForFile(app, "${app.packageName}.files", file)
        intent.setDataAndType(uri, Contract.MIME).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) to file
    } catch (failure: Exception) {
        file.delete()
        throw failure
    }
}

private fun List<Any?>.inPaise(tab: Tab): List<Any?> = mapIndexed { index, value ->
    if (value == null || index !in tab.moneyColumns) value
    else BigDecimal(value.toString()).movePointRight(2).longValueExact()
}

internal fun Statement.sheetDays(): List<SheetDay> {
    val bills = sheets[1].rows.drop(1).groupBy { it[1] }
    val expenses = sheets[3].rows.drop(1).groupBy { it[0] }
    val lines = sheets[4].rows.drop(1).groupBy { it[1] }
    val drawersByDay = drawers.associateBy(DrawerStatement::day)
    return report.days.map { day ->
        val date = day.day.toString()
        val expenseRows = expenses[date].orEmpty().map { it.inPaise(Tab.EXPENSES) }
        val expenseTotal = expenseRows.sumOf { it[4] as Long }
        val lineRows = lines[date].orEmpty().map { it.inPaise(Tab.LINES) }
        val itemRows = lineRows.filter { it[9] == "Paid" }.groupBy { it[3] }.map { (name, rows) ->
            listOf(name, rows.sumOf { (it[4] as Number).toLong() }, rows.sumOf { it[7] as Long }, rows.sumOf { it[8] as Long })
        }.sortedByDescending { it[1] as Long }
        val drawer = drawersByDay[date]
        val drawerRow = drawer?.let {
            listOf(if (it.counted == null) "Open" else "Closed", it.opening, it.expected, it.counted, it.difference).inPaise(Tab.DRAWER)
        }
        SheetDay(
            day.day,
            Figures((day.sales?.cash ?: 0) * 100, (day.sales?.gpay ?: 0) * 100,
                day.sales?.bills?.toLong() ?: 0, expenseTotal, day.profitPaise - expenseTotal),
            mapOf(
                Tab.SALES to listOf(listOf(day.marginPaise, day.rentPaise, day.ebPaise, day.profitPaise)),
                Tab.DRAWER to listOfNotNull(drawerRow),
                Tab.BILLS to bills[date].orEmpty().map { it.inPaise(Tab.BILLS) },
                Tab.ITEMS to itemRows,
                Tab.EXPENSES to expenseRows,
                Tab.LINES to lineRows,
            ),
        )
    }
}
