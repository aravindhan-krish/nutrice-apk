package com.nutrice.pos.export

import java.io.InputStream
import java.io.OutputStream
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** Populates the bundled workbook's styled rows and preserves its drawings, styles, and Excel tables. */
internal object ReportWorkbook {
    const val TEMPLATE = "nutrice-report-template.xlsx"

    private val names = listOf("Sales", "Bills", "Items sold", "Expenses", "Bill Lines")
    private val rowPattern = Regex("""<x:row r="(\d+)"([^>]*?)(?:/>|>.*?</x:row>)""", RegexOption.DOT_MATCHES_ALL)
    private val cellPattern = Regex("""<x:c r="([A-Z]+)\d+" s="(\d+)"[^>]*?(?:/>|>.*?</x:c>)""")
    private val timeFormat = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
    private val shortDate = DateTimeFormatter.ofPattern("d MMM uuuu", Locale.ENGLISH)
    private val worksheet = Regex("""xl/worksheets/sheet([1-5])\.xml""")
    private val table = Regex("""xl/tables/table([1-3])\.xml""")
    private val merges = Regex("""<x:mergeCell ref="([A-Z]+)(\d+):([A-Z]+)\2" />""")

    private data class Formula(val text: String, val cached: Any)
    private fun date(value: LocalDate) = value.toEpochDay() + 25569
    private fun time(value: LocalTime) = value.toSecondOfDay() / 86400.0
    private fun Any?.decimal() = BigDecimal(toString())

    fun write(
        out: OutputStream,
        template: InputStream,
        sheets: List<Sheet>,
        from: LocalDate,
        to: LocalDate,
        exportedAt: ZonedDateTime,
        shop: String,
        drawers: List<DrawerStatement> = emptyList(),
    ) {
        require(sheets.map { it.name } == names)
        val (sales, bills, items, expenses) = sheets
        val lines = sheets[4]
        val daily = sales.rows.drop(1).takeWhile { it.firstOrNull() != "Total" }
        val total = daily.size + 11
        val expenseLast = maxOf(9, expenses.rows.size + 7)
        val expenseTotal = expenseLast + 1
        val exportTime = date(exportedAt.toLocalDate()) + time(exportedAt.toLocalTime())
        val period = "${from.format(shortDate)} to ${to.format(shortDate)}"
        val start = date(from)
        val end = date(to.plusDays(1))
        fun periodCriteria(tableDate: String) = """,$tableDate,">="&$start,$tableDate,"<"&$end"""
        val paidLines = """BillLineData[Status],"Paid"""" + periodCriteria("BillLineData[Date]")
        val inPeriodExpenses = periodCriteria("ExpenseData[Date]").removePrefix(",")
        val expenseSum = "SUMIFS(ExpenseData[Amount ₹],$inPeriodExpenses)"
        val paidRevenue = "SUMIFS(BillLineData[Revenue ₹],$paidLines)"
        val paidMargin = "SUMIFS(BillLineData[Margin ₹],$paidLines)"

        val originalTotal = sales.rows[daily.size + 1]
        val originalExpense = sales.rows[daily.size + 3].last() as Number
        val originalNet = sales.rows[daily.size + 4].last() as Number
        val paidByDay = bills.rows.drop(1).filter { it[8] == "Paid" }.groupBy { it[1] }
            .mapValues { (_, rows) -> rows.sumOf { (it[7] as Number).toLong() } }
        val billTotal = paidByDay.values.sum()
        val lineRevenue = items.rows.drop(1).sumOf { (it[2] as Number).toLong() }
        val itemMargin = items.rows.drop(1).sumOf { it[3].decimal() }

        val seen = mutableSetOf<Int>()
        ZipInputStream(template).use { input ->
            ZipOutputStream(out).use { zip ->
                generateSequence { input.nextEntry }.forEach { entry ->
                    val sheetNumber = worksheet.matchEntire(entry.name)?.groupValues?.get(1)?.toInt()
                    val tableNumber = table.matchEntire(entry.name)?.groupValues?.get(1)?.toInt()
                    zip.putNextEntry(ZipEntry(entry.name))
                    when {
                        sheetNumber != null -> {
                            val xml = input.readBytes().toString(Charsets.UTF_8)
                            val last = maxOf(9, sheets[sheetNumber - 1].rows.size + 7)
                            val meta = listOf("I", "J", "D", "F", "I")[sheetNumber - 1]
                            val prototype = rowPattern.findAll(xml).associateBy { it.groupValues[1].toInt() }
                            fun static(row: Int) = prototype.getValue(row).value
                            fun row(source: Int, dest: Int, values: List<Any?>, wrap: Boolean = false): String {
                                val model = prototype.getValue(source)
                                val styles = cellPattern.findAll(model.value).associate { it.groupValues[1] to it.groupValues[2] }
                                val attributes = if (wrap) """ ht="29.25" customHeight="1"""" else model.groupValues[2]
                                return buildString {
                                    append("""<x:row r="$dest"$attributes>""")
                                    val width = maxOf(styles.size, values.size)
                                    repeat(width) { col ->
                                        val letter = Xlsx.column(col)
                                        val style = styles[letter] ?: "0"
                                        val value = values.getOrNull(col)
                                        append(cell("$letter$dest", style, value))
                                    }
                                    append("</x:row>")
                                }
                            }
                            fun replaceCell(row: String, ref: String, value: Any) =
                                Regex("""<x:c r="$ref" s="(\d+)"[^>]*?(?:/>|>.*?</x:c>)""")
                                    .replace(row) { cell(ref, it.groupValues[1], value) }

                            val body = StringBuilder()
                            // Each range uses the exact prototype cells from the sample, including typed number formats.
                            for (r in 1..(if (sheetNumber == 1) 10 else 8)) {
                                val header = when (r) {
                                    2 -> replaceCell(replaceCell(static(r), "B2", shop), meta + "2", "POS EXPORT")
                                    4 -> replaceCell(replaceCell(static(r), "B4", period), meta + "4", exportTime)
                                    7 -> if (sheetNumber != 1) static(r) else {
                                        var kpis = static(r)
                                        val values = listOf(
                                            "A" to Formula("C$total", originalTotal[2]!!),
                                            "C" to Formula("F$total", billTotal),
                                            "F" to Formula("G$total", originalTotal[6]!!),
                                            "I" to Formula("J" + (total + 3), originalNet),
                                        )
                                        for ((col, value) in values) kpis = replaceCell(kpis, col + r, value)
                                        kpis
                                    }
                                    else -> static(r)
                                }
                                body.append(header)
                            }
                            when (sheetNumber) {
                                1 -> {
                                    daily.forEachIndexed { i, raw ->
                                        val r = i + 11
                                        val values = raw.toMutableList()
                                        values[0] = date(LocalDate.parse(raw[0] as String))
                                        val criteria = """,BillsData[Date],A$r,BillsData[Status],"Paid")"""
                                        values[2] = Formula("COUNTIFS(" + criteria.drop(1), raw[2]!!)
                                        values[3] = Formula("SUMIFS(BillsData[Cash ₹]$criteria", raw[3]!!)
                                        values[4] = Formula("SUMIFS(BillsData[GPay ₹]$criteria", raw[4]!!)
                                        val dayTotal = paidByDay[raw[0]] ?: 0L
                                        values[5] = Formula("SUMIFS(BillsData[Total ₹]$criteria", dayTotal)
                                        values[6] = Formula("""SUMIFS(BillLineData[Margin ₹],BillLineData[Date],A$r,BillLineData[Status],"Paid")""", raw[6]!!)
                                        values[9] = Formula("ROUND(G$r-H$r-I$r,2)", raw[9]!!)
                                        body.append(row(11 + i % 2, r, values))
                                    }
                                    body.append(row(24, total, originalTotal.mapIndexed { i, cached ->
                                        val col = Xlsx.column(i)
                                        if (i < 2) cached else Formula(
                                            if (daily.isEmpty()) "0" else "SUM(${col}11:$col${total - 1})",
                                            if (i == 5) billTotal else cached!!,
                                        )
                                    }))
                                    body.append(row(25, total + 1, emptyList()))
                                    body.append(row(26, total + 2, listOf(null, null, null, null, null, null, "Other expenses", null, null,
                                        Formula("Expenses!E$expenseTotal", originalExpense))))
                                    body.append(row(27, total + 3, listOf(null, null, null, null, null, null, "Net profit", null, null,
                                        Formula("ROUND(J$total-J${total + 2},2)", originalNet))))
                                    val checks = listOf(
                                        "Cash + GPay vs. paid bill totals" to Formula("ROUND(D$total+E$total-F$total,2)",
                                            originalTotal[3].decimal() + originalTotal[4].decimal() - BigDecimal.valueOf(billTotal)),
                                        "Paid bill-line revenue vs. Sales" to Formula("ROUND($paidRevenue-F$total,2)", lineRevenue - billTotal),
                                        "Net profit vs. item margin less rent, electricity and other expenses" to
                                            Formula("ROUND(J${total + 3}-($paidMargin-H$total-I$total-$expenseSum),2)",
                                                originalNet.decimal() - (itemMargin - originalTotal[7].decimal() - originalTotal[8].decimal() - originalExpense.decimal())),
                                    )
                                    body.append(row(29, total + 5, listOf("RECONCILIATION")))
                                    body.append(row(30, total + 6, listOf("A zero difference means the figures agree.")))
                                    body.append(row(31, total + 7, List(9) { null } + "Difference ₹"))
                                    checks.forEachIndexed { i, (label, value) ->
                                        body.append(row(32 + i, total + 8 + i, listOf(label) + List(8) { null } + value))
                                    }
                                    if (drawers.isNotEmpty()) {
                                        body.append(row(29, total + 12, listOf("CASH DRAWER BY DAY")))
                                        body.append(row(10, total + 13, listOf("Date", "Status", "Opening ₹", "Expected ₹", "Counted ₹", "Difference ₹")))
                                        drawers.forEachIndexed { i, drawer ->
                                            body.append(row(11 + i % 2, total + 14 + i, listOf(
                                                date(LocalDate.parse(drawer.day)), if (drawer.counted == null) "Open" else "Closed",
                                                drawer.opening, drawer.expected, drawer.counted, drawer.difference,
                                            )))
                                        }
                                    }
                                }
                                2 -> bills.rows.drop(1).ifEmpty { listOf(emptyList()) }.forEachIndexed { i, raw ->
                                    val updated = raw.toMutableList()
                                    if (raw.isNotEmpty()) {
                                        updated[1] = date(LocalDate.parse(raw[1] as String))
                                        updated[2] = time(LocalTime.parse(raw[2] as String, timeFormat))
                                    }
                                    val itemText = raw.getOrNull(3)?.toString().orEmpty()
                                    val source = 9 + i % 2
                                    if (itemText.length > 48) {
                                        val wrapped = row(source, i + 9, updated, wrap = true)
                                        body.append(wrapped.replace("""r="D${i + 9}" s="${if (i % 2 == 0) 26 else 27}"""",
                                            """r="D${i + 9}" s="${if (i % 2 == 0) 79 else 80}""""))
                                    } else body.append(row(source, i + 9, updated))
                                }
                                3 -> {
                                    items.rows.drop(1).forEachIndexed { i, raw ->
                                        val r = i + 9
                                        val metrics = listOf("Quantity", "Revenue ₹", "Margin ₹")
                                        val flavour = """ "="&SUBSTITUTE(SUBSTITUTE(SUBSTITUTE(A$r,"~","~~"),"*","~*"),"?","~?")""".trimStart()
                                        body.append(row(9 + i % 2, r, listOf(raw[0]) + metrics.mapIndexed { col, metric ->
                                            Formula("SUMIFS(BillLineData[$metric],$paidLines,BillLineData[Flavour],$flavour)", raw[col + 1]!!)
                                        }))
                                    }
                                    body.append(row(21, items.rows.size + 8, listOf("Total") + (1..3).map { i ->
                                        val col = Xlsx.column(i)
                                        Formula(if (items.rows.size == 1) "0" else "SUM(${col}9:$col${items.rows.size + 7})",
                                            items.rows.drop(1).sumOf { it[i].decimal() })
                                    }))
                                }
                                4 -> {
                                    expenses.rows.drop(1).ifEmpty { listOf(emptyList()) }.forEachIndexed { i, raw ->
                                        val values = if (raw.isEmpty()) raw else listOf(date(LocalDate.parse(raw[0] as String))) + raw.drop(1)
                                        body.append(row(9 + i % 2, i + 9, values))
                                    }
                                    body.append(row(15, expenseTotal, listOf("Total", null, null, null, Formula(expenseSum, originalExpense))))
                                }
                                5 -> lines.rows.drop(1).ifEmpty { listOf(emptyList()) }.forEachIndexed { i, raw ->
                                    val r = i + 9
                                    val values = raw.toMutableList()
                                    if (raw.isNotEmpty()) {
                                        val match = "MATCH(A$r,BillsData[Bill no],0)"
                                        values[1] = Formula("INDEX(BillsData[Date],$match)", date(LocalDate.parse(raw[1] as String)))
                                        values[7] = Formula("ROUND(E$r*F$r,2)", raw[7]!!)
                                        values[8] = Formula("ROUND(E$r*(F$r-G$r),2)", raw[8]!!)
                                        values[9] = Formula("INDEX(BillsData[Status],$match)", raw[9]!!)
                                    }
                                    body.append(row(9 + i % 2, r, values))
                                }
                            }
                            val updated = xml.substringBefore("<x:sheetData>") + "<x:sheetData>" + body +
                                "</x:sheetData>" + xml.substringAfter("</x:sheetData>")
                            val adjusted = when (sheetNumber) {
                                1 -> merges.replace(updated) { m ->
                                    val (left, old, right) = m.destructured
                                    if (old.toInt() < 24) m.value else {
                                        val new = old.toInt() + total - 24
                                        """<x:mergeCell ref="$left$new:$right$new" />"""
                                    }
                                }.replace("J32:J34", "J${total + 8}:J${total + 10}")
                                2 -> updated.replace("sqref=\"A9:K199\"", "sqref=\"A9:K$last\"")
                                5 -> updated.replace("sqref=\"A9:J409\"", "sqref=\"A9:J$last\"")
                                else -> updated
                            }
                            zip.write(adjusted.toByteArray(Charsets.UTF_8))
                            seen.add(sheetNumber)
                        }
                        tableNumber != null -> {
                            val (source, col) = listOf(1 to "K", 3 to "F", 4 to "J")[tableNumber - 1]
                            val last = maxOf(9, sheets[source].rows.size + 7)
                            val xml = input.readBytes().toString(Charsets.UTF_8)
                            zip.write(Regex("""ref="A8:$col\d+"""").replace(xml, """ref="A8:$col$last"""").toByteArray(Charsets.UTF_8))
                        }
                        else -> input.copyTo(zip)
                    }
                    zip.closeEntry()
                }
                check(seen.size == names.size) { "Incomplete Nutrice export template" }
            }
        }
    }

    private fun cell(ref: String, style: String, value: Any?): String {
        val tag = """<x:c r="$ref" s="$style""""
        return when (value) {
            null -> "$tag />"
            is Number -> "$tag><x:v>${Xlsx.number(value)}</x:v></x:c>"
            is Formula -> {
                val cached = value.cached
                val type = if (cached is Number) "" else " t=\"str\""
                val text = if (cached is Number) Xlsx.number(cached) else Xlsx.esc(cached.toString())
                "$tag$type><x:f>${Xlsx.esc(value.text)}</x:f><x:v>$text</x:v></x:c>"
            }
            else -> "$tag t=\"inlineStr\"><x:is><x:t xml:space=\"preserve\">${Xlsx.esc(value.toString())}</x:t></x:is></x:c>"
        }
    }
}
