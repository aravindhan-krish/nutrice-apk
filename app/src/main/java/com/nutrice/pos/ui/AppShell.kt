package com.nutrice.pos.ui

import androidx.annotation.DrawableRes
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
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
import com.nutrice.pos.ui.settings.SettingsScreen
import com.nutrice.pos.ui.stock.StockScreen
import com.nutrice.pos.ui.theme.Nutrice

enum class Dest(val label: String, @param:DrawableRes val icon: Int, val ownerOnly: Boolean = false) {
    Billing("Billing", R.drawable.ic_nav_billing),
    Bills("Bills", R.drawable.ic_nav_bills),
    Stock("Stock", R.drawable.ic_nav_stock),
    Expenses("Expenses", R.drawable.ic_nav_expenses),
    DayClose("Day close", R.drawable.ic_nav_dayclose),
    Reports("Reports", R.drawable.ic_nav_reports, ownerOnly = true),
    Settings("Settings", R.drawable.ic_nav_settings, ownerOnly = true),
}

private val phoneTabs = listOf(Dest.Billing, Dest.Bills, Dest.Stock, Dest.DayClose)

/** Side rail on tablets (>= 600dp wide), bottom bar with a More page on phones. Locked behind a PIN once one is set. */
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
        if (maxWidth >= 600.dp) {
            Row(Modifier.fillMaxSize()) {
                SideRail(dest, onLock = if (lockable) ({ app.role.value = null }) else null, onPick = open)
                DestinationScreen(dest, Modifier.weight(1f))
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                if (showMore) {
                    MoreScreen(Modifier.weight(1f), onLock = if (lockable) ({ app.role.value = null }) else null, onPick = open)
                } else {
                    DestinationScreen(dest, Modifier.weight(1f))
                }
                Row(
                    Modifier.fillMaxWidth().background(Nutrice.Plum).navigationBarsPadding().height(72.dp).selectableGroup(),
                ) {
                    phoneTabs.forEach { d ->
                        NavItem(d.label, d.icon, !showMore && d == dest, Modifier.weight(1f).fillMaxHeight()) { open(d) }
                    }
                    NavItem("More", R.drawable.ic_nav_more, showMore || dest !in phoneTabs, Modifier.weight(1f).fillMaxHeight()) {
                        showMore = true
                    }
                }
            }
        }
    }
}

@Composable
private fun SideRail(current: Dest, onLock: (() -> Unit)?, onPick: (Dest) -> Unit) {
    Column(
        Modifier.fillMaxHeight().width(88.dp).background(Nutrice.Plum)
            .statusBarsPadding().navigationBarsPadding().padding(vertical = 14.dp).selectableGroup(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Image(
            painterResource(R.drawable.nutrice_logo),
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
    val color = if (selected) Nutrice.Mango else Nutrice.OnPlum
    Column(
        modifier.clip(RoundedCornerShape(16.dp))
            .background(if (selected) Nutrice.Mango.copy(alpha = 0.18f) else Color.Transparent)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = color)
        Spacer(Modifier.height(6.dp))
        Text(label, color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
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
        Row(
            Modifier.fillMaxWidth().background(Nutrice.Purple).statusBarsPadding().height(64.dp).padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(title, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.weight(1f))
            actions()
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

@Composable
private fun DestinationScreen(dest: Dest, modifier: Modifier) {
    when (dest) {
        Dest.Billing -> BillingScreen(modifier)
        Dest.Bills -> BillsScreen(modifier)
        Dest.Stock -> StockScreen(modifier)
        Dest.Expenses -> ExpensesScreen(modifier)
        Dest.Settings -> SettingsScreen(modifier)
        Dest.DayClose -> DayCloseScreen(modifier)
        Dest.Reports -> ReportsScreen(modifier)
    }
}

@Composable
private fun MoreScreen(modifier: Modifier, onLock: (() -> Unit)?, onPick: (Dest) -> Unit) {
    ScreenFrame("More", modifier, actions = {
        if (onLock != null) TextButton(onClick = onLock) { Text("Lock", color = Color.White, fontSize = 16.sp) }
    }) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(Dest.Expenses, Dest.Reports, Dest.Settings).forEach { d ->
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
