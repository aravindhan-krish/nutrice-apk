package com.nutrice.pos.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nutrice.pos.NutriceApp
import com.nutrice.pos.data.SettingKey
import com.nutrice.pos.domain.Pin
import com.nutrice.pos.ui.theme.Nutrice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PinField(pin: String, onChange: (String) -> Unit, label: String = "PIN", error: Boolean = false, wrongCount: Int = 0, onDone: () -> Unit = {}) {
    // each wrong PIN buzzes, so it is felt without reading the message
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(wrongCount) { if (wrongCount > 0) haptic.performHapticFeedback(HapticFeedbackType.Reject) }
    OutlinedTextField(
        value = pin,
        onValueChange = { onChange(it.filter(Char::isDigit).take(6)) },
        label = { Text(label) },
        singleLine = true,
        isError = error,
        visualTransformation = PasswordVisualTransformation(),
        // the keyboard's ✓ submits: on phones it covers the button underneath
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { if (Pin.isValid(pin)) onDone() }),
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Runs owner-only actions: directly when no owner PIN is set, otherwise after the owner PIN is typed. */
class OwnerGate(val run: (action: () -> Unit) -> Unit)

@Composable
fun rememberOwnerGate(): OwnerGate {
    val app = LocalContext.current.applicationContext as NutriceApp
    val settings by app.settings.collectAsStateWithLifecycle()
    val stored = settings?.get(SettingKey.OWNER_PIN)
    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }
    val scope = rememberCoroutineScope()

    pending?.let { action ->
        var pin by remember { mutableStateOf("") }
        var wrongs by remember { mutableIntStateOf(0) }
        var checking by remember { mutableStateOf(false) }
        val submit: () -> Unit = {
            if (!checking) {
                checking = true
                scope.launch {
                    // PBKDF2 is slow on purpose; off the main thread so Back stays tappable
                    val ok = withContext(Dispatchers.Default) { Pin.verify(pin, stored) }
                    checking = false
                    // Back pressed while the PIN was checked means the owner action is no longer wanted
                    if (ok && pending === action) { pending = null; action() } else { wrongs++; pin = "" }
                }
            }
        }
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { SoftDialogMotion(); Text("Owner PIN needed") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PinField(pin, { pin = it }, error = wrongs > 0 && pin.isEmpty(), wrongCount = wrongs, onDone = submit)
                    if (wrongs > 0 && pin.isEmpty()) Text("Wrong PIN", color = Nutrice.Danger, fontSize = 13.sp)
                }
            },
            confirmButton = { Button(onClick = submit, enabled = Pin.isValid(pin) && !checking) { Text("Continue") } },
            dismissButton = { TextButton(onClick = { pending = null }) { Text("Back") } },
        )
    }
    // a tap before settings load does nothing, so no owner action slips through in the first frame
    return remember(settings) {
        OwnerGate { action -> if (settings == null) Unit else if (stored == null) action() else pending = action }
    }
}
