package com.nutrice.pos.data

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "item", indices = [Index(value = ["name"], unique = true)])
data class ItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** [com.nutrice.pos.domain.Category] name. */
    val category: String,
    val price: Long,
    val color: Long,
    @ColumnInfo(name = "low_stock") val lowStock: Int = 5,
    val sort: Int,
    val hidden: Boolean = false,
)

data class ItemWithStock(
    @Embedded val item: ItemEntity,
    val stock: Int,
)

object BillStatus {
    const val PAID = "PAID"
    const val CANCELLED = "CANCELLED"
}

@Entity(
    tableName = "bill",
    indices = [Index(value = ["bill_no"], unique = true), Index(value = ["day"])],
)
data class BillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "bill_no") val billNo: String,
    /** ISO date, e.g. 2026-10-04. */
    val day: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    val staff: String,
    val total: Long,
    val discount: Long = 0,
    /** [com.nutrice.pos.domain.PayMethod] name. */
    val method: String,
    @ColumnInfo(name = "cash_amt") val cashAmt: Long,
    @ColumnInfo(name = "gpay_amt") val gpayAmt: Long,
    val status: String = BillStatus.PAID,
    @ColumnInfo(name = "cancel_reason") val cancelReason: String? = null,
)

/** A bill with its lines summarised as "Mango ×2, Grape ×3" for the bills list. */
data class BillWithItems(
    @Embedded val bill: BillEntity,
    val items: String?,
)

@Entity(
    tableName = "bill_line",
    foreignKeys = [ForeignKey(entity = BillEntity::class, parentColumns = ["id"], childColumns = ["bill_id"])],
    indices = [Index(value = ["bill_id"])],
)
data class BillLineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "bill_id") val billId: Long,
    @ColumnInfo(name = "item_id") val itemId: Long,
    /** Name and price are copied at sale time so menu edits never change old bills. */
    val name: String,
    @ColumnInfo(name = "unit_price") val unitPrice: Long,
    val qty: Int,
)

object MoveType {
    const val IN = "IN"
    const val SALE = "SALE"
    const val CANCEL = "CANCEL"
    const val WASTE = "WASTE"
    const val ADJUST = "ADJUST"
}

/** Stock ledger. Current stock of an item = sum of its qty. Rows are never deleted. */
@Entity(tableName = "stock_move", indices = [Index(value = ["item_id"]), Index(value = ["day"])])
data class StockMoveEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "item_id") val itemId: Long,
    val day: String,
    val qty: Int,
    val type: String,
    @ColumnInfo(name = "ref_id") val refId: Long? = null,
    val reason: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    /** Cost per piece in rupees, stock-in only. */
    @ColumnInfo(name = "unit_cost") val unitCost: Long? = null,
)

/** One row per flavour on the Stock screen. */
data class StockRow(
    @Embedded val item: ItemEntity,
    val stock: Int,
    @ColumnInfo(name = "sold_today") val soldToday: Int,
    @ColumnInfo(name = "wasted_today") val wastedToday: Int,
)

@Entity(tableName = "counter")
data class CounterEntity(
    @PrimaryKey val name: String,
    val value: Long,
)

@Entity(tableName = "expense", indices = [Index(value = ["day"])])
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val day: String,
    /** [com.nutrice.pos.domain.ExpenseCategory] name. */
    val category: String,
    @ColumnInfo(name = "paid_to") val paidTo: String,
    val amount: Long,
    /** CASH or GPAY: cash expenses lower the drawer's expected cash at day close. */
    val method: String,
    val note: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long,
)

/** Monthly rent or EB. The row with the latest from_date on or before a day applies to it. */
@Entity(tableName = "fixed_cost")
data class FixedCostEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** RENT or EB. */
    val kind: String,
    @ColumnInfo(name = "monthly_amount") val monthlyAmount: Long,
    @ColumnInfo(name = "from_date") val fromDate: String,
)

@Entity(tableName = "setting")
data class SettingEntity(
    @PrimaryKey val key: String,
    val value: String,
)

object SettingKey {
    const val OWNER_PIN = "owner_pin"
    const val STAFF_PIN = "staff_pin"
    const val SHOP_NAME = "shop_name"
    const val UPI_ID = "upi_id"
    const val SHOP_SHARE_PCT = "shop_share_pct"
}

/**
 * One row per trading day. Opened with the drawer float; on close the totals are frozen here as the Z-report
 * and the day is locked: no new bills or cancels for it.
 */
@Entity(tableName = "business_day")
data class BusinessDayEntity(
    @PrimaryKey val day: String,
    @ColumnInfo(name = "opening_cash") val openingCash: Long,
    @ColumnInfo(name = "opened_at") val openedAt: Long,
    @ColumnInfo(name = "opened_by") val openedBy: String,
    @ColumnInfo(name = "closed_at") val closedAt: Long? = null,
    @ColumnInfo(name = "closed_by") val closedBy: String? = null,
    @ColumnInfo(name = "counted_cash") val countedCash: Long? = null,
    @ColumnInfo(name = "cash_sales") val cashSales: Long? = null,
    @ColumnInfo(name = "gpay_sales") val gpaySales: Long? = null,
    val bills: Int? = null,
    @ColumnInfo(name = "cash_expenses") val cashExpenses: Long? = null,
) {
    val isClosed: Boolean get() = closedAt != null
}

data class DaySalesRow(
    val day: String,
    val cash: Long,
    val gpay: Long,
    val bills: Int,
)

/** Pieces and rupees per flavour, for the X-report and monthly top flavours. */
data class ItemSalesRow(
    val name: String,
    val pcs: Int,
    val amount: Long,
)
