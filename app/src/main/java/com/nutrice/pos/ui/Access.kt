package com.nutrice.pos.ui

import com.nutrice.pos.ui.billing.cachedImage
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nutrice.pos.NutriceApp
import com.nutrice.pos.R
import com.nutrice.pos.data.SettingKey
import com.nutrice.pos.domain.Pin
import com.nutrice.pos.domain.Role
import com.nutrice.pos.ui.theme.Nutrice
import com.nutrice.pos.ui.theme.rememberShake
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

@Composable
private fun PinField(pin: String, onChange: (String) -> Unit, error: Boolean, onDone: () -> Unit, wrongCount: Int, onDark: Boolean = false) {
    // each wrong PIN shakes the field and buzzes, so it is felt without reading the message
    val shake = rememberShake(wrongCount)
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(wrongCount) { if (wrongCount > 0) haptic.performHapticFeedback(HapticFeedbackType.Reject) }
    OutlinedTextField(
        value = pin,
        onValueChange = { onChange(it.filter(Char::isDigit).take(6)) },
        label = { Text("PIN") },
        singleLine = true,
        isError = error,
        visualTransformation = PasswordVisualTransformation(),
        // the keyboard's ✓ submits: on phones it covers the button underneath
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { if (Pin.isValid(pin)) onDone() }),
        colors = if (onDark) OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White, unfocusedTextColor = Color.White,
            focusedLabelColor = Nutrice.Mango, unfocusedLabelColor = Nutrice.OnPlum,
            focusedBorderColor = Nutrice.Mango, unfocusedBorderColor = Nutrice.OnPlum,
        ) else OutlinedTextFieldDefaults.colors(),
        modifier = Modifier.width(240.dp).graphicsLayer { translationX = shake.dp.toPx() },
    )
}

/** PBKDF2 is slow on purpose, so a PIN check runs off the main thread instead of freezing the tap that sent it. */
private suspend fun checkPin(pin: String, stored: String?): Boolean = withContext(Dispatchers.Default) { Pin.verify(pin, stored) }

/** Full-screen PIN entry shown at launch once an owner PIN exists. */
@Composable
fun LockScreen(settings: Map<String, String>, onUnlock: (Role) -> Unit) {
    var pin by rememberSaveable { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    var wrongs by remember { mutableIntStateOf(0) }
    var checking by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val submit: () -> Unit = {
        if (!checking) {
            checking = true
            scope.launch {
                val role = when {
                    checkPin(pin, settings[SettingKey.OWNER_PIN]) -> Role.OWNER
                    checkPin(pin, settings[SettingKey.STAFF_PIN]) -> Role.STAFF
                    else -> null
                }
                checking = false
                if (role != null) onUnlock(role) else { wrong = true; wrongs++; pin = "" }
            }
        }
    }
    Box(Modifier.fillMaxSize().background(Nutrice.Plum).imePadding(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Image(
                cachedImage(R.drawable.nutrice_logo), contentDescription = "Nutrice", contentScale = ContentScale.Crop,
                modifier = Modifier.size(120.dp).clip(CircleShape).border(4.dp, Nutrice.Mango, CircleShape),
            )
            Text("Enter your PIN", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            PinField(pin, { pin = it; wrong = false }, wrong, onDone = submit, wrongCount = wrongs, onDark = true)
            if (wrong) Text("Wrong PIN", color = Color(0xFFFF9DB8), fontSize = 14.sp)
            Button(
                onClick = submit,
                enabled = Pin.isValid(pin) && !checking,
                modifier = Modifier.width(240.dp).height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Nutrice.Mango, contentColor = Nutrice.Plum),
            ) { Text("Unlock", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold) }
        }
    }
}

/** Runs owner-only actions directly for the owner, otherwise asks for the owner PIN first. */
class OwnerGate(val run: (action: () -> Unit) -> Unit)

@Composable
fun rememberOwnerGate(): OwnerGate {
    val app = LocalContext.current.applicationContext as NutriceApp
    val settings by app.settings.collectAsStateWithLifecycle()
    val role by app.role.collectAsStateWithLifecycle()
    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }
    val current = settings ?: emptyMap()
    val scope = rememberCoroutineScope()

    pending?.let { action ->
        var pin by remember { mutableStateOf("") }
        var wrong by remember { mutableStateOf(false) }
        var wrongs by remember { mutableIntStateOf(0) }
        var checking by remember { mutableStateOf(false) }
        val submit: () -> Unit = {
            if (!checking) {
                checking = true
                scope.launch {
                    val ok = checkPin(pin, current[SettingKey.OWNER_PIN])
                    checking = false
                    // Back pressed while the PIN was checked means the owner action is no longer wanted
                    if (ok && pending === action) {
                        // this one action only: the session stays staff, so the next owner action asks again
                        pending = null
                        action()
                    } else {
                        wrong = true; wrongs++; pin = ""
                    }
                }
            }
        }
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { SoftDialogMotion(); Text("Owner PIN needed") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PinField(pin, { pin = it; wrong = false }, wrong, onDone = submit, wrongCount = wrongs)
                    if (wrong) Text("Wrong PIN", color = Nutrice.Danger, fontSize = 13.sp)
                }
            },
            confirmButton = {
                Button(onClick = submit, enabled = Pin.isValid(pin) && !checking) { Text("Continue") }
            },
            dismissButton = { TextButton(onClick = { pending = null }) { Text("Back") } },
        )
    }
    return remember(current, role) {
        OwnerGate { action -> if (app.effectiveRole(current, role) == Role.OWNER) action() else pending = action }
    }
}
