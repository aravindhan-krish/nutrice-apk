package com.nutrice.pos.ui

import com.nutrice.pos.R
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.SideEffect
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nutrice.pos.ui.theme.Nutrice

/** Single-choice pills that wrap onto more lines when space runs out. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> ChoicePills(options: List<T>, selected: T, label: (T) -> String, onPick: (T) -> Unit, modifier: Modifier = Modifier) {
    FlowRow(modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { o ->
            val on = o == selected
            Surface(
                onClick = { onPick(o) },
                shape = RoundedCornerShape(50),
                color = if (on) Nutrice.Lilac else Color.White,
                contentColor = if (on) Nutrice.PurpleDeep else Nutrice.Ink,
                border = BorderStroke(if (on) 2.dp else 1.5.dp, if (on) Nutrice.Purple else Nutrice.Line),
                modifier = Modifier.heightIn(min = 48.dp).semantics { role = Role.RadioButton; this.selected = on },
            ) {
                Box(Modifier.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                    Text(label(o), fontSize = 14.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.SemiBold)
                }
            }
        }
    }
}

/** Digits-only field; [value] is the typed text so a half-typed number is never lost. */
@Composable
fun NumberField(value: String, onChange: (String) -> Unit, label: String, modifier: Modifier = Modifier, maxDigits: Int = 6) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.filter(Char::isDigit).take(maxDigits)) },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier,
    )
}

/** Date text that opens a pop-up calendar when tapped. Future days are blocked unless [allowFuture]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickText(day: LocalDate, text: String, onPick: (LocalDate) -> Unit, color: Color = Color.White, allowFuture: Boolean = false) {
    var open by rememberSaveable { mutableStateOf(false) }
    TextButton(onClick = { open = true }) { Text("$text ▾", color = color, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
    if (!open) return
    // DatePicker works in UTC midnight millis
    val todayMillis = LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    val state = rememberDatePickerState(
        initialSelectedDateMillis = day.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = allowFuture || utcTimeMillis <= todayMillis
        },
    )
    DatePickerDialog(
        onDismissRequest = { open = false },
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                open = false
            }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = { open = false }) { Text("Cancel") } },
    ) { DatePicker(state) }
}

@Composable
fun StatCard(label: String, value: String, modifier: Modifier = Modifier, dark: Boolean = false, note: String? = null) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (dark) Nutrice.Plum else Color.White,
        border = if (dark) null else BorderStroke(1.5.dp, Nutrice.Lilac),
        modifier = modifier,
    ) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
            Text(label, color = if (dark) Nutrice.OnPlum else Nutrice.Muted, maxLines = 1, autoSize = TextAutoSize.StepBased(minFontSize = 6.sp, maxFontSize = 13.sp))
            // shrinks to fit instead of cutting digits off an amount in a narrow card
            Text(value, fontWeight = FontWeight.ExtraBold, color = if (dark) Nutrice.Mango else Nutrice.Ink, maxLines = 1, autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = 28.sp))
            if (note != null) Text(note, fontSize = 12.sp, color = if (dark) Nutrice.OnPlum else Nutrice.Muted)
        }
    }
}

/** Call inside a dialog: it then closes with a short fade and slight shrink, softer than it opens. */
@Composable
fun SoftDialogMotion() {
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window
    SideEffect { window?.setWindowAnimations(R.style.NutriceDialogAnimation) }
}
