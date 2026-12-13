package com.nutrice.pos.ui.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.ui.graphics.ImageBitmap
import com.nutrice.pos.backup.photosDir
import com.nutrice.pos.ui.billing.itemPhoto
import com.nutrice.pos.ui.billing.uploadedPhoto
import com.nutrice.pos.ui.SoftDialogMotion
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.os.Environment
import android.provider.DocumentsContract
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.room.withTransaction
import com.nutrice.pos.NutriceApp
import com.nutrice.pos.backup.BackupFile
import com.nutrice.pos.data.AppDatabase
import com.nutrice.pos.data.FixedCostEntity
import com.nutrice.pos.data.ItemEntity
import com.nutrice.pos.data.SettingKey
import com.nutrice.pos.domain.Category
import com.nutrice.pos.domain.FixedCostKind
import com.nutrice.pos.domain.costPaiseOf
import com.nutrice.pos.domain.marginCostPaise
import com.nutrice.pos.domain.rupees
import com.nutrice.pos.domain.rupeesPaise
import com.nutrice.pos.ui.billing.CategoryTabs
import com.nutrice.pos.ui.billing.menuGroup
import com.nutrice.pos.ui.billing.menuGroups
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.nutrice.pos.ui.ChoicePills
import com.nutrice.pos.ui.DatePickText
import com.nutrice.pos.ui.NumberField
import com.nutrice.pos.ui.ScreenFrame
import com.nutrice.pos.ui.theme.Nutrice
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import com.nutrice.pos.domain.Pin
import com.nutrice.pos.ui.PinField

data class RestoreNotice(val success: Boolean, val message: String)

class SettingsViewModel(private val app: NutriceApp) : ViewModel() {
    private val db: AppDatabase = app.db
    val items: StateFlow<List<ItemEntity>> = db.itemDao().observeAll().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val fixedCosts: StateFlow<List<FixedCostEntity>> = db.settingsDao().observeFixedCosts().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()
    private val _saving = MutableStateFlow(false)
    val saving = _saving.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()
    private val _completed = MutableStateFlow<String?>(null)
    val completed = _completed.asStateFlow()
    private val _backups = MutableStateFlow<List<BackupFile>?>(null)
    val backups = _backups.asStateFlow()
    private val _backupBusy = MutableStateFlow(false)
    val backupBusy = _backupBusy.asStateFlow()
    private val _backupStatus = MutableStateFlow<String?>(null)
    val backupStatus = _backupStatus.asStateFlow()
    private val _restoreFrom = MutableStateFlow<Uri?>(null)
    val restoreFrom = _restoreFrom.asStateFlow()
    private val _restoring = MutableStateFlow(false)
    val restoring = _restoring.asStateFlow()
    private val _restoreNotice = MutableStateFlow<RestoreNotice?>(null)
    val restoreNotice = _restoreNotice.asStateFlow()

    private fun openBackup(uri: Uri) = { app.contentResolver.openInputStream(uri) ?: error("Cannot open the backup file") }

    fun refreshBackups() = viewModelScope.launch {
        runCatching { app.backups.list() }
            .onSuccess { _backups.value = it }
            .onFailure { _backupStatus.value = "Could not list backups: ${it.message}" }
    }

    fun backUp() {
        if (_backupBusy.value) return
        _backupBusy.value = true
        viewModelScope.launch {
            _backupStatus.value = runCatching { app.backups.backupNow() }
                .fold({ "Backed up: ${it.name}" }, { "Backup failed: ${it.message}" })
            runCatching { app.backups.list() }.onSuccess { _backups.value = it }
            _backupBusy.value = false
        }
    }

    fun prepareRestore(uri: Uri) {
        if (_backupBusy.value) return
        _backupBusy.value = true
        viewModelScope.launch {
            runCatching { app.backups.verify(openBackup(uri), AppDatabase.VERSION) }
                .onSuccess { _restoreFrom.value = uri }
                .onFailure { _backupStatus.value = "Cannot restore: ${it.message}" }
            _backupBusy.value = false
        }
    }

    fun cancelRestore() { _restoreFrom.value = null }

    fun restore() {
        val uri = _restoreFrom.value ?: return
        if (_backupBusy.value) return
        _backupBusy.value = true
        _restoring.value = true
        _restoreFrom.value = null
        viewModelScope.launch {
            runCatching { app.backups.restore(openBackup(uri), AppDatabase.VERSION) }
                .onSuccess { _restoreNotice.value = RestoreNotice(true, "Backup restored. Restarting the app.") }
                .onFailure {
                    if (it is com.nutrice.pos.backup.RestoreException && it.restartRequired) {
                        _restoreNotice.value = RestoreNotice(false, it.message ?: "Restore failed. Restart to recover the previous data.")
                    } else _backupStatus.value = "Restore failed: ${it.message}"
                }
            _restoring.value = false
            _backupBusy.value = false
        }
    }

    fun dismissMessage() { _message.value = null }
    fun beginEdit() { _error.value = null; _completed.value = null }
    fun dismissCompleted() { _completed.value = null }

    private fun act(done: String, form: String? = null, block: suspend () -> Unit) {
        if (_saving.value) return
        _saving.value = true
        _error.value = null
        viewModelScope.launch {
            runCatching { block() }
                .onSuccess { _message.value = done; _completed.value = form }
                .onFailure { _error.value = "Not saved: ${it.message}"; _message.value = _error.value }
            _saving.value = false
        }
    }

    fun setOwnerPin(pin: String) = act("Owner PIN saved", "ownerPin") {
        require(Pin.isValid(pin)) { "PIN must be 4 to 6 digits" }
        // PBKDF2 is slow on purpose; on the main thread it froze the Save tap
        db.settingsDao().put(SettingKey.OWNER_PIN, withContext(Dispatchers.Default) { Pin.hash(pin) })
    }

    fun removeOwnerPin() = act("Owner PIN removed: every action is open", "ownerPin") { db.settingsDao().remove(SettingKey.OWNER_PIN) }

    fun setText(key: String, value: String, label: String) = act("$label saved") { db.settingsDao().put(key, value.trim()) }

    fun addFixedCost(kind: FixedCostKind, amount: Long, from: LocalDate) = act("${kind.label} saved", "fixed:${kind.name}") {
        require(amount >= 0) { "Amount cannot be negative" }
        db.settingsDao().insertFixedCost(FixedCostEntity(kind = kind.name, monthlyAmount = amount, fromDate = from.toString()))
    }

    fun updateItem(item: ItemEntity, group: Category?, price: Long, photo: String?, margin: String? = null) = act("${item.name} updated", "item:${item.id}") {
        require(price in 1..MAX_MENU_PRICE) { "Enter a selling price from ₹1 to ${rupees(MAX_MENU_PRICE)}" }
        val paise = margin?.let { parseMenuMargin(it, price) }
        require(margin.isNullOrBlank() || paise != null) { "Enter a margin between ₹0 and ${rupees(price)}" }
        db.withTransaction {
            if (group != null) db.itemDao().setPriceGroup(item.id, group.name, price)
            else db.itemDao().setPrice(item.id, price)
            db.itemDao().setPhoto(item.id, photo)
            if (margin != null) {
                val key = SettingKey.itemMargin(item.id)
                if (paise == null) db.settingsDao().remove(key) else db.settingsDao().put(key, paise.toString())
            }
        }
    }

    fun setHidden(item: ItemEntity, hidden: Boolean) = act(if (hidden) "${item.name} hidden from billing" else "${item.name} shown on billing") {
        db.itemDao().setHidden(item.id, hidden)
    }

    fun setMenuMargin(item: ItemEntity, margin: String) = act("Item margin saved", "menuMargin") {
        val paise = parseMenuMargin(margin, item.price)
        require(paise != null) { "Enter a margin between ₹0 and ${rupees(item.price)}" }
        db.settingsDao().put(SettingKey.menuMargin(item.type, item.price), paise.toString())
    }

    /** A custom selling price keeps the selected group's buying cost for profit. */
    fun addItem(name: String, type: String, category: Category, price: Long, photo: String?) = act("$name added", "newItem") {
        require(name.isNotBlank()) { "Name is required" }
        require(type.isNotBlank()) { "Category name is required" }
        require(price in 1..MAX_MENU_PRICE) { "Enter a selling price from ₹1 to ${rupees(MAX_MENU_PRICE)}" }
        val dao = db.itemDao()
        // color is only the fallback circle when the photo file is missing
        dao.insert(ItemEntity(name = name.trim(), type = type.trim(), category = category.name, price = price, color = 0xFFF6A821, sort = dao.maxSort() + 1, photo = photo))
    }

    /** Shrinks the picked photo to a small JPEG in app storage and returns its file name; null if it could not be read. */
    suspend fun savePhoto(uri: Uri): String? {
        if (_saving.value) return null
        _saving.value = true
        _error.value = null
        try {
            return withContext(Dispatchers.IO) {
                val file = File(photosDir(app), "${UUID.randomUUID()}.jpg")
                try {
                    check(file.parentFile!!.isDirectory || file.parentFile!!.mkdirs()) { "Cannot create photo folder" }
                    val bitmap = decodeScaled(app.contentResolver, uri)
                    try {
                        file.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.JPEG, 85, it)) { "Cannot save photo" } }
                    } finally { bitmap.recycle() }
                    file.name
                } catch (e: Exception) {
                    file.delete()
                    if (e is CancellationException) throw e
                    _error.value = "Photo not added: ${e.message}"
                    _message.value = _error.value
                    null
                }
            }
        } finally { _saving.value = false }
    }
}

private const val PHOTO_PX = 512

private fun decodeScaled(cr: ContentResolver, uri: Uri): Bitmap {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        return ImageDecoder.decodeBitmap(ImageDecoder.createSource(cr, uri)) { d, info, _ ->
            val scale = maxOf(1, maxOf(info.size.width, info.size.height) / PHOTO_PX)
            d.setTargetSize(info.size.width / scale, info.size.height / scale)
            d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
    }
    // shortcut: Android 8 ignores the camera's EXIF rotation, so a photo may show sideways; add androidx.exifinterface if those tablets matter
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    cr.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, bounds) }
    val options = BitmapFactory.Options().apply { inSampleSize = maxOf(1, maxOf(bounds.outWidth, bounds.outHeight) / PHOTO_PX) }
    return cr.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, options) } ?: error("not an image")
}

private val typeSuggestions = listOf("Ice Cream", "Kulfi")

@Composable
fun SettingsScreen(modifier: Modifier = Modifier) {
    val app = LocalContext.current.applicationContext as NutriceApp
    val vm: SettingsViewModel = viewModel { SettingsViewModel(app) }
    val costs by vm.fixedCosts.collectAsStateWithLifecycle()
    val settings by app.settings.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(message) { message?.let { snackbar.showSnackbar(it); vm.dismissMessage() } }
    val s = settings ?: emptyMap()

    Box(modifier.fillMaxSize()) {
        ScreenFrame("Settings") {
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(Modifier.widthIn(max = 720.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) { OtherSections(s, costs, vm) }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(24.dp))
    }
}

/** Flavours and prices, opened from More (moved out of Settings). */
@Composable
fun MenuScreen(modifier: Modifier = Modifier) {
    val app = LocalContext.current.applicationContext as NutriceApp
    val vm: SettingsViewModel = viewModel { SettingsViewModel(app) }
    val items by vm.items.collectAsStateWithLifecycle()
    val settings by app.settings.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(message) { message?.let { snackbar.showSnackbar(it); vm.dismissMessage() } }
    // same tabs as Home, so the owner finds a flavour where the counter sees it
    var picked by rememberSaveable { mutableStateOf("Ice Cream · ₹25") }
    val groups = menuGroups(items)
    val tab = picked.takeIf { it in groups } ?: groups.firstOrNull().orEmpty()
    val shown = items.filter { it.menuGroup() == tab }

    Box(modifier.fillMaxSize()) {
        ScreenFrame("Menu") {
            Box(Modifier.weight(1f).fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 24.dp), contentAlignment = Alignment.TopCenter) {
                Card(Modifier.widthIn(max = 720.dp).fillMaxSize()) {
                    MenuHeader(tab, groups, items, { picked = it }, (typeSuggestions + items.map { it.type }).distinct(), settings.orEmpty(), vm)
                    LazyColumn(Modifier.weight(1f)) { menuRows(shown, settings.orEmpty(), vm) }
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(24.dp))
    }
}

@Composable
private fun Card(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = RoundedCornerShape(24.dp), color = Nutrice.Surface, border = BorderStroke(1.5.dp, Nutrice.Lilac), modifier = modifier) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
private fun Title(text: String) = Text(text, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = Nutrice.Ink)

@Composable
private fun MenuHeader(tab: String, groups: List<String>, items: List<ItemEntity>, onPick: (String) -> Unit, types: List<String>, settings: Map<String, String>, vm: SettingsViewModel) {
    var adding by rememberSaveable { mutableStateOf(false) }
    var addedGroup by rememberSaveable { mutableStateOf<String?>(null) }
    var editingMargin by rememberSaveable { mutableStateOf<String?>(null) }
    val saving by vm.saving.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val completed by vm.completed.collectAsStateWithLifecycle()
    LaunchedEffect(completed) {
        if (completed == "newItem") {
            adding = false
            addedGroup?.let(onPick)
            vm.dismissCompleted()
        }
        if (completed == "menuMargin") {
            editingMargin = null
            vm.dismissCompleted()
        }
    }
    // a new flavour starts in the tab on screen
    val first = items.firstOrNull { it.menuGroup() == tab }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Title("Menu")
            Box(Modifier.weight(1f))
            Button(onClick = { vm.beginEdit(); adding = true }, enabled = !saving, colors = ButtonDefaults.buttonColors(containerColor = Nutrice.Mango, contentColor = Nutrice.Plum)) {
                Text("+ Add flavour", fontWeight = FontWeight.Bold)
            }
        }
        CategoryTabs(tab, groups, items, onPick, sidePadding = 0.dp, onEditMargin = { group ->
            if (!saving) {
                vm.beginEdit()
                onPick(group)
                editingMargin = group
            }
        })
        Text("Double-tap a category to set its item margin.", fontSize = 12.sp, color = Nutrice.Muted)
    }
    val marginItems = items.filter { it.menuGroup() == editingMargin }
    marginItems.firstOrNull()?.let { item ->
        val savedCost = marginCostPaise(item.price, settings[SettingKey.menuMargin(item.type, item.price)])
        val currentCost = savedCost ?: marginItems.map { costPaiseOf(it.category) }.distinct().singleOrNull()
        MenuMarginDialog(item, currentCost, saving, error, onDismiss = { editingMargin = null },
            onSave = { vm.setMenuMargin(item, it) })
    }
    if (adding) {
        AddItemDialog(first?.let { groupOf(it) } ?: Category.P25, first?.price ?: Category.P25.price, first?.type ?: "Ice Cream", types, vm::savePhoto, saving, error,
            onDismiss = { adding = false },
            onSave = { name, type, category, price, photo ->
                addedGroup = "${type.trim()} · ₹$price"
                vm.addItem(name, type, category, price, photo)
            },
        )
    }
}

private val marginInput = Regex("[0-9]{1,6}(?:[.,][0-9]{1,2})?")

internal fun parseMenuMargin(text: String, price: Long): Long? {
    val value = text.trim()
    if (!marginInput.matches(value)) return null
    return value.replace(',', '.').toBigDecimal().movePointRight(2).longValueExact().takeIf { it in 0..(price * 100) }
}

@Composable
private fun MenuMarginDialog(item: ItemEntity, currentCost: Long?, saving: Boolean, error: String?, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    val initialMargin = currentCost?.let { item.price * 100 - it }?.takeIf { it >= 0 }
    var text by rememberSaveable(item.type, item.price) {
        mutableStateOf(initialMargin?.let { BigDecimal.valueOf(it, 2).stripTrailingZeros().toPlainString() }.orEmpty())
    }
    val margin = parseMenuMargin(text, item.price)
    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { SoftDialogMotion(); Text("Item margin") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(item.menuGroup(), fontWeight = FontWeight.SemiBold)
                Text("Applies to every flavour in this category on new bills.")
                OutlinedTextField(
                    value = text, onValueChange = { text = it }, label = { Text("Margin per item (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true, enabled = !saving, isError = text.isNotBlank() && margin == null,
                    supportingText = {
                        Text(if (margin == null) "Enter ₹0 to ${rupees(item.price)}, with up to two decimal places."
                        else "Buying price per item ${rupeesPaise(item.price * 100 - margin)}")
                    },
                )
                error?.let { Text(it, color = Nutrice.Danger) }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(text) }, enabled = margin != null && !saving) { Text(if (saving) "Saving…" else "Save margin") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !saving) { Text("Cancel") } },
    )
}

private fun groupOf(item: ItemEntity): Category? = Category.entries.firstOrNull { it.name == item.category }

private const val MAX_MENU_PRICE = 999_999L

internal fun parseMenuPrice(text: String): Long? = text.toLongOrNull()?.takeIf { it in 1..MAX_MENU_PRICE }

@Composable
private fun MenuPriceFields(group: Category?, price: String, onGroupChange: (Category) -> Unit, onPriceChange: (String) -> Unit, enabled: Boolean) {
    val amount = parseMenuPrice(price)
    Text("Price presets", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Nutrice.Muted)
    ChoicePills(Category.entries, group?.takeIf { it.price == amount }, { it?.label.orEmpty() }, { it?.let(onGroupChange) }, enabled = enabled)
    OutlinedTextField(
        value = price,
        onValueChange = onPriceChange,
        label = { Text("Selling price (₹)") },
        singleLine = true,
        enabled = enabled,
        isError = price.isNotEmpty() && amount == null,
        supportingText = { Text(if (price.isNotEmpty() && amount == null) "Enter ₹1 to ${rupees(MAX_MENU_PRICE)} in whole rupees." else "Type your own selling price in whole rupees.") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
    )
    Text(
        group?.let { "Default buying price ${rupeesPaise(it.costPaise)} per piece. A category margin overrides this default." }
            ?: "Buying price is ₹0 until you select a preset.",
        fontSize = 13.sp, color = Nutrice.Muted,
    )
}

private fun LazyListScope.menuRows(items: List<ItemEntity>, settings: Map<String, String>, vm: SettingsViewModel) {
    items(items, key = { it.id }) { item -> MenuRow(item, settings, vm) }
}

@Composable
private fun MenuRow(item: ItemEntity, settings: Map<String, String>, vm: SettingsViewModel) {
    var editing by rememberSaveable { mutableStateOf(false) }
    val saving by vm.saving.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val completed by vm.completed.collectAsStateWithLifecycle()
    LaunchedEffect(completed) { if (completed == "item:${item.id}") { editing = false; vm.dismissCompleted() } }
    val edit = { vm.beginEdit(); editing = true }
    Column {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconButton(onClick = edit, enabled = !saving,
                modifier = Modifier.size(48.dp).semantics { contentDescription = "Edit ${item.name}" },
            ) {
                val photo = itemPhoto(item)
                if (photo != null) Image(
                    photo, contentDescription = null, contentScale = ContentScale.Crop,
                    modifier = Modifier.size(44.dp).clip(CircleShape).border(2.dp, Nutrice.Mango, CircleShape),
                )
                // a missing photo file falls back to the colour circle, same as the billing tile
                else Box(Modifier.size(44.dp).background(Color(item.color), CircleShape))
            }
            Column(Modifier.weight(1f)) {
                Text(item.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = if (item.hidden) Nutrice.Muted else Nutrice.Ink)
                Text(item.type, fontSize = 12.sp, color = Nutrice.Muted)
            }
            OutlinedButton(onClick = edit, enabled = !saving, shape = RoundedCornerShape(12.dp),
                modifier = Modifier.semantics { contentDescription = "Edit ${item.name}" },
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(rupees(item.price), fontWeight = FontWeight.Bold, color = Nutrice.PurpleDeep)
                    Text("Edit", fontSize = 12.sp)
                }
            }
            Switch(
                checked = !item.hidden,
                enabled = !saving,
                onCheckedChange = { vm.setHidden(item, !it) },
                colors = SwitchDefaults.colors(checkedTrackColor = Nutrice.Purple),
                modifier = Modifier.semantics { contentDescription = "Show ${item.name} on billing" },
            )
        }
        HorizontalDivider(color = Nutrice.Lilac)
    }
    if (editing) {
        var group by rememberSaveable { mutableStateOf(groupOf(item)) }
        var price by rememberSaveable { mutableStateOf(item.price.toString()) }
        var photo by rememberSaveable { mutableStateOf(item.photo) }
        val savedMargin = settings[SettingKey.itemMargin(item.id)]?.toLongOrNull()
        var marginText by rememberSaveable {
            mutableStateOf(savedMargin?.let { BigDecimal.valueOf(it, 2).stripTrailingZeros().toPlainString() }.orEmpty())
        }
        val amount = parseMenuPrice(price)
        val margin = amount?.let { parseMenuMargin(marginText, it) }
        val invalidMargin = marginText.isNotBlank() && margin == null
        val inheritedMargin = amount?.let {
            val cost = marginCostPaise(it, settings[SettingKey.menuMargin(item.type, it)]) ?: costPaiseOf(group?.name ?: item.category)
            it * 100 - cost
        }
        AlertDialog(
            onDismissRequest = { if (!saving) editing = false },
            title = { SoftDialogMotion(); Text("Edit ${item.name}") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PhotoPicker(photo, saving, vm::savePhoto, { photo = it }, fallback = itemPhoto(item.copy(photo = null)))
                    MenuPriceFields(group, price, { group = it; price = it.price.toString() }, { price = it }, enabled = !saving)
                    OutlinedTextField(
                        value = marginText, onValueChange = { marginText = it }, label = { Text("Item margin (₹)") },
                        modifier = Modifier.fillMaxWidth(), singleLine = true, enabled = !saving, isError = invalidMargin,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        supportingText = {
                            Text(when {
                                invalidMargin -> "Enter a margin from ₹0 up to the selling price, with up to two decimal places."
                                amount != null && margin != null -> "Buying price per item ${rupeesPaise(amount * 100 - margin)}"
                                inheritedMargin != null -> "Leave blank to use the default margin of ${rupeesPaise(inheritedMargin)}."
                                else -> "Leave blank to use the default margin."
                            })
                        },
                    )
                    error?.let { Text(it, color = Nutrice.Danger) }
                }
            },
            confirmButton = {
                val g = group
                val changed = photo != item.photo || amount != item.price || margin != savedMargin || (g != null && g.name != item.category)
                Button(enabled = !saving && amount != null && !invalidMargin && changed,
                    onClick = { amount?.let { vm.updateItem(item, g, it, photo, marginText) } },
                ) { Text(if (saving) "Saving…" else "Save changes") }
            },
            dismissButton = { TextButton(onClick = { editing = false }, enabled = !saving) { Text("Cancel") } },
        )
    }
}

@Composable
private fun AddItemDialog(
    start: Category,
    startPrice: Long,
    startType: String,
    types: List<String>,
    savePhoto: suspend (Uri) -> String?,
    saving: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onSave: (String, String, Category, Long, String?) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf(startType) }
    var category by rememberSaveable { mutableStateOf(start) }
    var price by rememberSaveable { mutableStateOf(startPrice.toString()) }
    var photo by rememberSaveable { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { SoftDialogMotion(); Text("Add flavour") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PhotoPicker(photo, saving, savePhoto, { photo = it })
                OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth(), enabled = !saving)
                OutlinedTextField(
                    value = type,
                    onValueChange = { type = it },
                    label = { Text("Category name") },
                    supportingText = { Text("Type your own category, e.g. Milkshakes or Juices.") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !saving,
                )
                Text("Or choose an existing category", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Nutrice.Muted)
                ChoicePills(types, type, { it }, { type = it }, enabled = !saving)
                MenuPriceFields(category, price, { category = it; price = it.price.toString() }, { price = it }, enabled = !saving)
                error?.let { Text(it, color = Nutrice.Danger) }
            }
        },
        confirmButton = {
            val amount = parseMenuPrice(price)
            Button(
                enabled = !saving && name.isNotBlank() && type.isNotBlank() && amount != null,
                onClick = { amount?.let { onSave(name, type, category, it, photo) } },
            ) { Text(if (saving) "Saving…" else "Add flavour") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !saving) { Text("Cancel") } },
    )
}

@Composable
private fun PhotoPicker(
    photo: String?,
    saving: Boolean,
    savePhoto: suspend (Uri) -> String?,
    onPhotoChange: (String) -> Unit,
    fallback: ImageBitmap? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val preview = photo?.let { remember(it) { uploadedPhoto(context, it) } } ?: fallback
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { savePhoto(uri)?.let(onPhotoChange) }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (preview != null) Image(
            preview, contentDescription = "Flavour image preview", contentScale = ContentScale.Crop,
            modifier = Modifier.size(64.dp).clip(CircleShape).border(2.dp, Nutrice.Mango, CircleShape),
        )
        else Box(Modifier.size(64.dp).background(Nutrice.Lilac, CircleShape))
        OutlinedButton(
            onClick = { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            enabled = !saving,
        ) { Text(if (saving) "Please wait…" else if (preview == null) "Upload image" else "Change image") }
    }
}

@Composable
private fun OtherSections(s: Map<String, String>, costs: List<FixedCostEntity>, vm: SettingsViewModel) {
    OwnerPinCard(s[SettingKey.OWNER_PIN] != null, vm)
    TextSetting("Shop and bill header", "Shop name", s[SettingKey.SHOP_NAME] ?: "Nutrice Panagudi") { vm.setText(SettingKey.SHOP_NAME, it, "Shop name") }
    TextSetting(null, "GPay UPI ID", s[SettingKey.UPI_ID].orEmpty()) { vm.setText(SettingKey.UPI_ID, it, "UPI ID") }
    FixedCosts(costs, vm)
    BackupCard(vm)
}

/** Settings is behind the owner PIN already, so changing or removing it needs no second check here. */
@Composable
private fun OwnerPinCard(isSet: Boolean, vm: SettingsViewModel) {
    var editing by rememberSaveable { mutableStateOf(false) }
    val saving by vm.saving.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val completed by vm.completed.collectAsStateWithLifecycle()
    LaunchedEffect(completed) { if (completed == "ownerPin") { editing = false; vm.dismissCompleted() } }
    Card {
        Title("Owner PIN")
        Text(
            if (isSet) "Asked before cancelling bills, counting or removing stock, deleting expenses, correcting the drawer count, and opening Overview, Menu and Settings."
            else "No owner PIN yet: anyone at the counter can cancel bills and change prices. Set one to protect them.",
            fontSize = 13.sp, color = if (isSet) Nutrice.Muted else Nutrice.Danger,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = { vm.beginEdit(); editing = true }, enabled = !saving) { Text(if (isSet) "Change PIN" else "Set PIN") }
            if (isSet) OutlinedButton(onClick = vm::removeOwnerPin, enabled = !saving) { Text("Remove") }
        }
    }
    if (editing) {
        var pin by rememberSaveable { mutableStateOf("") }
        var again by rememberSaveable { mutableStateOf("") }
        val ok = Pin.isValid(pin) && pin == again && !saving
        AlertDialog(
            onDismissRequest = { if (!saving) editing = false },
            title = { SoftDialogMotion(); Text(if (isSet) "New owner PIN" else "Set owner PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PinField(pin, { pin = it }, "New PIN (4–6 digits)")
                    PinField(again, { again = it }, "Type it again", onDone = { if (ok) vm.setOwnerPin(pin) })
                    if (again.isNotEmpty() && pin != again) Text("PINs do not match", color = Nutrice.Danger, fontSize = 13.sp)
                    error?.let { Text(it, color = Nutrice.Danger, fontSize = 13.sp) }
                }
            },
            confirmButton = { Button(enabled = ok, onClick = { vm.setOwnerPin(pin) }) { Text(if (saving) "Saving…" else "Save PIN") } },
            dismissButton = { TextButton(onClick = { editing = false }, enabled = !saving) { Text("Cancel") } },
        )
    }
}

@Composable
private fun TextSetting(title: String?, label: String, current: String, onSave: (String) -> Unit) {
    var text by remember(current) { mutableStateOf(current) }
    Card {
        if (title != null) Title(title)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(text, { text = it }, label = { Text(label) }, singleLine = true, modifier = Modifier.weight(1f))
            Button(onClick = { onSave(text) }, enabled = text.trim() != current) { Text("Save") }
        }
    }
}

@Composable
private fun FixedCosts(costs: List<FixedCostEntity>, vm: SettingsViewModel) {
    var editing by rememberSaveable { mutableStateOf<FixedCostKind?>(null) }
    val saving by vm.saving.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val completed by vm.completed.collectAsStateWithLifecycle()
    LaunchedEffect(completed) { if (completed?.startsWith("fixed:") == true) { editing = null; vm.dismissCompleted() } }
    Card {
        Title("Monthly fixed costs")
        FixedCostKind.entries.forEach { kind ->
            val history = costs.filter { it.kind == kind.name }
            val current = history.firstOrNull()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if (current == null) "${kind.label} · not set" else "${kind.label} · ${rupees(current.monthlyAmount)} / month", fontWeight = FontWeight.Bold)
                    current?.let { c ->
                        val before = history.getOrNull(1)
                        Text("From ${LocalDate.parse(c.fromDate).format(fromFormat)}" + (before?.let { " · was ${rupees(it.monthlyAmount)}" } ?: ""), fontSize = 12.sp, color = Nutrice.Muted)
                    }
                }
                OutlinedButton(onClick = { vm.beginEdit(); editing = kind }, enabled = !saving) { Text("Change") }
            }
        }
        Text("Spread evenly over every day of the month, open or not.", fontSize = 12.sp, color = Nutrice.Muted)
    }
    editing?.let { kind ->
        var amount by rememberSaveable(kind.name) { mutableStateOf("") }
        var dateText by rememberSaveable(kind.name) { mutableStateOf(LocalDate.now().toString()) }
        val date = LocalDate.parse(dateText)
        AlertDialog(
            onDismissRequest = { if (!saving) editing = null },
            title = { SoftDialogMotion(); Text("${kind.label} per month") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField(amount, { amount = it }, "Amount ₹ per month", enabled = !saving)
                    DatePickText(date, "From ${date.format(fromFormat)}", { if (!saving) dateText = it.toString() }, color = Nutrice.PurpleDeep, allowFuture = true)
                    Text("Earlier days keep the old amount.", fontSize = 12.sp, color = Nutrice.Muted)
                    error?.let { Text(it, color = Nutrice.Danger) }
                }
            },
            confirmButton = {
                Button(enabled = !saving && amount.toLongOrNull() != null, onClick = {
                    vm.addFixedCost(kind, amount.toLong(), date)
                }) { Text(if (saving) "Saving…" else "Save cost") }
            },
            dismissButton = { TextButton(onClick = { editing = null }, enabled = !saving) { Text("Cancel") } },
        )
    }
}

private val fromFormat = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
private val backupStamp = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")
private val backupShown = DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a", Locale.ENGLISH)

/** The file picker starts in Documents/NutriceBackup, where backups are saved, not in Downloads. */
private class OpenBackup : ActivityResultContracts.OpenDocument() {
    override fun createIntent(context: Context, input: Array<String>): Intent = super.createIntent(context, input).apply {
        // Android 8 and 9 keep backups in the app's own folder, which the picker cannot open at
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            putExtra(DocumentsContract.EXTRA_INITIAL_URI, DocumentsContract.buildDocumentUri("com.android.externalstorage.documents", "primary:${Environment.DIRECTORY_DOCUMENTS}/NutriceBackup"))
        }
    }
}

private fun BackupFile.whenMade(): String =
    runCatching { LocalDateTime.parse(name.removePrefix("nutrice-").removeSuffix(".zip"), backupStamp).format(backupShown) }.getOrDefault(name)

@Composable
private fun BackupCard(vm: SettingsViewModel) {
    val app = LocalContext.current.applicationContext as NutriceApp
    val context = LocalContext.current
    val backups by vm.backups.collectAsStateWithLifecycle()
    val status by vm.backupStatus.collectAsStateWithLifecycle()
    val busy by vm.backupBusy.collectAsStateWithLifecycle()
    val restoreFrom by vm.restoreFrom.collectAsStateWithLifecycle()
    val restoring by vm.restoring.collectAsStateWithLifecycle()
    val notice by vm.restoreNotice.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.refreshBackups() }
    LaunchedEffect(notice) { if (notice?.success == true) app.restart(context) }

    val picker = rememberLauncherForActivityResult(OpenBackup()) { uri ->
        if (uri != null) vm.prepareRestore(uri)
    }

    Card {
        Title("Backup")
        val latest = backups?.firstOrNull()
        Text(
            when {
                backups == null -> "Checking backups…"
                latest == null -> "No backup yet. One is made every time a day is closed."
                else -> "Last backup ${latest.whenMade()} · ${backups!!.size} kept (newest 30)"
            },
            fontSize = 14.sp,
        )
        Text(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) "Saved in Documents/NutriceBackup. Share one to Drive or WhatsApp now and then: a broken phone takes its files with it."
            else "Saved in the app's own folder, which is deleted if the app is removed. Share backups off the phone often.",
            fontSize = 12.sp, color = Nutrice.Muted,
        )
        status?.let { Text(it, fontSize = 13.sp, color = Nutrice.PurpleDeep, fontWeight = FontWeight.SemiBold) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(enabled = !busy, onClick = vm::backUp) { Text(if (busy) "Working…" else "Back up now") }
            OutlinedButton(enabled = latest != null && !busy, onClick = {
                val file = latest ?: return@OutlinedButton
                val send = Intent(Intent.ACTION_SEND).setType("application/zip")
                    .putExtra(Intent.EXTRA_STREAM, app.backups.shareUri(file))
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                context.startActivity(Intent.createChooser(send, "Share backup"))
            }) { Text("Share latest") }
            TextButton(enabled = !busy, onClick = { picker.launch(arrayOf("application/zip", "application/octet-stream")) }) {
                Text("Restore", color = Nutrice.Danger)
            }
        }
    }

    restoreFrom?.let { uri ->
        AlertDialog(
            onDismissRequest = vm::cancelRestore,
            title = { SoftDialogMotion(); Text("Replace all data?") },
            text = { Text("Every bill, stock entry, expense and setting on this phone is replaced by the backup. A backup of the current data is made first. The app restarts when done.") },
            confirmButton = {
                Button(
                    onClick = vm::restore,
                    enabled = !busy,
                    colors = ButtonDefaults.buttonColors(containerColor = Nutrice.Danger),
                ) { Text("Restore") }
            },
            dismissButton = { TextButton(onClick = vm::cancelRestore) { Text("Cancel") } },
        )
    }
    if (restoring) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Restoring backup") },
            text = { Text("Keep the app open. The current data is backed up before replacement; the app restarts when complete.") },
            confirmButton = {},
        )
    }
    notice?.takeUnless { it.success }?.let { outcome ->
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Restore needs a restart") },
            text = { Text(outcome.message) },
            confirmButton = { Button(onClick = { app.restart(context) }) { Text("Restart and recover") } },
        )
    }
}

