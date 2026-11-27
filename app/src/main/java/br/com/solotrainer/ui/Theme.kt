package br.com.solotrainer.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

// Fixed palette: system night mode and wallpaper do not change the app's colors.
private val TrainerPalette = darkColorScheme(
    primary = Color(0xFFC49AFF),
    onPrimary = Color(0xFF240044),
    primaryContainer = Color(0xFF442064),
    onPrimaryContainer = Color(0xFFF0DEFF),
    secondary = Color(0xFFD4B7EF),
    onSecondary = Color(0xFF29183D),
    secondaryContainer = Color(0xFF30203F),
    onSecondaryContainer = Color(0xFFEFDEFA),
    tertiary = Color(0xFF70DBB1),
    onTertiary = Color(0xFF003827),
    tertiaryContainer = Color(0xFF154C3B),
    onTertiaryContainer = Color(0xFFACF4D4),
    background = Color(0xFF08070D),
    onBackground = Color(0xFFF6F1FA),
    surface = Color(0xFF100D18),
    onSurface = Color(0xFFF6F1FA),
    surfaceVariant = Color(0xFF292233),
    onSurfaceVariant = Color(0xFFC9C0D2),
    surfaceTint = Color(0xFFC49AFF),
    surfaceDim = Color(0xFF08070D),
    surfaceBright = Color(0xFF352C40),
    surfaceContainerLowest = Color(0xFF08070D),
    surfaceContainerLow = Color(0xFF15101E),
    surfaceContainer = Color(0xFF1B1427),
    surfaceContainerHigh = Color(0xFF241B32),
    surfaceContainerHighest = Color(0xFF30243E),
    outline = Color(0xFF8D7C9E),
    outlineVariant = Color(0xFF3D304D),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF570F19),
    onErrorContainer = Color(0xFFFFDAD6),
    inverseSurface = Color(0xFFE9DFF0),
    inverseOnSurface = Color(0xFF21172D),
    inversePrimary = Color(0xFF7135A5),
    scrim = Color.Black,
)

private val TrainerTypography = Typography().let { base ->
    base.copy(
        headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = base.labelLarge.copy(fontWeight = FontWeight.SemiBold),
    )
}

@Composable
fun TrainerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TrainerPalette,
        typography = TrainerTypography,
        shapes = Shapes(
            extraSmall = RoundedCornerShape(8.dp), small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(18.dp), large = RoundedCornerShape(24.dp),
            extraLarge = RoundedCornerShape(28.dp),
        ),
        content = content,
    )
}
