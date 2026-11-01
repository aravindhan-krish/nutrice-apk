package com.nutrice.pos.ui.bills

import com.nutrice.pos.ui.SoftDialogMotion
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nutrice.pos.NutriceApp
import com.nutrice.pos.data.BillEntity
import com.nutrice.pos.data.BillStatus
import com.nutrice.pos.data.BillWithItems
import com.nutrice.pos.domain.PayMethod
import com.nutrice.pos.domain.rupees
import com.nutrice.pos.ui.DatePickText
import com.nutrice.pos.ui.ScreenFrame
import com.nutrice.pos.ui.rememberOwnerGate
import com.nutrice.pos.ui.theme.Nutrice
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dayFormat = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH)
private val timeFormat = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)

private fun timeOf(bill: BillEntity): String = Instant.ofEpochMilli(bill.createdAt).atZone(ZoneId.systemDefault()).format(timeFormat)

@Composable
fun BillsScreen(modifier: Modifier = Modifier) {
    val app = LocalContext.current.applicationContext as NutriceApp
    val vm: BillsViewModel = viewModel { BillsViewModel(app.bills) }
    val ui by vm.ui.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val state = ui ?: return
    val c = state.controls

    LaunchedEffect(c.message) { c.message?.let { snackbar.showSnackbar(it); vm.dismissMessage() } }

    Box(modifier.fillMaxSize()) {
        ScreenFrame("Bills", actions = {
            TextButton(onClick = { vm.shiftDay(-1) }) { Text("‹", color = Color.White, fontSize = 22.sp) }
            DatePickText(c.day, c.day.format(dayFormat), vm::setDay)
            TextButton(onClick = { vm.shiftDay(1) }, enabled = !state.isToday) {
                Text("›", color = if (state.isToday) Color.White.copy(alpha = 0.4f) else Color.White, fontSize = 22.sp)
            }
        }) {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val wide = maxWidth >= 840.dp
                BackHandler(enabled = !wide && state.selected != null) { vm.select(null) }
                Row(Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, bottom = 24.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    if (wide || state.selected == null) BillList(state, vm, Modifier.weight(1f))
                    if (state.selected != null) {
                        BillDetail(state, vm, if (wide) Modifier.width(340.dp) else Modifier.weight(1f), onBack = if (wide) null else ({ vm.select(null) }))
                    } else if (wide) {
                        Box(Modifier.width(340.dp).fillMaxHeight(), contentAlignment = Alignment.Center) {
                            Text("Tap a bill to see it", color = Nutrice.Muted)
                        }
                    }
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(24.dp))
    }
}

@Composable
private fun BillList(state: BillsUi, vm: BillsViewModel, modifier: Modifier) {
    Column(modifier.fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SummaryCard(if (state.isToday) "Today's sales" else "Sales", rupees(state.totals.total), dark = true, Modifier.weight(1f))
            SummaryCard("Cash", rupees(state.totals.cash), dark = false, Modifier.weight(1f))
            SummaryCard("GPay", rupees(state.totals.gpay), dark = false, Modifier.weight(1f))
        }
        Row(
            Modifier.horizontalScroll(rememberScrollState()).background(Nutrice.Lilac, RoundedCornerShape(50)).padding(4.dp).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            BillFilter.entries.forEach { f ->
                val selected = f == state.controls.filter
                Surface(
                    onClick = { vm.pickFilter(f) },
                    shape = RoundedCornerShape(50),
                    color = if (selected) Nutrice.Purple else Color.Transparent,
                    contentColor = if (selected) Color.White else Nutrice.PurpleDeep,
                    modifier = Modifier.height(44.dp).semantics { role = Role.RadioButton; this.selected = selected },
                ) {
                    Box(Modifier.padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
                        Text(f.label, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        OutlinedTextField(
            value = state.controls.query,
            onValueChange = vm::search,
            label = { Text("Search bill number") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Surface(shape = RoundedCornerShape(20.dp), color = Color.White, border = BorderStroke(1.5.dp, Nutrice.Lilac), modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (state.rows.isEmpty()) {
                Box(contentAlignment = Alignment.Center) { Text("No bills", color = Nutrice.Muted) }
            } else {
                LazyColumn {
                    items(state.rows, key = { it.bill.id }) { row ->
                        BillRow(row, row.bill.id == state.controls.selectedId) { vm.select(row.bill.id) }
                        HorizontalDivider(color = Nutrice.Lilac)
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(label: String, value: String, dark: Boolean, modifier: Modifier) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (dark) Nutrice.Plum else Color.White,
        border = if (dark) null else BorderStroke(1.5.dp, Nutrice.Lilac),
        modifier = modifier,
    ) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
            Text(label, color = if (dark) Nutrice.OnPlum else Nutrice.Muted, maxLines = 1, autoSize = TextAutoSize.StepBased(minFontSize = 6.sp, maxFontSize = 13.sp))
            // shrinks to fit: three cards across a phone cut ₹1,325 to "₹1,32"
            Text(value, fontWeight = FontWeight.ExtraBold, color = if (dark) Nutrice.Mango else Nutrice.Ink, maxLines = 1, autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = 28.sp))
        }
    }
}

@Composable
private fun BillRow(row: BillWithItems, selected: Boolean, onClick: () -> Unit) {
    val cancelled = row.bill.status == BillStatus.CANCELLED
    Surface(onClick = onClick, color = if (selected) Nutrice.MangoTint else Color.White) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(row.bill.billNo, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("${timeOf(row.bill)} · ${row.items.orEmpty()}", fontSize = 13.sp, color = Nutrice.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            PayChip(row.bill)
            Text(
                rupees(row.bill.total),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = if (cancelled) Nutrice.Muted else Nutrice.Ink,
                textDecoration = if (cancelled) TextDecoration.LineThrough else null,
            )
        }
    }
}

@Composable
private fun PayChip(bill: BillEntity) {
    val (label, bg, fg) = when {
        bill.status == BillStatus.CANCELLED -> Triple("Cancelled", Nutrice.DangerSoft, Nutrice.Danger)
        bill.method == PayMethod.GPAY.name -> Triple("GPay", Nutrice.Info, Nutrice.OnInfo)
        bill.method == PayMethod.SPLIT.name -> Triple("Split", Nutrice.Lilac, Nutrice.PurpleDeep)
        else -> Triple("Cash", Nutrice.Warning, Nutrice.OnWarning)
    }
    Text(label, Modifier.background(bg, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 4.dp), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = fg)
}

@Composable
private fun BillDetail(state: BillsUi, vm: BillsViewModel, modifier: Modifier, onBack: (() -> Unit)?) {
    val bill = state.selected?.bill ?: return
    var askReason by rememberSaveable { mutableStateOf(false) }
    val gate = rememberOwnerGate()
    val app = LocalContext.current.applicationContext as NutriceApp
    // a closed day is locked, so offering Cancel would only end in an error after the reason is typed
    val dayClosed = remember(bill.day) { app.days.observe(bill.day) }.collectAsStateWithLifecycle(null).value?.isClosed == true
    Surface(shape = RoundedCornerShape(24.dp), color = Color.White, border = BorderStroke(1.5.dp, Nutrice.Lilac), modifier = modifier.fillMaxHeight()) {
        Column {
            Column(Modifier.fillMaxWidth().background(Color(0xFFFBF4FD)).padding(20.dp)) {
                if (onBack != null) TextButton(onClick = onBack) { Text("‹ All bills", color = Nutrice.Purple) }
                Text(bill.billNo, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                Text("${state.controls.day.format(dayFormat)} · ${timeOf(bill)} · ${bill.staff}", fontSize = 13.sp, color = Nutrice.Muted)
                if (bill.status == BillStatus.CANCELLED) {
                    Text("Cancelled: ${bill.cancelReason.orEmpty()}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Nutrice.Danger, modifier = Modifier.padding(top = 6.dp))
                }
            }
            LazyColumn(Modifier.weight(1f).padding(horizontal = 20.dp)) {
                items(state.lines, key = { it.id }) { l ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                        Text("${l.name} × ${l.qty}", fontSize = 15.sp, modifier = Modifier.weight(1f))
                        Text(rupees(l.unitPrice * l.qty), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                    HorizontalDivider(color = Nutrice.Lilac)
                }
            }
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("Total", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Text(rupees(bill.total), fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = Nutrice.Purple)
                }
                if (bill.cashAmt > 0) PaidLine("Cash", bill.cashAmt)
                if (bill.gpayAmt > 0) PaidLine("GPay", bill.gpayAmt)
                if (bill.status == BillStatus.PAID && dayClosed) {
                    Text("Day closed and locked: this bill can no longer be cancelled.", fontSize = 13.sp, color = Nutrice.Muted, modifier = Modifier.padding(top = 10.dp))
                } else if (bill.status == BillStatus.PAID) {
                    OutlinedButton(
                        onClick = { gate.run { askReason = true } },
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(2.dp, Color(0xFFF3C3D3)),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color(0xFFFFF5F8), contentColor = Nutrice.Danger),
                    ) { Text("Cancel bill", fontSize = 15.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
    if (askReason) CancelDialog(bill.billNo, onDismiss = { askReason = false }) { reason -> askReason = false; vm.cancelSelected(reason) }
}

@Composable
private fun PaidLine(label: String, amount: Long) {
    Row {
        Text("Paid by $label", fontSize = 14.sp, color = Nutrice.Muted, modifier = Modifier.weight(1f))
        Text(rupees(amount), fontSize = 14.sp, color = Nutrice.Muted)
    }
}

@Composable
private fun CancelDialog(billNo: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var reason by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { SoftDialogMotion(); Text("Cancel $billNo?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Stock goes back and the bill stays in the list as cancelled.")
                OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Reason") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(reason) },
                enabled = reason.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Nutrice.Danger),
            ) { Text("Cancel bill") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Keep bill") } },
    )
}
