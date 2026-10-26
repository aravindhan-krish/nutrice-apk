package com.nutrice.pos.backup

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.nutrice.pos.data.AppDatabase
import com.nutrice.pos.data.BillRepository
import com.nutrice.pos.domain.CartLine
import com.nutrice.pos.domain.PayMethod
import com.nutrice.pos.domain.Payment
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.LocalDateTime
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
// plain Application: NutriceApp would open and seed the same nutrice.db file alongside the test
@Config(sdk = [35], application = Application::class)
class BackupManagerTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var db: AppDatabase
    private lateinit var dir: File
    private lateinit var backups: BackupManager
    private var clock = LocalDateTime.of(2026, 10, 4, 21, 30)

    private fun openDb() = Room.databaseBuilder(context, AppDatabase::class.java, DB_NAME).allowMainThreadQueries().build()

    @Before
    fun setUp() = runBlocking {
        context.deleteDatabase(DB_NAME)
        db = openDb()
        db.seedMenuIfEmpty()
        dir = File(context.cacheDir, "backups-test").apply { deleteRecursively() }
        backups = BackupManager(context, { db }, DirBackupStore(dir)) { clock }
    }

    @After
    fun tearDown() {
        runCatching { db.close() }
        context.deleteDatabase(DB_NAME)
    }

    private suspend fun sellMango() {
        val mango = db.itemDao().observeVisible().first().first { it.item.name == "Mango" }.item
        BillRepository(db) { clock }.save(listOf(CartLine(mango.id, mango.name, mango.price, 1)), Payment(PayMethod.CASH, 25, 0), "Staff")
    }

    private fun billCount(d: AppDatabase) = runBlocking { d.billDao().billsIn("2026").size }

    @Test
    fun backupIsAZipOfTheDatabase() = runBlocking {
        sellMango()
        val file = backups.backupNow()
        assertEquals("nutrice-20261004-213000.zip", file.name)
        val names = ZipInputStream(File(dir, file.name).inputStream()).use { z -> generateSequence { z.nextEntry }.map { it.name }.toList() }
        assertTrue(DB_NAME in names)
        assertEquals(1, backups.list().size)
    }

    @Test
    fun onlyTheNewestThirtyAreKept() = runBlocking {
        repeat(32) {
            clock = clock.plusSeconds(1)
            backups.backupNow()
        }
        val kept = backups.list()
        assertEquals(30, kept.size)
        assertEquals("nutrice-20261004-213032.zip", kept.first().name)
        assertEquals("nutrice-20261004-213003.zip", kept.last().name)
    }

    @Test
    fun restoreBringsBackTheBackedUpDataAndSavesTheCurrentFirst() = runBlocking {
        sellMango()
        val file = backups.backupNow()
        clock = clock.plusMinutes(1)
        sellMango()
        assertEquals(2, billCount(db))

        backups.restore({ File(dir, file.name).inputStream() }, AppDatabase.VERSION)

        db = openDb()
        assertEquals(1, billCount(db))
        assertEquals(2, backups.list().size) // the safety backup of the 2-bill state
    }

    @Test
    fun uploadedPhotosComeBackOnRestore() = runBlocking {
        val photo = File(photosDir(context).apply { deleteRecursively(); mkdirs() }, "0a1b-2c.jpg").apply { writeText("jpeg") }
        val file = backups.backupNow()
        photo.delete()

        backups.restore({ File(dir, file.name).inputStream() }, AppDatabase.VERSION)

        assertEquals("jpeg", photo.readText())
    }

    @Test
    fun foreignFilesAreRefusedBeforeAnythingChanges() = runBlocking {
        sellMango()
        val slip = ByteArrayOutputStream().also { bytes ->
            ZipOutputStream(bytes).use { it.putNextEntry(ZipEntry("../../evil.db")); it.write(1); it.closeEntry() }
        }.toByteArray()
        assertTrue(runCatching { backups.restore({ ByteArrayInputStream(slip) }, AppDatabase.VERSION) }.isFailure)
        assertTrue(runCatching { backups.restore({ ByteArrayInputStream(ByteArray(64) { 7 }) }, AppDatabase.VERSION) }.isFailure)
        assertEquals(1, billCount(db))
        assertEquals(0, backups.list().size)
    }

    @Test
    fun backupFromANewerAppIsRefused() = runBlocking {
        val file = backups.backupNow()
        assertTrue(runCatching { backups.verify({ File(dir, file.name).inputStream() }, currentVersion = AppDatabase.VERSION - 1) }.isFailure)
    }
}
