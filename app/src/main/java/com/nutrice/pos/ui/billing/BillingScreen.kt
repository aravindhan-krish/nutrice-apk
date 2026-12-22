package com.nutrice.pos.ui.billing

import com.nutrice.pos.ui.theme.EmphasizedEasing
import com.nutrice.pos.ui.theme.LocalReduceMotion
import androidx.compose.animation.core.tween
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.EnterTransition
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarResult
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Icon
import com.nutrice.pos.R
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nutrice.pos.NutriceApp
import com.nutrice.pos.data.ItemEntity
import com.nutrice.pos.data.ItemWithStock
import com.nutrice.pos.data.SettingKey
import androidx.compose.ui.unit.Dp
import com.nutrice.pos.domain.PayMethod
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.border
import androidx.compose.ui.res.painterResource
import com.nutrice.pos.domain.rupees
import androidx.compose.runtime.rememberCoroutineScope
import com.nutrice.pos.data.BusinessDayEntity
import com.nutrice.pos.ui.ScreenFrame
import com.nutrice.pos.ui.dayclose.OpenDayCard
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import com.nutrice.pos.ui.theme.Nutrice

@Composable
fun BillingScreen(modifier: Modifier = Modifier, onOpenStock: () -> Unit = {}, onViewBill: (Long, String) -> Unit = { _, _ -> }) {
    val view = LocalView.current
    // the screen stays composed behind other tabs, so these follow its lifecycle, which stops while it is hidden
    LifecycleStartEffect(view) {
        view.keepScreenOn = true
        onStopOrDispose { view.keepScreenOn = false }
    }
    val app = LocalContext.current.applicationContext as NutriceApp
    val vm: BillingViewModel = viewModel { BillingViewModel(app.db.itemDao(), app.bills, createSavedStateHandle(), app::signedInLabel) }
    // rolls over when the screen is shown again, and at midnight while it stays on
    var today by remember { mutableStateOf(app.days.today()) }
    LifecycleStartEffect(Unit) {
        today = app.days.today()
        onStopOrDispose {}
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(app.days.millisToTomorrow().coerceAtLeast(1_000))
            today = app.days.today()
        }
    }
    val dayLoad by remember(today) { app.days.observe(today).map { DayLoad(it) } }.collectAsStateWithLifecycle(initialValue = null)
    val scope = rememberCoroutineScope()
    val openError = remember { SnackbarHostState() }
    when {
        dayLoad == null -> {
            ScreenFrame("Sell", modifier) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator()
                        Text("Loading today's counter…", color = Nutrice.Muted)
                    }
                }
            }
            return
        }
        dayLoad?.day == null -> {
            Box(modifier.fillMaxSize()) {
                ScreenFrame("Sell", Modifier.fillMaxSize()) {
                    OpenDayCard({ float ->
                        scope.launch {
                            runCatching { app.days.open(float, app.signedInLabel()) }
                                .onFailure { openError.showSnackbar("Not opened: ${it.message}") }
                        }
                    })
                }
                SnackbarHost(openError, Modifier.align(Alignment.BottomCenter).padding(24.dp))
            }
            return
        }
        dayLoad?.day?.isClosed == true -> {
            ScreenFrame("Sell", modifier) {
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
    var digitalVerified by rememberSaveable(cart.lines, cart.method, cart.splitGpay) { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var inStockOnly by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(cart.message) {
        cart.message?.let {
            if (cart.undoLines != null) {
                if (snackbar.showSnackbar(it, actionLabel = "Undo", withDismissAction = true) == SnackbarResult.ActionPerformed) vm.undoClear()
            } else {
                haptic.performHapticFeedback(if (cart.savedOk) HapticFeedbackType.Confirm else HapticFeedbackType.Reject)
                // the next customer starts on the full menu, not the last one's search
                if (cart.savedOk) query = ""
                val result = snackbar.showSnackbar(it, actionLabel = if (cart.savedOk && cart.savedBillId != null) "View bill" else null, withDismissAction = true)
                if (result == SnackbarResult.ActionPerformed) {
                    val id = cart.savedBillId
                    val day = cart.savedBillDay
                    if (id != null && day != null) onViewBill(id, day)
                }
            }
            vm.dismissMessage()
        }
    }
    LaunchedEffect(cart.lines.isEmpty()) { if (cart.lines.isEmpty()) showCart = false }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val wide = maxWidth >= 680.dp && LocalDensity.current.fontScale < 1.5f
        LaunchedEffect(wide, cart.lines.isNotEmpty()) { if (wide && cart.lines.isNotEmpty()) showCart = true }
        val activity = LocalActivity.current
        // Keep a draft alive on older Android versions too, whose root Back normally finishes the activity.
        BackHandler(enabled = cart.lines.isNotEmpty() && (!showCart || wide)) { activity?.moveTaskToBack(true) }
        BackHandler(enabled = !wide && showCart) { showCart = false }
        val reduce = LocalReduceMotion.current
        val keyboard = LocalSoftwareKeyboardController.current
        // phone bill rises from the "View bill" bar and sinks back into it
        AnimatedContent(
            targetState = !wide && showCart,
            modifier = Modifier.fillMaxSize(),
            transitionSpec = {
                when {
                    reduce -> EnterTransition.None togetherWith ExitTransition.None
                    targetState -> (slideInVertically(tween(Motion.SCREEN, easing = EmphasizedEasing)) { it / 6 } + fadeIn(tween(Motion.STANDARD))) togetherWith
                        fadeOut(tween(Motion.QUICK))
                    else -> fadeIn(tween(Motion.STANDARD, delayMillis = 40)) togetherWith
                        (slideOutVertically(tween(Motion.STANDARD)) { it / 6 } + fadeOut(tween(Motion.QUICK)))
                }
            },
            label = "cartSheet",
        ) { cartOnly ->
            if (cartOnly) {
                CartPanel(cart, vm, menu, Modifier.fillMaxSize(), digitalVerified, { digitalVerified = it }, onBack = { showCart = false })
            } else Row(Modifier.fillMaxSize()) {
                ScreenFrame("Sell", Modifier.weight(1f)) {
                    // remembered: every +/- tap recomposes this screen, the menu itself rarely changes
                    val groups = remember(menu) { menuGroups(menu.map { it.item }) }
                    val group = cart.category.takeIf { it in groups } ?: groups.firstOrNull().orEmpty()
                    val tabItems = remember(menu, inStockOnly) { (if (inStockOnly) menu.filter { it.stock > 0 } else menu).map { it.item } }
                    // a search spans every category, so the tabs don't hide a match
                    // counted stock, not stock minus the bill, so a tile doesn't vanish while its last piece is being sold
                    val shown = remember(menu, group, query, inStockOnly) {
                        (if (query.isBlank()) menu.filter { it.item.menuGroup() == group }
                            else menu.filter { it.item.name.contains(query.trim(), ignoreCase = true) })
                            .let { if (inStockOnly) it.filter { i -> i.stock > 0 } else it }
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = if (LocalDensity.current.fontScale >= 1.4f) 250.dp else 148.dp),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    ) {
                        item(key = "search", span = { GridItemSpan(maxLineSpan) }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    query, { query = it },
                                    label = { Text("Search flavours") },
                                    leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null, modifier = Modifier.size(20.dp)) },
                                    singleLine = true,
                                    trailingIcon = if (query.isEmpty()) null else ({
                                        IconButton(onClick = { query = "" }, Modifier.semantics { contentDescription = "Clear search" }) {
                                            Text("×", fontSize = 24.sp, color = Nutrice.Muted)
                                        }
                                    }),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.weight(1f),
                                )
                                InStockToggle(inStockOnly, Modifier.padding(start = 10.dp)) { inStockOnly = it }
                            }
                        }
                        // a search covers every tab, so none shows as picked; tapping one ends the search
                        item(key = "categories", span = { GridItemSpan(maxLineSpan) }) {
                            CategoryTabs(if (query.isBlank()) group else "", groups, tabItems, { query = ""; vm.pickCategory(it) }, sidePadding = 0.dp)
                        }
                        if (menu.isNotEmpty() && menu.all { it.stock <= 0 }) item(key = "no-stock", span = { GridItemSpan(maxLineSpan) }) {
                            NoStockBanner(onOpenStock)
                        }
                        if (shown.isEmpty()) item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                            Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                                Text(when {
                                    menu.isEmpty() -> "Your menu is empty. Add products in More → Menu."
                                    query.isNotBlank() -> "No flavour matches “${query.trim()}”"
                                    else -> "Nothing in stock here"
                                }, fontSize = 16.sp, color = Nutrice.Muted, textAlign = TextAlign.Center)
                            }
                        }
                        items(shown, key = { it.item.id }) { item ->
                            val qty = cart.qtyOf(item.item.id)
                            Box(Modifier.animateItem(fadeInSpec = enter(), placementSpec = enter(), fadeOutSpec = exit())) {
                                FlavourTile(item, qty, editable = cart.editable, onAdd = { vm.add(item) },
                                    onRemove = { vm.change(item.item.id, item.item.name, item.item.price, -1) })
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
                            modifier = Modifier.fillMaxWidth().padding(16.dp).heightIn(min = 56.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Nutrice.Mango, contentColor = Nutrice.Plum),
                        ) {
                            Column(Modifier.weight(1f).padding(vertical = 4.dp), horizontalAlignment = Alignment.Start) {
                                Text("${cart.count} ${if (cart.count == 1) "item" else "items"} in bill", fontSize = 12.sp)
                                Text(rupees(cart.total), fontSize = 24.sp, fontWeight = FontWeight.Bold)
                            }
                            Text("Review bill", Modifier.weight(1f), fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
                            Icon(painterResource(R.drawable.ic_back), contentDescription = null, modifier = Modifier.padding(start = 8.dp).size(20.dp).rotate(180f))
                        }
                    }
                }
                if (wide) CartPanel(cart, vm, menu, Modifier.width(if (this@BoxWithConstraints.maxWidth >= 840.dp) 380.dp else 320.dp).fillMaxHeight(), digitalVerified, { digitalVerified = it })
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
    TextButton(
        onClick = onOpenStock,
        modifier = Modifier.padding(vertical = 4.dp).fillMaxWidth()
            .background(Nutrice.Warning, RoundedCornerShape(12.dp)).heightIn(min = 48.dp),
    ) {
        Icon(painterResource(R.drawable.ic_nav_stock), contentDescription = null, tint = Nutrice.OnWarning, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text("Add stock to start selling", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Nutrice.OnWarning)
    }
}

/** Sits beside the search field and matches its height and corners, so the two read as one toolbar. */
@Composable
private fun InStockToggle(on: Boolean, modifier: Modifier = Modifier, onChange: (Boolean) -> Unit) {
    // mango, not plum: plum already means "selected price group" in the tabs below
    val fill by animateColorAsState(if (on) Nutrice.Mango else Nutrice.Surface, enter(), label = "stockFill")
    val edge by animateColorAsState(if (on) Nutrice.Mango else Nutrice.Line, enter(), label = "stockEdge")
    val press = remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    Surface(
        checked = on,
        onCheckedChange = { haptic.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff); onChange(it) },
        interactionSource = press,
        shape = RoundedCornerShape(16.dp),
        color = fill,
        contentColor = if (on) Nutrice.Plum else Nutrice.PurpleDeep,
        border = BorderStroke(2.dp, edge),
        modifier = modifier.pressScale(press).heightIn(min = 56.dp).semantics { role = Role.Switch; contentDescription = "In stock only" },
    ) {
        Row(Modifier.padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            val reduce = LocalReduceMotion.current
            AnimatedContent(
                on,
                transitionSpec = {
                    if (reduce) EnterTransition.None togetherWith ExitTransition.None
                    else (fadeIn(tween(300, easing = EmphasizedEasing)) + scaleIn(tween(300, easing = EmphasizedEasing), initialScale = 0.25f)) togetherWith
                        (fadeOut(tween(300, easing = EmphasizedEasing)) + scaleOut(tween(300, easing = EmphasizedEasing), targetScale = 0.25f))
                },
                label = "stockIcon",
            ) { checked ->
                Icon(painterResource(if (checked) R.drawable.ic_check else R.drawable.ic_nav_stock), contentDescription = null, modifier = Modifier.size(20.dp))
            }
            if (LocalDensity.current.fontScale < 1.4f) {
                Spacer(Modifier.width(8.dp))
                Text("In stock", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** Menu tab an item sits in: its category name and price, e.g. "Ice Cream · ₹25". */
internal fun ItemEntity.menuGroup() = "$type · ₹$price"

/** Every tab for [items], cheapest first, then by name. */
internal fun menuGroups(items: List<ItemEntity>): List<String> =
    items.sortedWith(compareBy({ it.price }, { it.type })).map { it.menuGroup() }.distinct()

/** Category tabs shared by Home and Stock; [items] feed the count pill on each tab. */
@Composable
internal fun CategoryTabs(
    current: String,
    groups: List<String>,
    items: List<ItemEntity>,
    onPick: (String) -> Unit,
    sidePadding: Dp = 16.dp,
    onEditMargin: ((String) -> Unit)? = null,
) {
    val haptic = LocalHapticFeedback.current
    val counts = remember(items) { items.groupingBy { it.menuGroup() }.eachCount() }
    Row(
        Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = sidePadding, vertical = 4.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        groups.forEach { c ->
            val selected = c == current
            val press = remember { MutableInteractionSource() }
            val pick = {
                if (!selected) haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                onPick(c)
            }
            val tap = if (onEditMargin == null) {
                Modifier.clickable(interactionSource = press, role = Role.Tab, onClick = pick)
            } else {
                Modifier.combinedClickable(
                    interactionSource = press, role = Role.Tab, onClick = pick, onDoubleClick = { onEditMargin(c) },
                ).semantics {
                    customActions = listOf(CustomAccessibilityAction("Edit item margin") { onEditMargin(c); true })
                }
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = if (selected) Nutrice.PurpleDeep else Nutrice.Surface,
                contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else Nutrice.PurpleDeep,
                border = BorderStroke(2.dp, if (selected) Nutrice.PurpleDeep else Nutrice.Line),
                modifier = Modifier.pressScale(press).heightIn(min = 48.dp),
            ) {
                Row(
                    Modifier.heightIn(min = 48.dp).then(tap).semantics { this.selected = selected }
                        .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // category over price: one long "Ice Cream · ₹25" line made the row scroll far on a phone
                    Column {
                        Text(c.substringBeforeLast(" · "), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, lineHeight = 14.sp)
                        Text(c.substringAfterLast(" · "), fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 20.sp)
                    }
                    // purple count pill; flips to lilac on the plum selected tab so it never disappears into it
                    val pill by animateColorAsState(if (selected) Nutrice.Lilac else Nutrice.Purple, enter(), label = "countPill")
                    val count = counts[c] ?: 0
                    Box(
                        Modifier.padding(start = 10.dp).defaultMinSize(minWidth = 30.dp, minHeight = 30.dp).background(pill, RoundedCornerShape(50)).padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        RollingText("$count", count, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = if (selected) Nutrice.PurpleDeep else Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun FlavourTile(item: ItemWithStock, qty: Int, editable: Boolean, onAdd: () -> Unit, onRemove: () -> Unit) {
    val left = item.stock - qty
    val out = left <= 0
    val haptic = LocalHapticFeedback.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (qty > 0) Nutrice.MangoTint else Nutrice.Surface,
        border = BorderStroke(1.dp, if (qty > 0) Nutrice.Mango else Nutrice.Line),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
        Column(Modifier.fillMaxWidth().clickable(enabled = editable && !out, role = Role.Button, onClickLabel = "Add ${item.item.name}") {
            haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
            onAdd()
        }.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                val photo = itemPhoto(item.item)
                if (photo != null) Image(photo, contentDescription = null, contentScale = ContentScale.Crop,
                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)))
                else Box(Modifier.size(48.dp).background(Color(item.item.color), RoundedCornerShape(12.dp)))
                Text(rupees(item.item.price), modifier = Modifier.weight(1f).padding(start = 8.dp), textAlign = TextAlign.End,
                    fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Nutrice.PurpleDeep)
            }
            Text(item.item.name, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, color = Nutrice.Ink,
                modifier = Modifier.heightIn(min = 40.dp),
                style = LocalTextStyle.current.copy(hyphens = Hyphens.Auto, lineBreak = LineBreak.Paragraph))
            Text(if (out) "Out of stock" else "$left left", fontSize = 12.sp,
                color = if (out) Nutrice.Danger else if (left <= item.item.lowStock) Nutrice.LowStock else Nutrice.Muted)
        }
            HorizontalDivider(color = Nutrice.Line)
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                StepButton("−", "One less ${item.item.name}", enabled = editable && qty > 0, onClick = onRemove)
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text("$qty", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Nutrice.Ink,
                        modifier = Modifier.clearAndSetSemantics { contentDescription = "$qty in bill" })
                }
                StepButton("+", "One more ${item.item.name}", enabled = editable && !out, onClick = onAdd)
            }
        }
    }
}

@Composable
private fun CartPanel(cart: CartState, vm: BillingViewModel, menu: List<ItemWithStock>, modifier: Modifier,
    digitalVerified: Boolean, onVerifyPayment: (Boolean) -> Unit, onBack: (() -> Unit)? = null) {
    Column(modifier.background(Nutrice.Surface)) {
        BoxWithConstraints(Modifier.fillMaxWidth().background(Nutrice.Plum).statusBarsPadding().padding(horizontal = 8.dp)) {
            val sideWidth = ((maxWidth - 112.dp) / 2 - 8.dp).coerceAtLeast(0.dp)
            Row(Modifier.fillMaxWidth().heightIn(min = 64.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.width(sideWidth), verticalAlignment = Alignment.CenterVertically) {
                    if (onBack != null) IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_back), contentDescription = "Back to menu", tint = Color.White)
                    }
                    Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                        Text("Current bill", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.semantics { heading() })
                        Text("${cart.count} ${if (cart.count == 1) "item" else "items"}", fontSize = 12.sp, color = Nutrice.OnPlum)
                    }
                }
                Image(cachedImage(R.drawable.nutrice_logo_wide), contentDescription = "Nutrice", contentScale = ContentScale.Fit,
                    modifier = Modifier.padding(horizontal = 8.dp).size(width = 112.dp, height = 52.dp))
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                    TextButton(onClick = vm::clear, enabled = cart.lines.isNotEmpty() && cart.editable) {
                        Text("Clear", color = if (cart.editable) Color.White else Nutrice.OnPlum.copy(alpha = 0.4f))
                    }
                }
            }
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (cart.lines.isEmpty()) item {
                Column(Modifier.padding(vertical = 32.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("No items yet", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Nutrice.Ink)
                    Text("Choose a flavour to start a bill.", color = Nutrice.Muted)
                }
            }
            items(cart.lines, key = { it.itemId }) { line ->
                Column(Modifier.animateItem(fadeInSpec = enter(), placementSpec = enter(), fadeOutSpec = exit()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(line.name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Nutrice.Ink)
                    Text("${rupees(line.unitPrice)} each", fontSize = 12.sp, color = Nutrice.Muted)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        StepButton("−", "One less ${line.name}", enabled = cart.editable) { vm.change(line.itemId, line.name, line.unitPrice, -1) }
                        Text("${line.qty}", Modifier.padding(horizontal = 16.dp), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Nutrice.Ink)
                        val stock = menu.firstOrNull { it.item.id == line.itemId }?.stock ?: 0
                        StepButton("+", "One more ${line.name}", enabled = cart.editable && line.qty < stock) { vm.change(line.itemId, line.name, line.unitPrice, +1) }
                        Spacer(Modifier.weight(1f))
                        Text(rupees(line.amount), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Nutrice.Ink)
                    }
                    HorizontalDivider(color = Nutrice.Line)
                }
            }
            if (cart.lines.isNotEmpty()) item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Payment", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Nutrice.Ink)
                    PaymentPicker(cart.method, vm::pickMethod, enabled = cart.editable)
                    when (cart.method) {
                        PayMethod.CASH -> CashDetail(cart, vm)
                        PayMethod.GPAY -> {
                            val upi = (LocalContext.current.applicationContext as NutriceApp).settings.collectAsStateWithLifecycle().value?.get(SettingKey.UPI_ID)
                            Text("Check the received payment in the shop's GPay app${upi?.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()}. Saving this bill records the payment; it does not collect it.", fontSize = 14.sp, color = Nutrice.Muted)
                        }
                        PayMethod.SPLIT -> SplitDetail(cart, vm)
                    }
                    if (cart.method != PayMethod.CASH) Row(
                        Modifier.fillMaxWidth().background(if (digitalVerified) Nutrice.Success else Nutrice.Lilac, RoundedCornerShape(12.dp))
                            .toggleable(value = digitalVerified, enabled = cart.editable, role = Role.Checkbox, onValueChange = onVerifyPayment)
                            .padding(8.dp).heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = digitalVerified, onCheckedChange = null, enabled = cart.editable)
                        Spacer(Modifier.width(8.dp))
                        Text("I verified the GPay payment", color = Nutrice.Ink, fontSize = 14.sp)
                    }
                    if (!cart.editable && !cart.saving) Text("This payment is being checked. Retry to resolve the same bill before starting another.", color = Nutrice.OnWarning,
                        modifier = Modifier.background(Nutrice.Warning, RoundedCornerShape(8.dp)).padding(12.dp))
                }
            }
        }
        HorizontalDivider(color = Nutrice.Line)
        Column(Modifier.fillMaxWidth().background(Nutrice.Cream).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Total", fontSize = 16.sp, color = Nutrice.Muted, modifier = Modifier.weight(1f))
                Text(rupees(cart.total), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Nutrice.Ink)
            }
            Button(onClick = vm::charge,
                enabled = cart.canSubmitPayment(digitalVerified),
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp), shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Nutrice.Mango, contentColor = Nutrice.Plum)) {
                if (cart.saving) {
                    CircularProgressIndicator(Modifier.size(20.dp), color = Nutrice.Plum, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                }
                Text(when {
                    cart.saving -> "Saving…"
                    !cart.editable -> "Check saved bill"
                    cart.method == PayMethod.CASH -> "Save cash sale"
                    else -> "Confirm payment & save"
                }, fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            }
        }
    }
}
/** The 0.96 press shrink every tappable control on Home shares; it springs back if the finger slides off. */
@Composable
private fun Modifier.pressScale(source: MutableInteractionSource): Modifier {
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, if (pressed) enter(Motion.QUICK) else pop(), label = "press")
    return graphicsLayer { scaleX = scale; scaleY = scale }
}

@Composable
private fun StepButton(label: String, description: String, enabled: Boolean = true, onClick: () -> Unit) {
    val press = remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    Surface(
        onClick = { haptic.performHapticFeedback(HapticFeedbackType.VirtualKey); onClick() },
        enabled = enabled,
        interactionSource = press,
        shape = RoundedCornerShape(12.dp),
        color = Nutrice.Lilac,
        contentColor = if (enabled) Nutrice.PurpleDeep else Nutrice.Muted.copy(alpha = 0.35f),
        modifier = Modifier.pressScale(press).size(48.dp).semantics { contentDescription = description },
    ) {
        Box(contentAlignment = Alignment.Center) { Text(label, fontSize = 22.sp, fontWeight = FontWeight.Bold) }
    }
}

/** The purple highlight slides to the chosen option instead of jumping. */
@Composable
private fun PaymentPicker(current: PayMethod, onPick: (PayMethod) -> Unit, enabled: Boolean = true) {
    val options = PayMethod.entries
    BoxWithConstraints(Modifier.fillMaxWidth().background(Nutrice.Lilac, RoundedCornerShape(16.dp)).padding(4.dp)) {
        val gap = 6.dp
        val slot = (maxWidth - gap * (options.size - 1)) / options.size
        val x by animateDpAsState((slot + gap) * options.indexOf(current), enter(), label = "payHighlight")
        Box(Modifier.offset { IntOffset(x.roundToPx(), 0) }.width(slot).height(48.dp).background(Nutrice.PurpleDeep, RoundedCornerShape(12.dp)))
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            options.forEach { m ->
                val selected = m == current
                val textColor by animateColorAsState(if (selected) MaterialTheme.colorScheme.onPrimary else Nutrice.PurpleDeep, enter(), label = "payText")
                Surface(
                    onClick = { onPick(m) },
                    enabled = enabled,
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CashDetail(cart: CartState, vm: BillingViewModel, total: Long = cart.total) {
    var typed by rememberSaveable { mutableStateOf("") }
    // a saved or cleared bill resets received to null; drop the typed amount with it
    LaunchedEffect(cart.received) { if (cart.received == null) typed = "" }
    val short = cart.received != null && cart.received < total
    val received = cart.received?.takeIf { it >= total } ?: total
    // exact, then the notes customers usually hand over: next ₹50, next ₹100, ₹500
    val options = listOf(total, roundUp(total, 50), roundUp(total, 100), roundUp(total, 500)).distinct()
    // the picks get their own row: four of them beside the field left it too narrow to type in on a phone
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEachIndexed { i, v ->
            val selected = typed.isEmpty() && v == received
            val label = if (i == 0) "Exact" else rupees(v)
            Surface(
                onClick = { typed = ""; vm.setReceived(v) },
                enabled = cart.editable,
                shape = RoundedCornerShape(12.dp),
                color = if (selected) Nutrice.Lilac else Nutrice.Surface,
                border = BorderStroke(if (selected) 2.dp else 1.5.dp, if (selected) Nutrice.PurpleDeep else Nutrice.Line),
                modifier = Modifier.heightIn(min = 48.dp).semantics { role = Role.RadioButton; this.selected = selected; contentDescription = "Received $label" },
            ) {
                Box(Modifier.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                    Text(label, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Nutrice.Ink)
                }
            }
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = typed,
            enabled = cart.editable,
            onValueChange = { t ->
                typed = t.filter(Char::isDigit).take(6)
                vm.setReceived(typed.toLongOrNull() ?: total)
            },
            label = { Text("Received ₹", fontSize = 14.sp) },
            singleLine = true,
            isError = short,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f),
        )
        Column(Modifier.weight(1f)) {
            Text("Change to return", fontSize = 13.sp, color = Nutrice.Muted)
            Text(rupees(received - total), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
    }
    if (short) Text("Given amount is less than the total", fontSize = 12.sp, color = Nutrice.Danger)
}

@Composable
private fun SplitDetail(cart: CartState, vm: BillingViewModel) {
    val payment = cart.payment
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = cart.splitGpay,
            enabled = cart.editable,
            onValueChange = vm::setSplitGpay,
            label = { Text("Paid on GPay ₹") },
            singleLine = true,
            isError = cart.splitGpay.isNotEmpty() && payment == null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
        )
        Column(Modifier.weight(1f)) {
            Text("Cash due", fontSize = 12.sp, color = Nutrice.Muted)
            Text(payment?.let { rupees(it.cash) } ?: "—", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
    }
    if (cart.splitGpay.isNotEmpty() && payment == null) {
        Text("GPay must be between ₹1 and ${rupees(cart.total - 1)}", fontSize = 12.sp, color = Nutrice.Danger)
    }
    // customer may hand over a bigger note for the cash part; change comes from the drawer
    if (payment != null) CashDetail(cart, vm, total = payment.cash)
}

private fun roundUp(amount: Long, step: Long): Long = if (amount <= 0) step else ((amount + step - 1) / step) * step

