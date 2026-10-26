package com.nutrice.pos.ui.stock

import com.nutrice.pos.ui.SoftDialogMotion
import androidx.compose.animation.core.animateFloatAsState
import com.nutrice.pos.ui.theme.Motion
import com.nutrice.pos.ui.theme.enter
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nutrice.pos.NutriceApp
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
import com.nutrice.pos.ui.rememberOwnerGate
import com.nutrice.pos.ui.theme.Nutrice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// shortcut: "today" is fixed when the screen opens; reopen Stock after midnight to roll the day
class StockViewModel(private val stock: StockRepository) : ViewModel() {
    val rows: StateFlow<List<StockRow>> = stock.observeRows().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()

    fun dismissMessage() { _message.value = null }

    private fun act(done: String, block: suspend () -> Unit) = viewModelScope.launch {
        _message.value = runCatching { block() }.fold({ done }, { "Not saved: ${it.message}" })
    }

    fun stockIn(row: StockRow, qty: Int, supplier: String, cost: Long?) =
        act("Added $qty ${row.item.name}") { stock.stockIn(row.item.id, qty, supplier, cost) }

    fun adjust(row: StockRow, counted: Int) =
        act("${row.item.name} set to $counted") { stock.adjustTo(row.item.id, counted) }
}

private enum class Action(val label: String) { IN("Stock in"), COUNT("Count") }

@Composable
fun StockScreen(modifier: Modifier = Modifier) {
    val app = LocalContext.current.applicationContext as NutriceApp
    val vm: StockViewModel = viewModel { StockViewModel(app.stock) }
    val rows by vm.rows.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    var selected by rememberSaveable { mutableStateOf<Long?>(null) }
    var picked by rememberSaveable { mutableStateOf("Ice Cream · ₹25") }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(message) { message?.let { snackbar.showSnackbar(it); vm.dismissMessage() } }

    val inStock = rows.filter { it.stock > 0 }
    val out = rows.count { it.stock <= 0 }
    val low = rows.count { it.stock > 0 && it.stock <= it.item.lowStock }

    Box(modifier.fillMaxSize()) {
        ScreenFrame("Stock") {
            Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard("In stock", "${inStock.size}", Modifier.weight(1f), note = "${inStock.sumOf { it.stock }} pcs")
                    StatCard("Out", "$out", Modifier.weight(1f), dark = true)
                    StatCard("Low", "$low", Modifier.weight(1f))
                }
                Text("Tap a flavour to add stock or correct the count.", fontSize = 13.sp, color = Nutrice.Muted)
                val groups = menuGroups(rows.map { it.item })
                val category = picked.takeIf { it in groups } ?: groups.firstOrNull().orEmpty()
                CategoryTabs(category, groups, rows.map { it.item }, { picked = it }, sidePadding = 0.dp)
                Surface(shape = RoundedCornerShape(20.dp), color = Color.White, border = BorderStroke(1.5.dp, Nutrice.Lilac), modifier = Modifier.weight(1f).fillMaxWidth()) {
                    LazyColumn {
                        items(rows.filter { it.item.menuGroup() == category }, key = { it.item.id }) { row ->
                            StockLine(row) { selected = row.item.id }
                            HorizontalDivider(color = Nutrice.Lilac)
                        }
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
    Surface(onClick = onClick, color = Color.White) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val photo = itemPhoto(row.item)
            if (photo != null) Image(
                photo, contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.size(44.dp).clip(CircleShape).border(2.dp, Nutrice.Mango, CircleShape),
            )
            else Box(Modifier.size(44.dp).background(Color(row.item.color), CircleShape))
            Text(row.item.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text("${row.stock}", fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(44.dp))
            if (LocalConfiguration.current.screenWidthDp >= 600) {
                val fill by animateFloatAsState((row.stock.coerceIn(0, 40) / 40f).coerceAtLeast(0.04f), enter(Motion.SCREEN), label = "stockBar")
                Box(Modifier.width(120.dp).height(8.dp).background(Nutrice.Lilac, RoundedCornerShape(50))) {
                    Box(
                        Modifier.fillMaxHeight().fillMaxWidth(fill)
                            .background(if (out) Nutrice.Danger else if (low) Color(0xFFC9820F) else Nutrice.Purple, RoundedCornerShape(50)),
                    )
                }
                Text("sold ${row.soldToday}", fontSize = 13.sp, color = Nutrice.Muted, modifier = Modifier.width(64.dp))
            }
            val (label, bg, fg) = when {
                out -> Triple("Out", Color(0xFFFCE4EC), Nutrice.Danger)
                low -> Triple("Low", Color(0xFFFFF1D6), Color(0xFF7A4B00))
                else -> Triple("OK", Color(0xFFE8F6EE), Color(0xFF1E6B3E))
            }
            Text(label, Modifier.background(bg, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 4.dp), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = fg)
        }
    }
}

@Composable
private fun StockDialog(row: StockRow, vm: StockViewModel, onDone: () -> Unit) {
    val gate = rememberOwnerGate()
    var action by rememberSaveable { mutableStateOf(Action.IN) }
    var qty by rememberSaveable { mutableStateOf("") }
    var supplier by rememberSaveable { mutableStateOf("") }
    var cost by rememberSaveable { mutableStateOf("") }
    val n = qty.toIntOrNull()
    val valid = when (action) {
        Action.COUNT -> n != null
        else -> n != null && n > 0
    }

    AlertDialog(
        onDismissRequest = onDone,
        title = { SoftDialogMotion(); Text("${row.item.name} · ${row.stock} in stock") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ChoicePills(Action.entries, action, { it.label }, { action = it; qty = "" })
                NumberField(qty, { qty = it }, if (action == Action.COUNT) "Counted pieces" else "Pieces", Modifier.fillMaxWidth(), maxDigits = 4)
                when (action) {
                    Action.IN -> {
                        OutlinedTextField(supplier, { supplier = it }, label = { Text("Supplier (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        NumberField(cost, { cost = it }, "Cost per piece ₹ (optional)", Modifier.fillMaxWidth(), maxDigits = 4)
                    }
                    Action.COUNT -> Text("Owner only. The difference is logged as an adjustment.", fontSize = 13.sp, color = Nutrice.Muted)
                }
            }
        },
        confirmButton = {
            Button(enabled = valid, onClick = {
                val q = n ?: return@Button
                when (action) {
                    Action.IN -> { vm.stockIn(row, q, supplier, cost.toLongOrNull()); onDone() }
                    Action.COUNT -> gate.run { vm.adjust(row, q); onDone() }
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDone) { Text("Close") } },
    )
}
