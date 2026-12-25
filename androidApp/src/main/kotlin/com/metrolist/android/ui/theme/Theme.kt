/**
 * Aux Project
 * Licensed under GPL-3.0 | See upstream attribution and license.
 */

package com.metrolist.android.ui.theme

import android.graphics.Bitmap
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.WindowCompat
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import com.metrolist.android.extensions.findActivity
import com.metrolist.android.utils.isAndroidTv
import com.metrolist.shared.ui.LocalIsTv
import com.metrolist.shared.ui.components.FocusOutlineProvider
import com.metrolist.shared.ui.haptics.MetrolistHapticsProvider
import com.metrolist.shared.ui.theme.LocalPlayerDarkThemeColorScheme
import com.metrolist.shared.ui.theme.MetrolistShapes
import com.metrolist.shared.ui.theme.ThemeColorExtractor
import com.metrolist.shared.ui.theme.getAppTypography
import com.metrolist.shared.ui.theme.pureBlack

private val AuxColors = darkColorScheme(
    primary = Color(0xFFD6B66F),
    onPrimary = Color(0xFF17130A),
    primaryContainer = Color(0xFF292315),
    onPrimaryContainer = Color(0xFFF3E6C5),
    secondary = Color(0xFFB99A55),
    onSecondary = Color(0xFF17130A),
    secondaryContainer = Color(0xFF211D14),
    onSecondaryContainer = Color(0xFFE9D9B2),
    tertiary = Color(0xFFC7B68C),
    background = Color.Black,
    onBackground = Color(0xFFF4F1E9),
    surface = Color.Black,
    onSurface = Color(0xFFF4F1E9),
    surfaceVariant = Color(0xFF171717),
    onSurfaceVariant = Color(0xFFBDB8AD),
    surfaceTint = Color(0xFFD6B66F),
    inverseSurface = Color(0xFFE8E3D8),
    inverseOnSurface = Color(0xFF202020),
    error = Color(0xFFCF6679),
    onError = Color.Black,
    outline = Color(0xFF49443A),
    outlineVariant = Color(0xFF29251D),
)

private val AuxPlayerColors = AuxColors.copy(
    surface = Color.Black,
    background = Color.Black,
    surfaceVariant = Color(0xFF101010),
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF090909),
    surfaceContainer = Color(0xFF101010),
    surfaceContainerHigh = Color(0xFF171717),
    surfaceContainerHighest = Color(0xFF202020),
)

@Suppress("UNUSED_PARAMETER")
@Composable
fun MetrolistTheme(
    darkTheme: Boolean = true,
    pureBlack: Boolean = true,
    themeColor: Color = Color(0xFFD6B66F),
    themeColorFromArtwork: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    SystemBarIconContrast()
    val isTv = remember(context) { context.isAndroidTv() }
    val colors = if (pureBlack) AuxPlayerColors else AuxColors
    val background = Color.Black.toArgb()

    DisposableEffect(context, background) {
        context.findActivity()?.window?.setBackgroundDrawable(background.toDrawable())
        onDispose { }
    }

    CompositionLocalProvider(LocalPlayerDarkThemeColorScheme provides AuxPlayerColors) {
        MaterialTheme(
            colorScheme = colors,
            typography = getAppTypography(),
            shapes = MetrolistShapes,
        ) {
            CompositionLocalProvider(LocalIsTv provides isTv) {
                MetrolistHapticsProvider {
                    FocusOutlineProvider(enabled = isTv, content = content)
                }
            }
        }
    }
}

/** Aux owns its palette; Android wallpaper, system accent and artwork never recolour the app. */
@Composable
private fun SystemBarIconContrast() {
    val context = LocalContext.current
    val view = LocalView.current
    SideEffect {
        context.findActivity()?.window?.let { window ->
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = false
            }
        }
    }
}

fun Bitmap.extractThemeColor(): Color = ThemeColorExtractor().extractSeedColor(this)

internal object SystemBarAppearance {
    var imageOwners by mutableIntStateOf(0)
    var playerLightStatusBars by mutableStateOf<Boolean?>(null)
}
