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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nutrice.pos.NutriceApp
import com.nutrice.pos.backup.BackupFile
import com.nutrice.pos.data.AppDatabase
import com.nutrice.pos.data.FixedCostEntity
import com.nutrice.pos.data.ItemEntity
import com.nutrice.pos.data.SettingKey
import com.nutrice.pos.domain.Category
import com.nutrice.pos.domain.FixedCostKind
import com.nutrice.pos.domain.Pin
import com.nutrice.pos.domain.Role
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
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(private val app: NutriceApp) : ViewModel() {
    private val db: AppDatabase = app.db
    val items: StateFlow<List<ItemEntity>> = db.itemDao().observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val fixedCosts: StateFlow<List<FixedCostEntity>> = db.settingsDao().observeFixedCosts().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()

    fun dismissMessage() { _message.value = null }

    private fun act(done: String, block: suspend () -> Unit) = viewModelScope.launch {
        _message.value = runCatching { block() }.fold({ done }, { "Not saved: ${it.message}" })
    }

    fun setPin(key: String, pin: String) = act("PIN saved") {
        require(Pin.isValid(pin)) { "PIN must be 4 to 6 digits" }
        // the lock screen tries the owner PIN first, so a shared PIN would never sign anyone in as staff
        val other = if (key == SettingKey.OWNER_PIN) SettingKey.STAFF_PIN else SettingKey.OWNER_PIN
        val stored = db.settingsDao().get(other)
        // PBKDF2 is slow on purpose; on the main thread it froze the Save tap
        val (clash, hashed) = withContext(Dispatchers.Default) { Pin.verify(pin, stored) to Pin.hash(pin) }
        require(!clash) { "Owner and staff PINs must be different" }
        db.settingsDao().put(key, hashed)
        // the owner who just set the first PIN stays signed in instead of being locked out
        if (key == SettingKey.OWNER_PIN) app.role.value = Role.OWNER
    }

    fun removeStaffPin() = act("Staff PIN removed") { db.settingsDao().remove(SettingKey.STAFF_PIN) }

    fun setText(key: String, value: String, label: String) = act("$label saved") { db.settingsDao().put(key, value.trim()) }

    fun addFixedCost(kind: FixedCostKind, amount: Long, from: LocalDate) = act("${kind.label} saved") {
        require(amount >= 0) { "Amount cannot be negative" }
        db.settingsDao().insertFixedCost(FixedCostEntity(kind = kind.name, monthlyAmount = amount, fromDate = from.toString()))
    }

    fun setPriceGroup(item: ItemEntity, group: Category) = act("${item.name} is now ${rupees(group.price)}") {
        db.itemDao().setPriceGroup(item.id, group.name, group.price)
    }

    fun setHidden(item: ItemEntity, hidden: Boolean) = act(if (hidden) "${item.name} hidden from billing" else "${item.name} shown on billing") {
        db.itemDao().setHidden(item.id, hidden)
    }

    /** The price is the group's: profit uses the group's buying price, so a free price would show false profit. */
    fun addItem(name: String, type: String, category: Category, photo: String?) = act("$name added") {
        require(name.isNotBlank()) { "Name is required" }
        require(type.isNotBlank()) { "Type is required" }
        val dao = db.itemDao()
        // color is only the fallback circle when the photo file is missing
        dao.insert(ItemEntity(name = name.trim(), type = type.trim(), category = category.name, price = category.price, color = 0xFFF6A821, sort = dao.maxSort() + 1, photo = photo))
    }

    /** Shrinks the picked photo to a small JPEG in app storage and returns its file name; null if it could not be read. */
    suspend fun savePhoto(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val name = "${UUID.randomUUID()}.jpg"
            val file = File(photosDir(app).apply { mkdirs() }, name)
            file.outputStream().use { decodeScaled(app.contentResolver, uri).compress(Bitmap.CompressFormat.JPEG, 85, it) }
            name
        }.onFailure { _message.value = "Photo not added: ${it.message}" }.getOrNull()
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
                    MenuHeader(tab, groups, items, { picked = it }, (typeSuggestions + items.map { it.type }).distinct(), vm)
                    LazyColumn(Modifier.weight(1f)) { menuRows(shown, vm) }
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(24.dp))
    }
}

@Composable
private fun Card(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = RoundedCornerShape(24.dp), color = Color.White, border = BorderStroke(1.5.dp, Nutrice.Lilac), modifier = modifier) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
private fun Title(text: String) = Text(text, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = Nutrice.Ink)

@Composable
private fun MenuHeader(tab: String, groups: List<String>, items: List<ItemEntity>, onPick: (String) -> Unit, types: List<String>, vm: SettingsViewModel) {
    var adding by rememberSaveable { mutableStateOf(false) }
    // a new flavour starts in the tab on screen
    val first = items.firstOrNull { it.menuGroup() == tab }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Title("Menu")
            Box(Modifier.weight(1f))
            Button(onClick = { adding = true }, colors = ButtonDefaults.buttonColors(containerColor = Nutrice.Mango, contentColor = Nutrice.Plum)) {
                Text("+ Add flavour", fontWeight = FontWeight.Bold)
            }
        }
        CategoryTabs(tab, groups, items, onPick, sidePadding = 0.dp)
        Text("Price changes apply to new bills only. Old bills keep their price.", fontSize = 12.sp, color = Nutrice.Muted)
    }
    if (adding) {
        AddItemDialog(first?.let { groupOf(it) } ?: Category.P25, first?.type ?: "Ice Cream", types, vm::savePhoto, onDismiss = { adding = false }) { n, t, c, photo ->
            vm.addItem(n, t, c, photo); adding = false
        }
    }
}

private fun groupOf(item: ItemEntity): Category? = Category.entries.firstOrNull { it.name == item.category }

/** "Sells at ₹40 · buying price ₹26", so the owner sees what a price group means for profit. */
private fun Category.priceLine() = "Sells at ${rupees(price)} · buying price ${rupeesPaise(costPaise)}"

private fun LazyListScope.menuRows(items: List<ItemEntity>, vm: SettingsViewModel) {
    items(items, key = { it.id }) { item -> MenuRow(item, vm) }
}

@Composable
private fun MenuRow(item: ItemEntity, vm: SettingsViewModel) {
    var editing by remember { mutableStateOf(false) }
    Column {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val photo = itemPhoto(item)
            if (photo != null) Image(
                photo, contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.size(44.dp).clip(CircleShape).border(2.dp, Nutrice.Mango, CircleShape),
            )
            // a missing photo file falls back to the colour circle, same as the billing tile
            else Box(Modifier.size(44.dp).background(Color(item.color), CircleShape))
            Column(Modifier.weight(1f)) {
                Text(item.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = if (item.hidden) Nutrice.Muted else Nutrice.Ink)
                Text(item.type, fontSize = 12.sp, color = Nutrice.Muted)
            }
            OutlinedButton(onClick = { editing = true }, shape = RoundedCornerShape(12.dp)) { Text(rupees(item.price), fontWeight = FontWeight.Bold, color = Nutrice.Purple) }
            Switch(
                checked = !item.hidden,
                onCheckedChange = { vm.setHidden(item, !it) },
                colors = SwitchDefaults.colors(checkedTrackColor = Nutrice.Purple),
                modifier = Modifier.semantics { contentDescription = "Show ${item.name} on billing" },
            )
        }
        HorizontalDivider(color = Nutrice.Lilac)
    }
    if (editing) {
        var group by remember { mutableStateOf(groupOf(item)) }
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { SoftDialogMotion(); Text("Price of ${item.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ChoicePills(Category.entries, group, { it?.label.orEmpty() }, { group = it })
                    Text(group?.priceLine() ?: "Now ${rupees(item.price)}, outside every price group. Pick one.", fontSize = 13.sp, color = Nutrice.Muted)
                }
            },
            confirmButton = {
                val g = group
                Button(enabled = g != null && (g.name != item.category || g.price != item.price), onClick = { if (g != null) vm.setPriceGroup(item, g); editing = false }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun AddItemDialog(
    start: Category,
    startType: String,
    types: List<String>,
    savePhoto: suspend (Uri) -> String?,
    onDismiss: () -> Unit,
    onSave: (String, String, Category, String?) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf(startType) }
    var category by rememberSaveable { mutableStateOf(start) }
    var photo by rememberSaveable { mutableStateOf<String?>(null) }
    val preview: ImageBitmap? = photo?.let { remember(it) { uploadedPhoto(context, it) } }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { savePhoto(uri)?.let { photo = it } }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { SoftDialogMotion(); Text("Add flavour") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (preview != null) Image(
                        preview, contentDescription = "Flavour photo", contentScale = ContentScale.Crop,
                        modifier = Modifier.size(64.dp).clip(CircleShape).border(2.dp, Nutrice.Mango, CircleShape),
                    )
                    else Box(Modifier.size(64.dp).background(Nutrice.Lilac, CircleShape))
                    OutlinedButton(onClick = { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Text(if (preview == null) "Upload photo" else "Change photo")
                    }
                }
                OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Category", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Nutrice.Muted)
                ChoicePills(types, type, { it }, { type = it })
                OutlinedTextField(type, { type = it }, label = { Text("Or type a new category") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Price group", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Nutrice.Muted)
                ChoicePills(Category.entries, category, { it.label }, { category = it })
                Text(category.priceLine(), fontSize = 13.sp, color = Nutrice.Muted)
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank() && type.isNotBlank(),
                onClick = { onSave(name, type, category, photo) },
            ) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun OtherSections(s: Map<String, String>, costs: List<FixedCostEntity>, vm: SettingsViewModel) {
    var pinFor by rememberSaveable { mutableStateOf<String?>(null) }
    Card {
        Title("PINs")
        if (s[SettingKey.OWNER_PIN] == null) {
            Text("No owner PIN yet: anyone can open Settings and cancel bills. Set one to lock the app.", fontSize = 13.sp, color = Nutrice.Danger)
        }
        PinRow("Owner", "Reports, prices, cancel bills, stock count", s[SettingKey.OWNER_PIN] != null) { pinFor = SettingKey.OWNER_PIN }
        // a staff PIN does nothing until an owner PIN turns the lock on
        val ownerSet = s[SettingKey.OWNER_PIN] != null
        PinRow("Staff", if (ownerSet) "Billing, stock in, expenses" else "Set the owner PIN first", s[SettingKey.STAFF_PIN] != null, onRemove = vm::removeStaffPin, canSet = ownerSet) { pinFor = SettingKey.STAFF_PIN }
    }
    TextSetting("Shop and bill header", "Shop name", s[SettingKey.SHOP_NAME] ?: "Nutrice Panagudi") { vm.setText(SettingKey.SHOP_NAME, it, "Shop name") }
    TextSetting(null, "GPay UPI ID", s[SettingKey.UPI_ID].orEmpty()) { vm.setText(SettingKey.UPI_ID, it, "UPI ID") }
    FixedCosts(costs, vm)
    BackupCard()
    pinFor?.let { key ->
        SetPinDialog(if (key == SettingKey.OWNER_PIN) "Owner PIN" else "Staff PIN", onDismiss = { pinFor = null }) { vm.setPin(key, it); pinFor = null }
    }
}

@Composable
private fun PinRow(name: String, rights: String, isSet: Boolean, onRemove: (() -> Unit)? = null, canSet: Boolean = true, onSet: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Text(name + if (isSet) " · set" else " · not set", fontWeight = FontWeight.Bold)
            Text(rights, fontSize = 12.sp, color = Nutrice.Muted)
        }
        if (isSet && onRemove != null) TextButton(onClick = onRemove) { Text("Remove", color = Nutrice.Danger) }
        OutlinedButton(onClick = onSet, enabled = canSet) { Text(if (isSet) "Change" else "Set") }
    }
}

@Composable
private fun SetPinDialog(title: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var pin by remember { mutableStateOf("") }
    var again by remember { mutableStateOf("") }
    val ok = Pin.isValid(pin) && pin == again
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { SoftDialogMotion(); Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("New PIN (4–6 digits)" to pin, "Type it again" to again).forEachIndexed { i, (label, v) ->
                    OutlinedTextField(
                        value = v,
                        onValueChange = { t -> val d = t.filter(Char::isDigit).take(6); if (i == 0) pin = d else again = d },
                        label = { Text(label) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    )
                }
                if (again.isNotEmpty() && pin != again) Text("PINs do not match", color = Nutrice.Danger, fontSize = 13.sp)
            }
        },
        confirmButton = { Button(enabled = ok, onClick = { onSave(pin) }) { Text("Save PIN") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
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
                OutlinedButton(onClick = { editing = kind }) { Text("Change") }
            }
        }
        Text("Spread evenly over every day of the month, open or not.", fontSize = 12.sp, color = Nutrice.Muted)
    }
    editing?.let { kind ->
        var amount by remember { mutableStateOf("") }
        var date by remember { mutableStateOf(LocalDate.now()) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { SoftDialogMotion(); Text("${kind.label} per month") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField(amount, { amount = it }, "Amount ₹ per month")
                    DatePickText(date, "From ${date.format(fromFormat)}", { date = it }, color = Nutrice.Purple, allowFuture = true)
                    Text("Earlier days keep the old amount.", fontSize = 12.sp, color = Nutrice.Muted)
                }
            },
            confirmButton = {
                Button(enabled = amount.toLongOrNull() != null, onClick = {
                    vm.addFixedCost(kind, amount.toLong(), date); editing = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } },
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
private fun BackupCard() {
    val app = LocalContext.current.applicationContext as NutriceApp
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var backups by remember { mutableStateOf<List<BackupFile>?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var restoreFrom by remember { mutableStateOf<Uri?>(null) }
    val refresh: suspend () -> Unit = { backups = runCatching { app.backups.list() }.getOrDefault(emptyList()) }
    LaunchedEffect(Unit) { refresh() }
    val open = { uri: Uri -> { context.contentResolver.openInputStream(uri) ?: error("Cannot open the file") } }

    val picker = rememberLauncherForActivityResult(OpenBackup()) { uri ->
        if (uri != null) scope.launch {
            runCatching { app.backups.verify(open(uri), AppDatabase.VERSION) }
                .onSuccess { restoreFrom = uri }
                .onFailure { status = "Cannot restore: ${it.message}" }
        }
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
            Button(enabled = !busy, onClick = {
                busy = true
                scope.launch {
                    status = runCatching { app.backups.backupNow() }.fold({ "Backed up: ${it.name}" }, { "Backup failed: ${it.message}" })
                    refresh()
                    busy = false
                }
            }) { Text("Back up now") }
            OutlinedButton(enabled = latest != null, onClick = {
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
            onDismissRequest = { restoreFrom = null },
            title = { SoftDialogMotion(); Text("Replace all data?") },
            text = { Text("Every bill, stock entry, expense and setting on this phone is replaced by the backup. A backup of the current data is made first. The app restarts when done.") },
            confirmButton = {
                Button(
                    onClick = {
                        restoreFrom = null
                        busy = true
                        scope.launch {
                            runCatching { app.backups.restore(open(uri), AppDatabase.VERSION) }
                                .onSuccess { app.restart(context) }
                                .onFailure { status = "Restore failed, nothing was changed: ${it.message}"; busy = false }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Nutrice.Danger),
                ) { Text("Restore") }
            },
            dismissButton = { TextButton(onClick = { restoreFrom = null }) { Text("Cancel") } },
        )
    }
}
