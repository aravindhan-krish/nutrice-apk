package com.nutrice.pos.ui.billing

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import com.nutrice.pos.ui.theme.Motion
import com.nutrice.pos.ui.theme.enter
import com.nutrice.pos.ui.theme.exit
import com.nutrice.pos.ui.theme.pop
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nutrice.pos.NutriceApp
import com.nutrice.pos.data.ItemWithStock
import com.nutrice.pos.domain.Category
import com.nutrice.pos.domain.PayMethod
import com.nutrice.pos.domain.flavourEmoji
import com.nutrice.pos.domain.rupees
import androidx.compose.runtime.rememberCoroutineScope
import com.nutrice.pos.data.BusinessDayEntity
import com.nutrice.pos.ui.ScreenFrame
import com.nutrice.pos.ui.dayclose.OpenDayCard
import com.nutrice.pos.ui.rememberOwnerGate
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import com.nutrice.pos.ui.theme.Nutrice

@Composable
fun BillingScreen(modifier: Modifier = Modifier, onOpenStock: () -> Unit = {}) {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    val app = LocalContext.current.applicationContext as NutriceApp
    val vm: BillingViewModel = viewModel { BillingViewModel(app.db.itemDao(), app.bills, app::signedInLabel) }
    val gate = rememberOwnerGate()
    // shortcut: "today" is fixed while Billing stays open; it rolls over when the screen is reopened
    val today = remember { app.days.today() }
    val dayLoad by remember(today) { app.days.observe(today).map { DayLoad(it) } }.collectAsStateWithLifecycle(initialValue = null)
    val scope = rememberCoroutineScope()
    when {
        dayLoad == null -> { Box(modifier.fillMaxSize()); return }
        dayLoad?.day == null -> {
            ScreenFrame("Home", modifier) {
                OpenDayCard({ float -> scope.launch { runCatching { app.days.open(float, app.signedInLabel()) } } })
            }
            return
        }
        dayLoad?.day?.isClosed == true -> {
            ScreenFrame("Home", modifier) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Today is closed. Billing opens again tomorrow.", fontSize = 18.sp, color = Nutrice.Muted)
                }
            }
            return
        }
    }
    val menu by vm.menu.collectAsStateWithLifecycle()
    val cart by vm.cart.collectAsStateWithLifecycle()
    var showCart by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val snackbar = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(cart.message) {
        cart.message?.let {
            haptic.performHapticFeedback(if (cart.savedOk) HapticFeedbackType.Confirm else HapticFeedbackType.Reject)
            snackbar.showSnackbar(it)
            vm.dismissMessage()
        }
    }
    LaunchedEffect(cart.lines.isEmpty()) { if (cart.lines.isEmpty()) showCart = false }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val wide = maxWidth >= 840.dp
        Row(Modifier.fillMaxSize()) {
            if (!wide && showCart) {
                CartPanel(cart, vm, Modifier.fillMaxSize(), onBack = { showCart = false })
            } else {
                ScreenFrame("Home", Modifier.weight(1f)) {
                    OutlinedTextField(
                        query, { query = it },
                        placeholder = { Text("Search flavours") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp).fillMaxWidth(),
                    )
                    CategoryTabs(cart.category, menu, vm::pickCategory)
                    if (menu.isNotEmpty() && menu.all { it.stock <= 0 }) NoStockBanner(onOpenStock)
                    Crossfade(cart.category, Modifier.weight(1f), animationSpec = enter(), label = "priceGroup") { category ->
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 160.dp),
                            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 24.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            // a search spans every category, so the tabs don't hide a match
                            val shown = if (query.isBlank()) menu.filter { it.item.category == category.name }
                                else menu.filter { it.item.name.contains(query.trim(), ignoreCase = true) }
                            items(shown, key = { it.item.id }) { item ->
                                val qty = cart.qtyOf(item.item.id)
                                // selling past zero means the count is wrong; only the owner can allow it
                                FlavourTile(item, qty) { if (item.stock - qty > 0) vm.add(item) else gate.run { vm.add(item) } }
                            }
                        }
                    }
                    AnimatedVisibility(
                        visible = !wide && cart.lines.isNotEmpty(),
                        enter = slideInVertically(enter(Motion.SCREEN)) { it } + fadeIn(enter()),
                        exit = slideOutVertically(exit(Motion.SCREEN)) { it } + fadeOut(exit()),
                    ) {
                        Button(
                            onClick = { showCart = true },
                            modifier = Modifier.fillMaxWidth().padding(16.dp).height(60.dp),
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Nutrice.Mango, contentColor = Nutrice.Plum),
                        ) {
                            Text("${cart.count} items", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.weight(1f))
                            Text("${rupees(cart.total)} · View bill", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
                if (wide) CartPanel(cart, vm, Modifier.width(400.dp).fillMaxHeight())
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(24.dp))
    }
}

/** Wraps the day row so "still loading" (null) differs from "not opened" (day == null). */
private data class DayLoad(val day: BusinessDayEntity?)

/** First run: every tile reads "Out of stock" until stock is entered, so say what to do. */
@Composable
private fun NoStockBanner(onOpenStock: () -> Unit) {
    Row(
        Modifier.padding(horizontal = 24.dp, vertical = 4.dp).fillMaxWidth()
            .background(Color(0xFFFFF1D6), RoundedCornerShape(16.dp)).padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("No stock entered yet. Add today's pieces so tiles show what is left.", fontSize = 14.sp, color = Color(0xFF7A4B00), modifier = Modifier.weight(1f))
        TextButton(onClick = onOpenStock) { Text("Go to Stock", fontWeight = FontWeight.Bold, color = Nutrice.PurpleDeep) }
    }
}

@Composable
private fun CategoryTabs(current: Category, menu: List<ItemWithStock>, onPick: (Category) -> Unit) {
    Row(
        Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 4.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Category.entries.forEach { c ->
            val selected = c == current
            Surface(
                onClick = { onPick(c) },
                shape = RoundedCornerShape(50),
                color = if (selected) Nutrice.Plum else Color.White,
                contentColor = if (selected) Color.White else Nutrice.PurpleDeep,
                border = BorderStroke(2.dp, if (selected) Nutrice.Plum else Nutrice.Line),
                modifier = Modifier.height(48.dp).semantics { role = Role.Tab; this.selected = selected },
            ) {
                Box(Modifier.padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
                    Text("${c.label}  ${menu.count { it.item.category == c.name }}", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun FlavourTile(item: ItemWithStock, qty: Int, onAdd: () -> Unit) {
    val left = item.stock - qty
    val out = left <= 0
    val press = remember { MutableInteractionSource() }
    val pressed by press.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, if (pressed) enter(Motion.QUICK) else pop(), label = "tilePress")
    val haptic = LocalHapticFeedback.current
    Box(Modifier.graphicsLayer { scaleX = scale; scaleY = scale }) {
        Surface(
            onClick = { haptic.performHapticFeedback(HapticFeedbackType.VirtualKey); onAdd() },
            interactionSource = press,
            shape = RoundedCornerShape(20.dp),
            color = if (qty > 0) Color(0xFFFFF6E6) else if (out) Color(0xFFF7F2F9) else Color.White,
            border = BorderStroke(2.dp, if (qty > 0) Nutrice.Mango else Nutrice.Lilac),
            modifier = Modifier.fillMaxWidth().height(128.dp).semantics {
                contentDescription = "Add ${item.item.name}, ${rupees(item.item.price)}" +
                    (if (qty > 0) ", $qty in bill" else "") + if (out) ", out of stock" else ", $left left"
            },
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val emoji = flavourEmoji(item.item.name)
                    if (emoji != null) Text(emoji, fontSize = 30.sp, modifier = Modifier.graphicsLayer { alpha = if (out) 0.4f else 1f })
                    else Box(Modifier.size(38.dp).background(Color(item.item.color).copy(alpha = if (out) 0.4f else 1f), CircleShape))
                    Text(item.item.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = if (out) Nutrice.Muted else Nutrice.Ink)
                }
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(rupees(item.item.price), fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = if (out) Nutrice.Muted else Nutrice.Purple, modifier = Modifier.weight(1f))
                    Text(
                        if (out) "Out of stock" else "$left left",
                        fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                        color = if (out) Nutrice.Danger else if (left <= item.item.lowStock) Color(0xFFB3261E) else Nutrice.Muted,
                    )
                }
            }
        }
        AnimatedVisibility(
            visible = qty > 0,
            modifier = Modifier.align(Alignment.TopEnd).offset(x = 6.dp, y = (-6).dp),
            enter = scaleIn(pop()) + fadeIn(enter(Motion.QUICK)),
            exit = scaleOut(exit(Motion.QUICK)) + fadeOut(exit(Motion.QUICK)),
        ) {
            Box(
                Modifier.defaultMinSize(30.dp, 30.dp).background(Nutrice.Mango, RoundedCornerShape(50)).padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                // never shows 0 while the badge shrinks away
                RollingText("${qty.coerceAtLeast(1)}", qty, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Nutrice.Plum)
            }
        }
    }
}

@Composable
private fun CartPanel(cart: CartState, vm: BillingViewModel, modifier: Modifier, onBack: (() -> Unit)? = null) {
    Column(modifier.background(Color.White).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) TextButton(onClick = onBack) { Text("‹ Menu", fontSize = 16.sp, color = Nutrice.Purple) }
            Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                Text("Current bill", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Nutrice.Ink)
                Text("${cart.count} items", fontSize = 12.sp, color = Nutrice.Muted)
            }
            TextButton(onClick = vm::clear, enabled = cart.lines.isNotEmpty()) { Text("Clear", color = Nutrice.Muted) }
        }
        HorizontalDivider(color = Nutrice.Lilac)

        if (cart.lines.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("No items yet", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Nutrice.Ink)
                    Text("Tap a flavour to start a bill", fontSize = 13.sp, color = Nutrice.Muted)
                }
            }
        } else {
            LazyColumn(Modifier.weight(1f).padding(horizontal = 20.dp)) {
                items(cart.lines, key = { it.itemId }) { line ->
                  Column(Modifier.animateItem(fadeInSpec = enter(), placementSpec = enter(), fadeOutSpec = exit())) {
                    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(line.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text("${rupees(line.unitPrice)} each", fontSize = 12.sp, color = Nutrice.Muted)
                        }
                        StepButton("−", "One less ${line.name}") { vm.change(line.itemId, line.name, line.unitPrice, -1) }
                        Box(Modifier.width(32.dp), contentAlignment = Alignment.Center) {
                            RollingText("${line.qty}", line.qty, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        }
                        StepButton("+", "One more ${line.name}") { vm.change(line.itemId, line.name, line.unitPrice, +1) }
                        Text(rupees(line.amount), Modifier.width(64.dp), fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
                    }
                    HorizontalDivider(color = Nutrice.Lilac)
                  }
                }
            }
        }

        Column(
            Modifier.fillMaxWidth().background(Color(0xFFFFFBF5)).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text("Total", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                RollingText(rupees(cart.total), cart.total, fontSize = 40.sp, fontWeight = FontWeight.ExtraBold, color = Nutrice.Purple)
            }
            PaymentPicker(cart.method, vm::pickMethod)
            when (cart.method) {
                PayMethod.CASH -> CashDetail(cart, vm)
                PayMethod.GPAY -> Text("Show the shop's GPay QR and wait for the payment sound.", fontSize = 14.sp, color = Nutrice.Muted)
                PayMethod.SPLIT -> SplitDetail(cart, vm)
            }
            Button(
                onClick = vm::charge,
                enabled = cart.canCharge,
                modifier = Modifier.fillMaxWidth().height(60.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Nutrice.Mango, contentColor = Nutrice.Plum),
            ) {
                Text(if (cart.saving) "Saving…" else "Charge ${rupees(cart.total)}", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun StepButton(label: String, description: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = Nutrice.Lilac,
        contentColor = Nutrice.Purple,
        modifier = Modifier.size(44.dp).semantics { contentDescription = description },
    ) {
        Box(contentAlignment = Alignment.Center) { Text(label, fontSize = 22.sp, fontWeight = FontWeight.Bold) }
    }
}

/** The purple highlight slides to the chosen option instead of jumping. */
@Composable
private fun PaymentPicker(current: PayMethod, onPick: (PayMethod) -> Unit) {
    val options = PayMethod.entries
    BoxWithConstraints(Modifier.fillMaxWidth().background(Nutrice.Lilac, RoundedCornerShape(16.dp)).padding(4.dp)) {
        val gap = 6.dp
        val slot = (maxWidth - gap * (options.size - 1)) / options.size
        val x by animateDpAsState((slot + gap) * options.indexOf(current), enter(), label = "payHighlight")
        Box(Modifier.offset(x = x).width(slot).height(48.dp).background(Nutrice.Purple, RoundedCornerShape(12.dp)))
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            options.forEach { m ->
                val selected = m == current
                val textColor by animateColorAsState(if (selected) Color.White else Nutrice.PurpleDeep, enter(), label = "payText")
                Surface(
                    onClick = { onPick(m) },
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Transparent,
                    modifier = Modifier.weight(1f).height(48.dp).semantics { role = Role.RadioButton; this.selected = selected },
                ) {
                    Box(contentAlignment = Alignment.Center) { Text(m.label, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = textColor) }
                }
            }
        }
    }
}

/** Text that rolls up when [value] grows and down when it shrinks, so a changed number is noticed. */
@Composable
private fun RollingText(text: String, value: Long, fontSize: TextUnit, fontWeight: FontWeight, color: Color = Color.Unspecified) {
    val slideIn = enter<IntOffset>()
    val slideOut = exit<IntOffset>()
    val fadeInSpec = enter<Float>()
    val fadeOutSpec = exit<Float>()
    AnimatedContent(
        targetState = text to value,
        transitionSpec = {
            val up = targetState.second >= initialState.second
            (slideInVertically(slideIn) { if (up) it else -it } + fadeIn(fadeInSpec)) togetherWith
                (slideOutVertically(slideOut) { if (up) -it else it } + fadeOut(fadeOutSpec)) using SizeTransform(clip = true)
        },
        label = "rolling",
    ) { (t, _) -> Text(t, fontSize = fontSize, fontWeight = fontWeight, color = color, maxLines = 1) }
}

@Composable
private fun RollingText(text: String, value: Int, fontSize: TextUnit, fontWeight: FontWeight, color: Color = Color.Unspecified) =
    RollingText(text, value.toLong(), fontSize, fontWeight, color)

@Composable
private fun CashDetail(cart: CartState, vm: BillingViewModel) {
    val total = cart.total
    val received = cart.received?.takeIf { it >= total } ?: total
    val options = listOf(total, roundUp(total, 100), roundUp(total, 500)).distinct()
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Received", fontSize = 13.sp, color = Nutrice.Muted, modifier = Modifier.width(64.dp))
        options.forEachIndexed { i, v ->
            val selected = v == received
            Surface(
                onClick = { vm.setReceived(v) },
                shape = RoundedCornerShape(12.dp),
                color = if (selected) Nutrice.Lilac else Color.White,
                border = BorderStroke(if (selected) 2.dp else 1.5.dp, if (selected) Nutrice.Purple else Nutrice.Line),
                modifier = Modifier.weight(1f).height(44.dp).semantics { role = Role.RadioButton; this.selected = selected },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(if (i == 0) "Exact" else rupees(v), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Nutrice.Ink)
                }
            }
        }
    }
    Row {
        Text("Change to return", fontSize = 15.sp, color = Nutrice.Muted, modifier = Modifier.weight(1f))
        Text(rupees(received - total), fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SplitDetail(cart: CartState, vm: BillingViewModel) {
    val cash = cart.splitCash.toLongOrNull()
    val valid = cart.payment != null
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = cart.splitCash,
            onValueChange = vm::setSplitCash,
            label = { Text("Cash ₹") },
            singleLine = true,
            isError = cart.splitCash.isNotEmpty() && !valid,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
        )
        Column(Modifier.weight(1f)) {
            Text("GPay", fontSize = 12.sp, color = Nutrice.Muted)
            Text(if (valid && cash != null) rupees(cart.total - cash) else "—", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
    }
    if (cart.splitCash.isNotEmpty() && !valid) {
        Text("Cash must be between ₹1 and ${rupees(cart.total - 1)}", fontSize = 12.sp, color = Nutrice.Danger)
    }
}

private fun roundUp(amount: Long, step: Long): Long = if (amount <= 0) step else ((amount + step - 1) / step) * step
