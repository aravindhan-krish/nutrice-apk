package com.nutrice.pos.data

import com.nutrice.pos.domain.Category
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.room.migration.AutoMigrationSpec
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import com.nutrice.pos.domain.MenuSeed

@Database(
    entities = [
        ItemEntity::class, BillEntity::class, BillLineEntity::class, StockMoveEntity::class, CounterEntity::class,
        ExpenseEntity::class, FixedCostEntity::class, SettingEntity::class, BusinessDayEntity::class,
    ],
    version = AppDatabase.VERSION,
    exportSchema = true,
    // v2: expense, fixed_cost, setting tables and stock_move.unit_cost; v3: business_day; v4: bill_line.unit_cost_paise;
    // v5: item.type and item.photo; v6: idempotent checkout identity; v7: covering indexes for stock sums. Existing data is kept.
    autoMigrations = [
        AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4, spec = AppDatabase.BackfillCost::class),
        AutoMigration(from = 4, to = 5, spec = AppDatabase.BackfillType::class),
        AutoMigration(from = 5, to = 6),
        AutoMigration(from = 6, to = 7),
    ],
)
abstract class AppDatabase : RoomDatabase() {
    companion object {
        const val VERSION = 7
    }

    /** Kulfi rate items become type Kulfi; everything else keeps the Ice Cream default. */
    class BackfillType : AutoMigrationSpec {
        override fun onPostMigrate(db: SupportSQLiteDatabase) {
            db.execSQL("UPDATE item SET type = 'Kulfi' WHERE category = '${Category.KULFI.name}'")
        }
    }

    /** Bills saved before v4 get the buying price of their item's rate, so past months show real profit too. */
    class BackfillCost : AutoMigrationSpec {
        override fun onPostMigrate(db: SupportSQLiteDatabase) {
            val byCategory = Category.entries.joinToString(" ") { "WHEN '${it.name}' THEN ${it.costPaise}" }
            db.execSQL("UPDATE bill_line SET unit_cost_paise = CASE (SELECT category FROM item WHERE item.id = bill_line.item_id) $byCategory ELSE 0 END")
        }
    }

    abstract fun itemDao(): ItemDao
    abstract fun billDao(): BillDao
    abstract fun stockDao(): StockDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun settingsDao(): SettingsDao
    abstract fun dayDao(): DayDao

    /** Fills the menu on first launch only. */
    suspend fun seedMenuIfEmpty() {
        val dao = itemDao()
        if (dao.count() > 0) return
        dao.insertAll(
            MenuSeed.items.mapIndexed { i, m ->
                ItemEntity(name = m.name, category = m.category.name, price = m.price, color = m.color, sort = i,
                    type = if (m.category == Category.KULFI) "Kulfi" else "Ice Cream")
            },
        )
    }
}
