package com.nutrice.pos.data

import androidx.room.withTransaction
import com.nutrice.pos.domain.ExpenseCategory
import com.nutrice.pos.domain.PayMethod
import java.time.LocalDateTime
import java.time.ZoneId

/** Stock-in and count adjustments. Each is one ledger row; rows are never edited or deleted. */
class StockRepository(
    private val db: AppDatabase,
    private val now: () -> LocalDateTime = LocalDateTime::now,
) {
    private val dao = db.stockDao()

    fun observeRows(day: String = now().toLocalDate().toString()) = dao.observeRows(day)

    suspend fun stockIn(itemId: Long, qty: Int, supplier: String?) {
        require(qty > 0) { "Quantity must be more than 0" }
        dao.insert(move(itemId, qty, MoveType.IN, supplier?.trim()?.ifBlank { null }))
    }

    /** Sets stock to the counted number by logging the difference. Returns the difference. */
    suspend fun adjustTo(itemId: Long, counted: Int): Int {
        require(counted >= 0) { "Count cannot be negative" }
        return db.withTransaction {
            val diff = counted - dao.stockOf(itemId)
            if (diff != 0) dao.insert(move(itemId, diff, MoveType.ADJUST, "Count: $counted"))
            diff
        }
    }

    suspend fun waste(itemId: Long, qty: Int, reason: String) {
        require(qty > 0) { "Quantity must be more than 0" }
        require(reason.isNotBlank()) { "A wastage reason is required" }
        db.withTransaction {
            require(qty <= dao.stockOf(itemId)) { "Wastage cannot exceed available stock" }
            dao.insert(move(itemId, -qty, MoveType.WASTE, reason.trim()))
        }
    }

    private fun move(itemId: Long, qty: Int, type: String, reason: String?): StockMoveEntity {
        val at = now()
        return StockMoveEntity(
            itemId = itemId, day = at.toLocalDate().toString(), qty = qty, type = type, reason = reason,
            createdAt = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
        )
    }
}

class ExpenseRepository(
    private val db: AppDatabase,
    private val now: () -> LocalDateTime = LocalDateTime::now,
) {
    fun observeMonth(monthPrefix: String) = db.expenseDao().observeMonth(monthPrefix)

    suspend fun add(amount: Long, category: ExpenseCategory, paidTo: String, method: PayMethod, note: String?) {
        require(amount > 0) { "Amount must be more than 0" }
        require(paidTo.isNotBlank()) { "Paid to is required" }
        require(method != PayMethod.SPLIT) { "Pick Cash or GPay" }
        val at = now()
        val day = at.toLocalDate().toString()
        db.withTransaction {
            db.requireDayOpenForChanges(day)
            db.expenseDao().insert(
                ExpenseEntity(
                    day = day, category = category.name, paidTo = paidTo.trim(), amount = amount,
                    method = method.name, note = note?.trim()?.ifBlank { null },
                    createdAt = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                ),
            )
        }
    }

    /** Takes back a mistyped expense; a closed day keeps its expenses. */
    suspend fun delete(expense: ExpenseEntity) = db.withTransaction {
        db.requireDayOpenForChanges(expense.day)
        db.expenseDao().delete(expense.id)
    }

}
