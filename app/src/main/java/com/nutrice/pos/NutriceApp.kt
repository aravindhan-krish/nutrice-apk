package com.nutrice.pos

import com.nutrice.pos.ui.billing.prewarmImages
import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.room.Room
import com.nutrice.pos.backup.BackupManager
import com.nutrice.pos.backup.DB_NAME
import com.nutrice.pos.backup.defaultBackupStore
import com.nutrice.pos.data.AppDatabase
import com.nutrice.pos.data.BillRepository
import com.nutrice.pos.data.DayRepository
import com.nutrice.pos.data.ExpenseRepository
import com.nutrice.pos.data.SettingKey
import com.nutrice.pos.data.StockRepository
import com.nutrice.pos.domain.Role
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Holds the app's single database, repositories and who is signed in. */
class NutriceApp : Application() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var db: AppDatabase
        private set
    lateinit var bills: BillRepository
        private set
    lateinit var stock: StockRepository
        private set
    lateinit var expenses: ExpenseRepository
        private set
    lateinit var days: DayRepository
        private set
    lateinit var backups: BackupManager
        private set

    /** Key/value settings; null until first loaded, so the app never shows unlocked before PINs are known. */
    lateinit var settings: StateFlow<Map<String, String>?>
        private set

    /** Null = locked. Set by the PIN screen; tapping the logo locks again. */
    val role = MutableStateFlow<Role?>(null)

    override fun onCreate() {
        super.onCreate()
        db = Room.databaseBuilder(this, AppDatabase::class.java, DB_NAME).build()
        bills = BillRepository(db)
        stock = StockRepository(db)
        expenses = ExpenseRepository(db)
        days = DayRepository(db)
        backups = BackupManager(this, { db }, defaultBackupStore(this))
        settings = db.settingsDao().observeAll()
            .map { rows -> rows.associate { it.key to it.value } }
            .stateIn(scope, SharingStarted.Eagerly, null)
        scope.launch { db.seedMenuIfEmpty() }
        scope.launch { prewarmImages(this@NutriceApp, db.itemDao().photos()) }
    }

    /** With no owner PIN set yet, the app is open and everyone acts as owner. */
    fun effectiveRole(settings: Map<String, String>, role: Role?): Role? =
        if (settings[SettingKey.OWNER_PIN] == null) Role.OWNER else role

    /** Name recorded on bills and day open/close. */
    fun signedInLabel(): String = effectiveRole(settings.value.orEmpty(), role.value)?.label ?: Role.STAFF.label

    /**
     * Relaunches the app in a fresh process, needed after a restore replaced the database file.
     * [from] must be the visible activity: Android 14+ blocks launches from a background or dead process.
     */
    fun restart(from: Context) {
        val launch = packageManager.getLaunchIntentForPackage(packageName)!!.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        from.startActivity(launch)
        Runtime.getRuntime().exit(0)
    }
}
