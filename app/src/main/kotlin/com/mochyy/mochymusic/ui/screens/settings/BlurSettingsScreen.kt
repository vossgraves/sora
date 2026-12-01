// The Blur page: Off, Acrylic or Frosted for the app chrome, where it applies (bars, mini player, sliders, toggles) and the material's properties, with reset.

package com.mochyy.mochymusic.ui.screens.settings

import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Slider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.mochyy.mochymusic.utils.dataStore
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import androidx.navigation.NavController
import com.mochyy.mochymusic.ui.component.sliderDragScrollLock
import com.mochyy.mochymusic.constants.AcrylicBlurKey
import com.mochyy.mochymusic.constants.GlassAdaptiveLuminanceKey
import com.mochyy.mochymusic.constants.GlassChromaticAberrationKey
import com.mochyy.mochymusic.constants.GlassDepth3DKey
import com.mochyy.mochymusic.constants.GlassEnabledKey
import com.mochyy.mochymusic.constants.GlassMiniPlayerKey
import com.mochyy.mochymusic.constants.GlassNavBarKey
import com.mochyy.mochymusic.constants.GlassPerformanceKey
import com.mochyy.mochymusic.constants.GlassSlidersKey
import com.mochyy.mochymusic.constants.GlassTogglesKey
import com.mochyy.mochymusic.constants.GlassVibrancyKey
import com.mochyy.mochymusic.ui.component.SubSettingsScaffold
import com.mochyy.mochymusic.ui.component.SwitchPreference
import com.mochyy.mochymusic.ui.component.liquid.GlassValue
import com.mochyy.mochymusic.ui.component.liquid.GlassValues
import com.mochyy.mochymusic.ui.component.liquid.isGlassSupported
import com.mochyy.mochymusic.ui.component.liquid.setGlassMaterial
import com.mochyy.mochymusic.utils.rememberPreference

const val GlassSettingsRoute = "customisation_settings/blur"

private val BlurTuning = listOf(
    "Blur radius" to GlassValues.BlurRadius,
    "Tint opacity" to GlassValues.TintOpacity,
    "Saturation" to GlassValues.Saturation,
    "Clarity" to GlassValues.Clarity,
    "Shadow depth" to GlassValues.ShadowDepth,
    "Corner radius" to GlassValues.CornerRadius,
    "Quality" to GlassValues.Quality,
)

@Composable
fun GlassSettingsScreen(navController: NavController) {
    val context = LocalContext.current
    val frosted by rememberPreference(GlassEnabledKey, false)
    val acrylic by rememberPreference(AcrylicBlurKey, false)
    val supported = isGlassSupported()
    val material = when {
        acrylic -> 1
        frosted -> 2
        else -> 0
    }
    SubSettingsScaffold(
        title = "Blur",
        onBack = { navController.navigateUp() },
        backLabel = "Customisation",
    ) {
        com.mochyy.mochymusic.ui.screens.gesture.PortedPreviewHeader { com.mochyy.mochymusic.ui.screens.gesture.GlassPreview() }
        androidx.compose.foundation.layout.Spacer(androidx.compose.ui.Modifier.height(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (!supported) Text("Blur needs Android 12 or newer.", modifier = Modifier.padding(horizontal = 16.dp))
            com.mochyy.mochymusic.ui.screens.muzo.MuzoSegmented(
                options = listOf("Off", "Acrylic", "Frosted"),
                selected = material,
                onSelect = { picked ->
                    if (supported) when (picked) {
                        0 -> setGlassMaterial(context, liquid = false, acrylic = false)
                        1 -> setGlassMaterial(context, acrylic = true)
                        else -> setGlassMaterial(context, liquid = true)
                    }
                },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            Text(
                when (material) {
                    1 -> "Acrylic: a dark tint with a fine grain over the blur."
                    2 -> "Frosted: a lighter, brighter blur with a hairline edge."
                    else -> "No blur behind the bars and pills."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            val on = supported && material != 0
            Text("Apply to", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(start = 16.dp, top = 16.dp))
            BoolRow("Navigation bar", GlassNavBarKey, false, on)
            BoolRow("Miniplayer", GlassMiniPlayerKey, false, on)
            BoolRow("Sliders", GlassSlidersKey, false, on)
            BoolRow("Toggles", GlassTogglesKey, false, on)
            Text(if (material == 1) "Acrylic properties" else "Frosted properties", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(start = 16.dp, top = 16.dp))
            BlurTuning.forEach { (title, value) -> ValueRow(title, value, on) }
            BoolRow("Backdrop vibrancy", GlassVibrancyKey, true, on)
            BoolRow("Performance mode", GlassPerformanceKey, false, on)
            androidx.compose.material3.TextButton(
                onClick = {
                    com.mochyy.mochymusic.utils.PreferencesCache.edit(context.applicationContext.dataStore) { prefs ->
                        BlurTuning.forEach { (_, value) -> prefs[value.key] = value.default }
                    }
                },
                enabled = on,
                modifier = Modifier.padding(horizontal = 8.dp),
            ) { Text("Reset properties") }
            Spacer(Modifier.height(40.dp))
        }
    }
}

@Composable
private fun BoolRow(title: String, key: Preferences.Key<Boolean>, default: Boolean, enabled: Boolean) {
    val (on, setOn) = rememberPreference(key, default)
    SwitchPreference(title = { Text(title) }, checked = on, onCheckedChange = setOn, isEnabled = enabled)
}

@Composable
private fun ValueRow(title: String, value: GlassValue, enabled: Boolean) {
    val (v, setV) = rememberPreference(value.key, value.default)
    val live = com.mochyy.mochymusic.ui.component.liquid.GlassLiveValues.dragging
    androidx.compose.runtime.DisposableEffect(value.key) { onDispose { live.remove(value.key) } }
    val shown = (live[value.key] ?: v).coerceIn(value.range)
    androidx.compose.foundation.layout.Row(
        modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 12.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
    ) {
        Text(title, modifier = Modifier.weight(1f), color = androidx.compose.ui.graphics.Color.White.copy(alpha = if (enabled) 1f else 0.38f))
        Text(
            "%.2f".format(java.util.Locale.ROOT, shown),
            color = androidx.compose.ui.graphics.Color.White.copy(alpha = if (enabled) 0.6f else 0.3f),
            style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
        )
    }
    run {
        val onChange: (Float) -> Unit = { live[value.key] = it }
        val onFinished = {
            live.remove(value.key)?.let(setV)
            Unit
        }
        val glass = com.mochyy.mochymusic.ui.component.liquid.LocalGlass.current
        if (glass.surface(glass.sliders)) {
            com.mochyy.mochymusic.ui.component.liquid.GlassSlider(
                value = shown,
                onValueChange = onChange,
                valueRange = value.range,
                enabled = enabled,
                onValueChangeFinished = onFinished,
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .sliderDragScrollLock(),
            )
        } else {
            Slider(
                value = shown,
                onValueChange = onChange,
                onValueChangeFinished = onFinished,
                valueRange = value.range,
                enabled = enabled,
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .sliderDragScrollLock(),
            )
        }
    }
}
