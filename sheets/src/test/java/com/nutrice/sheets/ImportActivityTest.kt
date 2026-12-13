package com.nutrice.sheets

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.Signature
import android.net.Uri
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.nutrice.sheetdata.Figures
import com.nutrice.sheetdata.SheetDay
import com.nutrice.sheetdata.Transfer
import com.nutrice.sheetdata.TransferContract as Contract
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ImportActivityTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val date = LocalDate.of(2026, 11, 14)
    private val source = UUID.randomUUID()
    private val uri = Uri.parse("content://${Contract.POS}.files/sheet_transfers/report.json")

    @Before fun installMatchingPos() {
        val packages = shadowOf(context.packageManager)
        val signature = Signature(byteArrayOf(1, 2, 3))
        packages.getInternalMutablePackageInfo(Contract.SHEETS).signatures = arrayOf(signature)
        packages.installPackage(PackageInfo().apply {
            packageName = Contract.POS
            signatures = arrayOf(signature)
        })
    }

    @Test fun `trusted export refreshes saved days without asking for a legacy PIN`() {
        context.getSharedPreferences("owner", Context.MODE_PRIVATE).edit().putString("pin", "legacy-pin").commit()
        Archive(context).use { it.save(Transfer(source, 1, listOf(day(date, 100)))) }
        val report = Transfer(source, 2, listOf(day(date, 1500), day(date.plusDays(1), 2000)))

        import(report.encode()) { activity ->
            assertEquals(Activity.RESULT_OK, shadowOf(activity).resultCode)
            assertEquals(date.plusDays(1), activity.importedDate)
            assertNull(activity.pending)
            assertEquals(3500L, activity.archive.days(YearMonth.from(date)).sumOf { it.figures.sales })
        }
    }

    @Test fun `different POS installation still needs confirmation before replacing reports`() {
        Archive(context).use { it.save(Transfer(source, 1, listOf(day(date, 100)))) }
        val replacement = Transfer(UUID.randomUUID(), 1, listOf(day(date, 2000)))

        import(replacement.encode()) { activity ->
            assertEquals(replacement.source, activity.pending?.source)
            assertEquals(source, activity.previousSource)
            assertNull(activity.importedDate)
            assertEquals(100L, activity.archive.day(date)?.figures?.sales)
        }
    }

    @Test fun `untrusted caller cannot import even without an app lock`() {
        import(Transfer(source, 1, listOf(day(date, 2000))).encode(), "another.app") { activity ->
            assertTrue(activity.isFinishing)
            assertEquals(Activity.RESULT_CANCELED, shadowOf(activity).resultCode)
            assertNull(activity.archive.source())
        }
    }

    @Test fun `malformed import leaves the saved archive untouched`() {
        Archive(context).use { it.save(Transfer(source, 1, listOf(day(date, 100)))) }
        import("{}".toByteArray()) { activity ->
            assertTrue(activity.isFinishing)
            assertEquals(Activity.RESULT_CANCELED, shadowOf(activity).resultCode)
            assertNotNull(shadowOf(activity).resultIntent.getStringExtra(Contract.ERROR))
            assertEquals(100L, activity.archive.day(date)?.figures?.sales)
        }
    }

    private fun import(bytes: ByteArray, caller: String = Contract.POS, check: (ImportActivity) -> Unit) {
        shadowOf(context.contentResolver).registerInputStream(uri, bytes.inputStream())
        val intent = Intent(Contract.ACTION).setDataAndType(uri, Contract.MIME)
        val controller = Robolectric.buildActivity(ImportActivity::class.java, intent)
        val activity = controller.get()
        shadowOf(activity).setCallingPackage(caller)
        try {
            controller.create().start().resume()
            val deadline = System.nanoTime() + 10_000_000_000L
            while (activity.busy && System.nanoTime() < deadline) {
                shadowOf(Looper.getMainLooper()).idle()
                Thread.sleep(10)
            }
            shadowOf(Looper.getMainLooper()).idle()
            assertFalse("Import did not finish", activity.busy)
            check(activity)
        } finally {
            controller.pause().stop().destroy()
            activity.archive.close()
        }
    }

    private fun day(date: LocalDate, cash: Long) = SheetDay(date, Figures(cash, 0, 0, 0, 0), emptyMap())
}
