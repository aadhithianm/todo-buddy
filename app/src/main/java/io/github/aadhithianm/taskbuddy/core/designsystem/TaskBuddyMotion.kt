package io.github.aadhithianm.taskbuddy.core.designsystem

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Motion duration, easing, and spring tokens per docs/03-DESIGN-GUIDE.md.
 */
object TaskBuddyMotion {
    const val InstantMs = 0
    const val QuickMs = 120
    const val StandardMs = 200
    const val EmphasizedMs = 320
    const val SlowMs = 500

    const val TaskCheckDrawMs = 180
    const val TaskStrikeMs = 200
    const val TaskCollapseMs = 300

    val EnterEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val ExitEasing = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)
    val StandardEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)

    fun <T> playfulSpring() = spring<T>(
        dampingRatio = 0.7f,
        stiffness = Spring.StiffnessMediumLow,
    )
}

val LocalReduceMotion = staticCompositionLocalOf { false }

fun isSystemAnimatorDisabled(context: Context): Boolean {
    val scale = Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f,
    )
    return scale == 0f
}
