package com.nutrice.pos.ui.stock

import androidx.lifecycle.compose.LifecycleStartEffect
import com.nutrice.pos.ui.rememberOwnerGate
import com.nutrice.pos.ui.SoftDialogMotion
import androidx.compose.animation.core.animateFloatAsState
import com.nutrice.pos.ui.theme.Motion
import com.nutrice.pos.ui.theme.enter
import com.nutrice.pos.ui.theme.exit
import com.nutrice.pos.ui.LoadingContent
import com.nutrice.pos.ui.ActionLabel
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nutrice.pos.NutriceApp
import com.nutrice.pos.R
import com.nutrice.pos.data.StockRepository
import com.nutrice.pos.data.StockRow
import com.nutrice.pos.ui.billing.CategoryTabs
import com.nutrice.pos.ui.billing.menuGroup
import com.nutrice.pos.ui.billing.menuGroups
import com.nutrice.pos.ui.billing.itemPhoto
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.nutrice.pos.domain.rupees
import com.nutrice.pos.ui.ChoicePills
import com.nutrice.pos.ui.NumberField
import com.nutrice.pos.ui.ScreenFrame
import com.nutrice.pos.ui.StatCard
import com.nutrice.pos.ui.theme.Nutrice
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class StockViewModel(private val stock: StockRepository, private val clock: () -> String) : ViewModel() {
    // the screen stays alive across tabs and nights, so "sold today" follows the date each time it is shown
    private val today = MutableStateFlow(clock())
    fun refreshToday() { today.value = clock() }
    val rows: StateFlow<List<StockRow>?> = today.flatMapLatest(stock::observeRows).stateIn(viewModelScope, SharingStarted.Lazily, null)
    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()
    private val _saving = MutableStateFlow(false)
    val saving = _saving.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()
    private val _saved = MutableStateFlow(false)
    val saved = _saved.asStateFlow()

    fun dismissMessage() { _message.value = null }
    fun beginEdit() { _error.value = null; _saved.value = false }
    fun dismissSaved() { _saved.value = false }

    private fun act(done: String, block: suspend () -> Unit) {
        if (_saving.value) return
        _saving.value = true
        _error.value = null
        viewModelScope.launch {
            runCatching { block() }
                .onSuccess { _saved.value = true; _message.value = done }
                .onFailure { _error.value = "Not saved: ${it.message}" }
            _saving.value = false
        }
    }

    fun stockIn(row: StockRow, qty: Int, supplier: String) =
        act("Added $qty ${row.item.name}") { stock.stockIn(row.item.id, qty, supplier) }

    fun adjust(row: StockRow, counted: Int) =
        act("${row.item.name} set to $counted") { stock.adjustTo(row.item.id, counted) }

    fun waste(row: StockRow, qty: Int, reason: String) =
        act("Recorded $qty ${row.item.name} as wastage") { stock.waste(row.item.id, qty, reason) }
}

private enum class Action(val label: String) { IN("Receive stock"), COUNT("Correct count"), WASTE("Wastage") }

internal enum class StockFilter(val label: String) { ALL("All stock"), LOW("Low stock"), OUT("Out of stock") }

internal fun filterStockRows(rows: List<StockRow>, category: String, query: String, filter: StockFilter): List<StockRow> {
    val search = query.trim()
    return rows.filter { row ->
        (search.isNotEmpty() || row.item.menuGroup() == category) &&
            row.item.name.contains(search, ignoreCase = true) && when (filter) {
                StockFilter.ALL -> true
                StockFilter.LOW -> row.stock in 1..row.item.lowStock
                StockFilter.OUT -> row.stock <= 0
            }
    }
}

@Composable
fun StockScreen(modifier: Modifier = Modifier) {
    val app = LocalContext.current.applicationContext as NutriceApp
    val vm: StockViewModel = viewModel { StockViewModel(app.stock, app.days::today) }
    LifecycleStartEffect(vm) { vm.refreshToday(); onStopOrDispose {} }
    val loadedRows by vm.rows.collectAsStateWithLifecycle()
    val rows = loadedRows.orEmpty()
    val message by vm.message.collectAsStateWithLifecycle()
    val saved by vm.saved.collectAsStateWithLifecycle()
    var selected by rememberSaveable { mutableStateOf<Long?>(null) }
    var picked by rememberSaveable { mutableStateOf("Ice Cream · ₹25") }
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(StockFilter.ALL) }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(message) { message?.let { snackbar.showSnackbar(it); vm.dismissMessage() } }
    LaunchedEffect(saved) { if (saved) { selected = null; vm.dismissSaved() } }

    val inStock = rows.filter { it.stock > 0 }
    val out = rows.count { it.stock <= 0 }
    val low = rows.count { it.stock > 0 && it.stock <= it.item.lowStock }
    val menu = remember(rows) { rows.map { it.item } }
    val groups = remember(menu) { menuGroups(menu) }
    val category = picked.takeIf { it in groups } ?: groups.firstOrNull().orEmpty()
    val shown = remember(rows, category, query, filter) { filterStockRows(rows, category, query, filter) }

    Box(modifier.fillMaxSize()) {
        ScreenFrame("Stock") {
            if (loadedRows == null) {
                LoadingContent("Loading stock…")
                return@ScreenFrame
            }
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard("In stock", "${inStock.size}", Modifier.weight(1f).fillMaxHeight(), note = "${inStock.sumOf { it.stock }} pcs")
                    StatCard("Out", "$out", Modifier.weight(1f).fillMaxHeight(), dark = true)
                    StatCard("Low", "$low", Modifier.weight(1f).fillMaxHeight())
                }
                }
                item {
                    OutlinedTextField(query, { query = it }, label = { Text("Search all flavours") }, singleLine = true,
                        leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null, modifier = Modifier.size(20.dp)) },
                        modifier = Modifier.fillMaxWidth())
                }
                item { ChoicePills(StockFilter.entries, filter, { it.label }, { filter = it }) }
                item { CategoryTabs(if (query.isBlank()) category else "", groups, menu, { picked = it; query = "" }, sidePadding = 0.dp) }
                item { Text("${shown.size} flavours · Select one to update stock", fontSize = 14.sp, color = Nutrice.Muted) }
                if (shown.isEmpty()) item {
                    Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(if (rows.isEmpty()) "No products yet" else "No matching stock", fontWeight = FontWeight.SemiBold, color = Nutrice.Ink)
                        Text(if (rows.isEmpty()) "Add products in More → Menu." else "Try another flavour or clear your filters.", color = Nutrice.Muted)
                        if (rows.isNotEmpty()) TextButton(onClick = { query = ""; filter = StockFilter.ALL }) { Text("Clear filters") }
                    }
                }
                items(shown, key = { it.item.id }) { row ->
                    Surface(modifier = Modifier.animateItem(fadeInSpec = enter(), placementSpec = enter(), fadeOutSpec = exit()), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, Nutrice.Line)) {
                        StockLine(row) { vm.beginEdit(); selected = row.item.id }
                    }
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(24.dp))
    }

    rows.firstOrNull { it.item.id == selected }?.let { row ->
        StockDialog(row, vm, onDone = { selected = null })
    }
}

@Composable
private fun StockLine(row: StockRow, onClick: () -> Unit) {
    val out = row.stock <= 0
    val low = !out && row.stock <= row.item.lowStock
    BoxWithConstraints {
    val wide = maxWidth >= 600.dp
    Surface(onClick = onClick, color = Nutrice.Surface) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val photo = itemPhoto(row.item)
            if (photo != null) Image(
                photo, contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)),
            )
            else Box(Modifier.size(44.dp).background(Color(row.item.color), CircleShape))
            Text(row.item.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text("${row.stock}", fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(44.dp))
            if (wide) {
                val fill by animateFloatAsState((row.stock.coerceIn(0, 40) / 40f).coerceAtLeast(0.04f), enter(Motion.SCREEN), label = "stockBar")
                Box(Modifier.width(120.dp).height(8.dp).background(Nutrice.Lilac, RoundedCornerShape(50))) {
                    Box(
                        Modifier.fillMaxHeight().fillMaxWidth(fill)
                            .background(if (out) Nutrice.Danger else if (low) Nutrice.MangoShadow else Nutrice.Purple, RoundedCornerShape(50)),
                    )
                }
                Text("sold ${row.soldToday}", fontSize = 13.sp, color = Nutrice.Muted, modifier = Modifier.width(64.dp))
            }
            val (label, bg, fg) = when {
                out -> Triple("Out", Nutrice.DangerSoft, Nutrice.Danger)
                low -> Triple("Low", Nutrice.Warning, Nutrice.OnWarning)
                else -> Triple("OK", Nutrice.Success, Nutrice.OnSuccess)
            }
            Text(label, Modifier.background(bg, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 4.dp), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = fg)
        }
    }
    }
}

@Composable
private fun StockDialog(row: StockRow, vm: StockViewModel, onDone: () -> Unit) {
    val gate = rememberOwnerGate()
    var action by rememberSaveable { mutableStateOf(Action.IN) }
    var qty by rememberSaveable { mutableStateOf("") }
    var supplier by rememberSaveable { mutableStateOf("") }
    val saving by vm.saving.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val n = qty.toIntOrNull()
    val valid = when (action) {
        Action.COUNT -> n != null && n >= 0
        Action.WASTE -> n != null && n > 0 && n <= row.stock && supplier.isNotBlank()
        else -> n != null && n > 0
    }

    AlertDialog(
        onDismissRequest = { if (!saving) onDone() },
        title = { SoftDialogMotion(); Text("${row.item.name} · ${row.stock} in stock") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ChoicePills(Action.entries, action, { it.label }, { action = it; qty = ""; supplier = "" }, enabled = !saving)
                NumberField(qty, { qty = it }, if (action == Action.COUNT) "Counted pieces" else "Pieces", Modifier.fillMaxWidth(), maxDigits = 4, enabled = !saving)
                when (action) {
                    // no cost field: profit uses the buying price of the flavour's price group
                    Action.IN -> OutlinedTextField(supplier, { supplier = it }, label = { Text("Supplier (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), enabled = !saving)
                    Action.COUNT -> Text("The difference is logged as an adjustment.", fontSize = 13.sp, color = Nutrice.Muted)
                    Action.WASTE -> {
                        OutlinedTextField(supplier, { supplier = it }, label = { Text("Reason: damaged, melted, spoiled…") }, modifier = Modifier.fillMaxWidth(), enabled = !saving)
                        Text("Removes pieces from stock and keeps the reason in the stock ledger.", fontSize = 13.sp, color = Nutrice.Muted)
                    }
                }
                error?.let { Text(it, color = Nutrice.Danger) }
            }
        },
        confirmButton = {
            Button(enabled = valid && !saving, onClick = {
                val q = n ?: return@Button
                when (action) {
                    Action.IN -> vm.stockIn(row, q, supplier)
                    // lowering stock can hide missing pieces, so only the owner does it
                    Action.COUNT -> gate.run { vm.adjust(row, q) }
                    Action.WASTE -> gate.run { vm.waste(row, q, supplier) }
                }
            }) { ActionLabel(if (saving) "Saving…" else "Save", saving) }
        },
        dismissButton = { TextButton(onClick = onDone, enabled = !saving) { Text("Cancel") } },
    )
}

