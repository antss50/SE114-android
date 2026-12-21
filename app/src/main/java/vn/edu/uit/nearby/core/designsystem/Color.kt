package vn.edu.uit.nearby.core.designsystem

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

object NearbyColors {
    val CanvasMint = Color(0xFFF3FBF6)
    val WarmCream = CanvasMint
    val PureWhite = Color(0xFFFFFFFF)
    val SurfaceLow = Color(0xFFEDF6F1)
    val SurfaceContainer = Color(0xFFE7F0EB)
    val SurfaceHigh = Color(0xFFE2EAE5)
    val SurfaceHighest = Color(0xFFDCE4E0)
    val CreamSage = SurfaceLow

    val LeafGreen = Color(0xFF7DB049)
    val LeafGreenPressed = Color(0xFF6B983E)
    val OlivePrimaryText = Color(0xFF3C6A04)
    val DeepPine = Color(0xFF386641)

    val WarmAmber = Color(0xFFD9822B)
    val WarmAmberBg = Color(0xFFFDF0E4)
    val AmberIconBg = Color(0xFFFEA047)
    val AmberBadgeBg = Color(0xFFFFDCC2)
    val AmberTextDark = Color(0xFF6D3A00)
    val AmberTitleDark = Color(0xFF2E1500)

    val CharcoalSlate = Color(0xFF151D1A)
    val MutedSlate = Color(0xFF43493A)
    val OutlineSlate = Color(0xFF737969)
    val SubtleBorder = Color(0xFFDCE4E0)
    val GhostGreenBorder = Color(0x267DB049)
    val TonalGreenBg = Color(0x1F7DB049)
    val ActiveNavIndicator = Color(0x2E7DB049)

    val BrickRed = Color(0xFFBA1A1A)
    val ErrorContainer = Color(0xFFFFDAD6)
    val OnErrorContainer = Color(0xFF93000A)
}

val NearbyLightColorScheme = lightColorScheme(
    primary = NearbyColors.OlivePrimaryText,
    onPrimary = NearbyColors.PureWhite,
    primaryContainer = NearbyColors.LeafGreen,
    onPrimaryContainer = Color(0xFF224000),
    secondary = NearbyColors.WarmAmber,
    onSecondary = NearbyColors.PureWhite,
    secondaryContainer = NearbyColors.AmberIconBg,
    onSecondaryContainer = NearbyColors.AmberTextDark,
    tertiary = NearbyColors.DeepPine,
    onTertiary = NearbyColors.PureWhite,
    tertiaryContainer = Color(0xFFBCEFC0),
    onTertiaryContainer = Color(0xFF11401F),
    background = NearbyColors.CanvasMint,
    onBackground = NearbyColors.CharcoalSlate,
    surface = NearbyColors.PureWhite,
    onSurface = NearbyColors.CharcoalSlate,
    surfaceVariant = NearbyColors.SurfaceHighest,
    onSurfaceVariant = NearbyColors.MutedSlate,
    outline = NearbyColors.OutlineSlate,
    outlineVariant = NearbyColors.SubtleBorder,
    error = NearbyColors.BrickRed,
    onError = NearbyColors.PureWhite,
    errorContainer = NearbyColors.ErrorContainer,
    onErrorContainer = NearbyColors.OnErrorContainer
)
