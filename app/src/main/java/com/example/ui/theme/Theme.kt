package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val GyanviShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun GyanviDressesTheme(
    themePreset: String = "ROYAL_MAROON",
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val (primaryLight, secondaryLight, containerLight) = when (themePreset) {
        "EMERALD_SILK" -> Triple(EmeraldPrimary, EmeraldSecondary, EmeraldContainer)
        "MIDNIGHT_NAVY" -> Triple(NavyPrimary, NavySecondary, Color(0xFFD6E3FF))
        "ROSE_TERRACOTTA" -> Triple(TerracottaPrimary, TerracottaSecondary, Color(0xFFFFDAD2))
        else -> Triple(RoyalMaroon, ChampagneGold, RoyalMaroonContainer)
    }

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = RoseGoldPrimary,
            onPrimary = RoyalMaroonDark,
            primaryContainer = RoyalMaroon,
            onPrimaryContainer = RoyalMaroonContainer,
            secondary = ChampagneGoldLight,
            onSecondary = OnChampagneGold,
            tertiary = EmeraldContainer,
            background = DarkBurgundyBg,
            onBackground = WarmParchmentText,
            surface = DarkSurfaceCard,
            onSurface = WarmParchmentText,
            surfaceVariant = DarkSurfaceVariant,
            onSurfaceVariant = Color(0xFFD9C7C2),
            outline = Color(0xFF5D464B)
        )
    } else {
        lightColorScheme(
            primary = primaryLight,
            onPrimary = Color.White,
            primaryContainer = containerLight,
            onPrimaryContainer = OnRoyalMaroonContainer,
            secondary = secondaryLight,
            onSecondary = Color.White,
            secondaryContainer = ChampagneGoldLight,
            onSecondaryContainer = OnChampagneGold,
            tertiary = EmeraldAccent,
            onTertiary = Color.White,
            tertiaryContainer = EmeraldContainer,
            background = WarmIvory,
            onBackground = DeepEspresso,
            surface = SoftCream,
            onSurface = DeepEspresso,
            surfaceVariant = SilkSand,
            onSurfaceVariant = MutedPlum,
            outline = HairlineBorder
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = GyanviTypography,
        shapes = GyanviShapes,
        content = content
    )
}
