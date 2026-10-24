package com.nutrice.pos.data

import com.nutrice.pos.domain.ExpenseCategory
import com.nutrice.pos.domain.PayMethod
import com.nutrice.pos.domain.WasteReason
import java.time.LocalDateTime
import java.time.ZoneId

/** Stock-in, wastage and count adjustments. Each is one ledger row; rows are never edited or deleted. */
class StockRepository(
    private val db: AppDatabase,
    private val now: () -> LocalDateTime = LocalDateTime::now,
) {
    private val dao = db.stockDao()

    fun observeRows() = dao.observeRows(now().toLocalDate().toString())

    suspend fun stockIn(itemId: Long, qty: Int, supplier: String?, unitCost: Long?) {
        require(qty > 0) { "Quantity must be more than 0" }
        require(unitCost == null || unitCost >= 0) { "Cost cannot be negative" }
        dao.insert(move(itemId, qty, MoveType.IN, supplier?.trim()?.ifBlank { null }).copy(unitCost = unitCost))
    }

    suspend fun waste(itemId: Long, qty: Int, reason: WasteReason) {
        require(qty > 0) { "Quantity must be more than 0" }
        dao.insert(move(itemId, -qty, MoveType.WASTE, reason.label))
    }

    /** Sets stock to the counted number by logging the difference. Returns the difference. */
    suspend fun adjustTo(itemId: Long, counted: Int): Int {
        require(counted >= 0) { "Count cannot be negative" }
        val diff = counted - dao.stockOf(itemId)
        if (diff != 0) dao.insert(move(itemId, diff, MoveType.ADJUST, "Count: $counted"))
        return diff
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
        db.requireDayOpenForChanges(at.toLocalDate().toString())
        db.expenseDao().insert(
            ExpenseEntity(
                day = at.toLocalDate().toString(), category = category.name, paidTo = paidTo.trim(), amount = amount,
                method = method.name, note = note?.trim()?.ifBlank { null },
                createdAt = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
            ),
        )
    }
}
