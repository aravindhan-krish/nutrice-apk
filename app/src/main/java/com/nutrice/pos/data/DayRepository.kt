package com.nutrice.pos.data

import androidx.room.withTransaction
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow

/** Drawer cash that should be there: float + cash sales − cash paid out. */
fun expectedCash(opening: Long, cashSales: Long, cashExpenses: Long): Long = opening + cashSales - cashExpenses

/** Opens a day with its float and closes it with the counted cash, freezing the Z-report. */
class DayRepository(
    private val db: AppDatabase,
    private val now: () -> LocalDateTime = LocalDateTime::now,
) {
    private val dao = db.dayDao()

    fun today(): String = now().toLocalDate().toString()

    fun observe(day: String): Flow<BusinessDayEntity?> = dao.observe(day)
    fun observeUnclosedBefore(day: String): Flow<List<BusinessDayEntity>> = dao.observeUnclosedBefore(day)
    fun observeSales(prefix: String) = dao.observeSales(prefix)
    fun observeItemSales(prefix: String) = dao.observeItemSales(prefix)
    fun observeWastage(prefix: String) = dao.observeWastage(prefix)
    fun observeCashExpenses(day: String) = dao.observeCashExpenses(day)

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
            val open = dao.get(day) ?: error("$day was never opened")
            check(!open.isClosed) { "$day is already closed" }
            val sales = dao.salesOn(day)
            dao.close(
                day = day, closedAt = millis(now()), closedBy = by, counted = countedCash,
                cashSales = sales?.cash ?: 0, gpaySales = sales?.gpay ?: 0, bills = sales?.bills ?: 0,
                cashExpenses = dao.cashExpensesOn(day),
            )
            dao.get(day)!!
        }
    }
}

/** Throws when [day] has been closed: a locked day takes no new bills, cancels or expenses. */
suspend fun AppDatabase.requireDayOpenForChanges(day: String) {
    check(dayDao().get(day)?.isClosed != true) { "$day is closed" }
}
