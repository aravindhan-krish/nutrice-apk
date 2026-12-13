package com.nutrice.pos.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import android.provider.Settings
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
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
    var reduced by remember(resolver) { mutableStateOf(Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f) }
    DisposableEffect(resolver) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                reduced = Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
            }
        }
        resolver.registerContentObserver(Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), false, observer)
        onDispose { resolver.unregisterContentObserver(observer) }
    }
    return reduced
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

