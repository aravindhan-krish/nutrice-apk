package com.nutrice.pos.data

import androidx.room.withTransaction
import com.nutrice.pos.domain.BillNumber
import com.nutrice.pos.domain.CartLine
import com.nutrice.pos.domain.DayTotals
import com.nutrice.pos.domain.Payment
import com.nutrice.pos.domain.marginCostPaise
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

    suspend fun byCheckoutId(checkoutId: String): BillEntity? = dao.byCheckoutId(checkoutId)

    /**
     * Saves bill, lines and stock moves in one transaction: a crash or error leaves no part of the bill,
     * and the bill counter rolls back with it, so numbers never have gaps.
     */
    suspend fun save(cart: List<CartLine>, payment: Payment, staff: String, checkoutId: String? = null): BillEntity {
        require(cart.isNotEmpty() && cart.all { it.qty > 0 }) { "Bill has no items" }
        require(checkoutId == null || checkoutId.isNotBlank()) { "Checkout identity is missing" }
        val total = cart.sumOf { it.amount }
        require(payment.cash >= 0 && payment.gpay >= 0 && payment.cash + payment.gpay == total) { "Payment does not match total" }

        return db.withTransaction {
            // A retry after process death returns the committed sale without consuming stock twice.
            checkoutId?.let { dao.byCheckoutId(it)?.let { bill -> return@withTransaction bill } }
            val at = now()
            val day = at.toLocalDate().toString()
            db.requireDayOpenForChanges(day)
            cart.groupBy { it.itemId }.forEach { (itemId, lines) ->
                val available = dao.stockOf(itemId)
                require(lines.sumOf { it.qty.toLong() } <= available.toLong()) { "${lines.first().name}: only ${available.coerceAtLeast(0)} left. Update the bill and try again." }
            }
            val millis = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            val counter = BillNumber.counterName(at.toLocalDate())
            dao.ensureCounter(counter)
            dao.bumpCounter(counter)
            val bill = BillEntity(
                billNo = BillNumber.format(at, dao.counter(counter)),
                day = day,
                createdAt = millis,
                staff = staff,
                total = total,
                method = payment.method.name,
                cashAmt = payment.cash,
                gpayAmt = payment.gpay,
                checkoutId = checkoutId,
            )
            val id = dao.insertBill(bill)
            val settings = db.settingsDao()
            dao.insertLines(cart.map { line ->
                val cost = marginCostPaise(line.unitPrice, settings.get(SettingKey.itemMargin(line.itemId)))
                    ?: db.itemDao().get(line.itemId)?.let { item ->
                        marginCostPaise(line.unitPrice, settings.get(SettingKey.menuMargin(item.type, line.unitPrice)))
                    }
                BillLineEntity(
                    billId = id, itemId = line.itemId, name = line.name, unitPrice = line.unitPrice, qty = line.qty,
                    unitCostPaise = cost ?: line.costPaise,
                )
            })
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
