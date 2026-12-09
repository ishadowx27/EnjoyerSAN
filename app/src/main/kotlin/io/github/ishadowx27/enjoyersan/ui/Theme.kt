package io.github.ishadowx27.enjoyersan.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** The matte dark gray look shared with EnjoyerPXV, with Sankaku's orange as the accent. */
val Accent = Color(0xFFFF7A45)

private val matteDark = darkColorScheme(
    primary = Accent,
    onPrimary = Color(0xFF1E2024),
    primaryContainer = Color(0xFF4A3329),
    onPrimaryContainer = Color(0xFFFFDBCD),
    secondary = Color(0xFFB4B8BE),
    onSecondary = Color(0xFF202226),
    secondaryContainer = Color(0xFF383B40),
    onSecondaryContainer = Color(0xFFDDE0E4),
    tertiary = Color(0xFFBFC6CF),
    onTertiary = Color(0xFF1F2328),
    background = Color(0xFF1C1D1F),
    onBackground = Color(0xFFE3E3E5),
    surface = Color(0xFF1C1D1F),
    onSurface = Color(0xFFE3E3E5),
    surfaceVariant = Color(0xFF35373A),
    onSurfaceVariant = Color(0xFFC4C6CA),
    surfaceTint = Color(0xFF9EA2A8),
    outline = Color(0xFF8D9095),
    outlineVariant = Color(0xFF45474B),
    surfaceDim = Color(0xFF161719),
    surfaceBright = Color(0xFF3A3B3E),
    surfaceContainerLowest = Color(0xFF121314),
    surfaceContainerLow = Color(0xFF202123),
    surfaceContainer = Color(0xFF242527),
    surfaceContainerHigh = Color(0xFF2E2F32),
    surfaceContainerHighest = Color(0xFF393A3D),
    inverseSurface = Color(0xFFE3E3E5),
    inverseOnSurface = Color(0xFF2E2F31),
    inversePrimary = Color(0xFF8A4B30),
)

object RatingColors {
    val Safe = Color(0xFF2E9E4F)
    val Questionable = Color(0xFFFFC400)
    val Explicit = Color(0xFFFF1744)
    val Animated = Color(0xFF1E88E5)

    fun of(rating: String) = when (rating) {
        "e" -> Explicit
        "q" -> Questionable
        else -> Safe
    }
}

@Composable
fun EnjoyerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = matteDark,
        // Softer, rounder corners on buttons, cards and dialogs.
        shapes = Shapes(
            extraSmall = RoundedCornerShape(8.dp),
            small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(16.dp),
            large = RoundedCornerShape(24.dp),
            extraLarge = RoundedCornerShape(28.dp),
        ),
        content = content,
    )
}

/**
 * Tag colors after Sankaku's own (artist red, copyright purple, character green, general orange…),
 * brightened a little to read well on the dark background. Order is the site's sidebar order.
 */
object TagColors {
    val order = listOf(3, 2, 4, 1, 8, 0, 5, 9)

    fun of(type: Int): Color = when (type) {
        1 -> Color(0xFFFF5A5A) // artist
        2 -> Color(0xFFFF6E8A) // studio
        3 -> Color(0xFFD46BD4) // copyright
        4 -> Color(0xFF4CC94C) // character
        5 -> Color(0xFFB39DDB) // genre
        8 -> Color(0xFF64B5F6) // medium
        9 -> Color(0xFFB0B0B0) // meta
        else -> Color(0xFFFF8A3D) // general
    }

    fun rank(type: Int): Int = order.indexOf(type).let { if (it < 0) 99 else it }
}
