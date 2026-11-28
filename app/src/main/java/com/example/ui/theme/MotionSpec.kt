package com.example.ui.theme

import android.content.Context
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import com.example.data.AnimationSpeed
import com.example.data.PerformanceMode
import com.example.data.TransitionStyle
import kotlin.math.roundToInt

/**
 * Central timing, spring, surface-tier, transition, and haptic specification for WebNest.
 * Respects both in-app PerformanceMode / AnimationSpeed and system "Remove animations".
 */
@Immutable
data class WebNestMotionConfig(
    val performanceMode: PerformanceMode = PerformanceMode.BALANCED,
    val animationSpeed: AnimationSpeed = AnimationSpeed.NORMAL,
    val systemAnimatorScale: Float = 1f,
    val hapticEnabled: Boolean = true,
    val transitionStyle: TransitionStyle = TransitionStyle.SLIDE,
    val bounceStrength: Float = 1.0f,
    val hapticStrength: Float = 1.0f,
    val hapticOnTabChange: Boolean = true
) {
    val effectiveScale: Float
        get() = when {
            systemAnimatorScale <= 0f -> 0f
            animationSpeed == AnimationSpeed.OFF -> 0f
            performanceMode == PerformanceMode.MAX -> (animationSpeed.multiplier * 0.45f * systemAnimatorScale).coerceAtMost(0.55f)
            else -> animationSpeed.multiplier * systemAnimatorScale
        }

    val animationsEnabled: Boolean
        get() = effectiveScale > 0.01f && transitionStyle != TransitionStyle.NONE

    val fastMs: Int
        get() = scaleDuration(BASE_FAST_MS)

    val normalMs: Int
        get() = scaleDuration(BASE_NORMAL_MS)

    val slowMs: Int
        get() = scaleDuration(BASE_SLOW_MS)

    /** Max mode disables all clay shadows & collapses surfaces to flat tonal fill + hairline top edge. */
    val shadowsDisabled: Boolean
        get() = performanceMode == PerformanceMode.MAX

    /** Balanced & Max use flat tonal surfaces for dense list rows, setting rows & small chips. */
    val flatDenseRows: Boolean
        get() = performanceMode != PerformanceMode.OFF

    fun scaleDuration(baseMs: Int): Int {
        if (!animationsEnabled) return 0
        return (baseMs * effectiveScale).roundToInt().coerceAtLeast(1)
    }

    fun <T> tweenFast(): TweenSpec<T> = tween(
        durationMillis = fastMs,
        easing = FastOutSlowInEasing
    )

    fun <T> tweenNormal(): TweenSpec<T> = tween(
        durationMillis = normalMs,
        easing = FastOutSlowInEasing
    )

    fun <T> tweenSlow(): TweenSpec<T> = tween(
        durationMillis = slowMs,
        easing = FastOutSlowInEasing
    )

    fun intOffsetSlideTween(): TweenSpec<IntOffset> = tween(
        durationMillis = normalMs,
        easing = FastOutSlowInEasing
    )

    fun pressSpring(): SpringSpec<Float> {
        if (!animationsEnabled || performanceMode == PerformanceMode.MAX || bounceStrength <= 0.05f) {
            return spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh)
        }
        val damping = (0.9f - bounceStrength.coerceIn(0f, 1.5f) * 0.30f).coerceIn(0.40f, 0.95f)
        return spring(dampingRatio = damping, stiffness = 460f)
    }

    fun navDpSpring(): SpringSpec<Dp> {
        if (!animationsEnabled || performanceMode == PerformanceMode.MAX || bounceStrength <= 0.05f) {
            return spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh)
        }
        val damping = (0.92f - bounceStrength.coerceIn(0f, 1.5f) * 0.14f).coerceIn(0.60f, 0.95f)
        return spring(dampingRatio = damping, stiffness = 430f)
    }

    fun navFloatSpring(): SpringSpec<Float> {
        if (!animationsEnabled || performanceMode == PerformanceMode.MAX || bounceStrength <= 0.05f) {
            return spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh)
        }
        val damping = (0.90f - bounceStrength.coerceIn(0f, 1.5f) * 0.14f).coerceIn(0.58f, 0.95f)
        return spring(dampingRatio = damping, stiffness = 420f)
    }

    fun performTapHaptic(view: View, isHeavy: Boolean = false) {
        if (!hapticEnabled) return
        val constant = when {
            isHeavy || hapticStrength >= 1.25f -> HapticFeedbackConstants.CONTEXT_CLICK
            hapticStrength <= 0.6f -> HapticFeedbackConstants.CLOCK_TICK
            else -> HapticFeedbackConstants.KEYBOARD_TAP
        }
        view.performHapticFeedback(constant)
    }

    companion object {
        const val BASE_FAST_MS = 120
        const val BASE_NORMAL_MS = 220
        const val BASE_SLOW_MS = 320

        fun readSystemAnimatorScale(context: Context): Float {
            return runCatching {
                Settings.Global.getFloat(
                    context.contentResolver,
                    Settings.Global.ANIMATOR_DURATION_SCALE,
                    1.0f
                )
            }.getOrDefault(1.0f).coerceIn(0f, 3f)
        }
    }
}

val LocalWebNestMotion = staticCompositionLocalOf { WebNestMotionConfig() }
