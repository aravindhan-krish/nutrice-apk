package com.nutrice.sheetdata

import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID

object TransferContract {
    const val POS = "com.nutrice.pos"
    const val SHEETS = "com.nutrice.sheets"
    const val IMPORT = "$SHEETS.ImportActivity"
    const val ACTION = "$SHEETS.IMPORT_STATEMENT"
    const val MIME = "application/vnd.nutrice.statement+json"
    const val TRANSFER_DIR = "sheet-transfers"
    const val ERROR = "$SHEETS.ERROR"
    const val MAX_BYTES = 8 * 1024 * 1024
    // shortcut: one day fits in a SQLite cursor row. Split large days into detail rows if shop volume exceeds this.
    const val MAX_DAY_CHARS = 400_000
    const val MAX_DAYS = 366L
}

data class Figures(val cash: Long, val gpay: Long, val bills: Long, val expenses: Long, val net: Long) {
    val sales get() = cash + gpay

    operator fun plus(other: Figures) = Figures(
        cash + other.cash, gpay + other.gpay, bills + other.bills, expenses + other.expenses, net + other.net,
    )

    companion object { val Zero = Figures(0, 0, 0, 0, 0) }
}

enum class Tab(val label: String, val headers: List<String>, val moneyColumns: Set<Int>) {
    SALES("Sales", listOf("Item margin", "Rent", "Electricity", "Profit before expenses"), setOf(0, 1, 2, 3)),
    DRAWER("Cash drawer", listOf("Status", "Opening", "Expected", "Counted", "Difference"), setOf(1, 2, 3, 4)),
    BILLS("Bills", listOf("Bill no", "Date", "Time", "Items", "Paid by", "Cash", "GPay", "Total", "Status", "Cancel reason", "Staff"), setOf(5, 6, 7)),
    ITEMS("Items sold", listOf("Flavour", "Pieces", "Amount", "Item margin"), setOf(2, 3)),
    EXPENSES("Expenses", listOf("Date", "Category", "Paid to", "Paid by", "Amount", "Note"), setOf(4)),
    LINES("Bill lines", listOf("Bill no", "Date", "Item ID", "Flavour", "Quantity", "Unit price", "Unit cost", "Revenue", "Margin", "Status"), setOf(5, 6, 7, 8)),
}

data class SheetDay(val date: LocalDate, val figures: Figures, val tables: Map<Tab, List<List<Any?>>>)

data class Transfer(val source: UUID, val revision: Long, val days: List<SheetDay>) {
    fun encode(): ByteArray = JSONObject()
        .put("version", 1).put("source", source.toString()).put("revision", revision)
        .put("days", JSONArray(days.map { day ->
            day.encode().also {
                require(it.toString().length <= TransferContract.MAX_DAY_CHARS) {
                    "${day.date} is too large for Nutrice Sheets. Use Download Excel for that day."
                }
            }
        })).toString().toByteArray(Charsets.UTF_8)
        .also { require(it.size <= TransferContract.MAX_BYTES) { "Choose a smaller date range for Nutrice Sheets." } }

    companion object {
        fun read(input: InputStream): Transfer {
            val out = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                require(out.size() + count <= TransferContract.MAX_BYTES)
                out.write(buffer, 0, count)
            }
            val json = JSONObject(out.toString(Charsets.UTF_8.name()))
            require(json.getInt("version") == 1) { "Update both Nutrice apps to open this statement." }
            val source = UUID.fromString(json.getString("source"))
            val revision = json.getLong("revision").also { require(it > 0) }
            val days = json.getJSONArray("days")
            require(days.length().toLong() in 1..TransferContract.MAX_DAYS)
            val reports = List(days.length()) { SheetDayCodec.decode(days.getJSONObject(it)) }
            require(reports.zipWithNext().all { (a, b) -> ChronoUnit.DAYS.between(a.date, b.date) == 1L })
            return Transfer(source, revision, reports)
        }
    }
}

fun SheetDay.encode(): JSONObject {
    val detail = JSONObject()
    for (tab in Tab.entries) detail.put(tab.name, JSONArray(tables[tab].orEmpty().map { JSONArray(it) }))
    return JSONObject().put("date", date.toString()).put("tables", detail)
        .put("figures", JSONArray(listOf(figures.cash, figures.gpay, figures.bills, figures.expenses, figures.net)))
}

object SheetDayCodec {
    fun decode(json: JSONObject): SheetDay {
        require(json.toString().length <= TransferContract.MAX_DAY_CHARS)
        val date = LocalDate.parse(json.getString("date"))
        require(date.year in 1..9999)
        val amounts = json.getJSONArray("figures")
        val figures = Figures(amounts.integer(0), amounts.integer(1), amounts.integer(2), amounts.integer(3), amounts.integer(4))
        val detail = json.getJSONObject("tables")
        val tables = Tab.entries.associateWith { tab ->
            val rows = detail.getJSONArray(tab.name)
            require(rows.length() <= 20_000)
            List(rows.length()) { index ->
                val row = rows.getJSONArray(index)
                require(row.length() == tab.headers.size)
                List(row.length()) { column ->
                    when (val value = row.get(column)) {
                        JSONObject.NULL -> null
                        is Int -> value.toLong()
                        is Long -> value
                        is String -> value.also { require(it.length <= 65_536 && column !in tab.moneyColumns) }
                        else -> error("Invalid statement cell")
                    }
                }
            }
        }
        return SheetDay(date, figures, tables)
    }

    private fun JSONArray.integer(index: Int): Long = when (val value = get(index)) {
        is Int -> value.toLong()
        is Long -> value
        else -> error("Invalid statement amount")
    }
}
