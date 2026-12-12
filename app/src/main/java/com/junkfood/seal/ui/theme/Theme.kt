package com.junkfood.seal.ui.theme

import android.os.Build
import android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextDirection
import com.google.android.material.color.MaterialColors
import com.junkfood.seal.ui.common.LocalFixedColorRoles
import com.kyant.monet.LocalTonalPalettes
import com.kyant.monet.TonalPalettes

fun Color.applyOpacity(enabled: Boolean): Color {
    return if (enabled) this else this.copy(alpha = 0.62f)
}

@Composable
@ReadOnlyComposable
fun Color.harmonizeWith(other: Color) =
    Color(MaterialColors.harmonize(this.toArgb(), other.toArgb()))

@Composable
@ReadOnlyComposable
fun Color.harmonizeWithPrimary(): Color =
    this.harmonizeWith(other = MaterialTheme.colorScheme.primary)

@Composable
fun SealTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    isHighContrastModeEnabled: Boolean = false,
    content: @Composable () -> Unit,
) {
    val view = LocalView.current

    LaunchedEffect(darkTheme) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (darkTheme) {
                view.windowInsetsController?.setSystemBarsAppearance(
                    0,
                    APPEARANCE_LIGHT_STATUS_BARS,
                )
            } else {
                view.windowInsetsController?.setSystemBarsAppearance(
                    APPEARANCE_LIGHT_STATUS_BARS,
                    APPEARANCE_LIGHT_STATUS_BARS,
                )
            }
        }
    }

    val tonalPalettes = LocalTonalPalettes.current
    val colorScheme =
        remember(tonalPalettes, darkTheme, isHighContrastModeEnabled) {
            tonalPalettes.toColorScheme(isLight = !darkTheme).run {
                if (isHighContrastModeEnabled && darkTheme)
                    copy(
                        surface = Color.Black,
                        background = Color.Black,
                        surfaceContainerLowest = Color.Black,
                        surfaceContainerLow = surfaceContainerLowest,
                        surfaceContainer = surfaceContainerLow,
                        surfaceContainerHigh = surfaceContainerLow,
                        surfaceContainerHighest = surfaceContainer,
                    )
                else this
            }
        }

    val baseTextStyle = LocalTextStyle.current
    val textStyle =
        remember(baseTextStyle) {
            baseTextStyle.copy(
                lineBreak = LineBreak.Paragraph,
                textDirection = TextDirection.Content,
            )
        }

    val fixedColorRoles =
        remember(tonalPalettes) { FixedColorRoles.fromTonalPalettes(tonalPalettes) }

    CompositionLocalProvider(
        LocalFixedColorRoles provides fixedColorRoles,
        LocalTextStyle provides textStyle,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = Shapes,
            content = content,
        )
    }
}

private fun TonalPalettes.toColorScheme(isLight: Boolean): ColorScheme {
    return if (isLight) {
        lightColorScheme(
            background = neutral1(98.0),
            inverseOnSurface = neutral1(95.0),
            inversePrimary = accent1(80.0),
            inverseSurface = neutral1(20.0),
            onBackground = neutral1(10.0),
            onPrimary = accent1(100.0),
            onPrimaryContainer = accent1(10.0),
            onSecondary = accent2(100.0),
            onSecondaryContainer = accent2(10.0),
            onSurface = neutral1(10.0),
            onSurfaceVariant = neutral2(30.0),
            onTertiary = accent3(100.0),
            onTertiaryContainer = accent3(10.0),
            outline = neutral2(50.0),
            outlineVariant = neutral2(80.0),
            primary = accent1(40.0),
            primaryContainer = accent1(90.0),
            secondary = accent2(40.0),
            secondaryContainer = accent2(90.0),
            surface = neutral1(98.0),
            surfaceVariant = neutral2(90.0),
            tertiary = accent3(40.0),
            tertiaryContainer = accent3(90.0),
            surfaceBright = neutral1(98.0),
            surfaceDim = neutral1(87.0),
            surfaceContainerLowest = neutral1(100.0),
            surfaceContainerLow = neutral1(96.0),
            surfaceContainer = neutral1(94.0),
            surfaceContainerHigh = neutral1(92.0),
            surfaceContainerHighest = neutral1(90.0),
        )
    } else {
        darkColorScheme(
            background = neutral1(6.0),
            inverseOnSurface = neutral1(20.0),
            inversePrimary = accent1(40.0),
            inverseSurface = neutral1(90.0),
            onBackground = neutral1(90.0),
            onPrimary = accent1(20.0),
            onPrimaryContainer = accent1(90.0),
            onSecondary = accent2(20.0),
            onSecondaryContainer = accent2(90.0),
            onSurface = neutral1(90.0),
            onSurfaceVariant = neutral2(80.0),
            onTertiary = accent3(20.0),
            onTertiaryContainer = accent3(90.0),
            outline = neutral2(60.0),
            outlineVariant = neutral2(30.0),
            primary = accent1(80.0),
            primaryContainer = accent1(30.0),
            secondary = accent2(80.0),
            secondaryContainer = accent2(30.0),
            surface = neutral1(6.0),
            surfaceVariant = neutral2(30.0),
            tertiary = accent3(80.0),
            tertiaryContainer = accent3(30.0),
            surfaceBright = neutral1(24.0),
            surfaceDim = neutral1(6.0),
            surfaceContainerLowest = neutral1(4.0),
            surfaceContainerLow = neutral1(10.0),
            surfaceContainer = neutral1(12.0),
            surfaceContainerHigh = neutral1(17.0),
            surfaceContainerHighest = neutral1(22.0),
        )
    }
}

@Composable
@Deprecated("Use SealTheme instead", replaceWith = ReplaceWith("SealTheme(content)"))
fun PreviewThemeLight(content: @Composable () -> Unit) {
    SealTheme(darkTheme = false, content = content)
}
