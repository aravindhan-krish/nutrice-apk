package com.nutrice.pos.data

import androidx.room.withTransaction
import com.nutrice.pos.domain.BillNumber
import com.nutrice.pos.domain.CartLine
import com.nutrice.pos.domain.DayTotals
import com.nutrice.pos.domain.Payment
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow

fun List<BillEntity>.totals(): DayTotals {
    val paid = filter { it.status == BillStatus.PAID }
    return DayTotals(paid.sumOf { it.total }, paid.sumOf { it.cashAmt }, paid.sumOf { it.gpayAmt }, paid.size)
}

class BillRepository(
    private val db: AppDatabase,
    private val now: () -> LocalDateTime = LocalDateTime::now,
) {
    private val dao = db.billDao()

    fun observeDay(day: String): Flow<List<BillWithItems>> = dao.observeDay(day)

    fun observeLines(billId: Long): Flow<List<BillLineEntity>> = dao.observeLines(billId)

    /**
     * Saves bill, lines and stock moves in one transaction: a crash or error leaves no part of the bill,
     * and the bill counter rolls back with it, so numbers never have gaps.
     */
    suspend fun save(cart: List<CartLine>, payment: Payment, staff: String): BillEntity {
        require(cart.isNotEmpty() && cart.all { it.qty > 0 }) { "Bill has no items" }
        val total = cart.sumOf { it.amount }
        require(payment.cash >= 0 && payment.gpay >= 0 && payment.cash + payment.gpay == total) { "Payment does not match total" }

        return db.withTransaction {
            val at = now()
            val day = at.toLocalDate().toString()
            db.requireDayOpenForChanges(day)
            val millis = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            val fy = BillNumber.fiscalYearStart(at.toLocalDate())
            val counter = BillNumber.counterName(fy)
            dao.ensureCounter(counter)
            dao.bumpCounter(counter)
            val bill = BillEntity(
                billNo = BillNumber.format(fy, dao.counter(counter)),
                day = day,
                createdAt = millis,
                staff = staff,
                total = total,
                method = payment.method.name,
                cashAmt = payment.cash,
                gpayAmt = payment.gpay,
            )
            val id = dao.insertBill(bill)
            dao.insertLines(cart.map { BillLineEntity(billId = id, itemId = it.itemId, name = it.name, unitPrice = it.unitPrice, qty = it.qty) })
            dao.insertMoves(cart.map { StockMoveEntity(itemId = it.itemId, day = day, qty = -it.qty, type = MoveType.SALE, refId = id, createdAt = millis) })
            bill.copy(id = id)
        }
    }

    /** Marks a paid bill cancelled and puts its stock back. The bill row is kept. */
    suspend fun cancel(billId: Long, reason: String) {
        require(reason.isNotBlank()) { "Reason is required" }
        db.withTransaction {
            val bill = dao.get(billId) ?: error("Bill $billId not found")
            check(bill.status == BillStatus.PAID) { "Bill ${bill.billNo} is already cancelled" }
            db.requireDayOpenForChanges(bill.day)
            val at = now()
            val millis = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            dao.setStatus(billId, BillStatus.CANCELLED, reason.trim())
            dao.insertMoves(
                dao.lines(billId).map {
                    StockMoveEntity(itemId = it.itemId, day = at.toLocalDate().toString(), qty = it.qty, type = MoveType.CANCEL, refId = billId, reason = reason.trim(), createdAt = millis)
                },
            )
        }
    }
}
