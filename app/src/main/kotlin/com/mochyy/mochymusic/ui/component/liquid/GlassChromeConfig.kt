// Neiro's liquid glass settings, read from sora's DataStore instead of Neiro's AppSettings flows. Everything defaults to off:
// a surface only turns glassy when its own switch and one of the two materials (liquid glass or acrylic) are on.

package com.mochyy.mochymusic.ui.component.liquid

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.datastore.preferences.core.Preferences
import com.mochyy.mochymusic.constants.AcrylicBlurKey
import com.mochyy.mochymusic.constants.AnimationSpeedKey
import com.mochyy.mochymusic.constants.DisableBlurKey
import com.mochyy.mochymusic.constants.GlassAdaptiveLuminanceKey
import com.mochyy.mochymusic.constants.GlassBlurRadiusEnabledKey
import com.mochyy.mochymusic.constants.GlassBlurRadiusKey
import com.mochyy.mochymusic.constants.GlassChromaticAberrationKey
import com.mochyy.mochymusic.constants.GlassChromaticAmountEnabledKey
import com.mochyy.mochymusic.constants.GlassChromaticAmountKey
import com.mochyy.mochymusic.constants.GlassClarityEnabledKey
import com.mochyy.mochymusic.constants.GlassClarityKey
import com.mochyy.mochymusic.constants.GlassCornerRadiusEnabledKey
import com.mochyy.mochymusic.constants.GlassCornerRadiusKey
import com.mochyy.mochymusic.constants.GlassDepth3DKey
import com.mochyy.mochymusic.constants.GlassEnabledKey
import com.mochyy.mochymusic.constants.GlassIntensityEnabledKey
import com.mochyy.mochymusic.constants.GlassIntensityKey
import com.mochyy.mochymusic.constants.GlassMiniPlayerKey
import com.mochyy.mochymusic.constants.GlassNavBarKey
import com.mochyy.mochymusic.constants.GlassPerformanceKey
import com.mochyy.mochymusic.constants.GlassQualityEnabledKey
import com.mochyy.mochymusic.constants.GlassQualityKey
import com.mochyy.mochymusic.constants.GlassRainbowEnabledKey
import com.mochyy.mochymusic.constants.GlassRainbowKey
import com.mochyy.mochymusic.constants.GlassRefractionAmountEnabledKey
import com.mochyy.mochymusic.constants.GlassRefractionAmountKey
import com.mochyy.mochymusic.constants.GlassRefractionHeightEnabledKey
import com.mochyy.mochymusic.constants.GlassRefractionHeightKey
import com.mochyy.mochymusic.constants.GlassRefractionWidthEnabledKey
import com.mochyy.mochymusic.constants.GlassRefractionWidthKey
import com.mochyy.mochymusic.constants.GlassRimEnabledKey
import com.mochyy.mochymusic.constants.GlassRimKey
import com.mochyy.mochymusic.constants.GlassSaturationEnabledKey
import com.mochyy.mochymusic.constants.GlassSaturationKey
import com.mochyy.mochymusic.constants.GlassShadowDepthEnabledKey
import com.mochyy.mochymusic.constants.GlassShadowDepthKey
import com.mochyy.mochymusic.constants.GlassSlidersKey
import com.mochyy.mochymusic.constants.GlassTintOpacityEnabledKey
import com.mochyy.mochymusic.constants.GlassTintOpacityKey
import com.mochyy.mochymusic.constants.GlassTogglesKey
import com.mochyy.mochymusic.constants.GlassVibrancyKey
import com.mochyy.mochymusic.utils.PreferencesCache
import com.mochyy.mochymusic.utils.dataStore
import com.mochyy.mochymusic.utils.rememberEnumPreference
import com.mochyy.mochymusic.utils.rememberPreference

enum class GlassIntensity { SUBTLE, STANDARD, VIVID }

/** One tuning value: its key, the switch that lets it count, Neiro's default and its range. */
class GlassValue(
    val key: Preferences.Key<Float>,
    val enabledKey: Preferences.Key<Boolean>,
    val default: Float,
    val range: ClosedFloatingPointRange<Float>,
)

object GlassValues {
    val RefractionHeight = GlassValue(GlassRefractionHeightKey, GlassRefractionHeightEnabledKey, 0.30f, 0f..1f)
    val RefractionAmount = GlassValue(GlassRefractionAmountKey, GlassRefractionAmountEnabledKey, 0.75f, 0f..1f)
    val RefractionWidth = GlassValue(GlassRefractionWidthKey, GlassRefractionWidthEnabledKey, GlassUpstream.REFRACTION_WIDTH_DEFAULT, 0f..1f)
    val BlurRadius = GlassValue(GlassBlurRadiusKey, GlassBlurRadiusEnabledKey, 0.65f, 0f..1f)
    val TintOpacity = GlassValue(GlassTintOpacityKey, GlassTintOpacityEnabledKey, 1.40f, 0f..2f)
    val ShadowDepth = GlassValue(GlassShadowDepthKey, GlassShadowDepthEnabledKey, 0.45f, 0f..1f)
    val CornerRadius = GlassValue(GlassCornerRadiusKey, GlassCornerRadiusEnabledKey, GlassUpstream.CORNER_RADIUS_DEFAULT, 0f..1f)
    val ChromaticAmount = GlassValue(GlassChromaticAmountKey, GlassChromaticAmountEnabledKey, GlassUpstream.CHROMATIC_AMOUNT_DEFAULT, 0f..1f)
    val Clarity = GlassValue(GlassClarityKey, GlassClarityEnabledKey, GlassUpstream.CLARITY_DEFAULT, 0f..1f)
    val Saturation = GlassValue(GlassSaturationKey, GlassSaturationEnabledKey, GlassUpstream.SATURATION_DEFAULT, 0f..2f)
    val Rainbow = GlassValue(GlassRainbowKey, GlassRainbowEnabledKey, GlassUpstream.RAINBOW_DEFAULT, 0f..1f)
    val Rim = GlassValue(GlassRimKey, GlassRimEnabledKey, GlassUpstream.RIM_DEFAULT, 0f..1f)
    val Quality = GlassValue(GlassQualityKey, GlassQualityEnabledKey, GlassUpstream.QUALITY_DEFAULT, 0.2f..1f)
}

@Immutable
data class GlassConfig(
    val enabled: Boolean = false,
    val acrylic: Boolean = false,
    val navBar: Boolean = false,
    val miniPlayer: Boolean = false,
    val sliders: Boolean = false,
    val toggles: Boolean = false,
    val performance: Boolean = false,
    val reduceBlur: Boolean = false,
    val reduceMotion: Boolean = false,
    val tuning: GlassTuning = GlassTuning(),
) {
    fun surface(on: Boolean): Boolean = on && (enabled || acrylic) && isGlassSupported()

    val anySurface: Boolean get() = surface(navBar) || surface(miniPlayer) || surface(sliders) || surface(toggles)
}

val LocalGlass = staticCompositionLocalOf { GlassConfig() }

/** The two materials exclude each other, so both are written in one edit. */
fun setGlassMaterial(context: Context, liquid: Boolean? = null, acrylic: Boolean? = null) {
    PreferencesCache.edit(context.applicationContext.dataStore) {
        if (liquid != null) {
            it[GlassEnabledKey] = liquid
            if (liquid) it[AcrylicBlurKey] = false
        }
        if (acrylic != null) {
            it[AcrylicBlurKey] = acrylic
            if (acrylic) it[GlassEnabledKey] = false
        }
    }
}

/** a tuning value while its slider is held, so the glass follows the finger before the value is saved on release */
object GlassLiveValues {
    val dragging = androidx.compose.runtime.mutableStateMapOf<Preferences.Key<Float>, Float>()
}

@Composable
private fun tuningValue(value: GlassValue): Float {
    // a slider always counts now; its old per-value switch key is kept so saved settings still read
    val v by rememberPreference(value.key, value.default)
    val live = GlassLiveValues.dragging[value.key]
    return (live ?: v).coerceIn(value.range)
}

@Composable
fun rememberGlassConfig(): GlassConfig {
    val enabled by rememberPreference(GlassEnabledKey, false)
    val acrylic by rememberPreference(AcrylicBlurKey, false)
    val navBar by rememberPreference(GlassNavBarKey, false)
    val miniPlayer by rememberPreference(GlassMiniPlayerKey, false)
    val sliders by rememberPreference(GlassSlidersKey, false)
    val toggles by rememberPreference(GlassTogglesKey, false)
    val performance by rememberPreference(GlassPerformanceKey, false)
    val reduceBlur by rememberPreference(DisableBlurKey, false)
    val speed by rememberPreference(AnimationSpeedKey, 1f)
    val depth3D by rememberPreference(GlassDepth3DKey, true)
    val chromatic by rememberPreference(GlassChromaticAberrationKey, true)
    val vibrancy by rememberPreference(GlassVibrancyKey, true)
    val adaptive by rememberPreference(GlassAdaptiveLuminanceKey, true)
    val intensityOn by rememberPreference(GlassIntensityEnabledKey, false)
    val intensity by rememberEnumPreference(GlassIntensityKey, GlassIntensity.STANDARD)
    val tuning = GlassTuning(
        intensity = if (intensityOn) intensity else GlassIntensity.STANDARD,
        refractionHeightFraction = tuningValue(GlassValues.RefractionHeight),
        refractionAmountFraction = tuningValue(GlassValues.RefractionAmount),
        blurFraction = tuningValue(GlassValues.BlurRadius),
        tintFraction = tuningValue(GlassValues.TintOpacity),
        shadowFraction = tuningValue(GlassValues.ShadowDepth),
        depth3D = depth3D,
        chromaticAberration = chromatic,
        backdropVibrancy = vibrancy,
        adaptiveLuminance = adaptive,
        cornerRadius = tuningValue(GlassValues.CornerRadius),
        chromaticAmount = tuningValue(GlassValues.ChromaticAmount),
        clarity = tuningValue(GlassValues.Clarity),
        saturation = tuningValue(GlassValues.Saturation),
        refractionWidth = tuningValue(GlassValues.RefractionWidth),
        rainbow = tuningValue(GlassValues.Rainbow),
        rim = tuningValue(GlassValues.Rim),
        quality = tuningValue(GlassValues.Quality),
    )
    return remember(enabled, acrylic, navBar, miniPlayer, sliders, toggles, performance, reduceBlur, speed, tuning) {
        GlassConfig(enabled, acrylic, navBar, miniPlayer, sliders, toggles, performance, reduceBlur, speed == 0f, tuning)
    }
}
