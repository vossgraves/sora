package com.mochyy.mochymusic.aod

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.mochyy.mochymusic.LocalPlayerConnection
import com.mochyy.mochymusic.constants.AodBrightnessDefault
import com.mochyy.mochymusic.constants.AodBrightnessKey
import com.mochyy.mochymusic.ui.utils.AppMotion
import com.mochyy.mochymusic.utils.rememberPreference
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive

/** the in-app always-on screen, opened from the player menu; the system screen saver keeps AodDreamService */
object AodLauncher {
    private val _showing = MutableStateFlow(false)
    val showing: StateFlow<Boolean> = _showing

    var covering by mutableStateOf(false)
        private set

    fun open() {
        _showing.value = true
        covering = true
    }

    fun close() {
        _showing.value = false
        covering = false
    }
}

/** the hand-off's length, end to end: the player dims to black while the AOD face settles in */
internal const val AodHandOffMs = 600

/** how far into the hand-off the AOD face starts to show (the first part is the dim alone) */
internal fun aodFaceAlpha(progress: Float): Float = ((progress - 0.35f) / 0.65f).coerceIn(0f, 1f)

/** the face starts a little larger and settles to its size as it shows */
internal fun aodFaceScale(progress: Float): Float = 1.06f - 0.06f * aodFaceAlpha(progress)

/**
 * Over everything in the activity while [AodLauncher] is showing: a black scrim fades over the
 * player and the AOD face scales and fades into place, ~600 ms, then the screen stays on at the
 * AOD brightness with the system bars hidden. Back plays it in reverse. With motion off, it cuts.
 */
@Composable
fun AodOverlayHost() {
    val showing by AodLauncher.showing.collectAsState()
    val progress = remember { Animatable(0f) }
    var mounted by remember { mutableStateOf(false) }
    LaunchedEffect(showing) {
        if (showing) mounted = true
        val target = if (showing) 1f else 0f
        if (AppMotion.durationScale.scaleFactor == 0f) {
            progress.snapTo(target)
        } else {
            progress.animateTo(target, tween(AodHandOffMs, easing = FastOutSlowInEasing))
        }
        if (!showing) mounted = false
    }
    if (!mounted) return
    BackHandler(enabled = showing) { AodLauncher.close() }
    if (showing) AodWindowEffects()
    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) awaitPointerEvent(PointerEventPass.Final).changes.forEach { it.consume() }
                }
            }
            .graphicsLayer { alpha = progress.value.coerceIn(0f, 1f) }
            .background(Color.Black),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = progress.value
                    alpha = aodFaceAlpha(p)
                    scaleX = aodFaceScale(p)
                    scaleY = aodFaceScale(p)
                },
        ) {
            InAppAodFace()
        }
    }
}

@Composable
private fun InAppAodFace() {
    val connection = LocalPlayerConnection.current ?: return
    val player = connection.player
    val transport by connection.uiState.transportState.collectAsState()
    val current by connection.mediaMetadata.collectAsState()
    val metadata = remember(current) { player.mediaMetadata }
    var positionMs by remember { mutableLongStateOf(player.currentPosition) }
    var durationMs by remember { mutableLongStateOf(player.duration) }
    var pixelShift by remember { mutableStateOf(0f) }
    LaunchedEffect(player) {
        while (isActive) {
            positionMs = player.currentPosition
            durationMs = player.duration
            delay(1_000)
        }
    }
    LaunchedEffect(Unit) {
        while (isActive) {
            delay(60_000)
            pixelShift = if (pixelShift == 0f) 1f else 0f
        }
    }
    AodScreen(
        metadata = metadata,
        playing = transport.isPlaying,
        positionMs = positionMs,
        durationMs = durationMs,
        pixelShift = pixelShift,
        onPlayPause = { if (player.isPlaying) player.pause() else player.play() },
        onPrevious = { player.seekToPreviousMediaItem() },
        onNext = { player.seekToNextMediaItem() },
        forceOn = true,
    )
}

/** screen on, bars hidden and the AOD brightness while the face is up; all put back on the way out */
@Composable
private fun AodWindowEffects() {
    val activity = LocalContext.current as? Activity ?: return
    val view = LocalView.current
    val brightness by rememberPreference(AodBrightnessKey, AodBrightnessDefault)
    DisposableEffect(activity, brightness) {
        val window = activity.window
        val before = window.attributes.screenBrightness
        val wasOn = view.keepScreenOn
        view.keepScreenOn = true
        window.attributes = window.attributes.apply { screenBrightness = brightness }
        val bars = WindowCompat.getInsetsController(window, view)
        bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        bars.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            window.attributes = window.attributes.apply { screenBrightness = before }
            view.keepScreenOn = wasOn
            bars.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}
