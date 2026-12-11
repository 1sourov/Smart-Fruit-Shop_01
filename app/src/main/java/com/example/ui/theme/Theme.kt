package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val UserYellowWhiteColorScheme = lightColorScheme(
    primary = FruitYellow,
    onPrimary = FruitInk,
    primaryContainer = FruitYellowSoft,
    onPrimaryContainer = FruitInk,
    secondary = FruitInk,
    onSecondary = FruitWhite,
    secondaryContainer = FruitSurfaceVariant,
    onSecondaryContainer = FruitInk,
    tertiary = FruitGreen,
    onTertiary = FruitWhite,
    tertiaryContainer = FruitGreenSoft,
    onTertiaryContainer = FruitGreen,
    background = FruitBackground,
    onBackground = FruitInk,
    surface = FruitWhite,
    onSurface = FruitInk,
    surfaceVariant = FruitSurfaceVariant,
    onSurfaceVariant = FruitMutedInk,
    outline = FruitBorder,
    outlineVariant = FruitBorder,
    error = FruitRed,
    onError = FruitWhite,
    errorContainer = FruitRedSoft,
    onErrorContainer = FruitRed
)

private val AdminBlackWhiteColorScheme = lightColorScheme(
    primary = AdminBlack,
    onPrimary = AdminWhite,
    primaryContainer = AdminSurfaceVariant,
    onPrimaryContainer = AdminBlack,
    secondary = AdminCharcoal,
    onSecondary = AdminWhite,
    secondaryContainer = AdminSurfaceVariant,
    onSecondaryContainer = AdminInk,
    tertiary = AdminInk,
    onTertiary = AdminWhite,
    background = AdminBackground,
    onBackground = AdminInk,
    surface = AdminWhite,
    onSurface = AdminInk,
    surfaceVariant = AdminSurfaceVariant,
    onSurfaceVariant = AdminMutedInk,
    outline = AdminBorder,
    outlineVariant = AdminBorder,
    error = FruitRed,
    onError = AdminWhite,
    errorContainer = FruitRedSoft,
    onErrorContainer = FruitRed
)

val SmartFruitShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SmartFruitShopTheme(
    isAdminMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (isAdminMode) AdminBlackWhiteColorScheme else UserYellowWhiteColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = SmartFruitTypography,
        shapes = SmartFruitShapes,
        content = content
    )
}
