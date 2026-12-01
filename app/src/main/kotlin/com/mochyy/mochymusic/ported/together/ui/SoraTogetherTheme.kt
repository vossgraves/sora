package com.mochyy.mochymusic.ported.together.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.ui.screens.muzo.MuzoColors
import com.mochyy.mochymusic.ui.screens.muzo.MuzoMaxWidth
import com.mochyy.mochymusic.ui.screens.muzo.MuzoRoundIconButton

private val SoraTogetherColors = darkColorScheme(
    primary = MuzoColors.Text,
    onPrimary = MuzoColors.OnPrimary,
    primaryContainer = MuzoColors.Raised,
    onPrimaryContainer = MuzoColors.Text,
    secondary = MuzoColors.Muted,
    onSecondary = MuzoColors.OnPrimary,
    secondaryContainer = MuzoColors.Raised,
    onSecondaryContainer = MuzoColors.Text,
    tertiary = MuzoColors.Muted,
    tertiaryContainer = MuzoColors.Raised,
    onTertiaryContainer = MuzoColors.Text,
    background = MuzoColors.Surface,
    onBackground = MuzoColors.Text,
    surface = MuzoColors.Surface,
    onSurface = MuzoColors.Text,
    surfaceVariant = MuzoColors.Field,
    onSurfaceVariant = MuzoColors.Muted,
    surfaceContainerLowest = MuzoColors.Surface,
    surfaceContainerLow = MuzoColors.Field,
    surfaceContainer = MuzoColors.Field,
    surfaceContainerHigh = MuzoColors.Raised,
    surfaceContainerHighest = MuzoColors.Raised,
    outline = MuzoColors.Track,
    outlineVariant = MuzoColors.Divider,
    error = MuzoColors.Danger,
    onError = MuzoColors.OnPrimary,
    errorContainer = MuzoColors.Raised,
    onErrorContainer = MuzoColors.Danger,
    scrim = MuzoColors.Scrim,
)

private val SoraTogetherShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun SoraTogetherTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = SoraTogetherColors, shapes = SoraTogetherShapes, typography = MaterialTheme.typography) {
        Box(Modifier.fillMaxSize().background(MuzoColors.Surface), contentAlignment = Alignment.TopCenter) {
            Box(Modifier.widthIn(max = MuzoMaxWidth).fillMaxSize()) { content() }
        }
    }
}

@Composable
internal fun SoraTogetherHeader(
    title: String,
    subtitle: String?,
    onBack: (() -> Unit)?,
    actions: @Composable () -> Unit = {},
) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (onBack != null) MuzoRoundIconButton(R.drawable.arrow_back_ios, stringResource(R.string.back_content_desc), onBack)
            Spacer(Modifier.weight(1f))
            actions()
        }
        Spacer(Modifier.height(16.dp))
        Text(title, color = MuzoColors.Text, fontSize = 34.sp, fontWeight = FontWeight.Bold, lineHeight = 38.sp)
        if (subtitle != null) {
            Spacer(Modifier.height(6.dp))
            Text(subtitle, color = MuzoColors.Muted, fontSize = 15.sp)
        }
    }
}
