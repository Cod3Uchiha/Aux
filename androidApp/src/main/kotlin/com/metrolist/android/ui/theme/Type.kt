/**
 * Aux Project
 * Licensed under GPL-3.0 | See upstream attribution and license.
 */

package com.metrolist.android.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.metrolist.shared.ui.theme.MetrolistTypography

/** Aux uses the device system typeface; font packs and user font overrides are intentionally disabled. */
@Composable
fun getAppTypography(): Typography {
    val base = MetrolistTypography()
    return remember(base) {
        Typography(
            fontFamily = FontFamily.Default,
            displayLarge = base.displayLarge.copy(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold),
            displayMedium = base.displayMedium.copy(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold),
            displaySmall = base.displaySmall.copy(fontFamily = FontFamily.Default),
            headlineLarge = base.headlineLarge.copy(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold),
            headlineMedium = base.headlineMedium.copy(fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold),
            headlineSmall = base.headlineSmall.copy(fontFamily = FontFamily.Default),
            titleLarge = base.titleLarge.copy(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium),
            titleMedium = base.titleMedium.copy(fontFamily = FontFamily.Default),
            titleSmall = base.titleSmall.copy(fontFamily = FontFamily.Default),
            bodyLarge = base.bodyLarge.copy(fontFamily = FontFamily.Default),
            bodyMedium = base.bodyMedium.copy(fontFamily = FontFamily.Default),
            bodySmall = base.bodySmall.copy(fontFamily = FontFamily.Default),
            labelLarge = base.labelLarge.copy(fontFamily = FontFamily.Default),
            labelMedium = base.labelMedium.copy(fontFamily = FontFamily.Default),
            labelSmall = base.labelSmall.copy(fontFamily = FontFamily.Default),
        )
    }
}
