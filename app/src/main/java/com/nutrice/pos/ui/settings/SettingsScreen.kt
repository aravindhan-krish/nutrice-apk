package com.nutrice.pos.ui.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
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
import com.nutrice.pos.ui.ChoicePills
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
        db.settingsDao().put(key, Pin.hash(pin))
        // the owner who just set the first PIN stays signed in instead of being locked out
        if (key == SettingKey.OWNER_PIN) app.role.value = Role.OWNER
    }

    fun removeStaffPin() = act("Staff PIN removed") { db.settingsDao().remove(SettingKey.STAFF_PIN) }

    fun setText(key: String, value: String, label: String) = act("$label saved") { db.settingsDao().put(key, value.trim()) }

    fun setShopShare(pct: Int) = act("Split saved") {
        require(pct in 1..99) { "Share must be 1 to 99%" }
        db.settingsDao().put(SettingKey.SHOP_SHARE_PCT, pct.toString())
    }

    fun addFixedCost(kind: FixedCostKind, amount: Long, from: LocalDate) = act("${kind.label} saved") {
        require(amount >= 0) { "Amount cannot be negative" }
        db.settingsDao().insertFixedCost(FixedCostEntity(kind = kind.name, monthlyAmount = amount, fromDate = from.toString()))
    }

    fun setPrice(item: ItemEntity, price: Long) = act("${item.name} is now ${rupees(price)}") {
        require(price > 0) { "Price must be more than 0" }
        db.itemDao().setPrice(item.id, price)
    }

    fun setHidden(item: ItemEntity, hidden: Boolean) = act(if (hidden) "${item.name} hidden from billing" else "${item.name} shown on billing") {
        db.itemDao().setHidden(item.id, hidden)
    }

    fun addItem(name: String, category: Category, price: Long, color: Long) = act("$name added") {
        require(name.isNotBlank()) { "Name is required" }
        require(price > 0) { "Price must be more than 0" }
        val dao = db.itemDao()
        dao.insert(ItemEntity(name = name.trim(), category = category.name, price = price, color = color, sort = dao.maxSort() + 1))
    }
}

private val swatches = listOf(0xFF6B3FA0, 0xFFF6A821, 0xFFE5407F, 0xFF8CCB4E, 0xFF5B3423, 0xFF4A5BB5, 0xFFF4C7CF, 0xFFE8EEF2)

@Composable
fun SettingsScreen(modifier: Modifier = Modifier) {
    val app = LocalContext.current.applicationContext as NutriceApp
    val vm: SettingsViewModel = viewModel { SettingsViewModel(app) }
    val items by vm.items.collectAsStateWithLifecycle()
    val costs by vm.fixedCosts.collectAsStateWithLifecycle()
    val settings by app.settings.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(message) { message?.let { snackbar.showSnackbar(it); vm.dismissMessage() } }
    var category by rememberSaveable { mutableStateOf(Category.P25) }
    val s = settings ?: emptyMap()
    val shown = items.filter { it.category == category.name }

    Box(modifier.fillMaxSize()) {
        ScreenFrame("Settings") {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                if (maxWidth >= 840.dp) {
                    Row(Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, bottom = 24.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        Card(Modifier.width(480.dp)) {
                            MenuHeader(category, { category = it }, vm)
                            LazyColumn(Modifier.weight(1f)) { menuRows(shown, vm) }
                        }
                        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            OtherSections(s, costs, vm)
                        }
                    }
                } else {
                    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        item { Column(verticalArrangement = Arrangement.spacedBy(16.dp)) { OtherSections(s, costs, vm) } }
                        item { MenuHeader(category, { category = it }, vm) }
                        menuRows(shown, vm)
                    }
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
private fun MenuHeader(category: Category, onPick: (Category) -> Unit, vm: SettingsViewModel) {
    var adding by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Title("Menu")
            Box(Modifier.weight(1f))
            Button(onClick = { adding = true }, colors = ButtonDefaults.buttonColors(containerColor = Nutrice.Mango, contentColor = Nutrice.Plum)) {
                Text("+ Add flavour", fontWeight = FontWeight.Bold)
            }
        }
        ChoicePills(Category.entries, category, { it.label }, onPick)
        Text("Price changes apply to new bills only. Old bills keep their price.", fontSize = 12.sp, color = Nutrice.Muted)
    }
    if (adding) AddItemDialog(category, onDismiss = { adding = false }) { n, c, p, col -> vm.addItem(n, c, p, col); adding = false }
}

private fun LazyListScope.menuRows(items: List<ItemEntity>, vm: SettingsViewModel) {
    items(items, key = { it.id }) { item -> MenuRow(item, vm) }
}

@Composable
private fun MenuRow(item: ItemEntity, vm: SettingsViewModel) {
    var editing by remember { mutableStateOf(false) }
    Column {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(28.dp).background(Color(item.color), CircleShape))
            Text(item.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = if (item.hidden) Nutrice.Muted else Nutrice.Ink, modifier = Modifier.weight(1f))
            OutlinedButton(onClick = { editing = true }, shape = RoundedCornerShape(12.dp)) { Text(rupees(item.price), fontWeight = FontWeight.Bold, color = Nutrice.Purple) }
            Switch(
                checked = !item.hidden,
                onCheckedChange = { vm.setHidden(item, !it) },
                colors = SwitchDefaults.colors(checkedTrackColor = Nutrice.Purple),
            )
        }
        HorizontalDivider(color = Nutrice.Lilac)
    }
    if (editing) {
        var price by remember { mutableStateOf(item.price.toString()) }
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text("Price of ${item.name}") },
            text = { NumberField(price, { price = it }, "Price ₹", maxDigits = 4) },
            confirmButton = {
                Button(enabled = (price.toLongOrNull() ?: 0) > 0, onClick = { vm.setPrice(item, price.toLong()); editing = false }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun AddItemDialog(start: Category, onDismiss: () -> Unit, onSave: (String, Category, Long, Long) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(start) }
    var price by rememberSaveable { mutableStateOf(start.price.toString()) }
    var color by rememberSaveable { mutableStateOf(swatches.first()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add flavour") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                ChoicePills(Category.entries, category, { it.label }, { category = it; price = it.price.toString() })
                NumberField(price, { price = it }, "Price ₹", maxDigits = 4)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    swatches.forEach { c ->
                        Surface(
                            onClick = { color = c },
                            shape = CircleShape,
                            color = Color(c),
                            border = BorderStroke(if (c == color) 3.dp else 1.dp, if (c == color) Nutrice.Plum else Nutrice.Line),
                            modifier = Modifier.size(36.dp),
                        ) {}
                    }
                }
            }
        },
        confirmButton = {
            Button(enabled = name.isNotBlank() && (price.toLongOrNull() ?: 0) > 0, onClick = { onSave(name, category, price.toLong(), color) }) { Text("Add") }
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
        PinRow("Staff", "Billing, stock in, wastage, expenses", s[SettingKey.STAFF_PIN] != null, onRemove = vm::removeStaffPin) { pinFor = SettingKey.STAFF_PIN }
    }
    TextSetting("Shop and bill header", "Shop name", s[SettingKey.SHOP_NAME] ?: "Nutrice Panagudi") { vm.setText(SettingKey.SHOP_NAME, it, "Shop name") }
    TextSetting(null, "GPay UPI ID", s[SettingKey.UPI_ID].orEmpty()) { vm.setText(SettingKey.UPI_ID, it, "UPI ID") }
    FixedCosts(costs, vm)
    Card {
        Title("Revenue split")
        var pct by remember(s[SettingKey.SHOP_SHARE_PCT]) { mutableStateOf(s[SettingKey.SHOP_SHARE_PCT] ?: "30") }
        Text("Shop keeps ${pct.ifEmpty { "?" }}% of sales; the supplier gets the rest.", fontSize = 14.sp)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NumberField(pct, { pct = it }, "Shop share %", Modifier.width(160.dp), maxDigits = 2)
            Button(onClick = { vm.setShopShare(pct.toIntOrNull() ?: 0) }) { Text("Save") }
        }
    }
    BackupCard()
    pinFor?.let { key ->
        SetPinDialog(if (key == SettingKey.OWNER_PIN) "Owner PIN" else "Staff PIN", onDismiss = { pinFor = null }) { vm.setPin(key, it); pinFor = null }
    }
}

@Composable
private fun PinRow(name: String, rights: String, isSet: Boolean, onRemove: (() -> Unit)? = null, onSet: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Text(name + if (isSet) " · set" else " · not set", fontWeight = FontWeight.Bold)
            Text(rights, fontSize = 12.sp, color = Nutrice.Muted)
        }
        if (isSet && onRemove != null) TextButton(onClick = onRemove) { Text("Remove", color = Nutrice.Danger) }
        OutlinedButton(onClick = onSet) { Text(if (isSet) "Change" else "Set") }
    }
}

@Composable
private fun SetPinDialog(title: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var pin by remember { mutableStateOf("") }
    var again by remember { mutableStateOf("") }
    val ok = Pin.isValid(pin) && pin == again
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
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
                        Text("From ${c.fromDate}" + (before?.let { " · was ${rupees(it.monthlyAmount)}" } ?: ""), fontSize = 12.sp, color = Nutrice.Muted)
                    }
                }
                OutlinedButton(onClick = { editing = kind }) { Text("Change") }
            }
        }
        Text("Spread over the days the shop was open.", fontSize = 12.sp, color = Nutrice.Muted)
    }
    editing?.let { kind ->
        var amount by remember { mutableStateOf("") }
        var from by remember { mutableStateOf(LocalDate.now().toString()) }
        val date = runCatching { LocalDate.parse(from) }.getOrNull()
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("${kind.label} per month") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField(amount, { amount = it }, "Amount ₹ per month")
                    OutlinedTextField(from, { from = it }, label = { Text("From date (YYYY-MM-DD)") }, singleLine = true, isError = date == null)
                    Text("Earlier days keep the old amount.", fontSize = 12.sp, color = Nutrice.Muted)
                }
            },
            confirmButton = {
                Button(enabled = amount.toLongOrNull() != null && date != null, onClick = {
                    vm.addFixedCost(kind, amount.toLong(), date ?: LocalDate.now()); editing = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } },
        )
    }
}

private val backupStamp = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")
private val backupShown = DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a", Locale.ENGLISH)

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

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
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
            title = { Text("Replace all data?") },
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
