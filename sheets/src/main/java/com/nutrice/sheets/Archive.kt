package com.nutrice.sheets

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.nutrice.sheetdata.Figures
import com.nutrice.sheetdata.SheetDay
import com.nutrice.sheetdata.SheetDayCodec
import com.nutrice.sheetdata.Transfer
import com.nutrice.sheetdata.encode
import org.json.JSONObject
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

internal data class SavedDay(val date: LocalDate, val figures: Figures)

internal class Archive(context: Context) : SQLiteOpenHelper(context, "statements.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE source (id TEXT NOT NULL)")
        db.execSQL("""CREATE TABLE day (date TEXT PRIMARY KEY NOT NULL, revision INTEGER NOT NULL,
            cash INTEGER NOT NULL, gpay INTEGER NOT NULL, bills INTEGER NOT NULL, expenses INTEGER NOT NULL,
            net INTEGER NOT NULL, report TEXT NOT NULL)""")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = error("Unsupported archive upgrade")

    private fun SQLiteDatabase.source(): UUID? = rawQuery("SELECT id FROM source LIMIT 1", null).use {
        if (it.moveToFirst()) UUID.fromString(it.getString(0)) else null
    }

    fun source() = readableDatabase.source()

    fun save(transfer: Transfer, replaceSource: UUID? = null) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val source = db.source()
            if (source != transfer.source) {
                check(source == null || source == replaceSource) { "Confirm the new POS installation first." }
                db.delete("day", null, null)
                db.delete("source", null, null)
                db.insertOrThrow("source", null, ContentValues().apply { put("id", transfer.source.toString()) })
            }
            for (day in transfer.days) {
                val date = day.date.toString()
                val current = db.rawQuery("SELECT revision FROM day WHERE date = ?", arrayOf(date)).use {
                    if (it.moveToFirst()) it.getLong(0) else 0
                }
                if (current >= transfer.revision) continue
                val values = ContentValues().apply {
                    put("date", date)
                    put("revision", transfer.revision)
                    put("cash", day.figures.cash)
                    put("gpay", day.figures.gpay)
                    put("bills", day.figures.bills)
                    put("expenses", day.figures.expenses)
                    put("net", day.figures.net)
                    put("report", day.encode().toString())
                }
                check(db.insertWithOnConflict("day", null, values, SQLiteDatabase.CONFLICT_REPLACE) != -1L)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun months(): List<YearMonth> = readableDatabase.rawQuery(
        "SELECT DISTINCT substr(date, 1, 7) AS month FROM day ORDER BY month DESC", null,
    ).use { cursor -> buildList { while (cursor.moveToNext()) add(YearMonth.parse(cursor.getString(0))) } }

    fun days(month: YearMonth): List<SavedDay> = readableDatabase.rawQuery(
        "SELECT date, cash, gpay, bills, expenses, net FROM day WHERE date BETWEEN ? AND ? ORDER BY date DESC",
        arrayOf(month.atDay(1).toString(), month.atEndOfMonth().toString()),
    ).use { cursor ->
        buildList {
            while (cursor.moveToNext()) add(SavedDay(LocalDate.parse(cursor.getString(0)),
                Figures(cursor.getLong(1), cursor.getLong(2), cursor.getLong(3), cursor.getLong(4), cursor.getLong(5))))
        }
    }

    fun day(date: LocalDate): SheetDay? = readableDatabase.rawQuery(
        "SELECT report FROM day WHERE date = ?", arrayOf(date.toString()),
    ).use { if (it.moveToFirst()) SheetDayCodec.decode(JSONObject(it.getString(0))) else null }
}
