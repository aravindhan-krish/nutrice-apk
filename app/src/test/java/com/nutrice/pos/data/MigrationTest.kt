package com.nutrice.pos.data

import android.content.Context
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), AppDatabase::class.java)

    // absolute path: on Windows the helper compares the bare name with the full path and refuses it
    private val dbPath get() = ApplicationProvider.getApplicationContext<Context>().getDatabasePath("migrate.db").absolutePath

    @Test
    fun v1BillsAndStockSurviveUpgradeToLatest() {
        helper.createDatabase(dbPath, 1).use { db ->
            db.execSQL("INSERT INTO item(id, name, category, price, color, low_stock, sort, hidden) VALUES (1, 'Mango', 'P25', 25, 0, 5, 0, 0)")
            db.execSQL("INSERT INTO item(id, name, category, price, color, low_stock, sort, hidden) VALUES (2, 'Mava Kulfi', 'KULFI', 40, 0, 5, 1, 0)")
            db.execSQL(
                "INSERT INTO bill(id, bill_no, day, created_at, staff, total, discount, method, cash_amt, gpay_amt, status) " +
                    "VALUES (1, 'NP-2026-000001', '2026-10-04', 0, 'Counter', 50, 0, 'CASH', 50, 0, 'PAID')",
            )
            db.execSQL("INSERT INTO stock_move(item_id, day, qty, type, created_at) VALUES (1, '2026-10-04', -2, 'SALE', 0)")
            db.execSQL("INSERT INTO bill_line(bill_id, item_id, name, unit_price, qty) VALUES (1, 1, 'Mango', 25, 2)")
        }

        helper.runMigrationsAndValidate(dbPath, AppDatabase.VERSION, true).use { db ->
            db.query("SELECT bill_no, total, checkout_id FROM bill").use { c ->
                c.moveToFirst()
                assertEquals("NP-2026-000001", c.getString(0))
                assertEquals(50, c.getInt(1))
                assertEquals(true, c.isNull(2))
            }
            db.query("SELECT SUM(qty), MAX(unit_cost) FROM stock_move").use { c ->
                c.moveToFirst()
                assertEquals(-2, c.getInt(0))
                assertEquals(true, c.isNull(1))
            }
            db.query("SELECT COUNT(*) FROM expense").use { c -> c.moveToFirst(); assertEquals(0, c.getInt(0)) }
            // old bills pick up their rate's buying price: a ₹25 Mango cost ₹15
            db.query("SELECT unit_cost_paise FROM bill_line").use { c -> c.moveToFirst(); assertEquals(1500, c.getInt(0)) }
            db.query("SELECT group_concat(type) FROM (SELECT type FROM item ORDER BY id)").use { c -> c.moveToFirst(); assertEquals("Ice Cream,Kulfi", c.getString(0)) }
            db.query("SELECT COUNT(*) FROM business_day").use { c -> c.moveToFirst(); assertEquals(0, c.getInt(0)) }
        }
    }

    @Test
    fun v5UpgradePreservesRecordsAndAddsUniqueNullableCheckoutIdentity() {
        helper.createDatabase(dbPath, 5).use { db ->
            db.execSQL("INSERT INTO bill(id, bill_no, day, created_at, staff, total, discount, method, cash_amt, gpay_amt, status) VALUES (1, 'OLD-1', '2026-10-04', 0, 'Staff', 25, 0, 'CASH', 25, 0, 'PAID')")
            db.execSQL("INSERT INTO bill(id, bill_no, day, created_at, staff, total, discount, method, cash_amt, gpay_amt, status) VALUES (2, 'OLD-2', '2026-10-04', 0, 'Staff', 25, 0, 'CASH', 25, 0, 'PAID')")
        }
        helper.runMigrationsAndValidate(dbPath, AppDatabase.VERSION, true).use { db ->
            db.query("SELECT COUNT(*) FROM bill WHERE checkout_id IS NULL").use { c -> c.moveToFirst(); assertEquals(2, c.getInt(0)) }
            db.execSQL("UPDATE bill SET checkout_id = 'same-attempt' WHERE id = 1")
            assertEquals(true, runCatching { db.execSQL("UPDATE bill SET checkout_id = 'same-attempt' WHERE id = 2") }.isFailure)
        }
    }
}
