# Copy and honesty source inventory

Date: 2026-11-09. Current working-tree source; no runtime string capture. This inventory lists every quoted source line in the scoped files plus dynamic Text bindings. It deliberately includes internal/format literals so conditional visible errors and export labels are not accidentally omitted. A source expression preserves interpolation and branches rather than inventing example runtime values. Comments/imports/blank literals alone are omitted. Paths and line numbers refer to this audit snapshot.

Item names, custom category names, supplier/payee/note values, shop name, UPI ID, saved filenames, dates, amounts, counted quantities, actor labels and exception messages can be runtime user data. Their exact possible values cannot be enumerated statically. Domain enums and seeded menu names are included below.

## app/src/main/java/com/nutrice/pos/ui/stock/StockScreen.kt

| Source | Literal or dynamic text binding |
|---|---|
| `app/src/main/java/com/nutrice/pos/ui/stock/StockScreen.kt:87` | `_message.value = runCatching { block() }.fold({ done }, { "Not saved: ${it.message}" })` |
| `app/src/main/java/com/nutrice/pos/ui/stock/StockScreen.kt:91` | `act("Added $qty ${row.item.name}") { stock.stockIn(row.item.id, qty, supplier) }` |
| `app/src/main/java/com/nutrice/pos/ui/stock/StockScreen.kt:94` | `act("${row.item.name} set to $counted") { stock.adjustTo(row.item.id, counted) }` |
| `app/src/main/java/com/nutrice/pos/ui/stock/StockScreen.kt:97` | `private enum class Action(val label: String) { IN("Stock in"), COUNT("Count") }` |
| `app/src/main/java/com/nutrice/pos/ui/stock/StockScreen.kt:106` | `var picked by rememberSaveable { mutableStateOf("Ice Cream · ₹25") }` |
| `app/src/main/java/com/nutrice/pos/ui/stock/StockScreen.kt:115` | `ScreenFrame("Stock") {` |
| `app/src/main/java/com/nutrice/pos/ui/stock/StockScreen.kt:118` | `StatCard("In stock", "${inStock.size}", Modifier.weight(1f), note = "${inStock.sumOf { it.stock }} pcs")` |
| `app/src/main/java/com/nutrice/pos/ui/stock/StockScreen.kt:119` | `StatCard("Out", "$out", Modifier.weight(1f), dark = true)` |
| `app/src/main/java/com/nutrice/pos/ui/stock/StockScreen.kt:120` | `StatCard("Low", "$low", Modifier.weight(1f))` |
| `app/src/main/java/com/nutrice/pos/ui/stock/StockScreen.kt:122` | `Text("Tap a flavour to add stock or correct the count.", fontSize = 13.sp, color = Nutrice.Muted)` |
| `app/src/main/java/com/nutrice/pos/ui/stock/StockScreen.kt:156` | `Text(row.item.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))` |
| `app/src/main/java/com/nutrice/pos/ui/stock/StockScreen.kt:157` | `Text("${row.stock}", fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(44.dp))` |
| `app/src/main/java/com/nutrice/pos/ui/stock/StockScreen.kt:159` | `val fill by animateFloatAsState((row.stock.coerceIn(0, 40) / 40f).coerceAtLeast(0.04f), enter(Motion.SCREEN), label = "stockBar")` |
| `app/src/main/java/com/nutrice/pos/ui/stock/StockScreen.kt:166` | `Text("sold ${row.soldToday}", fontSize = 13.sp, color = Nutrice.Muted, modifier = Modifier.width(64.dp))` |
| `app/src/main/java/com/nutrice/pos/ui/stock/StockScreen.kt:169` | `out -> Triple("Out", Nutrice.DangerSoft, Nutrice.Danger)` |
| `app/src/main/java/com/nutrice/pos/ui/stock/StockScreen.kt:170` | `low -> Triple("Low", Nutrice.Warning, Nutrice.OnWarning)` |
| `app/src/main/java/com/nutrice/pos/ui/stock/StockScreen.kt:171` | `else -> Triple("OK", Nutrice.Success, Nutrice.OnSuccess)` |
| `app/src/main/java/com/nutrice/pos/ui/stock/StockScreen.kt:173` | `Text(label, Modifier.background(bg, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 4.dp), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = fg)` |
| `app/src/main/java/com/nutrice/pos/ui/stock/StockScreen.kt:182` | `var qty by rememberSaveable { mutableStateOf("") }` |
| `app/src/main/java/com/nutrice/pos/ui/stock/StockScreen.kt:183` | `var supplier by rememberSaveable { mutableStateOf("") }` |
| `app/src/main/java/com/nutrice/pos/ui/stock/StockScreen.kt:192` | `title = { SoftDialogMotion(); Text("${row.item.name} · ${row.stock} in stock") },` |
| `app/src/main/java/com/nutrice/pos/ui/stock/StockScreen.kt:195` | `ChoicePills(Action.entries, action, { it.label }, { action = it; qty = "" })` |
| `app/src/main/java/com/nutrice/pos/ui/stock/StockScreen.kt:196` | `NumberField(qty, { qty = it }, if (action == Action.COUNT) "Counted pieces" else "Pieces", Modifier.fillMaxWidth(), maxDigits = 4)` |
| `app/src/main/java/com/nutrice/pos/ui/stock/StockScreen.kt:199` | `Action.IN -> OutlinedTextField(supplier, { supplier = it }, label = { Text("Supplier (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())` |
| `app/src/main/java/com/nutrice/pos/ui/stock/StockScreen.kt:200` | `Action.COUNT -> Text("Owner only. The difference is logged as an adjustment.", fontSize = 13.sp, color = Nutrice.Muted)` |
| `app/src/main/java/com/nutrice/pos/ui/stock/StockScreen.kt:211` | `}) { Text("Save") }` |
| `app/src/main/java/com/nutrice/pos/ui/stock/StockScreen.kt:213` | `dismissButton = { TextButton(onClick = onDone) { Text("Close") } },` |

## app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt

| Source | Literal or dynamic text binding |
|---|---|
| `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:110` | `.fold({ "Expense saved: ${rupees(amount)} ${category.label}" }, { "Not saved: ${it.message}" })` |
| `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:114` | `_message.value = runCatching { repo.delete(e) }.fold({ "Expense deleted: ${rupees(e.amount)} to ${e.paidTo}" }, { "Not deleted: ${it.message}" })` |
| `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:118` | `private val monthFormat = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)` |
| `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:119` | `private val dayFormat = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH)` |
| `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:138` | `ScreenFrame("Expenses", actions = {` |
| `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:139` | `TextButton(onClick = { vm.shiftMonth(-1) }) { Text("‹", color = Color.White, fontSize = 22.sp) }` |
| `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:142` | `Text("›", color = if (month < YearMonth.now()) Color.White else Color.White.copy(alpha = 0.4f), fontSize = 22.sp)` |
| `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:147` | `StatCard("Spent in ${month.format(monthFormat)}", rupees(total), m, dark = true, note = "${rows.size} ${if (rows.size == 1) "entry" else "entries"} · rent and EB not included")` |
| `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:152` | `if (cats.isEmpty()) Text("No expenses this month", color = Nutrice.Muted)` |
| `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:155` | `Text(c.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(80.dp))` |
| `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:157` | `val fill by animateFloatAsState(amount.toFloat() / total, enter(Motion.SCREEN), label = "expenseBar")` |
| `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:160` | `Text(rupees(amount), fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(80.dp))` |
| `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:180` | `) { Text("+ Add expense", fontSize = 16.sp, fontWeight = FontWeight.Bold) }` |
| `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:185` | `Modifier.fillMaxWidth().clickable(onClickLabel = "Delete expense") { removing = e }.padding(horizontal = 16.dp, vertical = 13.dp),` |
| `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:188` | `Text(LocalDate.parse(e.day).format(dayFormat), fontSize = 14.sp, color = Nutrice.Muted, modifier = Modifier.width(96.dp))` |
| `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:189` | `Text(` |
| `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:195` | `Text(e.paidTo, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)` |
| `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:196` | `if (e.note != null) Text(e.note, fontSize = 12.sp, color = Nutrice.Muted)` |
| `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:198` | `Text(if (e.method == PayMethod.GPAY.name) "GPay" else "Cash", fontSize = 13.sp, color = Nutrice.Muted)` |
| `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:199` | `Text(rupees(e.amount), fontSize = 15.sp, fontWeight = FontWeight.Bold)` |
| `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:214` | `title = { SoftDialogMotion(); Text("Delete this expense?") },` |
| `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:215` | `text = { Text("${rupees(e.amount)} ${ExpenseCategory.valueOf(e.category).label} to ${e.paidTo} on ${LocalDate.parse(e.day).format(dayFormat)}. Owner only; a closed day keeps its expenses.") },` |
| `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:217` | `Button(onClick = { removing = null; gate.run { vm.delete(e) } }, colors = ButtonDefaults.buttonColors(containerColor = Nutrice.Danger)) { Text("Delete") }` |
| `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:219` | `dismissButton = { TextButton(onClick = { removing = null }) { Text("Keep") } },` |
| `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:228` | `var amount by rememberSaveable { mutableStateOf("") }` |
| `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:230` | `var paidTo by rememberSaveable { mutableStateOf("") }` |
| `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:232` | `var note by rememberSaveable { mutableStateOf("") }` |
| `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:237` | `title = { SoftDialogMotion(); Text("Add expense") },` |
| `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:240` | `NumberField(amount, { amount = it }, "Amount ₹", Modifier.fillMaxWidth())` |
| `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:242` | `OutlinedTextField(paidTo, { paidTo = it }, label = { Text("Paid to") }, singleLine = true, modifier = Modifier.fillMaxWidth())` |
| `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:243` | `ChoicePills(listOf(PayMethod.CASH, PayMethod.GPAY), method, { if (it == PayMethod.CASH) "Cash drawer" else "GPay" }, { method = it })` |
| `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:245` | `Text(` |
| `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:246` | `if (overDrawer) "More than the ${rupees(drawer)} in the drawer. Pay by GPay or check the amount." else "${rupees(drawer)} in the drawer",` |
| `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:250` | `OutlinedTextField(note, { note = it }, label = { Text("Note (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())` |
| `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:254` | `Button(enabled = value != null && value > 0 && paidTo.isNotBlank() && !overDrawer, onClick = { onSave(value ?: 0, category, paidTo, method, note) }) { Text("Save") }` |
| `app/src/main/java/com/nutrice/pos/ui/expenses/ExpensesScreen.kt:256` | `dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },` |

## app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt

| Source | Literal or dynamic text binding |
|---|---|
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:93` | `private val dayFormat = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH)` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:94` | `private val timeFormat = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:95` | `private val closedOnFormat = DateTimeFormatter.ofPattern("d MMM 'at' h:mm a", Locale.ENGLISH)` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:162` | `_message.value = runCatching { app.days.open(float, app.signedInLabel()) }.fold({ "Day opened with ${rupees(float)} float" }, { "Not opened: ${it.message}" })` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:168` | `_message.value = "Not closed: ${closed.exceptionOrNull()?.message}"` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:173` | `.fold({ "Day closed, locked and backed up" }, { "Day closed and locked, but the backup failed: ${it.message}" })` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:179` | `_message.value = "Not saved: ${fixed.exceptionOrNull()?.message}"` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:184` | `.fold({ "Count corrected to ${rupees(counted)} and backed up" }, { "Count corrected, but the backup failed: ${it.message}" })` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:191` | `var float by rememberSaveable { mutableStateOf("") }` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:195` | `Text("Open today", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:196` | `Text("Count the cash in the drawer before the first bill. This is the float.", fontSize = 14.sp, color = Nutrice.Muted)` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:197` | `NumberField(float, { float = it }, "Opening float ₹", Modifier.fillMaxWidth())` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:204` | `) { Text("Open day", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold) }` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:226` | `ScreenFrame("Day close", actions = {` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:227` | `if (u != null) Text(u.day.format(dayFormat), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:237` | `Text("${LocalDate.parse(d).format(dayFormat)} was never closed. Tap to count and close it.", Modifier.padding(14.dp), color = Nutrice.OnWarning, fontWeight = FontWeight.SemiBold)` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:241` | `TextButton(onClick = { vm.select(LocalDate.parse(app.days.today())) }, modifier = Modifier.padding(horizontal = 16.dp)) { Text("‹ Back to today", color = Nutrice.Purple) }` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:245` | `u.row == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("This day was never opened", color = Nutrice.Muted) }` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:263` | `Text(label, fontSize = if (bold) 16.sp else 14.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, color = if (dark) Nutrice.OnPlum else if (bold) Nutrice.Ink else Nutrice.Muted, modifier = Modifier.weight(1f))` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:264` | `Text(value, fontSize = if (bold) 16.sp else 14.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold, color = if (dark) Color.White else Nutrice.Ink)` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:273` | `val counts = remember(u.day) { mutableStateListOf(*Array(notes.size + 1) { "" }) }` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:285` | `Text(if (row.isClosed) "Z-report" else "Sales so far (X-report)", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:286` | `Text(rupees(u.total), fontSize = 44.sp, fontWeight = FontWeight.ExtraBold, color = Nutrice.Purple)` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:292` | `Line("Cash", rupees(u.cash))` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:293` | `Line("GPay", rupees(u.gpay))` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:294` | `Line("Bills", "${u.bills}" + if (u.cancelled > 0) " · ${u.cancelled} cancelled (${rupees(u.cancelledAmount)})" else "")` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:296` | `Line("Opening float", rupees(row.openingCash))` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:297` | `Line("+ Cash sales", rupees(u.cash))` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:298` | `Line("− Cash expenses", rupees(u.cashExpenses))` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:299` | `Line("Expected in drawer", rupees(u.expected), bold = true)` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:300` | `Text("Check the GPay app shows ${rupees(u.gpay)} for the day.", fontSize = 13.sp, color = Nutrice.OnInfo, modifier = Modifier.background(Nutrice.Info, RoundedCornerShape(12.dp)).padding(10.dp))` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:305` | `Text(if (row.isClosed) "Drawer at close" else "Count the drawer", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:309` | `Text(rupees(note), Modifier.width(64.dp).background(Nutrice.MangoTint, RoundedCornerShape(10.dp)).padding(vertical = 8.dp), fontWeight = FontWeight.Bold, color = Nutrice.OnWarning, textAlign = TextAlign.Center)` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:310` | `Text("×", color = Nutrice.Muted)` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:311` | `NumberField(counts[i], { counts[i] = it }, "Notes", Modifier.width(110.dp), maxDigits = 4)` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:312` | `Text(rupees(note * (counts[i].toLongOrNull() ?: 0)), Modifier.weight(1f), fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End)` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:315` | `NumberField(counts[notes.size], { counts[notes.size] = it }, "Coins ₹", Modifier.fillMaxWidth())` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:317` | `Line("Counted cash", rupees(closedCounted ?: counted), bold = true)` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:319` | `difference == 0L -> Triple("Drawer matches", Nutrice.Success, Nutrice.OnSuccess)` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:320` | `difference < 0 -> Triple("${rupees(-difference)} short of expected", Nutrice.Warning, Nutrice.OnWarning)` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:321` | `else -> Triple("${rupees(difference)} more than expected", Nutrice.Info, Nutrice.OnInfo)` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:324` | `val bgAnimated by animateColorAsState(bg, enter(Motion.SCREEN), label = "drawerBg")` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:325` | `val fgAnimated by animateColorAsState(fg, enter(Motion.SCREEN), label = "drawerFg")` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:326` | `Text(text, Modifier.fillMaxWidth().background(bgAnimated, RoundedCornerShape(12.dp)).padding(12.dp), color = fgAnimated, fontWeight = FontWeight.Bold)` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:328` | `TextButton(onClick = { gate.run { correcting = true } }) { Text("Correct the count (owner)", color = Nutrice.Purple) }` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:336` | `Text("Profit for the day", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:337` | `Text(rupeesPaise(u.profitPaise), fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, color = if (u.profitPaise < 0) Color(0xFFFF9DB8) else Nutrice.Mango)` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:338` | `Text("Shop share minus the day's rent and EB. Owner only.", fontSize = 12.sp, color = Nutrice.OnPlum)` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:342` | `Text("Top flavours", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:343` | `if (u.items.isEmpty()) Text("No sales yet", color = Nutrice.Muted)` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:344` | `u.items.take(5).forEach { Line("${it.name} × ${it.pcs}", rupees(it.amount)) }` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:349` | `val closedAt = if (at.toLocalDate() == u.day) "at ${at.format(timeFormat)}" else "on ${at.format(closedOnFormat)}"` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:350` | `Text("Closed $closedAt by ${row.closedBy}. This day is locked.", fontSize = 13.sp, color = Nutrice.Muted)` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:353` | `Text(if (row.isClosed) "Share Z-report" else "Share X-report", fontWeight = FontWeight.Bold)` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:356` | `if (nothingCounted) Text("Count the drawer first. Type 0 in Coins if it is empty.", fontSize = 13.sp, color = Nutrice.Muted)` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:363` | `) { Text("Close day & lock", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold) }` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:387` | `title = { SoftDialogMotion(); Text("Close ${u.day.format(dayFormat)}?") },` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:388` | `text = { Text("Counted ${rupees(counted)} against ${rupees(u.expected)} expected. After closing, no bills, cancels or expenses can be added for this day.") },` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:392` | `Text(when {` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:393` | `difference == 0L -> "Close day"` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:394` | `difference < 0 -> "Close ${rupees(-difference)} short"` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:395` | `else -> "Close ${rupees(difference)} over"` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:399` | `dismissButton = { TextButton(onClick = { confirm = false }) { Text("Keep open") } },` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:403` | `var fixed by remember { mutableStateOf("") }` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:406` | `title = { SoftDialogMotion(); Text("Correct the count") },` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:409` | `Text("Counted ${rupees(closedCounted ?: 0)} against ${rupees(u.expected)} expected. Sales and expenses stay locked.", fontSize = 14.sp)` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:410` | `NumberField(fixed, { fixed = it }, "Counted cash ₹", Modifier.fillMaxWidth())` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:413` | `confirmButton = { Button(enabled = fixed.isNotEmpty(), onClick = { correcting = false; vm.correctCount(fixed.toLong()) }) { Text("Save count") } },` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:414` | `dismissButton = { TextButton(onClick = { correcting = false }) { Text("Cancel") } },` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:422` | `val shop = (context.applicationContext as NutriceApp).settings.value?.get(SettingKey.SHOP_NAME)?.takeIf { it.isNotBlank() } ?: "Nutrice Panagudi"` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:423` | `appendLine("$shop · ${if (row.isClosed) "Z" else "X"}-report")` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:425` | `appendLine("Bills: ${u.bills}" + if (u.cancelled > 0) " (${u.cancelled} cancelled, ${rupees(u.cancelledAmount)})" else "")` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:426` | `appendLine("Cash sales: ${rupees(u.cash)}")` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:427` | `appendLine("GPay sales: ${rupees(u.gpay)}")` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:428` | `appendLine("Total: ${rupees(u.total)}")` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:429` | `appendLine("Opening float: ${rupees(row.openingCash)}")` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:430` | `appendLine("Cash expenses: ${rupees(u.cashExpenses)}")` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:431` | `appendLine("Expected cash: ${rupees(u.expected)}")` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:432` | `appendLine("Counted cash: ${rupees(counted)}")` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:433` | `appendLine("Difference: ${rupees(difference)}")` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:434` | `if (u.items.isNotEmpty()) appendLine("Top: " + u.items.take(5).joinToString { "${it.name} ${it.pcs}" })` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:435` | `row.closedBy?.let { append("Closed by $it") }` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:437` | `val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)` |
| `app/src/main/java/com/nutrice/pos/ui/dayclose/DayCloseScreen.kt:438` | `context.startActivity(Intent.createChooser(send, "Share report"))` |

## app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt

| Source | Literal or dynamic text binding |
|---|---|
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:124` | `private val monthFormat = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:125` | `private val shortMonthFormat = DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH)` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:126` | `private val rowDayFormat = DateTimeFormatter.ofPattern("EEE d", Locale.ENGLISH)` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:147` | `snackbar.showSnackbar(result.fold({ "Excel file saved" }, { "Export failed: ${it.message}" }))` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:153` | `ScreenFrame("My Nutrice", actions = {` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:154` | `TextButton(onClick = { export.launch("nutrice-$month.xlsx") }) {` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:155` | `Text("Export ${month.format(shortMonthFormat)}", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:166` | `Text("Month report", Modifier.weight(1f), fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:167` | `TextButton(onClick = { vm.shiftMonth(-1) }) { Text("‹", color = Nutrice.Plum, fontSize = 22.sp) }` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:170` | `Text("›", color = if (month < YearMonth.now()) Nutrice.Plum else Nutrice.Muted.copy(alpha = 0.4f), fontSize = 22.sp)` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:191` | `private const val XLSX_MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:196` | `val vs = r.avgChangePercent(before)?.let { "${if (it >= 0) "▲" else "▼"} ${kotlin.math.abs(it)}% vs $last" } ?: "nothing sold in $last"` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:198` | `{ m -> StatCard("Sales", rupees(r.sales), m, dark = true, note = "${r.openDays} ${if (r.openDays == 1) "day" else "days"} with sales") },` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:199` | `{ m -> StatCard("Average per day", rupees(r.avgPerDay), m, note = vs) },` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:200` | `{ m -> StatCard("Margin", rupeesPaise(r.marginPaise), m, note = "selling − buying price") },` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:201` | `{ m -> StatCard("Rent + EB so far", rupeesPaise(r.rentPaise + r.ebPaise), m) },` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:202` | `{ m -> StatCard("Expenses", rupees(r.expenses), m) },` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:203` | `{ m -> StatCard("Net profit", rupeesPaise(r.netPaise), m, note = "after rent, EB, expenses") },` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:227` | `Text(` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:228` | `if (wkend.isNotEmpty() && wkday.isNotEmpty() && avg(wkday) > 0) "Weekends sell %.1f× a weekday".format(avg(wkend).toDouble() / avg(wkday)) else "Daily sales",` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:232` | `Legend(Nutrice.Mango, "Sat, Sun · avg ${rupees(avg(wkend))}")` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:233` | `Legend(Nutrice.Purple, "Weekdays · avg ${rupees(avg(wkday))}")` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:236` | `Text("No sales this month yet", color = Nutrice.Muted)` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:249` | `Modifier.width(26.dp).fillMaxHeight().semantics { contentDescription = "${d.day.dayOfMonth}: ${rupees(total)}" },` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:257` | `Text("${d.day.dayOfMonth}", fontSize = 11.sp, color = Nutrice.Muted)` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:269` | `Text(label, fontSize = 13.sp, color = Nutrice.Muted)` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:275` | `val cols = listOf("Day" to 64.dp, "Cash" to 72.dp, "GPay" to 72.dp, "Total" to 80.dp, "Margin" to 88.dp, "Rent+EB" to 88.dp, "Profit" to 96.dp)` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:280` | `Text("Day by day", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:282` | `Row { shown.forEach { i -> Text(cols[i].first, cellWidth(i, cols, wide), fontSize = 12.sp, color = Nutrice.Muted, textAlign = if (i == 0) TextAlign.Start else TextAlign.End) } }` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:284` | `if (days.isEmpty()) Text("No sales this month yet", Modifier.padding(vertical = 6.dp), color = Nutrice.Muted)` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:290` | `Text(` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:301` | `val cells = listOf("Total", rupees(r.cash), rupees(r.gpay), rupees(r.sales), rupeesPaise(r.marginPaise), rupeesPaise(r.rentPaise + r.ebPaise), rupeesPaise(r.profitPaise))` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:303` | `Text(` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:310` | `Text("Only days with sales are listed. The total still counts rent and EB for every day.", fontSize = 12.sp, color = Nutrice.Muted)` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:319` | `Text("Top flavours", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:320` | `if (u.top.isEmpty()) Text("No sales yet", color = Nutrice.Muted)` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:321` | `u.top.take(10).forEach { RowLine("${it.name} × ${it.pcs}", "${rupees(it.amount)} · ${rupeesPaise(it.margin)} profit") }` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:325` | `Text("Where expenses went", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:330` | `RowLine("Total", rupees(u.expenses.sumOf { it.amount }), bold = true)` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:342` | `val cols = listOf("S. No." to 0.7f, "Rate of ice" to 1f, "Buying price" to 1.1f, "Percentage" to 1f, "Profit" to 0.9f)` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:344` | `Text("Profit by rate", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:347` | `Text(h, Modifier.weight(w), fontSize = 12.sp, color = Nutrice.Muted, textAlign = if (i == 0) TextAlign.Start else TextAlign.End)` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:357` | `val cells = listOf("${n + 1}", rupees(c.price), rupeesPaise(c.costPaise), "${c.costPaise / c.price}%", rupeesPaise(c.price * 100 - c.costPaise))` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:360` | `Text(` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:368` | `Text("Percentage is the buying price as a share of the rate. Kulfi sells at ₹40 and uses the ₹40 row.", fontSize = 12.sp, color = Nutrice.Muted)` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:375` | `Text(label, Modifier.weight(1f), fontSize = 14.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)` |
| `app/src/main/java/com/nutrice/pos/ui/reports/ReportsScreen.kt:376` | `Text(value, fontSize = 14.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold)` |

## app/src/main/java/com/nutrice/pos/ui/profile/ProfileScreen.kt

| Source | Literal or dynamic text binding |
|---|---|
| `app/src/main/java/com/nutrice/pos/ui/profile/ProfileScreen.kt:55` | `app.days.observeSales(""),` |
| `app/src/main/java/com/nutrice/pos/ui/profile/ProfileScreen.kt:56` | `app.expenses.observeMonth(""),` |
| `app/src/main/java/com/nutrice/pos/ui/profile/ProfileScreen.kt:74` | `private val weekDayFormat = DateTimeFormatter.ofPattern("EEE d", Locale.ENGLISH)` |
| `app/src/main/java/com/nutrice/pos/ui/profile/ProfileScreen.kt:75` | `private val monthFormat = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH)` |
| `app/src/main/java/com/nutrice/pos/ui/profile/ProfileScreen.kt:85` | `StatCard("Stock in the freezer", rupeesPaise(stockPaise), Modifier.fillMaxWidth(), note = "$pcs ${if (pcs == 1) "piece" else "pieces"} at buying price")` |
| `app/src/main/java/com/nutrice/pos/ui/profile/ProfileScreen.kt:95` | `Text("Profit is selling minus buying price, less each day's share of rent and EB. Monthly profit also takes off that month's expenses.", fontSize = 12.sp, color = Nutrice.Muted)` |
| `app/src/main/java/com/nutrice/pos/ui/profile/ProfileScreen.kt:103` | `StatCard("Sales today", rupees(t.sales?.total ?: 0), Modifier.weight(1f), dark = true, note = "$bills ${if (bills == 1) "bill" else "bills"}")` |
| `app/src/main/java/com/nutrice/pos/ui/profile/ProfileScreen.kt:104` | `StatCard("Profit today", rupeesPaise(t.profitPaise), Modifier.weight(1f), note = "after rent + EB")` |
| `app/src/main/java/com/nutrice/pos/ui/profile/ProfileScreen.kt:112` | `Text("This week", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)` |
| `app/src/main/java/com/nutrice/pos/ui/profile/ProfileScreen.kt:113` | `Header("Day")` |
| `app/src/main/java/com/nutrice/pos/ui/profile/ProfileScreen.kt:129` | `Text("Monthly", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)` |
| `app/src/main/java/com/nutrice/pos/ui/profile/ProfileScreen.kt:130` | `Header("Month")` |
| `app/src/main/java/com/nutrice/pos/ui/profile/ProfileScreen.kt:134` | `Text("This month runs up to today.", fontSize = 12.sp, color = Nutrice.Muted)` |
| `app/src/main/java/com/nutrice/pos/ui/profile/ProfileScreen.kt:148` | `Text(first, Modifier.width(72.dp), fontSize = 12.sp, color = Nutrice.Muted)` |
| `app/src/main/java/com/nutrice/pos/ui/profile/ProfileScreen.kt:150` | `Text("Sales", Modifier.width(72.dp), fontSize = 12.sp, color = Nutrice.Muted, textAlign = TextAlign.End)` |
| `app/src/main/java/com/nutrice/pos/ui/profile/ProfileScreen.kt:151` | `Text("Profit", Modifier.width(88.dp), fontSize = 12.sp, color = Nutrice.Muted, textAlign = TextAlign.End)` |
| `app/src/main/java/com/nutrice/pos/ui/profile/ProfileScreen.kt:159` | `Text(label, Modifier.width(72.dp), fontSize = 14.sp, fontWeight = if (highlight) FontWeight.Bold else FontWeight.SemiBold)` |
| `app/src/main/java/com/nutrice/pos/ui/profile/ProfileScreen.kt:164` | `Text(sales, Modifier.width(72.dp), fontSize = 14.sp, fontWeight = weight, textAlign = TextAlign.End)` |
| `app/src/main/java/com/nutrice/pos/ui/profile/ProfileScreen.kt:165` | `Text(rupeesPaise(profitPaise), Modifier.width(88.dp), fontSize = 14.sp, fontWeight = weight, color = if (profitPaise < 0) Nutrice.Danger else Nutrice.Ink, textAlign = TextAlign.End)` |
| `app/src/main/java/com/nutrice/pos/ui/profile/ProfileScreen.kt:172` | `Text("Week total", Modifier.weight(1f), fontSize = 14.sp, fontWeight = FontWeight.Bold)` |
| `app/src/main/java/com/nutrice/pos/ui/profile/ProfileScreen.kt:173` | `Text(sales, Modifier.width(72.dp), fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)` |
| `app/src/main/java/com/nutrice/pos/ui/profile/ProfileScreen.kt:174` | `Text(rupeesPaise(profitPaise), Modifier.width(88.dp), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = if (profitPaise < 0) Nutrice.Danger else Nutrice.Ink, textAlign = TextAlign.End)` |

## app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt

| Source | Literal or dynamic text binding |
|---|---|
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:128` | `_message.value = runCatching { block() }.fold({ done }, { "Not saved: ${it.message}" })` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:131` | `fun setPin(key: String, pin: String) = act("PIN saved") {` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:132` | `require(Pin.isValid(pin)) { "PIN must be 4 to 6 digits" }` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:138` | `require(!clash) { "Owner and staff PINs must be different" }` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:144` | `fun removeStaffPin() = act("Staff PIN removed") { db.settingsDao().remove(SettingKey.STAFF_PIN) }` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:146` | `fun setText(key: String, value: String, label: String) = act("$label saved") { db.settingsDao().put(key, value.trim()) }` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:148` | `fun addFixedCost(kind: FixedCostKind, amount: Long, from: LocalDate) = act("${kind.label} saved") {` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:149` | `require(amount >= 0) { "Amount cannot be negative" }` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:153` | `fun setPriceGroup(item: ItemEntity, group: Category) = act("${item.name} is now ${rupees(group.price)}") {` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:157` | `fun setHidden(item: ItemEntity, hidden: Boolean) = act(if (hidden) "${item.name} hidden from billing" else "${item.name} shown on billing") {` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:162` | `fun addItem(name: String, type: String, category: Category, photo: String?) = act("$name added") {` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:163` | `require(name.isNotBlank()) { "Name is required" }` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:164` | `require(type.isNotBlank()) { "Type is required" }` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:173` | `val name = "${UUID.randomUUID()}.jpg"` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:177` | `}.onFailure { _message.value = "Photo not added: ${it.message}" }.getOrNull()` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:195` | `return cr.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, options) } ?: error("not an image")` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:198` | `private val typeSuggestions = listOf("Ice Cream", "Kulfi")` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:212` | `ScreenFrame("Settings") {` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:234` | `var picked by rememberSaveable { mutableStateOf("Ice Cream · ₹25") }` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:240` | `ScreenFrame("Menu") {` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:260` | `private fun Title(text: String) = Text(text, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = Nutrice.Ink)` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:269` | `Title("Menu")` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:272` | `Text("+ Add flavour", fontWeight = FontWeight.Bold)` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:276` | `Text("Price changes apply to new bills only. Old bills keep their price.", fontSize = 12.sp, color = Nutrice.Muted)` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:279` | `AddItemDialog(first?.let { groupOf(it) } ?: Category.P25, first?.type ?: "Ice Cream", types, vm::savePhoto, onDismiss = { adding = false }) { n, t, c, photo ->` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:287` | `/** "Sells at ₹40 · buying price ₹26", so the owner sees what a price group means for profit. */` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:288` | `private fun Category.priceLine() = "Sells at ${rupees(price)} · buying price ${rupeesPaise(costPaise)}"` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:307` | `Text(item.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = if (item.hidden) Nutrice.Muted else Nutrice.Ink)` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:308` | `Text(item.type, fontSize = 12.sp, color = Nutrice.Muted)` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:310` | `OutlinedButton(onClick = { editing = true }, shape = RoundedCornerShape(12.dp)) { Text(rupees(item.price), fontWeight = FontWeight.Bold, color = Nutrice.Purple) }` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:315` | `modifier = Modifier.semantics { contentDescription = "Show ${item.name} on billing" },` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:324` | `title = { SoftDialogMotion(); Text("Price of ${item.name}") },` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:328` | `Text(group?.priceLine() ?: "Now ${rupees(item.price)}, outside every price group. Pick one.", fontSize = 13.sp, color = Nutrice.Muted)` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:333` | `Button(enabled = g != null && (g.name != item.category \|\| g.price != item.price), onClick = { if (g != null) vm.setPriceGroup(item, g); editing = false }) { Text("Save") }` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:335` | `dismissButton = { TextButton(onClick = { editing = false }) { Text("Cancel") } },` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:351` | `var name by rememberSaveable { mutableStateOf("") }` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:361` | `title = { SoftDialogMotion(); Text("Add flavour") },` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:366` | `preview, contentDescription = "Flavour photo", contentScale = ContentScale.Crop,` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:371` | `Text(if (preview == null) "Upload photo" else "Change photo")` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:374` | `OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:375` | `Text("Category", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Nutrice.Muted)` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:377` | `OutlinedTextField(type, { type = it }, label = { Text("Or type a new category") }, singleLine = true, modifier = Modifier.fillMaxWidth())` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:378` | `Text("Price group", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Nutrice.Muted)` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:380` | `Text(category.priceLine(), fontSize = 13.sp, color = Nutrice.Muted)` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:387` | `) { Text("Add") }` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:389` | `dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:397` | `Title("PINs")` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:399` | `Text("No owner PIN yet: anyone can open Settings and cancel bills. Set one to lock the app.", fontSize = 13.sp, color = Nutrice.Danger)` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:401` | `PinRow("Owner", "Reports, prices, cancel bills, stock count", s[SettingKey.OWNER_PIN] != null) { pinFor = SettingKey.OWNER_PIN }` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:404` | `PinRow("Staff", if (ownerSet) "Billing, stock in, expenses" else "Set the owner PIN first", s[SettingKey.STAFF_PIN] != null, onRemove = vm::removeStaffPin, canSet = ownerSet) { pinFor = SettingKey.STAFF_PIN }` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:406` | `TextSetting("Shop and bill header", "Shop name", s[SettingKey.SHOP_NAME] ?: "Nutrice Panagudi") { vm.setText(SettingKey.SHOP_NAME, it, "Shop name") }` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:407` | `TextSetting(null, "GPay UPI ID", s[SettingKey.UPI_ID].orEmpty()) { vm.setText(SettingKey.UPI_ID, it, "UPI ID") }` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:411` | `SetPinDialog(if (key == SettingKey.OWNER_PIN) "Owner PIN" else "Staff PIN", onDismiss = { pinFor = null }) { vm.setPin(key, it); pinFor = null }` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:419` | `Text(name + if (isSet) " · set" else " · not set", fontWeight = FontWeight.Bold)` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:420` | `Text(rights, fontSize = 12.sp, color = Nutrice.Muted)` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:422` | `if (isSet && onRemove != null) TextButton(onClick = onRemove) { Text("Remove", color = Nutrice.Danger) }` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:423` | `OutlinedButton(onClick = onSet, enabled = canSet) { Text(if (isSet) "Change" else "Set") }` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:429` | `var pin by remember { mutableStateOf("") }` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:430` | `var again by remember { mutableStateOf("") }` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:434` | `title = { SoftDialogMotion(); Text(title) },` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:437` | `listOf("New PIN (4–6 digits)" to pin, "Type it again" to again).forEachIndexed { i, (label, v) ->` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:441` | `label = { Text(label) },` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:447` | `if (again.isNotEmpty() && pin != again) Text("PINs do not match", color = Nutrice.Danger, fontSize = 13.sp)` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:450` | `confirmButton = { Button(enabled = ok, onClick = { onSave(pin) }) { Text("Save PIN") } },` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:451` | `dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:461` | `OutlinedTextField(text, { text = it }, label = { Text(label) }, singleLine = true, modifier = Modifier.weight(1f))` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:462` | `Button(onClick = { onSave(text) }, enabled = text.trim() != current) { Text("Save") }` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:471` | `Title("Monthly fixed costs")` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:477` | `Text(if (current == null) "${kind.label} · not set" else "${kind.label} · ${rupees(current.monthlyAmount)} / month", fontWeight = FontWeight.Bold)` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:480` | `Text("From ${LocalDate.parse(c.fromDate).format(fromFormat)}" + (before?.let { " · was ${rupees(it.monthlyAmount)}" } ?: ""), fontSize = 12.sp, color = Nutrice.Muted)` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:483` | `OutlinedButton(onClick = { editing = kind }) { Text("Change") }` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:486` | `Text("Spread evenly over every day of the month, open or not.", fontSize = 12.sp, color = Nutrice.Muted)` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:489` | `var amount by remember { mutableStateOf("") }` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:493` | `title = { SoftDialogMotion(); Text("${kind.label} per month") },` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:496` | `NumberField(amount, { amount = it }, "Amount ₹ per month")` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:497` | `DatePickText(date, "From ${date.format(fromFormat)}", { date = it }, color = Nutrice.Purple, allowFuture = true)` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:498` | `Text("Earlier days keep the old amount.", fontSize = 12.sp, color = Nutrice.Muted)` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:504` | `}) { Text("Save") }` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:506` | `dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } },` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:511` | `private val fromFormat = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:512` | `private val backupStamp = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:513` | `private val backupShown = DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a", Locale.ENGLISH)` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:520` | `putExtra(DocumentsContract.EXTRA_INITIAL_URI, DocumentsContract.buildDocumentUri("com.android.externalstorage.documents", "primary:${Environment.DIRECTORY_DOCUMENTS}/NutriceBackup"))` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:526` | `runCatching { LocalDateTime.parse(name.removePrefix("nutrice-").removeSuffix(".zip"), backupStamp).format(backupShown) }.getOrDefault(name)` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:539` | `val open = { uri: Uri -> { context.contentResolver.openInputStream(uri) ?: error("Cannot open the file") } }` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:545` | `.onFailure { status = "Cannot restore: ${it.message}" }` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:550` | `Title("Backup")` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:552` | `Text(` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:554` | `backups == null -> "Checking backups…"` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:555` | `latest == null -> "No backup yet. One is made every time a day is closed."` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:556` | `else -> "Last backup ${latest.whenMade()} · ${backups!!.size} kept (newest 30)"` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:560` | `Text(` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:561` | `if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) "Saved in Documents/NutriceBackup. Share one to Drive or WhatsApp now and then: a broken phone takes its files with it."` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:562` | `else "Saved in the app's own folder, which is deleted if the app is removed. Share backups off the phone often.",` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:565` | `status?.let { Text(it, fontSize = 13.sp, color = Nutrice.PurpleDeep, fontWeight = FontWeight.SemiBold) }` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:570` | `status = runCatching { app.backups.backupNow() }.fold({ "Backed up: ${it.name}" }, { "Backup failed: ${it.message}" })` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:574` | `}) { Text("Back up now") }` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:577` | `val send = Intent(Intent.ACTION_SEND).setType("application/zip")` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:580` | `context.startActivity(Intent.createChooser(send, "Share backup"))` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:581` | `}) { Text("Share latest") }` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:582` | `TextButton(enabled = !busy, onClick = { picker.launch(arrayOf("application/zip", "application/octet-stream")) }) {` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:583` | `Text("Restore", color = Nutrice.Danger)` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:591` | `title = { SoftDialogMotion(); Text("Replace all data?") },` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:592` | `text = { Text("Every bill, stock entry, expense and setting on this phone is replaced by the backup. A backup of the current data is made first. The app restarts when done.") },` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:601` | `.onFailure { status = "Restore failed, nothing was changed: ${it.message}"; busy = false }` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:605` | `) { Text("Restore") }` |
| `app/src/main/java/com/nutrice/pos/ui/settings/SettingsScreen.kt:607` | `dismissButton = { TextButton(onClick = { restoreFrom = null }) { Text("Cancel") } },` |

## app/src/main/java/com/nutrice/pos/ui/Access.kt

| Source | Literal or dynamic text binding |
|---|---|
| `app/src/main/java/com/nutrice/pos/ui/Access.kt:72` | `label = { Text("PIN") },` |
| `app/src/main/java/com/nutrice/pos/ui/Access.kt:94` | `var pin by rememberSaveable { mutableStateOf("") }` |
| `app/src/main/java/com/nutrice/pos/ui/Access.kt:109` | `if (role != null) onUnlock(role) else { wrong = true; wrongs++; pin = "" }` |
| `app/src/main/java/com/nutrice/pos/ui/Access.kt:116` | `cachedImage(R.drawable.nutrice_logo), contentDescription = "Nutrice", contentScale = ContentScale.Crop,` |
| `app/src/main/java/com/nutrice/pos/ui/Access.kt:119` | `Text("Enter your PIN", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)` |
| `app/src/main/java/com/nutrice/pos/ui/Access.kt:121` | `if (wrong) Text("Wrong PIN", color = Color(0xFFFF9DB8), fontSize = 14.sp)` |
| `app/src/main/java/com/nutrice/pos/ui/Access.kt:128` | `) { Text("Unlock", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold) }` |
| `app/src/main/java/com/nutrice/pos/ui/Access.kt:146` | `var pin by remember { mutableStateOf("") }` |
| `app/src/main/java/com/nutrice/pos/ui/Access.kt:162` | `wrong = true; wrongs++; pin = ""` |
| `app/src/main/java/com/nutrice/pos/ui/Access.kt:169` | `title = { SoftDialogMotion(); Text("Owner PIN needed") },` |
| `app/src/main/java/com/nutrice/pos/ui/Access.kt:173` | `if (wrong) Text("Wrong PIN", color = Nutrice.Danger, fontSize = 13.sp)` |
| `app/src/main/java/com/nutrice/pos/ui/Access.kt:177` | `Button(onClick = submit, enabled = Pin.isValid(pin) && !checking) { Text("Continue") }` |
| `app/src/main/java/com/nutrice/pos/ui/Access.kt:179` | `dismissButton = { TextButton(onClick = { pending = null }) { Text("Back") } },` |

## app/src/main/java/com/nutrice/pos/domain/Access.kt

| Source | Literal or dynamic text binding |
|---|---|
| `app/src/main/java/com/nutrice/pos/domain/Access.kt:9` | `enum class Role(val label: String) { OWNER("Owner"), STAFF("Staff") }` |
| `app/src/main/java/com/nutrice/pos/domain/Access.kt:11` | `/** PINs are stored only as "salt:hash" (PBKDF2), never as the digits. */` |
| `app/src/main/java/com/nutrice/pos/domain/Access.kt:19` | `return enc.encodeToString(salt) + ":" + enc.encodeToString(derive(pin, salt))` |
| `app/src/main/java/com/nutrice/pos/domain/Access.kt:23` | `val parts = stored?.split(":")?.takeIf { it.size == 2 } ?: return false` |
| `app/src/main/java/com/nutrice/pos/domain/Access.kt:29` | `SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")` |
| `app/src/main/java/com/nutrice/pos/domain/Access.kt:35` | `SELAVU("Selavu"),` |
| `app/src/main/java/com/nutrice/pos/domain/Access.kt:36` | `SALARY("Salary"),` |
| `app/src/main/java/com/nutrice/pos/domain/Access.kt:37` | `REPAIR("Repair"),` |
| `app/src/main/java/com/nutrice/pos/domain/Access.kt:38` | `SUPPLIER("Supplier"),` |
| `app/src/main/java/com/nutrice/pos/domain/Access.kt:39` | `OTHER("Other"),` |
| `app/src/main/java/com/nutrice/pos/domain/Access.kt:42` | `enum class FixedCostKind(val label: String) { RENT("Rent"), EB("EB") }` |

## app/src/main/java/com/nutrice/pos/domain/Billing.kt

| Source | Literal or dynamic text binding |
|---|---|
| `app/src/main/java/com/nutrice/pos/domain/Billing.kt:9` | `private val inr = NumberFormat.getIntegerInstance(Locale.forLanguageTag("en-IN"))` |
| `app/src/main/java/com/nutrice/pos/domain/Billing.kt:11` | `/** Whole rupees as "₹1,234". */` |
| `app/src/main/java/com/nutrice/pos/domain/Billing.kt:12` | `fun rupees(amount: Long): String = (if (amount < 0) "−₹" else "₹") + inr.format(kotlin.math.abs(amount))` |
| `app/src/main/java/com/nutrice/pos/domain/Billing.kt:19` | `enum class PayMethod(val label: String) { CASH("Cash"), GPAY("GPay"), SPLIT("Split") }` |
| `app/src/main/java/com/nutrice/pos/domain/Billing.kt:43` | `private val dateFormat = DateTimeFormatter.ofPattern("ddMMMyy", Locale.ENGLISH)` |
| `app/src/main/java/com/nutrice/pos/domain/Billing.kt:45` | `fun counterName(day: LocalDate): String = "bill-$day"` |
| `app/src/main/java/com/nutrice/pos/domain/Billing.kt:50` | `at.format(dateFormat).uppercase(Locale.ENGLISH) + "-" + shift(at) + seq.toString().padStart(3, '0')` |

## app/src/main/java/com/nutrice/pos/domain/Menu.kt

| Source | Literal or dynamic text binding |
|---|---|
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:8` | `P10("₹10", 10, 700),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:9` | `P25("₹25", 25, 1500),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:10` | `P30("₹30", 30, 1950),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:11` | `P40("₹40", 40, 2600),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:12` | `KULFI("Kulfi", 40, 2600),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:13` | `P50("₹50", 50, 3000),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:31` | `MenuItem("Grape", Category.P10, 0xFF6B3FA0),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:32` | `MenuItem("Pineapple", Category.P10, 0xFFF2C230),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:33` | `MenuItem("Passion Fruit", Category.P10, 0xFFB5446E),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:34` | `MenuItem("Litchi", Category.P10, 0xFFF4C7CF),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:35` | `MenuItem("Salt", Category.P10, 0xFFE8EEF2),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:36` | `MenuItem("Guava", Category.P10, 0xFFF08A8A),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:37` | `MenuItem("Green Apple", Category.P10, 0xFF8CCB4E),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:39` | `MenuItem("Black Currant", Category.P25, 0xFF3E2147),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:40` | `MenuItem("Black Forest", Category.P25, 0xFF5A3426),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:41` | `MenuItem("Red Velvet", Category.P25, 0xFFA8263B),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:42` | `MenuItem("Cotton Candy", Category.P25, 0xFFF7A8D8),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:43` | `MenuItem("Boost", Category.P25, 0xFF8A4B2A),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:44` | `MenuItem("Chikku", Category.P25, 0xFFB08458),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:45` | `MenuItem("Tender Coconut", Category.P25, 0xFFF3EFE3),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:46` | `MenuItem("Butterscotch", Category.P25, 0xFFE3A548),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:47` | `MenuItem("Milky", Category.P25, 0xFFFBF7EE),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:48` | `MenuItem("Spanish Delight", Category.P25, 0xFFD9A86C),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:49` | `MenuItem("Chocolate", Category.P25, 0xFF5B3423),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:50` | `MenuItem("Mango", Category.P25, 0xFFF6A821),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:51` | `MenuItem("Strawberry", Category.P25, 0xFFE5407F),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:52` | `MenuItem("Jack Fruit", Category.P25, 0xFFF0C23C),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:53` | `MenuItem("Blueberry", Category.P25, 0xFF4A5BB5),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:54` | `MenuItem("Pista", Category.P25, 0xFFA9C77A),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:55` | `MenuItem("Dark Fantasy", Category.P25, 0xFF3B2418),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:56` | `MenuItem("Oreo", Category.P25, 0xFF2F2A2A),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:58` | `MenuItem("Snickers", Category.P30, 0xFF8B5A35),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:59` | `MenuItem("Dairy Milk", Category.P30, 0xFF5E2A84),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:60` | `MenuItem("Kitkat", Category.P30, 0xFFC8102E),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:61` | `MenuItem("Avocado", Category.P30, 0xFF7FA650),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:62` | `MenuItem("Avil Milk", Category.P30, 0xFFF2E3C6),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:63` | `MenuItem("Semiya", Category.P30, 0xFFEED9A8),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:64` | `MenuItem("Sitafal", Category.P30, 0xFFB9CFA0),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:66` | `MenuItem("Kunafa Pistachio", Category.P40, 0xFF93B65A),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:67` | `MenuItem("Lotus Biscoff", Category.P40, 0xFFC07A3E),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:68` | `MenuItem("Ferrero Rocher", Category.P40, 0xFF9A6A2E),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:69` | `MenuItem("Dry Fruit", Category.P40, 0xFFC49A6C),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:71` | `MenuItem("Badam Kulfi", Category.KULFI, 0xFFE7C98F),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:72` | `MenuItem("Mava Kulfi", Category.KULFI, 0xFFF1E2BE),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:73` | `MenuItem("Nutrice Kulfi", Category.KULFI, 0xFFC6D46A),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:74` | `MenuItem("Pista Kulfi", Category.KULFI, 0xFFA3C46E),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:76` | `MenuItem("Snow Dragon", Category.P50, 0xFFF3C2D2),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:77` | `MenuItem("Chocolate Pop", Category.P50, 0xFF6A3B24),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:78` | `MenuItem("Bounty", Category.P50, 0xFF7A4A30),` |
| `app/src/main/java/com/nutrice/pos/domain/Menu.kt:79` | `MenuItem("Ki Berry", Category.P50, 0xFF7B2D6E),` |

## app/src/main/java/com/nutrice/pos/data/StockRepository.kt

| Source | Literal or dynamic text binding |
|---|---|
| `app/src/main/java/com/nutrice/pos/data/StockRepository.kt:20` | `require(qty > 0) { "Quantity must be more than 0" }` |
| `app/src/main/java/com/nutrice/pos/data/StockRepository.kt:26` | `require(counted >= 0) { "Count cannot be negative" }` |
| `app/src/main/java/com/nutrice/pos/data/StockRepository.kt:28` | `if (diff != 0) dao.insert(move(itemId, diff, MoveType.ADJUST, "Count: $counted"))` |
| `app/src/main/java/com/nutrice/pos/data/StockRepository.kt:48` | `require(amount > 0) { "Amount must be more than 0" }` |
| `app/src/main/java/com/nutrice/pos/data/StockRepository.kt:49` | `require(paidTo.isNotBlank()) { "Paid to is required" }` |
| `app/src/main/java/com/nutrice/pos/data/StockRepository.kt:50` | `require(method != PayMethod.SPLIT) { "Pick Cash or GPay" }` |
| `app/src/main/java/com/nutrice/pos/data/StockRepository.kt:56` | `if (method == PayMethod.CASH) drawerCash(day)?.let { require(amount <= it) { "Only ${rupees(it)} should be in the drawer" } }` |

## app/src/main/java/com/nutrice/pos/data/DayRepository.kt

| Source | Literal or dynamic text binding |
|---|---|
| `app/src/main/java/com/nutrice/pos/data/DayRepository.kt:32` | `require(openingCash >= 0) { "Float cannot be negative" }` |
| `app/src/main/java/com/nutrice/pos/data/DayRepository.kt:36` | `check(dao.get(day) == null) { "Today is already opened" }` |
| `app/src/main/java/com/nutrice/pos/data/DayRepository.kt:43` | `require(countedCash >= 0) { "Counted cash cannot be negative" }` |
| `app/src/main/java/com/nutrice/pos/data/DayRepository.kt:45` | `val open = dao.get(day) ?: error("${shown(day)} was never opened")` |
| `app/src/main/java/com/nutrice/pos/data/DayRepository.kt:46` | `check(!open.isClosed) { "${shown(day)} is already closed" }` |
| `app/src/main/java/com/nutrice/pos/data/DayRepository.kt:59` | `require(countedCash >= 0) { "Counted cash cannot be negative" }` |
| `app/src/main/java/com/nutrice/pos/data/DayRepository.kt:60` | `check(dao.correctCount(day, countedCash) == 1) { "${shown(day)} is not closed yet" }` |
| `app/src/main/java/com/nutrice/pos/data/DayRepository.kt:66` | `check(dayDao().get(day)?.isClosed != true) { "${shown(day)} is closed and locked" }` |
| `app/src/main/java/com/nutrice/pos/data/DayRepository.kt:69` | `/** "29 Oct" for messages; staff never see raw ISO dates. */` |
| `app/src/main/java/com/nutrice/pos/data/DayRepository.kt:70` | `private fun shown(day: String): String = LocalDate.parse(day).format(DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH))` |

## app/src/main/java/com/nutrice/pos/backup/BackupManager.kt

| Source | Literal or dynamic text binding |
|---|---|
| `app/src/main/java/com/nutrice/pos/backup/BackupManager.kt:25` | `const val DB_NAME = "nutrice.db"` |
| `app/src/main/java/com/nutrice/pos/backup/BackupManager.kt:26` | `private const val WAL_NAME = "$DB_NAME-wal"` |
| `app/src/main/java/com/nutrice/pos/backup/BackupManager.kt:28` | `private const val PHOTOS = "photos"` |
| `app/src/main/java/com/nutrice/pos/backup/BackupManager.kt:29` | `private val PHOTO_ENTRY = Regex("$PHOTOS/[0-9a-f-]+\\.jpg")` |
| `app/src/main/java/com/nutrice/pos/backup/BackupManager.kt:50` | `private val relPath = Environment.DIRECTORY_DOCUMENTS + "/NutriceBackup/"` |
| `app/src/main/java/com/nutrice/pos/backup/BackupManager.kt:55` | `put(MediaStore.MediaColumns.MIME_TYPE, "application/zip")` |
| `app/src/main/java/com/nutrice/pos/backup/BackupManager.kt:59` | `val uri = resolver.insert(collection, values) ?: error("Could not create $name")` |
| `app/src/main/java/com/nutrice/pos/backup/BackupManager.kt:72` | `val where = "${MediaStore.MediaColumns.RELATIVE_PATH} = ? AND ${MediaStore.MediaColumns.DISPLAY_NAME} LIKE 'nutrice-%.zip'"` |
| `app/src/main/java/com/nutrice/pos/backup/BackupManager.kt:73` | `return resolver.query(collection, projection, where, arrayOf(relPath), "${MediaStore.MediaColumns.DISPLAY_NAME} DESC")?.use { c ->` |
| `app/src/main/java/com/nutrice/pos/backup/BackupManager.kt:100` | `dir.listFiles { f -> f.name.startsWith("nutrice-") && f.name.endsWith(".zip") }.orEmpty()` |
| `app/src/main/java/com/nutrice/pos/backup/BackupManager.kt:115` | `DirBackupStore(File(context.getExternalFilesDir(null) ?: context.filesDir, "NutriceBackup")) {` |
| `app/src/main/java/com/nutrice/pos/backup/BackupManager.kt:116` | `FileProvider.getUriForFile(context, "${context.packageName}.files", it)` |
| `app/src/main/java/com/nutrice/pos/backup/BackupManager.kt:127` | `private val stamp = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")` |
| `app/src/main/java/com/nutrice/pos/backup/BackupManager.kt:135` | `val tmp = File(context.cacheDir, "backup-tmp.zip")` |
| `app/src/main/java/com/nutrice/pos/backup/BackupManager.kt:141` | `File(dbFile.path + "-wal").takeIf { it.exists() }?.let { zip.add(WAL_NAME, it) }` |
| `app/src/main/java/com/nutrice/pos/backup/BackupManager.kt:142` | `photosDir(context).listFiles().orEmpty().forEach { zip.add("$PHOTOS/${it.name}", it) }` |
| `app/src/main/java/com/nutrice/pos/backup/BackupManager.kt:146` | `val saved = store.save("nutrice-${now().format(stamp)}.zip", tmp)` |
| `app/src/main/java/com/nutrice/pos/backup/BackupManager.kt:159` | `val dir = unzip(open, File(context.cacheDir, "restore-check"))` |
| `app/src/main/java/com/nutrice/pos/backup/BackupManager.kt:161` | `sql.rawQuery("SELECT count(*) FROM sqlite_master WHERE type = 'table' AND name IN ('item', 'bill')", null).use { c ->` |
| `app/src/main/java/com/nutrice/pos/backup/BackupManager.kt:163` | `require(c.getInt(0) == 2) { "This is not a Nutrice backup" }` |
| `app/src/main/java/com/nutrice/pos/backup/BackupManager.kt:167` | `require(version in 1..currentVersion) { "This backup was made by a newer version of the app" }` |
| `app/src/main/java/com/nutrice/pos/backup/BackupManager.kt:179` | `val staged = File(context.cacheDir, "restore-check")` |
| `app/src/main/java/com/nutrice/pos/backup/BackupManager.kt:181` | `listOf(dbFile, File(dbFile.path + "-wal"), File(dbFile.path + "-shm")).forEach { it.delete() }` |
| `app/src/main/java/com/nutrice/pos/backup/BackupManager.kt:183` | `File(staged, WAL_NAME).takeIf { it.exists() }?.copyTo(File(dbFile.path + "-wal"), overwrite = true)` |
| `app/src/main/java/com/nutrice/pos/backup/BackupManager.kt:201` | `require(e.name == DB_NAME \|\| e.name == WAL_NAME \|\| PHOTO_ENTRY.matches(e.name)) { "This is not a Nutrice backup" }` |
| `app/src/main/java/com/nutrice/pos/backup/BackupManager.kt:205` | `require(File(dir, DB_NAME).exists()) { "This is not a Nutrice backup" }` |

## app/src/main/java/com/nutrice/pos/export/MonthExport.kt

| Source | Literal or dynamic text binding |
|---|---|
| `app/src/main/java/com/nutrice/pos/export/MonthExport.kt:20` | `private val timeFormat = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)` |
| `app/src/main/java/com/nutrice/pos/export/MonthExport.kt:37` | `"Sales",` |
| `app/src/main/java/com/nutrice/pos/export/MonthExport.kt:38` | `listOf(listOf("Date", "Day", "Bills", "Cash ₹", "GPay ₹", "Total ₹", "Margin ₹", "Rent ₹", "EB ₹", "Profit ₹")) +` |
| `app/src/main/java/com/nutrice/pos/export/MonthExport.kt:47` | `listOf("Total", null, report.days.sumOf { it.sales?.bills ?: 0 }, report.cash, report.gpay, report.sales, paise(report.marginPaise), paise(report.rentPaise), paise(report.ebPaise), paise(report.profitPaise)),` |
| `app/src/main/java/com/nutrice/pos/export/MonthExport.kt:49` | `listOf("Expenses ₹", null, null, null, null, null, null, null, null, report.expenses),` |
| `app/src/main/java/com/nutrice/pos/export/MonthExport.kt:50` | `listOf("Net profit ₹", null, null, null, null, null, null, null, null, paise(report.netPaise)),` |
| `app/src/main/java/com/nutrice/pos/export/MonthExport.kt:55` | `"Bills",` |
| `app/src/main/java/com/nutrice/pos/export/MonthExport.kt:56` | `listOf(listOf("Bill no", "Date", "Time", "Items", "Paid by", "Cash ₹", "GPay ₹", "Total ₹", "Status", "Cancel reason", "Staff")) +` |
| `app/src/main/java/com/nutrice/pos/export/MonthExport.kt:61` | `if (b.status == BillStatus.CANCELLED) "Cancelled" else "Paid", b.cancelReason, b.staff,` |
| `app/src/main/java/com/nutrice/pos/export/MonthExport.kt:67` | `"Items sold",` |
| `app/src/main/java/com/nutrice/pos/export/MonthExport.kt:68` | `listOf(listOf("Flavour", "Pieces", "Amount ₹", "Profit ₹")) + dayDao.observeItemSales(prefix).first().map { listOf(it.name, it.pcs, it.amount, paise(it.margin)) },` |
| `app/src/main/java/com/nutrice/pos/export/MonthExport.kt:72` | `"Expenses",` |
| `app/src/main/java/com/nutrice/pos/export/MonthExport.kt:73` | `listOf(listOf("Date", "Category", "Paid to", "Paid from", "Amount ₹", "Note")) +` |
| `app/src/main/java/com/nutrice/pos/export/MonthExport.kt:75` | `listOf(it.day, ExpenseCategory.valueOf(it.category).label, it.paidTo, if (it.method == PayMethod.GPAY.name) "GPay" else "Cash drawer", it.amount, it.note)` |
