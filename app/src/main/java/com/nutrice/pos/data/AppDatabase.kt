package com.nutrice.pos.data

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
    // v2: expense, fixed_cost, setting tables and stock_move.unit_cost; v3: business_day. Existing data is kept.
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3)],
)
abstract class AppDatabase : RoomDatabase() {
    companion object {
        const val VERSION = 3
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
                ItemEntity(name = m.name, category = m.category.name, price = m.price, color = m.color, sort = i)
            },
        )
    }
}
