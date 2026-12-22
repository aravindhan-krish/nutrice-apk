package com.nutrice.pos.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ItemDao {
    @Query(
        """
        SELECT item.*, COALESCE((SELECT SUM(qty) FROM stock_move WHERE item_id = item.id), 0) AS stock
        FROM item WHERE hidden = 0 ORDER BY sort
        """,
    )
    fun observeVisible(): Flow<List<ItemWithStock>>

    @Query("SELECT COUNT(*) FROM item")
    suspend fun count(): Int

    @Insert
    suspend fun insertAll(items: List<ItemEntity>)

    @Query("SELECT * FROM item WHERE id = :id")
    suspend fun get(id: Long): ItemEntity?

    @Query("UPDATE item SET price = :price WHERE id = :id")
    suspend fun setPrice(id: Long, price: Long)

    /** Stores the selling price and its buying-cost group together. */
    @Query("UPDATE item SET category = :category, price = :price WHERE id = :id")
    suspend fun setPriceGroup(id: Long, category: String, price: Long)

    @Query("UPDATE item SET photo = :photo WHERE id = :id")
    suspend fun setPhoto(id: Long, photo: String?)

    @Query("SELECT * FROM item ORDER BY sort")
    fun observeAll(): Flow<List<ItemEntity>>

    /** File names of the owner's uploaded item photos. */
    @Query("SELECT photo FROM item WHERE photo IS NOT NULL")
    suspend fun photos(): List<String>

    @Query("UPDATE item SET hidden = :hidden WHERE id = :id")
    suspend fun setHidden(id: Long, hidden: Boolean)

    @Query("SELECT COALESCE(MAX(sort), 0) FROM item")
    suspend fun maxSort(): Int

    @Insert
    suspend fun insert(item: ItemEntity): Long
}

@Dao
interface StockDao {
    /** Sold today = today's sales minus today's bills cancelled; cancelling an older bill only returns its stock. */
    @Query(
        """
        SELECT item.*,
            COALESCE((SELECT SUM(qty) FROM stock_move WHERE item_id = item.id), 0) AS stock,
            COALESCE((SELECT -SUM(qty) FROM stock_move WHERE item_id = item.id AND day = :day AND type = 'SALE'), 0)
            - COALESCE((SELECT SUM(m.qty) FROM stock_move m JOIN bill b ON b.id = m.ref_id
                WHERE m.item_id = item.id AND m.day = :day AND m.type = 'CANCEL' AND b.day = :day), 0) AS sold_today
        FROM item WHERE hidden = 0 ORDER BY sort
        """,
    )
    fun observeRows(day: String): Flow<List<StockRow>>

    @Insert
    suspend fun insert(move: StockMoveEntity): Long

    @Query("SELECT COALESCE(SUM(qty), 0) FROM stock_move WHERE item_id = :itemId")
    suspend fun stockOf(itemId: Long): Int
}

@Dao
interface ExpenseDao {
    /** [monthPrefix] is "2026-10"; ISO day strings sort and match by prefix. */
    @Query("SELECT * FROM expense WHERE day LIKE :monthPrefix || '%' ORDER BY day DESC, id DESC")
    fun observeMonth(monthPrefix: String): Flow<List<ExpenseEntity>>

    @Insert
    suspend fun insert(expense: ExpenseEntity): Long

    @Query("DELETE FROM expense WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface SettingsDao {
    @Query("SELECT * FROM setting")
    fun observeAll(): Flow<List<SettingEntity>>

    @Query("SELECT value FROM setting WHERE `key` = :key")
    suspend fun get(key: String): String?

    @Query("INSERT OR REPLACE INTO setting(`key`, value) VALUES (:key, :value)")
    suspend fun put(key: String, value: String)

    @Query("DELETE FROM setting WHERE `key` = :key")
    suspend fun remove(key: String)

    @Query("SELECT * FROM fixed_cost ORDER BY kind, from_date DESC, id DESC")
    fun observeFixedCosts(): Flow<List<FixedCostEntity>>

    @Insert
    suspend fun insertFixedCost(cost: FixedCostEntity): Long
}

@Dao
interface BillDao {
    @Insert
    suspend fun insertBill(bill: BillEntity): Long

    @Insert
    suspend fun insertLines(lines: List<BillLineEntity>)

    @Insert
    suspend fun insertMoves(moves: List<StockMoveEntity>)

    @Query("SELECT * FROM bill WHERE id = :id")
    suspend fun get(id: Long): BillEntity?

    @Query("SELECT * FROM bill WHERE checkout_id = :checkoutId")
    suspend fun byCheckoutId(checkoutId: String): BillEntity?

    @Query("SELECT * FROM bill_line WHERE bill_id = :billId ORDER BY id")
    suspend fun lines(billId: Long): List<BillLineEntity>

    @Query("SELECT * FROM bill_line WHERE bill_id = :billId ORDER BY id")
    fun observeLines(billId: Long): Flow<List<BillLineEntity>>

    @Query(
        """
        SELECT bill.*, (SELECT group_concat(name || ' ×' || qty, ', ') FROM bill_line WHERE bill_id = bill.id) AS items
        FROM bill WHERE day = :day ORDER BY created_at DESC, id DESC
        """,
    )
    fun observeDay(day: String): Flow<List<BillWithItems>>

    /** All bills (paid and cancelled) for a month or day prefix, oldest first, for the Excel export. */
    @Query(
        """
        SELECT bill.*, (SELECT group_concat(name || ' ×' || qty, ', ') FROM bill_line WHERE bill_id = bill.id) AS items
        FROM bill WHERE day LIKE :prefix || '%' ORDER BY day, created_at, id
        """,
    )
    suspend fun billsIn(prefix: String): List<BillWithItems>

    @Query("SELECT l.* FROM bill_line l JOIN bill b ON b.id = l.bill_id WHERE b.day LIKE :prefix || '%' ORDER BY b.day, b.created_at, b.id, l.id")
    suspend fun linesIn(prefix: String): List<BillLineEntity>

    @Query("UPDATE bill SET status = :status, cancel_reason = :reason WHERE id = :id")
    suspend fun setStatus(id: Long, status: String, reason: String?)

    @Query("SELECT COALESCE(SUM(qty), 0) FROM stock_move WHERE item_id = :itemId")
    suspend fun stockOf(itemId: Long): Int

    @Query("INSERT OR IGNORE INTO counter(name, value) VALUES (:name, 0)")
    suspend fun ensureCounter(name: String)

    @Query("UPDATE counter SET value = value + 1 WHERE name = :name")
    suspend fun bumpCounter(name: String)

    @Query("SELECT value FROM counter WHERE name = :name")
    suspend fun counter(name: String): Long
}

@Dao
interface DayDao {
    @Query("SELECT * FROM business_day WHERE day BETWEEN :from AND :to ORDER BY day")
    suspend fun between(from: String, to: String): List<BusinessDayEntity>

    @Query("SELECT * FROM business_day WHERE day = :day")
    fun observe(day: String): Flow<BusinessDayEntity?>

    @Query("SELECT * FROM business_day WHERE day = :day")
    suspend fun get(day: String): BusinessDayEntity?

    @Insert
    suspend fun insert(day: BusinessDayEntity)

    @Query("SELECT * FROM business_day WHERE closed_at IS NULL AND day < :day ORDER BY day")
    fun observeUnclosedBefore(day: String): Flow<List<BusinessDayEntity>>

    @Query(
        """
        UPDATE business_day SET closed_at = :closedAt, closed_by = :closedBy, counted_cash = :counted,
            cash_sales = :cashSales, gpay_sales = :gpaySales, bills = :bills, cash_expenses = :cashExpenses
        WHERE day = :day AND closed_at IS NULL
        """,
    )
    suspend fun close(day: String, closedAt: Long, closedBy: String, counted: Long, cashSales: Long, gpaySales: Long, bills: Int, cashExpenses: Long): Int

    @Query("UPDATE business_day SET counted_cash = :counted WHERE day = :day AND closed_at IS NOT NULL")
    suspend fun correctCount(day: String, counted: Long): Int

    /** [prefix] is a month ("2026-10") or a single day ("2026-10-04"). */
    @Query(
        """
        SELECT day, COALESCE(SUM(cash_amt), 0) AS cash, COALESCE(SUM(gpay_amt), 0) AS gpay, COUNT(*) AS bills,
            COALESCE((SELECT SUM(l.qty * (l.unit_price * 100 - l.unit_cost_paise)) FROM bill_line l JOIN bill p ON p.id = l.bill_id WHERE p.status = 'PAID' AND p.day = bill.day), 0) AS margin
        FROM bill WHERE status = 'PAID' AND day LIKE :prefix || '%' GROUP BY day ORDER BY day
        """,
    )
    fun observeSales(prefix: String): Flow<List<DaySalesRow>>

    @Query(
        """
        SELECT day, COALESCE(SUM(cash_amt), 0) AS cash, COALESCE(SUM(gpay_amt), 0) AS gpay, COUNT(*) AS bills,
            COALESCE((SELECT SUM(l.qty * (l.unit_price * 100 - l.unit_cost_paise)) FROM bill_line l JOIN bill p ON p.id = l.bill_id WHERE p.status = 'PAID' AND p.day = bill.day), 0) AS margin
        FROM bill WHERE status = 'PAID' AND day = :day GROUP BY day
        """,
    )
    suspend fun salesOn(day: String): DaySalesRow?

    @Query(
        """
        SELECT l.name AS name, SUM(l.qty) AS pcs, SUM(l.qty * l.unit_price) AS amount, SUM(l.qty * (l.unit_price * 100 - l.unit_cost_paise)) AS margin
        FROM bill_line l JOIN bill b ON b.id = l.bill_id
        WHERE b.status = 'PAID' AND b.day LIKE :prefix || '%'
        GROUP BY l.name ORDER BY pcs DESC, amount DESC
        """,
    )
    fun observeItemSales(prefix: String): Flow<List<ItemSalesRow>>

}
