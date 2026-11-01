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
import androidx.compose.foundation.clickable
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nutrice.pos.NutriceApp
import com.nutrice.pos.data.SettingKey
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
import com.nutrice.pos.ui.theme.Nutrice
import com.nutrice.pos.ui.theme.enter
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.snap
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith

enum class Dest(val label: String, @param:DrawableRes val icon: Int, val ownerOnly: Boolean = false) {
    Billing("Home", R.drawable.ic_nav_billing),
    Bills("Bills", R.drawable.ic_nav_bills),
    Stock("Stock", R.drawable.ic_nav_stock),
    Expenses("Expenses", R.drawable.ic_nav_expenses),
    DayClose("Day close", R.drawable.ic_nav_dayclose),
    Reports("My Nutrice", R.drawable.ic_nav_profile, ownerOnly = true),
    Menu("Menu", R.drawable.ic_nav_menu, ownerOnly = true),
    Settings("Settings", R.drawable.ic_nav_settings, ownerOnly = true),
}

private val phoneTabs = listOf(Dest.Billing, Dest.Bills, Dest.Stock, Dest.DayClose)

/** Side rail on tablets (>= 600dp wide), bottom bar with a More page on phones. Locked behind a PIN once one is set. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppShell() {
    val app = LocalContext.current.applicationContext as NutriceApp
    val settings by app.settings.collectAsStateWithLifecycle()
    val role by app.role.collectAsStateWithLifecycle()
    val loaded = settings ?: run { Box(Modifier.fillMaxSize().background(Nutrice.Plum)); return }
    if (app.effectiveRole(loaded, role) == null) {
        LockScreen(loaded) { app.role.value = it }
        return
    }
    val lockable = loaded[SettingKey.OWNER_PIN] != null

    var dest by rememberSaveable { mutableStateOf(Dest.Billing) }
    var showMore by rememberSaveable { mutableStateOf(false) }
    val gate = rememberOwnerGate()
    val open: (Dest) -> Unit = { d -> if (d.ownerOnly) gate.run { dest = d; showMore = false } else { dest = d; showMore = false } }
    // A staff session never stays on an owner screen after someone locks and a staff PIN unlocks.
    LaunchedEffect(role) { if (dest.ownerOnly && app.effectiveRole(loaded, role) != com.nutrice.pos.domain.Role.OWNER) dest = Dest.Billing }

    BoxWithConstraints(Modifier.fillMaxSize().background(Nutrice.Cream)) {
        val wide = maxWidth >= 600.dp
        // Back walks up to Home (via the More page for phone screens reached from it); on Home the system exits.
        val back: (() -> Unit)? = when {
            !wide && showMore -> ({ showMore = false })
            dest == Dest.Billing -> null
            !wide && dest !in phoneTabs -> ({ showMore = true })
            else -> ({ dest = Dest.Billing })
        }
        BackHandler(enabled = back != null) { back?.invoke() }
        CompositionLocalProvider(LocalShowBack provides (back != null)) {
        if (wide) {
            Row(Modifier.fillMaxSize().imePadding()) {
                SideRail(dest, onLock = if (lockable) ({ app.role.value = null }) else null, onPick = open)
                AnimatedScreen(dest, Modifier.weight(1f)) { d -> DestinationScreen(d ?: dest, Modifier.fillMaxSize(), onOpenStock = { open(Dest.Stock) }) }
            }
        } else {
            Column(Modifier.fillMaxSize().imePadding()) {
                // null = the More page, so it animates like any other screen
                AnimatedScreen(if (showMore) null else dest, Modifier.weight(1f)) { d ->
                    if (d == null) {
                        MoreScreen(Modifier.fillMaxSize(), onLock = if (lockable) ({ app.role.value = null }) else null, onPick = open)
                    } else {
                        DestinationScreen(d, Modifier.fillMaxSize(), onOpenStock = { open(Dest.Stock) })
                    }
                }
                // hidden while typing so the field being filled keeps the room above the keyboard
                if (!WindowInsets.isImeVisible) Row(
                    Modifier.fillMaxWidth().background(Nutrice.Plum).navigationBarsPadding().selectableGroup(),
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
private fun SideRail(current: Dest, onLock: (() -> Unit)?, onPick: (Dest) -> Unit) {
    Column(
        Modifier.fillMaxHeight().width(88.dp).background(Nutrice.Plum)
            .statusBarsPadding().navigationBarsPadding().padding(vertical = 14.dp).selectableGroup(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Image(
            cachedImage(R.drawable.nutrice_logo),
            contentDescription = if (onLock != null) "Lock the app" else "Nutrice",
            contentScale = ContentScale.Crop,
            modifier = Modifier.padding(bottom = 14.dp).size(60.dp).clip(CircleShape).border(3.dp, Nutrice.Mango, CircleShape)
                .then(if (onLock != null) Modifier.clickable(onClick = onLock) else Modifier),
        )
        Dest.entries.forEach { d ->
            if (d == Dest.Settings) Spacer(Modifier.weight(1f))
            NavItem(d.label, d.icon, d == current, Modifier.size(76.dp, 72.dp)) { onPick(d) }
        }
    }
}

@Composable
private fun NavItem(label: String, @DrawableRes icon: Int, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val color by animateColorAsState(if (selected) Nutrice.Mango else Nutrice.OnPlum, enter(Motion.QUICK), label = "navText")
    val bg by animateColorAsState(if (selected) Nutrice.Mango.copy(alpha = 0.18f) else Nutrice.Mango.copy(alpha = 0f), enter(Motion.STANDARD), label = "navBg")
    Column(
        modifier.clip(RoundedCornerShape(16.dp))
            .background(bg)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = color)
        Spacer(Modifier.height(6.dp))
        // shrinks instead of wrapping: at large font sizes "Day close" broke onto a second line
        Text(label, color = color, fontWeight = FontWeight.SemiBold, maxLines = 1, autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = 12.sp))
    }
}

/** Purple header with the brand drip edge, shared by every screen. */
@Composable
fun ScreenFrame(
    title: String,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxHeight()) {
        val showBack = LocalShowBack.current
        // goes through the dispatcher so it does exactly what the back gesture does, inner screens included
        val dispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
        val back: @Composable () -> Unit = {
            IconButton(onClick = { dispatcher?.onBackPressed() }, Modifier.padding(end = 4.dp)) {
                Icon(painterResource(R.drawable.ic_back), contentDescription = "Back", tint = Color.White)
            }
        }
        // wordmark band cut from the round logo, so the full "Nutrice" reads in a short header
        val logo: @Composable (Modifier) -> Unit = { m ->
            Image(cachedImage(R.drawable.nutrice_logo_wide), contentDescription = "Nutrice", contentScale = ContentScale.Fit, modifier = m.aspectRatio(420f / 196f))
        }
        BoxWithConstraints(Modifier.fillMaxWidth().background(Nutrice.Purple).statusBarsPadding()) {
            if (maxWidth >= 720.dp) {
                // equal side slots keep the logo dead centre whatever the title and actions hold
                Row(Modifier.fillMaxWidth().height(76.dp).padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        if (showBack) back()
                        Text(title, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.2.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    logo(Modifier.padding(horizontal = 16.dp).height(50.dp))
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End, content = actions)
                }
            } else {
                // phones: logo gets its own row so the title and date controls never run into it
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    Box(Modifier.fillMaxWidth().height(56.dp)) {
                        if (showBack) Box(Modifier.align(Alignment.CenterStart)) { back() }
                        logo(Modifier.align(Alignment.Center).height(44.dp))
                    }
                    Row(Modifier.fillMaxWidth().height(52.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            title, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.2.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 8.dp, end = 8.dp),
                        )
                        actions()
                    }
                }
            }
        }
        Image(
            painterResource(R.drawable.drip),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxWidth().height(30.dp),
        )
        content()
    }
}

/**
 * The new screen fades and lifts in on top of the old one, which stays opaque underneath until it is done:
 * a cross-fade let the cream background flash through between screens. Nothing moves with "Remove animations" on.
 */
@Composable
private fun AnimatedScreen(target: Dest?, modifier: Modifier, content: @Composable (Dest?) -> Unit) {
    val reduce = LocalReduceMotion.current
    AnimatedContent(
        targetState = target,
        modifier = modifier,
        transitionSpec = { (EnterTransition.None togetherWith ExitTransition.KeepUntilTransitionsFinished).apply { targetContentZIndex = 1f } },
        label = "screen",
    ) { d ->
        val shown by transition.animateFloat({ if (reduce) snap() else tween(Motion.STANDARD, easing = FastOutSlowInEasing) }, label = "screenIn") {
            if (it == EnterExitState.PreEnter) 0f else 1f
        }
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                alpha = shown
                translationY = (1 - shown) * 24.dp.toPx()
                // fades each draw call instead of rendering the whole screen offscreen, which dropped frames on the phone's GPU
                compositingStrategy = CompositingStrategy.ModulateAlpha
            }.background(Nutrice.Cream),
        ) { content(d) }
    }
}

@Composable
private fun DestinationScreen(dest: Dest, modifier: Modifier, onOpenStock: () -> Unit) {
    when (dest) {
        Dest.Billing -> BillingScreen(modifier, onOpenStock)
        Dest.Bills -> BillsScreen(modifier)
        Dest.Stock -> StockScreen(modifier)
        Dest.Expenses -> ExpensesScreen(modifier)
        Dest.Settings -> SettingsScreen(modifier)
        Dest.DayClose -> DayCloseScreen(modifier)
        Dest.Reports -> ReportsScreen(modifier)
        Dest.Menu -> MenuScreen(modifier)
    }
}

@Composable
private fun MoreScreen(modifier: Modifier, onLock: (() -> Unit)?, onPick: (Dest) -> Unit) {
    ScreenFrame("More", modifier, actions = {
        if (onLock != null) TextButton(onClick = onLock) { Text("Lock", color = Color.White, fontSize = 16.sp) }
    }) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(Dest.Reports, Dest.Menu, Dest.Expenses, Dest.Settings).forEach { d ->
                Button(
                    onClick = { onPick(d) },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Nutrice.PurpleDeep),
                ) {
                    Icon(painterResource(d.icon), contentDescription = null)
                    Spacer(Modifier.width(12.dp))
                    Text(d.label, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
