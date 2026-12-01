/*
 * Page switch ported from Mornye (github.com/mornyeapp/Mornye, LGPL-3.0):
 * lib/theme/page_transitions.dart (_PhonePageTransition, _LeavingCard, _CoveredPage)
 * and lib/theme/app_motion.dart (the 350 ms standard-curve run).
 */

package com.mochyy.mochymusic.ui.motion

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import com.mochyy.mochymusic.ui.utils.AppMotion

/** which way the running settings switch goes, set when Navigation asks for its transitions */
object MornyeNav {
    @Volatile
    var popping: Boolean = false
        internal set
}

/** true while a settings page switch runs: blur backdrops hold their last frame instead of re-capturing */
val LocalPageTransitionRunning = compositionLocalOf { false }

// Navigation only keeps both pages around for the run; MornyePage moves them itself
fun AnimatedContentTransitionScope<NavBackStackEntry>.mornyeEnter(): EnterTransition {
    MornyeNav.popping = false
    return EnterTransition.None
}

private fun hold(): ExitTransition =
    slideOutHorizontally(tween(MornyeMotion.durationMs(AppMotion.speed), easing = LinearEasing)) { 0 }

fun AnimatedContentTransitionScope<NavBackStackEntry>.mornyeExit(): ExitTransition {
    MornyeNav.popping = false
    return hold()
}

fun AnimatedContentTransitionScope<NavBackStackEntry>.mornyePopEnter(): EnterTransition {
    MornyeNav.popping = true
    return EnterTransition.None
}

fun AnimatedContentTransitionScope<NavBackStackEntry>.mornyePopExit(): ExitTransition {
    MornyeNav.popping = true
    return hold()
}

private enum class Role { Still, Arriving, Covered, Uncovering, Leaving }

/**
 * A settings page under the switch, every frame read in a layer or draw lambda so nothing
 * recomposes while it runs. The covered page's surface never moves (its content slides a quarter
 * left inside it under the scrim), so no gap opens at the edge; the arriving page is the only one
 * that fades, and only over that opaque page.
 */
@Composable
fun AnimatedVisibilityScope.MornyePage(content: @Composable () -> Unit) {
    val transition = this.transition
    val duration = MornyeMotion.durationMs(AppMotion.speed)
    val t by transition.animateFloat(
        transitionSpec = { tween(duration, easing = LinearEasing) },
        label = "mornye-switch",
    ) { state -> if (state == EnterExitState.Visible) 1f else 0f }
    val running = transition.currentState != transition.targetState
    val role = when {
        !running -> Role.Still
        transition.targetState == EnterExitState.Visible -> if (MornyeNav.popping) Role.Uncovering else Role.Arriving
        else -> if (MornyeNav.popping) Role.Leaving else Role.Covered
    }
    val surface = MaterialTheme.colorScheme.background.let { if (it.alpha < 1f) Color.Black else it }
    CompositionLocalProvider(LocalPageTransitionRunning provides running) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    when (role) {
                        Role.Arriving -> {
                            val (dx, a) = MornyeMotion.arriving(t)
                            translationX = dx * size.width
                            alpha = a
                            scaleX = 1f
                            scaleY = 1f
                            shape = RectangleShape
                            clip = false
                        }
                        Role.Leaving -> {
                            val (dx, s, corner) = MornyeMotion.leaving(1f - t)
                            translationX = dx * size.width
                            alpha = 1f
                            scaleX = s
                            scaleY = s
                            shape = RoundedCornerShape(corner.dp.toPx())
                            clip = true
                        }
                        else -> {
                            translationX = 0f
                            alpha = 1f
                            scaleX = 1f
                            scaleY = 1f
                            shape = RectangleShape
                            clip = false
                        }
                    }
                }
                .drawWithContent {
                    drawContent()
                    val amount = coveredAmount(role, t)
                    if (amount > 0f) drawRect(Color.Black.copy(alpha = MornyeMotion.Scrim * amount))
                }
                .background(surface)
                .clipToBounds(),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = -MornyeMotion.CoveredShift * coveredAmount(role, t) * size.width
                    },
            ) { content() }
        }
    }
}

private fun coveredAmount(role: Role, t: Float): Float = when (role) {
    Role.Covered -> MornyeMotion.standard(1f - t)
    Role.Uncovering -> 1f - MornyeMotion.standard(t)
    else -> 0f
}
