package com.nutrice.pos.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.nutrice.pos.R
import com.nutrice.pos.ui.billing.cachedImage
import com.nutrice.pos.ui.theme.LocalReduceMotion
import com.nutrice.pos.ui.theme.Nutrice
import kotlinx.coroutines.delay

@Composable
fun StartupOpening(freshLaunch: Boolean, content: @Composable () -> Unit) {
    var visible by rememberSaveable { mutableStateOf(freshLaunch) }
    val reducedMotion = LocalReduceMotion.current
    val entrance = remember { Animatable(0f) }
    val exit = remember { Animatable(1f) }
    val showing = freshLaunch && visible && !reducedMotion

    LaunchedEffect(reducedMotion) {
        if (showing) {
            delay(80)
            entrance.animateTo(1f, tween(280, easing = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)))
            delay(1540)
            exit.animateTo(0f, tween(220))
        }
        visible = false
    }

    Box(Modifier.fillMaxSize()) {
        // Compose the real screen during the reveal so it is ready at the handoff.
        Box(if (showing) Modifier.clearAndSetSemantics {} else Modifier) { content() }
        if (showing) {
            BoxWithConstraints(
                Modifier.fillMaxSize()
                    .graphicsLayer { alpha = exit.value }
                    .background(Nutrice.Plum)
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) awaitPointerEvent().changes.forEach { it.consume() }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    bitmap = cachedImage(R.drawable.nutrice_logo_wide),
                    contentDescription = "Nutrice",
                    modifier = Modifier.width((maxWidth * (2f / 3f)).coerceAtMost(320.dp))
                        .graphicsLayer {
                            alpha = entrance.value
                            scaleX = 0.94f + 0.06f * entrance.value
                            scaleY = scaleX
                            translationY = 6.dp.toPx() * (1f - entrance.value)
                        },
                )
            }
        }
    }
}
