package com.nutrice.pos.ui

import com.nutrice.pos.ui.billing.cachedImage
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.annotation.DrawableRes
import androidx.compose.material3.IconButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nutrice.pos.R
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nutrice.pos.NutriceApp
import com.nutrice.pos.ui.billing.BillingScreen
import com.nutrice.pos.ui.bills.BillsScreen
import com.nutrice.pos.ui.dayclose.DayCloseScreen
import com.nutrice.pos.ui.expenses.ExpensesScreen
import com.nutrice.pos.ui.reports.ReportsScreen
import com.nutrice.pos.ui.settings.MenuScreen
import com.nutrice.pos.ui.settings.SettingsScreen
import com.nutrice.pos.ui.stock.StockScreen
import com.nutrice.pos.ui.theme.LocalReduceMotion
import com.nutrice.pos.ui.theme.Motion
import com.nutrice.pos.ui.theme.EmphasizedEasing
import androidx.compose.animation.core.updateTransition
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.nutrice.pos.ui.theme.Nutrice
import com.nutrice.pos.ui.theme.enter
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.snap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween

enum class Dest(val label: String, @param:DrawableRes val icon: Int, val ownerOnly: Boolean = false) {
    Billing("Sell", R.drawable.ic_nav_billing),
    Bills("Bills", R.drawable.ic_nav_bills),
    Stock("Stock", R.drawable.ic_nav_stock),
    Expenses("Expenses", R.drawable.ic_nav_expenses),
    DayClose("Day", R.drawable.ic_nav_dayclose),
    Reports("Overview", R.drawable.ic_nav_profile, ownerOnly = true),
    Menu("Menu", R.drawable.ic_nav_menu, ownerOnly = true),
    Settings("Settings", R.drawable.ic_nav_settings, ownerOnly = true),
}

private val phoneTabs = listOf(Dest.Billing, Dest.Bills, Dest.Stock, Dest.DayClose)

/** Side rail on tablets (>= 600dp wide), bottom bar with a More page on phones. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppShell() {
    val app = LocalContext.current.applicationContext as NutriceApp
    val settings by app.settings.collectAsStateWithLifecycle()
    if (settings == null) {
        Box(Modifier.fillMaxSize().background(Nutrice.Plum), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                CircularProgressIndicator(color = Nutrice.Mango)
                Text("Opening Nutrice…", color = Nutrice.OnPlum)
            }
        }
        return
    }

    var dest by rememberSaveable { mutableStateOf(Dest.Billing) }
    var showMore by rememberSaveable { mutableStateOf(false) }
    var savedBillId by rememberSaveable { mutableStateOf<Long?>(null) }
    var savedBillDay by rememberSaveable { mutableStateOf<String?>(null) }
    val gate = rememberOwnerGate()
    val open: (Dest) -> Unit = { d -> if (d.ownerOnly) gate.run { dest = d; showMore = false } else { dest = d; showMore = false } }

    BoxWithConstraints(Modifier.fillMaxSize().background(Nutrice.Cream)) {
        val wide = maxWidth >= 600.dp
        // Back walks up to Home (via the More page for phone screens reached from it); on Home the system exits.
        val back: (() -> Unit)? = when {
            showMore -> ({ showMore = false; dest = Dest.Billing })
            dest == Dest.Billing -> null
            dest !in phoneTabs -> ({ showMore = true })
            else -> ({ dest = Dest.Billing })
        }
        BackHandler(enabled = back != null) { back?.invoke() }
        CompositionLocalProvider(LocalShowBack provides (back != null)) {
        Box(Modifier.fillMaxSize()) {
            if (wide) SideRail(dest, showMore, onPick = open, onMore = { showMore = true })
            // One screen call site preserves remembered state when the window switches between rail and bottom navigation.
            Column(Modifier.fillMaxSize().padding(start = if (wide) 88.dp else 0.dp).imePadding()) {
                // null = the More page, so it animates like any other screen
                AnimatedScreen(if (showMore) null else dest, Modifier.weight(1f)) { d ->
                    if (d == null) {
                        MoreScreen(Modifier.fillMaxSize(), onPick = open)
                    } else {
                        DestinationScreen(d, Modifier.fillMaxSize(), onOpenStock = { open(Dest.Stock) },
                            onViewBill = { id, day -> savedBillId = id; savedBillDay = day; open(Dest.Bills) },
                            savedBillId = savedBillId, savedBillDay = savedBillDay, onBillOpened = { savedBillId = null; savedBillDay = null })
                    }
                }
                // hidden while typing so the field being filled keeps the room above the keyboard
                if (!wide && !WindowInsets.isImeVisible) Row(
                    Modifier.fillMaxWidth().background(Nutrice.Surface).navigationBarsPadding().padding(horizontal = 4.dp, vertical = 4.dp).selectableGroup(),
                ) {
                    // min height, not fixed, so labels still fit at large system font sizes
                    phoneTabs.forEach { d ->
                        NavItem(d.label, d.icon, !showMore && d == dest, Modifier.weight(1f).heightIn(min = 72.dp)) { open(d) }
                    }
                    NavItem("More", R.drawable.ic_nav_more, showMore || dest !in phoneTabs, Modifier.weight(1f).heightIn(min = 72.dp)) {
                        showMore = true
                    }
                }
            }
        }
        }
    }
}

/** True when a back press has somewhere to go, so screen headers show a back arrow. */
private val LocalShowBack = compositionLocalOf { false }

@Composable
private fun SideRail(current: Dest, more: Boolean, onPick: (Dest) -> Unit, onMore: () -> Unit) {
    Column(
        Modifier.fillMaxHeight().width(88.dp).background(Nutrice.Surface)
            .statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(vertical = 12.dp).selectableGroup(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Image(
            cachedImage(R.drawable.nutrice_logo),
            contentDescription = "Nutrice",
            contentScale = ContentScale.Crop,
            modifier = Modifier.padding(bottom = 8.dp).size(48.dp).clip(CircleShape),
        )
        phoneTabs.forEach { d ->
            NavItem(d.label, d.icon, !more && d == current, Modifier.width(76.dp).heightIn(min = 72.dp)) { onPick(d) }
        }
        NavItem("More", R.drawable.ic_nav_more, more || current !in phoneTabs, Modifier.width(76.dp).heightIn(min = 72.dp), onMore)
    }
}

@Composable
private fun NavItem(label: String, @DrawableRes icon: Int, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val color by animateColorAsState(if (selected) Nutrice.PurpleDeep else Nutrice.Muted, enter(Motion.QUICK), label = "navText")
    val bg by animateColorAsState(if (selected) Nutrice.PurpleDeep else Color.Transparent, enter(Motion.STANDARD), label = "navBg")
    Column(
        modifier.clip(RoundedCornerShape(16.dp))
            .selectable(selected = selected, role = Role.Tab, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.width(56.dp).height(32.dp).background(bg, RoundedCornerShape(50)), contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else color, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.height(2.dp))
        Text(label, color = color, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.padding(horizontal = 2.dp, vertical = 4.dp))
    }
}

/** Compact task header; controls wrap when large text or a narrow window needs another row. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScreenFrame(
    title: String,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxHeight()) {
        val dispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
        BoxWithConstraints(Modifier.fillMaxWidth().background(Nutrice.Plum).statusBarsPadding().padding(horizontal = 16.dp)) {
            val sideWidth = ((maxWidth - 112.dp) / 2 - 8.dp).coerceAtLeast(0.dp)
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalArrangement = Arrangement.Center) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.width(sideWidth).heightIn(min = 64.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (LocalShowBack.current) IconButton(onClick = { dispatcher?.onBackPressed() }) {
                            Icon(painterResource(R.drawable.ic_back), contentDescription = "Back", tint = Color.White)
                        }
                        Text(title, color = Color.White, style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.weight(1f).semantics { heading() })
                    }
                    Image(cachedImage(R.drawable.nutrice_logo_wide), contentDescription = "Nutrice", contentScale = ContentScale.Fit,
                        modifier = Modifier.padding(horizontal = 8.dp).size(width = 112.dp, height = 52.dp))
                }
                Row(Modifier.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically, content = actions)
            }
        }
        content()
    }
}
/**
 * Opened screens stay composed and are only placed while shown: building one from scratch took 40-160 ms on the
 * phone at every tab switch. The new screen pushes in from the side of its tab, the old one drifting the other way;
 * only layers move (no fade), so the phone's GPU keeps up and the background never flashes through.
 */
@Composable
private fun AnimatedScreen(target: Dest?, modifier: Modifier, content: @Composable (Dest?) -> Unit) {
    val reduce = LocalReduceMotion.current
    val opened = remember { mutableStateListOf<Dest?>() }
    if (target !in opened) opened += target
    val switch = updateTransition(target, label = "screen")
    val focus = LocalFocusManager.current
    // a text field on the screen being left would otherwise keep the keyboard up
    LaunchedEffect(target) { focus.clearFocus() }
    Box(modifier.clipToBounds()) {
        opened.forEach { d ->
            key(d) {
                val shown = d == switch.targetState
                val placed = shown || d == switch.currentState
                // 0 = in place, 1 = off to its side
                val off = switch.animateFloat({ if (reduce) snap() else tween(Motion.SCREEN, easing = EmphasizedEasing) }, label = "off") { if (it == d) 0f else 1f }
                val other = if (shown) switch.currentState else switch.targetState
                val side = if ((d?.ordinal ?: Int.MAX_VALUE) >= (other?.ordinal ?: Int.MAX_VALUE)) 1f else -1f
                CompositionLocalProvider(LocalLifecycleOwner provides rememberScreenLifecycle(shown)) {
                    Box(
                        Modifier.fillMaxSize().zIndex(if (shown) 1f else 0f)
                            .layout { m, c ->
                                val p = m.measure(c)
                                layout(p.width, p.height) {
                                    if (placed) p.placeWithLayer(0, 0) { translationX = side * off.value * size.width * (if (shown) 1f else 0.25f) }
                                }
                            }
                            // touches on an empty spot of the screen on top never reach the one underneath
                            .pointerInput(Unit) {}
                            .background(Nutrice.Cream),
                    ) { content(d) }
                }
            }
        }
    }
}

/**
 * Follows the activity's lifecycle but stops at CREATED while its screen is hidden, so a kept screen stops
 * collecting data and its Back handlers go quiet until it is shown again.
 */
@Composable
private fun rememberScreenLifecycle(shown: Boolean): LifecycleOwner {
    val parent = LocalLifecycleOwner.current.lifecycle
    val owner = remember {
        object : LifecycleOwner {
            val registry = LifecycleRegistry(this)
            override val lifecycle: Lifecycle get() = registry
        }
    }
    DisposableEffect(parent, shown) {
        val sync = LifecycleEventObserver { _, _ ->
            owner.registry.currentState = if (shown) parent.currentState else minOf(parent.currentState, Lifecycle.State.CREATED)
        }
        parent.addObserver(sync)
        onDispose { parent.removeObserver(sync) }
    }
    return owner
}

@Composable
private fun DestinationScreen(dest: Dest, modifier: Modifier, onOpenStock: () -> Unit, onViewBill: (Long, String) -> Unit, savedBillId: Long?, savedBillDay: String?, onBillOpened: () -> Unit) {
    when (dest) {
        Dest.Billing -> BillingScreen(modifier, onOpenStock, onViewBill)
        Dest.Bills -> BillsScreen(modifier, savedBillId, savedBillDay, onBillOpened)
        Dest.Stock -> StockScreen(modifier)
        Dest.Expenses -> ExpensesScreen(modifier)
        Dest.Settings -> SettingsScreen(modifier)
        Dest.DayClose -> DayCloseScreen(modifier)
        Dest.Reports -> ReportsScreen(modifier)
        Dest.Menu -> MenuScreen(modifier)
    }
}

@Composable
private fun MoreScreen(modifier: Modifier, onPick: (Dest) -> Unit) {
    ScreenFrame("More", modifier) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Column(Modifier.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Shop tools", style = MaterialTheme.typography.titleLarge, color = Nutrice.Ink, modifier = Modifier.semantics { heading() })
                    Text("Daily operations and shop settings", color = Nutrice.Muted)
                }
            }
            items(listOf(
                Dest.Expenses to "Record spending and check cash paid out",
                Dest.Reports to "Sales, expenses and profit by month",
                Dest.Menu to "Products, prices and availability",
                Dest.Settings to "Shop details and local backups",
            ), key = { it.first }) { (d, detail) ->
                Surface(
                    onClick = { onPick(d) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 88.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = Nutrice.Surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, Nutrice.Line),
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.size(48.dp).background(Nutrice.Lilac, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                            Icon(painterResource(d.icon), contentDescription = null, tint = Nutrice.PurpleDeep)
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(d.label, style = MaterialTheme.typography.titleMedium, color = Nutrice.Ink)
                            Text(detail, color = Nutrice.Muted, style = MaterialTheme.typography.bodyMedium)
                        }
                        Icon(painterResource(R.drawable.ic_back), contentDescription = null, tint = Nutrice.Muted, modifier = Modifier.size(20.dp).rotate(180f))
                    }
                }
            }
        }
    }
}

