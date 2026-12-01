/*
 * The glass rendering itself is the vendored AndroidGlass backdrop
 * module (github.com/guozhiqiang123/AndroidGlass, Kyant's fork —
 * Apache-2.0; see backdrop/build.gradle.kts) whose com.kyant.backdrop
 * package owns backdrop recording and material rendering. This file is
 * the integration glue, adapted from EchoMusicApp/Echo-Music's
 * GlassEffectConfig / Modifier.glassChrome (GPL-3.0), cut down from Echo's
 * full per-component/vibrancy-slider config to the single on/off switch
 * BitChord exposes in Settings. It is used by the floating nav bar and,
 * while enabled, the app-wide floating top controls.
 */

package com.mochyy.mochymusic.ui.component.liquid

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.emptyBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import androidx.compose.ui.unit.dp

val LocalAppBackdrop = staticCompositionLocalOf<Backdrop> { emptyBackdrop() }

internal val LocalGlassExport = compositionLocalOf<LayerBackdrop?> { null }

fun isGlassSupported(sdkInt: Int = Build.VERSION.SDK_INT): Boolean = sdkInt >= Build.VERSION_CODES.S

private const val VIBRANCY = 1f
private val BLUR_RADIUS_DP = GlassDefaults.TabsBlur.value
private val LENS_HEIGHT = GlassDefaults.TabsRefractionHeight.value / LENS_MAX_DP
private val LENS_AMOUNT = GlassDefaults.TabsRefractionAmount.value / LENS_MAX_DP
private const val LENS_MAX_DP = 48f
private const val SURFACE_OPACITY = GlassDefaults.TabsContainerAlpha

data class GlassTuning(
    val intensity: GlassIntensity = GlassIntensity.STANDARD,
    val refractionHeightFraction: Float = GlassSettingsDefaults.DEFAULT_LIQUID_GLASS_REFRACTION_HEIGHT,
    val refractionAmountFraction: Float = GlassSettingsDefaults.DEFAULT_LIQUID_GLASS_REFRACTION_AMOUNT,
    val blurFraction: Float = GlassSettingsDefaults.DEFAULT_LIQUID_GLASS_BLUR_RADIUS,
    val tintFraction: Float = GlassSettingsDefaults.DEFAULT_LIQUID_GLASS_TINT_OPACITY,
    val shadowFraction: Float = GlassSettingsDefaults.DEFAULT_LIQUID_GLASS_SHADOW_DEPTH,
    val depth3D: Boolean = true,
    val chromaticAberration: Boolean = true,
    val backdropVibrancy: Boolean = true,
    val adaptiveLuminance: Boolean = true,
    val cornerRadius: Float = GlassUpstream.CORNER_RADIUS_DEFAULT,
    val chromaticAmount: Float = GlassUpstream.CHROMATIC_AMOUNT_DEFAULT,
    val clarity: Float = GlassUpstream.CLARITY_DEFAULT,
    val saturation: Float = GlassUpstream.SATURATION_DEFAULT,
    val refractionWidth: Float = GlassUpstream.REFRACTION_WIDTH_DEFAULT,
    val rainbow: Float = GlassUpstream.RAINBOW_DEFAULT,
    val rim: Float = GlassUpstream.RIM_DEFAULT,
    val quality: Float = GlassUpstream.QUALITY_DEFAULT,
) {
    private val presetRefraction: Float =
        when (intensity) {
            GlassIntensity.SUBTLE -> 0.55f
            GlassIntensity.STANDARD -> 1f
            GlassIntensity.VIVID -> 1.45f
        }

    private val presetBlur: Float =
        when (intensity) {
            GlassIntensity.SUBTLE -> 0.70f
            GlassIntensity.STANDARD -> 1f
            GlassIntensity.VIVID -> 1.30f
        }

    val refractionHeightFactor: Float =
        (refractionHeightFraction / GlassSettingsDefaults.DEFAULT_LIQUID_GLASS_REFRACTION_HEIGHT) * presetRefraction

    val refractionAmountFactor: Float =
        (refractionAmountFraction / GlassSettingsDefaults.DEFAULT_LIQUID_GLASS_REFRACTION_AMOUNT) * presetRefraction

    val blurFactor: Float = (blurFraction / GlassSettingsDefaults.DEFAULT_LIQUID_GLASS_BLUR_RADIUS) * presetBlur

    val tintFactor: Float = tintFraction / GlassSettingsDefaults.DEFAULT_LIQUID_GLASS_TINT_OPACITY

    val shadowFactor: Float = shadowFraction / GlassSettingsDefaults.DEFAULT_LIQUID_GLASS_SHADOW_DEPTH

    val vibrancyFactor: Float = if (backdropVibrancy) 1f else 0f

    val adaptiveLuminanceFactor: Float = if (adaptiveLuminance) 1f else 0.44f

    val cornerFactor: Float = GlassUpstream.cornerFactor(cornerRadius)
    val clarityBlurFactor: Float = GlassUpstream.clarityBlurFactor(clarity)
    val clarityTintFactor: Float = GlassUpstream.clarityTintFactor(clarity)
    val qualityFactor: Float = GlassUpstream.clarityResolutionFactor(clarity) * quality
    val refractionWidthFactor: Float = GlassUpstream.refractionWidthFactor(refractionWidth)
    val dispersionStrength: Float = GlassUpstream.dispersionStrength(chromaticAmount, rainbow)
}

@Composable
internal fun rememberGlassTuning(): GlassTuning {
    val intensity = LocalGlass.current.tuning.intensity
    val refractionHeight = LocalGlass.current.tuning.refractionHeightFraction
    val refractionAmount = LocalGlass.current.tuning.refractionAmountFraction
    val blurRadius = LocalGlass.current.tuning.blurFraction
    val tintOpacity = LocalGlass.current.tuning.tintFraction
    val shadowDepth = LocalGlass.current.tuning.shadowFraction
    val depth3D = LocalGlass.current.tuning.depth3D
    val chromaticAberration = LocalGlass.current.tuning.chromaticAberration
    val backdropVibrancy = LocalGlass.current.tuning.backdropVibrancy
    val adaptiveLuminance = LocalGlass.current.tuning.adaptiveLuminance
    val cornerRadius = LocalGlass.current.tuning.cornerRadius
    val chromaticAmount = LocalGlass.current.tuning.chromaticAmount
    val clarity = LocalGlass.current.tuning.clarity
    val saturation = LocalGlass.current.tuning.saturation
    val refractionWidth = LocalGlass.current.tuning.refractionWidth
    val rainbow = LocalGlass.current.tuning.rainbow
    val rim = LocalGlass.current.tuning.rim
    val quality = LocalGlass.current.tuning.quality
    return remember(
        intensity,
        refractionHeight,
        refractionAmount,
        blurRadius,
        tintOpacity,
        shadowDepth,
        depth3D,
        chromaticAberration,
        backdropVibrancy,
        adaptiveLuminance,
        cornerRadius,
        chromaticAmount,
        clarity,
        saturation,
        refractionWidth,
        rainbow,
        rim,
        quality,
    ) {
        GlassTuning(
            intensity = intensity,
            refractionHeightFraction = refractionHeight,
            refractionAmountFraction = refractionAmount,
            blurFraction = blurRadius,
            tintFraction = tintOpacity,
            shadowFraction = shadowDepth,
            depth3D = depth3D,
            chromaticAberration = chromaticAberration,
            backdropVibrancy = backdropVibrancy,
            adaptiveLuminance = adaptiveLuminance,
            cornerRadius = cornerRadius,
            chromaticAmount = chromaticAmount,
            clarity = clarity,
            saturation = saturation,
            refractionWidth = refractionWidth,
            rainbow = rainbow,
            rim = rim,
            quality = quality,
        )
    }
}

private const val GLASS_RESOLUTION_SCALE = 0.33f

private const val FROST_BLUR_RADIUS_DP = 16f
private const val FROST_RESOLUTION_SCALE = 0.25f

internal val GLASS_EDGE_WIDTH = 0.5.dp
private const val FROSTED_TINT_ALPHA = 0.11f
internal val GLASS_EDGE_COLOR = Color.White.copy(alpha = 0.10f)

@Composable
fun glassContentColor(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) Color.Black else Color.White

@Composable
fun glassIndicatorColor(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) {
        Color.White.copy(alpha = 0.5f)
    } else {
        Color.White.copy(alpha = DARK_INDICATOR_OPACITY)
    }

private const val DARK_INDICATOR_OPACITY = 0.14f

private fun Modifier.glassRim(shape: Shape): Modifier = drawBackdrop(
    backdrop = emptyBackdrop(),
    shape = { shape },
    effects = {},
    highlight = { Highlight.Default },
    shadow = null,
)

@Composable
fun Modifier.lightweightGlass(
    shape: CornerBasedShape,
    fallbackColor: Color,
): Modifier {
    val liquid = LocalGlass.current
    val useGlass = (liquid.enabled || liquid.acrylic) && isGlassSupported()
    val glassTint = if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) {
        Color(0xFFFAFAFA)
    } else {
        Color(0xFF121212)
    }

    return clip(shape)
        .background(
            color = if (useGlass) glassTint.copy(alpha = 0.72f) else fallbackColor,
            shape = shape,
        )
        .then(if (useGlass && !liquid.acrylic) glassRim(shape) else Modifier)
        // the white hairline read as a bright border under acrylic, where it has no
        // blur to sit on: only the liquid material keeps it
        .then(if (useGlass && !liquid.acrylic) Modifier.border(GLASS_EDGE_WIDTH, GLASS_EDGE_COLOR, shape) else Modifier)
}

@Composable
fun Modifier.glassChromeRim(shape: CornerBasedShape): Modifier {
    val liquid = LocalGlass.current
    if (!liquid.enabled && !liquid.acrylic) return this
    if (!isGlassSupported()) return this
    // under acrylic the white rim highlight is what drew the bright border around
    // the mini player and the navigation bar; the acrylic material stays plain
    if (liquid.acrylic) return this
    return remember(shape) { glassRim(shape) }
}

@Composable
fun Modifier.glassChrome(
    shape: CornerBasedShape,

    surfaceTint: Color? = null,
): Modifier {
    if (!isGlassSupported()) return this
    val reduceDynamicBlur = LocalGlass.current.reduceBlur
    if (reduceDynamicBlur) {
        return background(MaterialTheme.colorScheme.surface, shape)
            .border(GLASS_EDGE_WIDTH, GLASS_EDGE_COLOR, shape)
    }
    val glassPerformance = LocalGlass.current.performance
    val tuning = rememberGlassTuning()
    val backdrop = LocalAppBackdrop.current
    val exportedBackdrop = LocalGlassExport.current
    val density = LocalDensity.current
    val resolutionScale = ((if (glassPerformance) FROST_RESOLUTION_SCALE else GLASS_RESOLUTION_SCALE) * tuning.qualityFactor).coerceIn(0.1f, 1f)
    val acrylic = LocalGlass.current.acrylic
    val blurRadiusDp = if (acrylic) {
        ACRYLIC_BLUR_DP * tuning.blurFactor
    } else {
        (if (glassPerformance) FROST_BLUR_RADIUS_DP else BLUR_RADIUS_DP) * tuning.blurFactor * tuning.clarityBlurFactor
    }
    val blurPx = with(density) { blurRadiusDp.dp.toPx() } * resolutionScale
    val themeTint = if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) {
        Color(0xFFFAFAFA)
    } else {
        Color(0xFF121212)
    }
    val surfaceTintColor = surfaceTint
        ?: themeTint.copy(alpha = (SURFACE_OPACITY * tuning.tintFactor * tuning.clarityTintFactor * tuning.adaptiveLuminanceFactor).coerceIn(0f, 1f))
    val acrylicTint = MaterialTheme.colorScheme.surface.copy(alpha = (ACRYLIC_TINT_ALPHA * tuning.tintFactor).coerceIn(0.3f, 0.95f))
    val glassShape = remember(shape, tuning.cornerFactor) { scaledCorners(shape, tuning.cornerFactor) }
    // the surface's luminance decides the lens and veil weights; read here in the
    // composable, the draw lambdas below are not composable scopes
    val dark = MaterialTheme.colorScheme.surface.luminance() <= 0.5f
    // the rim highlight under acrylic is the bright border around the mini player
    // and the navigation bar; acrylic keeps its own quiet tint instead
    val highlightSpec = if (acrylic) null else {
        remember(tuning.rim) { Highlight.Default.copy(alpha = tuning.rim.coerceIn(0f, 1f)) }
    }

    return drawBackdrop(
        backdrop = backdrop,
        shape = { glassShape },
        effects = {
            if (tuning.vibrancyFactor > 0f || tuning.saturation != 1f) {
                colorControls(saturation = (1f + 0.5f * VIBRANCY * tuning.vibrancyFactor) * tuning.saturation)
            }
            blur(blurPx)
        },
        highlight = highlightSpec?.let { spec -> { spec } },
        shadow = { Shadow.Default.copy(radius = Shadow.Default.radius * tuning.shadowFactor) },
        onDrawSurface = {
            if (acrylic) {
                drawRect(color = surfaceTintColor, size = size)
                drawRect(color = acrylicTint, size = size)
                drawRect(brush = acrylicGrainBrush(), size = size, alpha = ACRYLIC_NOISE)
            } else {
                drawRect(color = Color.White.copy(alpha = (FROSTED_TINT_ALPHA * tuning.tintFactor * tuning.clarityTintFactor).coerceIn(0.04f, 0.3f)), size = size)
            }
        },
        exportedBackdrop = exportedBackdrop,
        samplingScale = { _, _ -> resolutionScale },
    ).then(if (acrylic) Modifier else Modifier.border(GLASS_EDGE_WIDTH, GLASS_EDGE_COLOR, glassShape))
}

fun Modifier.glassGlowOverlay(
    strength: Float,
    shape: Shape,
): Modifier = drawWithContent {
    if (strength <= 0.01f) {
        drawContent()
        return@drawWithContent
    }
    drawContent()
    val outline = shape.createOutline(size, layoutDirection, this)
    val strokePx = GlowEdgeStrokeWidth.toPx()
    val halfStroke = strokePx / 2f
    val insetSize = Size(size.width - strokePx, size.height - strokePx)
    val insetOutline = shape.createOutline(insetSize, layoutDirection, this)

    translate(halfStroke, halfStroke) {
        drawOutline(
            outline = insetOutline,
            brush = Brush.verticalGradient(
                0f to GlowRimStart,
                1f to GlowRimEnd,
            ),
            alpha = strength,
            style = Stroke(strokePx),
        )
    }

    drawOutline(
        outline = outline,
        brush = Brush.verticalGradient(
            0f to GlowSheenTop,
            0.45f to GlowSheenMid,
            1f to GlowSheenEnd,
        ),
        alpha = strength,
        style = Fill,
    )

    drawOutline(
        outline = outline,
        brush = Brush.verticalGradient(
            0.72f to Color.Transparent,
            1f to GlowBottomEnd,
        ),
        alpha = strength * 0.7f,
        style = Fill,
    )
}

private val GlowEdgeStrokeWidth = 0.75.dp

private val GlowRimStart = Color.White.copy(alpha = 0.27f)
private val GlowRimEnd = Color.White.copy(alpha = 0.02f)
private val GlowSheenTop = Color.White.copy(alpha = 0.10f)
private val GlowSheenMid = Color.Transparent
private val GlowSheenEnd = Color.White.copy(alpha = 0.05f)
private val GlowBottomEnd = Color.White.copy(alpha = 0.14f)

@Composable
fun Modifier.glassChromeSurface(shape: CornerBasedShape): Modifier = glassChrome(shape).glassChromeRim(shape)

internal object GlassSettingsDefaults {
    const val DEFAULT_LIQUID_GLASS_REFRACTION_HEIGHT = 0.30f
    const val DEFAULT_LIQUID_GLASS_REFRACTION_AMOUNT = 0.75f
    const val DEFAULT_LIQUID_GLASS_BLUR_RADIUS = 0.65f
    const val DEFAULT_LIQUID_GLASS_TINT_OPACITY = 1.40f
    const val DEFAULT_LIQUID_GLASS_SHADOW_DEPTH = 0.45f
}

internal const val ACRYLIC_BLUR_DP = 32f
internal const val ACRYLIC_NOISE = 0.12f
internal const val ACRYLIC_TINT_ALPHA = 0.72f
