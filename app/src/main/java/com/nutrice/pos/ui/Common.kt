package com.nutrice.pos.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
                modifier = Modifier.height(44.dp).semantics { role = Role.RadioButton; this.selected = on },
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

@Composable
fun StatCard(label: String, value: String, modifier: Modifier = Modifier, dark: Boolean = false, note: String? = null) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (dark) Nutrice.Plum else Color.White,
        border = if (dark) null else BorderStroke(1.5.dp, Nutrice.Lilac),
        modifier = modifier,
    ) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
            Text(label, fontSize = 13.sp, color = if (dark) Nutrice.OnPlum else Nutrice.Muted)
            Text(value, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = if (dark) Nutrice.Mango else Nutrice.Ink, maxLines = 1)
            if (note != null) Text(note, fontSize = 12.sp, color = if (dark) Nutrice.OnPlum else Nutrice.Muted)
        }
    }
}
