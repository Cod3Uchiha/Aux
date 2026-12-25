/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.android.ui.theme

import android.app.UiModeManager
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.colorResource
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.WindowCompat
import com.metrolist.android.extensions.findActivity
import com.metrolist.android.utils.isAndroidTv
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.LocalIsTv
import com.metrolist.shared.ui.components.FocusOutlineProvider
import com.metrolist.shared.ui.haptics.MetrolistHapticsProvider
import com.metrolist.shared.ui.theme.DefaultThemeColor
import com.metrolist.shared.ui.theme.LocalPlayerDarkThemeColorScheme
import com.metrolist.shared.ui.theme.MetrolistShapes
import com.metrolist.shared.ui.theme.ThemeColorExtractor
import com.metrolist.shared.ui.theme.animateColorScheme
import com.metrolist.shared.ui.theme.orIfIllegible
import com.metrolist.shared.ui.theme.pureBlack
import com.metrolist.shared.ui.theme.rememberDynamicColorScheme
import com.metrolist.shared.ui.theme.shouldUseSystemDynamicColors
import com.metrolist.shared.ui.theme.themeColorScheme
import timber.log.Timber

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MetrolistTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    pureBlack: Boolean = false,
    themeColor: Color = DefaultThemeColor,
    themeColorFromArtwork: Boolean = false,
    dynamicColor: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    SystemBarIconContrast(darkTheme)
    val isTv = remember(context) { context.isAndroidTv() }

    val baseColorScheme = rememberAppColorScheme(darkTheme, themeColor, themeColorFromArtwork, dynamicColor).auxPalette(darkTheme)
    val playerDarkColorScheme =
        if (darkTheme) baseColorScheme else rememberAppColorScheme(true, themeColor, themeColorFromArtwork, dynamicColor).auxPalette(true)

    val colorScheme =
        remember(baseColorScheme, pureBlack, darkTheme) {
            if (darkTheme && pureBlack) {
                baseColorScheme.pureBlack()
            } else {
                baseColorScheme
            }
        }

    val motionScheme = remember { MotionScheme.expressive() }
    val animatedColorScheme = animateColorScheme(colorScheme, motionScheme)
    val background = colorScheme.surface.toArgb()
    DisposableEffect(context, background) {
        context.findActivity()?.window?.setBackgroundDrawable(background.toDrawable())
        onDispose { }
    }

    CompositionLocalProvider(LocalPlayerDarkThemeColorScheme provides playerDarkColorScheme) {
        MaterialExpressiveTheme(
            colorScheme = animatedColorScheme,
            typography = getAppTypography(),
            shapes = MetrolistShapes,
            motionScheme = motionScheme,
        ) {
            CompositionLocalProvider(LocalIsTv provides isTv) {
                MetrolistHapticsProvider {
                    FocusOutlineProvider(enabled = isTv, content = content)
                }
            }
        }
    }
}


/**
 * Aux uses a restrained black, charcoal and champagne-gold palette.
 * Keep artwork colours inside the expanded player, not across the whole app UI.
 */
private fun ColorScheme.auxPalette(dark: Boolean): ColorScheme {
    val gold = Color(0xFFD6B66F)
    val darkGold = Color(0xFFB99A55)
    return copy(
        primary = if (dark) gold else Color(0xFF80652E),
        onPrimary = if (dark) Color(0xFF17130A) else Color.White,
        primaryContainer = if (dark) Color(0xFF292315) else Color(0xFFF2E8CE),
        onPrimaryContainer = if (dark) Color(0xFFF3E6C5) else Color(0xFF30240B),
        secondary = if (dark) gold else darkGold,
        onSecondary = if (dark) Color(0xFF17130A) else Color.White,
        secondaryContainer = if (dark) Color(0xFF211D14) else Color(0xFFF3EBD9),
        onSecondaryContainer = if (dark) Color(0xFFE9D9B2) else Color(0xFF30240B),
        tertiary = if (dark) Color(0xFFC7B68C) else Color(0xFF75613A),
        background = if (dark) Color.Black else Color(0xFFFAF9F6),
        surface = if (dark) Color.Black else Color(0xFFFAF9F6),
        surfaceDim = if (dark) Color.Black else Color(0xFFF0EEE8),
        surfaceContainerLowest = if (dark) Color.Black else Color.White,
        surfaceContainerLow = if (dark) Color(0xFF090909) else Color(0xFFF6F4EF),
        surfaceContainer = if (dark) Color(0xFF101010) else Color(0xFFF1EFE9),
        surfaceContainerHigh = if (dark) Color(0xFF171717) else Color(0xFFECEAE4),
        surfaceContainerHighest = if (dark) Color(0xFF202020) else Color(0xFFE6E4DE),
        outline = if (dark) Color(0xFF49443A) else Color(0xFF8B8578),
        outlineVariant = if (dark) Color(0xFF29251D) else Color(0xFFD9D5CB),
    )
}

@Composable
private fun rememberAppColorScheme(
    darkTheme: Boolean,
    themeColor: Color,
    themeColorFromArtwork: Boolean,
    dynamicColor: Boolean,
): ColorScheme {
    val context = LocalContext.current
    val contrast = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) rememberSystemContrast(context) else 0f
    if (!dynamicColor || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        return rememberDynamicColorScheme(themeColor, darkTheme, themeColorFromArtwork, contrast)
    }
    val paletteStyle = Settings.shared.themePaletteStyle
    val configuration = LocalConfiguration.current
    val wallpaperSeed = colorResource(android.R.color.system_accent1_500)
    return remember(context, configuration, darkTheme, contrast, paletteStyle, wallpaperSeed) {
        val generated = { themeColorScheme(wallpaperSeed, darkTheme, paletteStyle, contrast.toDouble()) }
        if (shouldUseSystemDynamicColors(paletteStyle, wallpaperSeed)) {
            systemDynamicColorScheme(context, darkTheme).orIfIllegible(darkTheme) {
                Timber.w("System dynamic colors are illegible on %s; generating from the wallpaper seed", Build.MANUFACTURER)
                generated()
            }
        } else {
            generated()
        }
    }
}

/** Kept out of [MetrolistTheme], because opening the player or an artist changes these values and would recompose the whole app. */
@Composable
private fun SystemBarIconContrast(darkTheme: Boolean) {
    val context = LocalContext.current
    val view = LocalView.current
    val lightStatusBars = SystemBarAppearance.playerLightStatusBars ?: (!darkTheme && SystemBarAppearance.imageOwners == 0)
    SideEffect {
        context.findActivity()?.window?.let { window ->
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = lightStatusBars
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
@Composable
private fun rememberSystemContrast(context: Context): Float {
    val modeManager = remember(context) { context.getSystemService(UiModeManager::class.java) }
    var contrast by remember(modeManager) { mutableFloatStateOf(modeManager.contrast) }
    DisposableEffect(modeManager) {
        val listener = UiModeManager.ContrastChangeListener { contrast = it }
        modeManager.addContrastChangeListener(context.mainExecutor, listener)
        contrast = modeManager.contrast
        onDispose { modeManager.removeContrastChangeListener(listener) }
    }
    return contrast
}

fun Bitmap.extractThemeColor(): Color = ThemeColorExtractor().extractSeedColor(this)

internal object SystemBarAppearance {
    var imageOwners by mutableIntStateOf(0)
    var playerLightStatusBars by mutableStateOf<Boolean?>(null)
}
