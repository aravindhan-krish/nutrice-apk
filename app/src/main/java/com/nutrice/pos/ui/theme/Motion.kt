package com.nutrice.pos.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

/** One set of timings for the whole app; see the Figma "UX & Motion audit" board. */
object Motion {
    /** Press-down, toggles, chip selection. */
    const val QUICK = 120
    /** Tab content, payment highlight, totals, colours. */
    const val STANDARD = 220
    /** Screen change, bars growing, bottom bar. */
    const val SCREEN = 320
}

/** True when Android "Remove animations" is on (animator scale 0): every animation then jumps to its end. */
val LocalReduceMotion = staticCompositionLocalOf { false }

@Composable
fun rememberReduceMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember { Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
}

/** Entrance timing: fast-out slow-in. */
@Composable
@ReadOnlyComposable
fun <T> enter(ms: Int = Motion.STANDARD): FiniteAnimationSpec<T> =
    if (LocalReduceMotion.current) snap() else tween(ms, easing = FastOutSlowInEasing)

/** Exits run at 70 % of the entrance time so the next thing appears sooner. */
@Composable
@ReadOnlyComposable
fun <T> exit(ms: Int = Motion.STANDARD): FiniteAnimationSpec<T> =
    if (LocalReduceMotion.current) snap() else tween((ms * 0.7f).toInt(), easing = LinearOutSlowInEasing)

/** Quick to settle and never overshoots: count badges, quantities, press release. */
@Composable
@ReadOnlyComposable
fun <T> pop(): FiniteAnimationSpec<T> =
    if (LocalReduceMotion.current) snap() else spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)

/** Icon swaps: scale 0.25 to 1 with a fade, emphasized easing, no overshoot. */
val EmphasizedEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

/** Horizontal shake offset in dp, played each time [trigger] goes up (wrong PIN). */
@Composable
fun rememberShake(trigger: Int): Float {
    val x = remember { Animatable(0f) }
    val reduce = LocalReduceMotion.current
    LaunchedEffect(trigger) {
        if (trigger > 0 && !reduce) for (v in listOf(14f, -12f, 9f, -6f, 3f, 0f)) x.animateTo(v, tween(45))
    }
    return x.value
}
