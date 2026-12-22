package com.nutrice.pos.data

import androidx.room.withTransaction
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.flow.Flow

/** Drawer cash: float + cash sales, preserving expense deductions frozen by older versions. */
fun expectedCash(opening: Long, cashSales: Long, cashExpenses: Long): Long = opening + cashSales - cashExpenses

/** Opens a day with its float and closes it with the counted cash, freezing the Z-report. */
class DayRepository(
    private val db: AppDatabase,
    private val now: () -> LocalDateTime = LocalDateTime::now,
) {
    private val dao = db.dayDao()

    fun today(): String = now().toLocalDate().toString()

    /** Time left until [today] changes, so a screen left on overnight can roll over. */
    fun millisToTomorrow(): Long = now().let { Duration.between(it, it.toLocalDate().plusDays(1).atStartOfDay()).toMillis() }

    fun observe(day: String): Flow<BusinessDayEntity?> = dao.observe(day)
    fun observeUnclosedBefore(day: String): Flow<List<BusinessDayEntity>> = dao.observeUnclosedBefore(day)
    fun observeSales(prefix: String) = dao.observeSales(prefix)
    fun observeItemSales(prefix: String) = dao.observeItemSales(prefix)

    private fun millis(at: LocalDateTime) = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    suspend fun open(openingCash: Long, by: String) {
        require(openingCash >= 0) { "Float cannot be negative" }
        val at = now()
        val day = at.toLocalDate().toString()
        db.withTransaction {
            check(dao.get(day) == null) { "Today is already opened" }
            dao.insert(BusinessDayEntity(day = day, openingCash = openingCash, openedAt = millis(at), openedBy = by))
        }
    }

    /** Freezes the day's totals as read from the bills and expenses at this moment, then locks the day. */
    suspend fun close(day: String, countedCash: Long, by: String): BusinessDayEntity {
        require(countedCash >= 0) { "Counted cash cannot be negative" }
        return db.withTransaction {
            val open = dao.get(day) ?: error("${shown(day)} was never opened")
            check(!open.isClosed) { "${shown(day)} is already closed" }
            val sales = dao.salesOn(day)
            dao.close(
                day = day, closedAt = millis(now()), closedBy = by, counted = countedCash,
                cashSales = sales?.cash ?: 0, gpaySales = sales?.gpay ?: 0, bills = sales?.bills ?: 0,
                cashExpenses = 0,
            )
            dao.get(day)!!
        }
    }

    /** Fixes a miscounted drawer on a closed day. Only the count changes; sales and expenses stay frozen. */
    suspend fun correctCount(day: String, countedCash: Long) {
        require(countedCash >= 0) { "Counted cash cannot be negative" }
        check(dao.correctCount(day, countedCash) == 1) { "${shown(day)} is not closed yet" }
    }
}

/** Throws when [day] has been closed: a locked day takes no new bills, cancels or expenses. */
suspend fun AppDatabase.requireDayOpenForChanges(day: String) {
    check(dayDao().get(day)?.isClosed != true) { "${shown(day)} is closed and locked" }
}

/** Throws unless [day] has been opened and not closed: a sale before opening would be counted twice, in the float and in cash sales. */
suspend fun AppDatabase.requireDayOpenForSales(day: String) {
    requireDayOpenForChanges(day)
    checkNotNull(dayDao().get(day)) { "${shown(day)} is not opened yet. Enter the opening cash first." }
}

/** "29 Oct" for messages; staff never see raw ISO dates. */
private fun shown(day: String): String = LocalDate.parse(day).format(DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH))
