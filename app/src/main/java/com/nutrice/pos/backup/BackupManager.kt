package com.nutrice.pos.backup

import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import androidx.core.content.FileProvider
import androidx.room.withTransaction
import com.nutrice.pos.data.AppDatabase
import java.io.File
import java.io.InputStream
import java.io.IOException
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

const val DB_NAME = "nutrice.db"
private const val WAL_NAME = "$DB_NAME-wal"
private const val KEEP = 30
private const val PHOTOS = "photos"
private val PHOTO_ENTRY = Regex("$PHOTOS/[0-9a-f-]+\\.jpg")

/** Owner-uploaded flavour photos, one JPEG per item, saved inside backups next to the database. */
fun photosDir(context: Context): File = File(context.filesDir, PHOTOS)

data class BackupFile(val name: String, val uri: Uri, val sizeBytes: Long)

/** Where backup zips live. Names sort by time: nutrice-20261004-213000.zip. */
interface BackupStore {
    fun save(name: String, from: File): BackupFile
    /** Newest first. */
    fun list(): List<BackupFile>
    fun delete(file: BackupFile)
    /** A uri other apps can read through the share sheet. */
    fun shareUri(file: BackupFile): Uri
}

/** Android 10+: Documents/NutriceBackup, visible in the Files app and kept if the app is uninstalled. */
@RequiresApi(Build.VERSION_CODES.Q)
class MediaStoreBackupStore(private val resolver: ContentResolver) : BackupStore {
    private val collection = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
    private val relPath = Environment.DIRECTORY_DOCUMENTS + "/NutriceBackup/"

    override fun save(name: String, from: File): BackupFile {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/zip")
            put(MediaStore.MediaColumns.RELATIVE_PATH, relPath)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = resolver.insert(collection, values) ?: error("Could not create $name")
        try {
            resolver.openOutputStream(uri)!!.use { out -> from.inputStream().use { it.copyTo(out) } }
            resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            throw e
        }
        return BackupFile(name, uri, from.length())
    }

    override fun list(): List<BackupFile> {
        val projection = arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME, MediaStore.MediaColumns.SIZE)
        val where = "${MediaStore.MediaColumns.RELATIVE_PATH} = ? AND ${MediaStore.MediaColumns.DISPLAY_NAME} LIKE 'nutrice-%.zip'"
        return resolver.query(collection, projection, where, arrayOf(relPath), "${MediaStore.MediaColumns.DISPLAY_NAME} DESC")?.use { c ->
            buildList {
                while (c.moveToNext()) add(BackupFile(c.getString(1), Uri.withAppendedPath(collection, c.getLong(0).toString()), c.getLong(2)))
            }
        } ?: emptyList()
    }

    override fun delete(file: BackupFile) {
        resolver.delete(file.uri, null, null)
    }

    override fun shareUri(file: BackupFile): Uri = file.uri
}

/**
 * A plain folder. Used on Android 8 and 9 (the app's own external folder, removed on uninstall, so share
 * backups off the phone there) and in tests.
 */
class DirBackupStore(private val dir: File, private val shareAs: (File) -> Uri = Uri::fromFile) : BackupStore {
    override fun save(name: String, from: File): BackupFile {
        dir.mkdirs()
        val target = File(dir, name)
        from.copyTo(target, overwrite = true)
        return BackupFile(name, Uri.fromFile(target), target.length())
    }

    override fun list(): List<BackupFile> =
        dir.listFiles { f -> f.name.startsWith("nutrice-") && f.name.endsWith(".zip") }.orEmpty()
            .sortedByDescending { it.name }
            .map { BackupFile(it.name, Uri.fromFile(it), it.length()) }

    override fun delete(file: BackupFile) {
        File(dir, file.name).delete()
    }

    override fun shareUri(file: BackupFile): Uri = shareAs(File(dir, file.name))
}

fun defaultBackupStore(context: Context): BackupStore =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        MediaStoreBackupStore(context.contentResolver)
    } else {
        DirBackupStore(File(context.getExternalFilesDir(null) ?: context.filesDir, "NutriceBackup")) {
            FileProvider.getUriForFile(context, "${context.packageName}.files", it)
        }
    }

class RestoreException(
    val restartRequired: Boolean,
    val previousDataRestored: Boolean,
    message: String,
    cause: Throwable,
) : IOException(message, cause)

private val DATABASE_FILES = listOf(DB_NAME, WAL_NAME, "$DB_NAME-shm")
private fun rollbackDir(context: Context) = File(context.filesDir, "restore-rollback")

/** Runs before Room opens: an interrupted replacement always returns to the previous complete state. */
fun recoverPendingRestore(context: Context, removeJournal: (File) -> Unit = { it.deleteRecursively() }) {
    val rollback = rollbackDir(context)
    if (!File(rollback, "ready").exists()) return
    check(File(rollback, DB_NAME).isFile && File(rollback, PHOTOS).isDirectory) { "Restore recovery is incomplete. Keep the safety backup and contact the owner before recording sales." }
    DATABASE_FILES.forEach { name ->
        val previous = File(rollback, name)
        val live = context.getDatabasePath(name)
        if (previous.exists()) previous.copyTo(live, overwrite = true)
        else check(!live.exists() || live.delete()) { "Could not remove incomplete $name" }
    }
    val livePhotos = photosDir(context)
    check(!livePhotos.exists() || livePhotos.deleteRecursively()) { "Could not remove incomplete photos" }
    check(File(rollback, PHOTOS).copyRecursively(livePhotos, overwrite = true)) { "Could not recover previous photos" }
    // The marker goes first: if the app dies while the rest is deleted, the next launch must not see a half-empty journal as pending.
    check(File(rollback, "ready").delete()) { "Could not finish restore recovery" }
    removeJournal(rollback)
}

class BackupManager(
    private val context: Context,
    private val db: () -> AppDatabase,
    private val store: BackupStore,
    private val installFile: (File, File) -> Unit = { from, to -> from.copyTo(to, overwrite = true); Unit },
    private val now: () -> LocalDateTime = LocalDateTime::now,
) {
    private val dbFile get() = context.getDatabasePath(DB_NAME)
    private val stamp = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")
    private val mutex = Mutex()

    suspend fun list(): List<BackupFile> = withContext(Dispatchers.IO) { store.list() }

    fun shareUri(file: BackupFile): Uri = store.shareUri(file)

    /** Zips the database, saves it, and keeps only the newest 30. */
    suspend fun backupNow(): BackupFile = mutex.withLock { createBackup() }

    private suspend fun createBackup(): BackupFile = withContext(Dispatchers.IO) {
        val tmp = File(context.cacheDir, "backup-tmp.zip")
        val room = db()
        // holding the write lock means no commit or checkpoint can change the files while they are copied
        room.withTransaction {
            ZipOutputStream(tmp.outputStream()).use { zip ->
                zip.add(DB_NAME, dbFile)
                File(dbFile.path + "-wal").takeIf { it.exists() }?.let { zip.add(WAL_NAME, it) }
                photosDir(context).listFiles().orEmpty().forEach { zip.add("$PHOTOS/${it.name}", it) }
            }
        }
        try {
            val saved = store.save("nutrice-${now().format(stamp)}.zip", tmp)
            store.list().drop(KEEP).forEach(store::delete)
            saved
        } finally {
            tmp.delete()
        }
    }

    /**
     * Checks a backup before anything is replaced. Returns the database version inside it.
     * Throws if it is not a Nutrice backup or was made by a newer app.
     */
    suspend fun verify(open: () -> InputStream, currentVersion: Int): Int = mutex.withLock { verifyBackup(open, currentVersion) }

    private suspend fun verifyBackup(open: () -> InputStream, currentVersion: Int): Int = withContext(Dispatchers.IO) {
        val dir = unzip(open, File(context.cacheDir, "restore-check"))
        val version = SQLiteDatabase.openDatabase(File(dir, DB_NAME).path, null, SQLiteDatabase.OPEN_READONLY).use { sql ->
            sql.rawQuery("PRAGMA quick_check", null).use { c ->
                check(c.moveToFirst() && c.getString(0) == "ok") { "The backup database is damaged" }
            }
            sql.rawQuery("SELECT count(*) FROM sqlite_master WHERE type = 'table' AND name IN ('item', 'bill')", null).use { c ->
                c.moveToFirst()
                require(c.getInt(0) == 2) { "This is not a Nutrice backup" }
            }
            sql.version
        }
        require(version in 1..currentVersion) { "This backup was made by a newer version of the app" }
        version
    }

    /**
     * Replaces the live database with the backup. The current data is backed up first. The app must restart
     * afterwards (the open database is closed here and cannot be used again).
     */
    suspend fun restore(open: () -> InputStream, currentVersion: Int) = mutex.withLock {
        verifyBackup(open, currentVersion)
        val safety = createBackup()
        withContext(NonCancellable + Dispatchers.IO) {
            val staged = File(context.cacheDir, "restore-check")
            val rollback = rollbackDir(context)
            check(!File(rollback, "ready").exists()) { "Restart the app to finish the previous restore recovery" }
            check(!rollback.exists() || rollback.deleteRecursively()) { "Could not prepare restore recovery" }
            check(rollback.mkdirs()) { "Could not prepare restore recovery" }
            var ready = false
            db().close()
            try {
                DATABASE_FILES.forEach { name ->
                    context.getDatabasePath(name).takeIf { it.exists() }?.copyTo(File(rollback, name))
                }
                val oldPhotos = photosDir(context)
                if (oldPhotos.exists()) check(oldPhotos.copyRecursively(File(rollback, PHOTOS))) { "Could not preserve current photos" }
                else check(File(rollback, PHOTOS).mkdirs()) { "Could not preserve current photos" }
                File(rollback, "ready").outputStream().use { out -> out.write(1); out.fd.sync() }
                ready = true
                DATABASE_FILES.forEach { name ->
                    val from = File(staged, name)
                    val to = context.getDatabasePath(name)
                    if (from.exists()) installFile(from, to)
                    else check(!to.exists() || to.delete()) { "Could not remove old $name" }
                }
                val livePhotos = photosDir(context)
                check(!livePhotos.exists() || livePhotos.deleteRecursively()) { "Could not replace photos" }
                check(livePhotos.mkdirs()) { "Could not create restored photos" }
                File(staged, PHOTOS).listFiles().orEmpty().forEach { installFile(it, File(livePhotos, it.name)) }
                // The journal is removed only after database and photos have both been installed.
                check(File(rollback, "ready").delete()) { "Could not finish restore" }
                rollback.deleteRecursively()
                staged.deleteRecursively()
            } catch (e: Exception) {
                val recovered = if (ready) runCatching { recoverPendingRestore(context) }.isSuccess else true
                throw RestoreException(
                    restartRequired = true,
                    previousDataRestored = recovered,
                    message = if (recovered) "Restore failed. Previous data was restored. Restart the app before continuing."
                    else "Restore failed and recovery could not finish. Keep safety backup ${safety.name}. Restart to retry recovery; do not record new sales until it succeeds.",
                    cause = e,
                )
            }
        }
    }

    private fun ZipOutputStream.add(name: String, file: File) {
        putNextEntry(ZipEntry(name))
        file.inputStream().use { it.copyTo(this) }
        closeEntry()
    }

    /** Only the two known file names and plain photo names are accepted, so a crafted zip cannot write anywhere else. */
    private fun unzip(open: () -> InputStream, dir: File): File {
        dir.deleteRecursively()
        File(dir, PHOTOS).mkdirs()
        ZipInputStream(open()).use { zip ->
            generateSequence { zip.nextEntry }.forEach { e ->
                require(e.name == DB_NAME || e.name == WAL_NAME || PHOTO_ENTRY.matches(e.name)) { "This is not a Nutrice backup" }
                File(dir, e.name).outputStream().use { zip.copyTo(it) }
            }
        }
        require(File(dir, DB_NAME).exists()) { "This is not a Nutrice backup" }
        return dir
    }
}
