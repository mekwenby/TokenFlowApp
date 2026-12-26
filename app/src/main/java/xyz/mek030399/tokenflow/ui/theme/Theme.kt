package xyz.mek030399.tokenflow.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

enum class AppTheme(val storageValue: String) {
    DAWN_WHITE("dawn_white"),
    JADE_MIST("jade_mist"),
    PEACH_BLOOM("peach_bloom"),
    VIOLET_DUSK("violet_dusk"),
    OCEAN_BLUE("ocean_blue"),
    AMOLED_BLACK("amoled_black");

    val previewColors: List<Color>
        get() = palette.previewColors

    fun previewColors(darkTheme: Boolean): List<Color> =
        if (forcesDarkTheme || darkTheme) palette.darkPreviewColors else palette.previewColors

    val forcesDarkTheme: Boolean
        get() = palette.forceDarkTheme

    fun colorScheme(darkTheme: Boolean): ColorScheme =
        if (forcesDarkTheme || darkTheme) palette.dark else palette.light

    companion object {
        fun fromStorageValue(value: String?): AppTheme =
            entries.firstOrNull { it.storageValue == value } ?: DAWN_WHITE
    }
}

data class ThemePalette(
    val light: ColorScheme,
    val dark: ColorScheme,
    val previewColors: List<Color> = light.swatches(),
    val forceDarkTheme: Boolean = false,
) {
    internal val darkPreviewColors = dark.swatches()
}

private fun ColorScheme.swatches() = listOf(primary, primaryContainer, background)

val LocalTokenFlowDarkTheme = staticCompositionLocalOf { false }

internal fun resolveDarkTheme(theme: AppTheme, systemDark: Boolean): Boolean =
    theme.forcesDarkTheme || systemDark

internal fun colorSchemeFor(theme: AppTheme, dark: Boolean): ColorScheme =
    theme.colorScheme(dark)

private data class FixedRoleColors(
    val primary: Color,
    val primaryDim: Color,
    val onPrimary: Color,
    val onPrimaryVariant: Color,
    val secondary: Color,
    val secondaryDim: Color,
    val onSecondary: Color,
    val onSecondaryVariant: Color,
    val tertiary: Color,
    val tertiaryDim: Color,
    val onTertiary: Color,
    val onTertiaryVariant: Color,
)

private val DawnWhiteFixed = FixedRoleColors(
    primary = Color(0xFFD9F1E9),
    primaryDim = Color(0xFF89D8C6),
    onPrimary = Color(0xFF00201B),
    onPrimaryVariant = Color(0xFF1D5047),
    secondary = Color(0xFFD7E7E1),
    secondaryDim = Color(0xFFBBCBC5),
    onSecondary = Color(0xFF101F1B),
    onSecondaryVariant = Color(0xFF3C4F49),
    tertiary = Color(0xFFD0E6F0),
    tertiaryDim = Color(0xFFB4CAD4),
    onTertiary = Color(0xFF071E26),
    onTertiaryVariant = Color(0xFF354B54),
)

private val JadeMistFixed = FixedRoleColors(
    primary = Color(0xFFD1F5E6),
    primaryDim = Color(0xFF72E2BC),
    onPrimary = Color(0xFF00201B),
    onPrimaryVariant = Color(0xFF005047),
    secondary = Color(0xFFBAEDDA),
    secondaryDim = Color(0xFF9ED1BD),
    onSecondary = Color(0xFF002019),
    onSecondaryVariant = Color(0xFF214E43),
    tertiary = Color(0xFFBCE9FA),
    tertiaryDim = Color(0xFF88CEEA),
    onTertiary = Color(0xFF001F29),
    onTertiaryVariant = Color(0xFF004D62),
)

private val PeachBloomFixed = FixedRoleColors(
    primary = Color(0xFFFFE2EA),
    primaryDim = Color(0xFFFFADCA),
    onPrimary = Color(0xFF3D001F),
    onPrimaryVariant = Color(0xFF7E294D),
    secondary = Color(0xFFFFD9E1),
    secondaryDim = Color(0xFFE5BDC7),
    onSecondary = Color(0xFF2C151C),
    onSecondaryVariant = Color(0xFF5B3F47),
    tertiary = Color(0xFFFFDCC1),
    tertiaryDim = Color(0xFFEEBD91),
    onTertiary = Color(0xFF2E1500),
    onTertiaryVariant = Color(0xFF63401F),
)

private val VioletDuskFixed = FixedRoleColors(
    primary = Color(0xFFEDE4FF),
    primaryDim = Color(0xFFCEB5FF),
    onPrimary = Color(0xFF270C57),
    onPrimaryVariant = Color(0xFF533783),
    secondary = Color(0xFFEBDDF7),
    secondaryDim = Color(0xFFCFC1DA),
    onSecondary = Color(0xFF21182A),
    onSecondaryVariant = Color(0xFF4D4357),
    tertiary = Color(0xFFFFD9E2),
    tertiaryDim = Color(0xFFF1B7C6),
    onTertiary = Color(0xFF32101D),
    onTertiaryVariant = Color(0xFF653B48),
)

private val OceanBlueFixed = FixedRoleColors(
    primary = Color(0xFFDDEBFF),
    primaryDim = Color(0xFFA5C8FF),
    onPrimary = Color(0xFF001B3D),
    onPrimaryVariant = Color(0xFF16477F),
    secondary = Color(0xFFDAE2F9),
    secondaryDim = Color(0xFFBEC6DC),
    onSecondary = Color(0xFF131C2B),
    onSecondaryVariant = Color(0xFF3E4759),
    tertiary = Color(0xFFFAD8FC),
    tertiaryDim = Color(0xFFDDBCE0),
    onTertiary = Color(0xFF29132D),
    onTertiaryVariant = Color(0xFF573E5B),
)

private val AmoledBlackFixed = FixedRoleColors(
    primary = Color(0xFFA5F2DF),
    primaryDim = Color(0xFF86D8C6),
    onPrimary = Color(0xFF00201A),
    onPrimaryVariant = Color(0xFF123F37),
    secondary = Color(0xFFD1E8E0),
    secondaryDim = Color(0xFFB5CCC5),
    onSecondary = Color(0xFF0B1F1A),
    onSecondaryVariant = Color(0xFF283F39),
    tertiary = Color(0xFFC4E7FC),
    tertiaryDim = Color(0xFFA8CBE0),
    onTertiary = Color(0xFF001F2A),
    onTertiaryVariant = Color(0xFF244555),
)

private val DawnWhiteLight = appLightColorScheme(
    fixedColors = DawnWhiteFixed,
    primary = Color(0xFF14675C),
    primaryContainer = Color(0xFFD9F1E9),
    onPrimaryContainer = Color(0xFF123A33),
    secondary = Color(0xFF536761),
    secondaryContainer = Color(0xFFDDE9E5),
    onSecondaryContainer = Color(0xFF283B36),
    tertiary = Color(0xFF46636F),
    tertiaryContainer = Color(0xFFD7E8EF),
    onTertiaryContainer = Color(0xFF203942),
    background = Color(0xFFF7F9F8),
    onBackground = Color(0xFF192522),
    surfaceVariant = Color(0xFFE1EAE6),
    onSurfaceVariant = Color(0xFF50605B),
    surfaceDim = Color(0xFFD9DDDB),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3F6F5),
    surfaceContainer = Color(0xFFEDF2F0),
    surfaceContainerHigh = Color(0xFFE7EEEB),
    surfaceContainerHighest = Color(0xFFE1EAE6),
    outline = Color(0xFF71847D),
    outlineVariant = Color(0xFFCFDCD6),
    inversePrimary = Color(0xFF89D8C6),
)

private val DawnWhiteDark = appDarkColorScheme(
    fixedColors = DawnWhiteFixed,
    primary = Color(0xFF89D8C6),
    onPrimary = Color(0xFF05372F),
    primaryContainer = Color(0xFF21473D),
    onPrimaryContainer = Color(0xFFB8E9DD),
    secondary = Color(0xFFBBCBC5),
    onSecondary = Color(0xFF263832),
    secondaryContainer = Color(0xFF3C4F49),
    onSecondaryContainer = Color(0xFFD7E7E1),
    tertiary = Color(0xFFB4CAD4),
    onTertiary = Color(0xFF1E343D),
    tertiaryContainer = Color(0xFF354B54),
    onTertiaryContainer = Color(0xFFD0E6F0),
    background = Color(0xFF101615),
    onBackground = Color(0xFFE3EDE9),
    surface = Color(0xFF101615),
    surfaceVariant = Color(0xFF33403C),
    onSurfaceVariant = Color(0xFFB8CAC3),
    surfaceBright = Color(0xFF33403C),
    surfaceDim = Color(0xFF101615),
    surfaceContainerLowest = Color(0xFF19221F),
    surfaceContainerLow = Color(0xFF161E1C),
    surfaceContainer = Color(0xFF1E2926),
    surfaceContainerHigh = Color(0xFF283531),
    surfaceContainerHighest = Color(0xFF33403C),
    outline = Color(0xFF8DA39B),
    outlineVariant = Color(0xFF394B44),
    inversePrimary = Color(0xFF14675C),
)

private val JadeMistLight = appLightColorScheme(
    fixedColors = JadeMistFixed,
    primary = Color(0xFF00765B),
    primaryContainer = Color(0xFFD1F5E6),
    onPrimaryContainer = Color(0xFF003A32),
    secondary = Color(0xFF496B63),
    secondaryContainer = Color(0xFFD9F1E8),
    onSecondaryContainer = Color(0xFF173D36),
    tertiary = Color(0xFF176B87),
    tertiaryContainer = Color(0xFFD4EEFA),
    onTertiaryContainer = Color(0xFF003544),
    background = Color(0xFFF2FAF6),
    onBackground = Color(0xFF112820),
    surfaceVariant = Color(0xFFDBECE4),
    onSurfaceVariant = Color(0xFF425F54),
    surfaceDim = Color(0xFFD8DDD9),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEEF8F3),
    surfaceContainer = Color(0xFFE8F4EE),
    surfaceContainerHigh = Color(0xFFE1F0E9),
    surfaceContainerHighest = Color(0xFFDBECE4),
    outline = Color(0xFF678478),
    outlineVariant = Color(0xFFC7DDD2),
    inversePrimary = Color(0xFF72E2BC),
)

private val JadeMistDark = appDarkColorScheme(
    fixedColors = JadeMistFixed,
    primary = Color(0xFF72E2BC),
    onPrimary = Color(0xFF00382F),
    primaryContainer = Color(0xFF0D4A3A),
    onPrimaryContainer = Color(0xFFA2EFDE),
    secondary = Color(0xFF9ED1BD),
    onSecondary = Color(0xFF06372D),
    secondaryContainer = Color(0xFF214E43),
    onSecondaryContainer = Color(0xFFBAEDDA),
    tertiary = Color(0xFF88CEEA),
    onTertiary = Color(0xFF003544),
    tertiaryContainer = Color(0xFF004D62),
    onTertiaryContainer = Color(0xFFBCE9FA),
    background = Color(0xFF0B1914),
    onBackground = Color(0xFFDEF4E9),
    surface = Color(0xFF0B1914),
    surfaceVariant = Color(0xFF2B4439),
    onSurfaceVariant = Color(0xFFB0CCBD),
    surfaceBright = Color(0xFF2B4439),
    surfaceDim = Color(0xFF0B1914),
    surfaceContainerLowest = Color(0xFF13251D),
    surfaceContainerLow = Color(0xFF102019),
    surfaceContainer = Color(0xFF182D24),
    surfaceContainerHigh = Color(0xFF20392F),
    surfaceContainerHighest = Color(0xFF2B4439),
    outline = Color(0xFF86A896),
    outlineVariant = Color(0xFF355044),
    inversePrimary = Color(0xFF00765B),
)

private val PeachBloomLight = appLightColorScheme(
    fixedColors = PeachBloomFixed,
    primary = Color(0xFFA23F68),
    primaryContainer = Color(0xFFFFE2EA),
    onPrimaryContainer = Color(0xFF3D001F),
    secondary = Color(0xFF75565F),
    secondaryContainer = Color(0xFFFFD9E1),
    onSecondaryContainer = Color(0xFF2C151C),
    tertiary = Color(0xFF7D5635),
    tertiaryContainer = Color(0xFFFFDCC1),
    onTertiaryContainer = Color(0xFF2E1500),
    background = Color(0xFFFFF7F9),
    onBackground = Color(0xFF2D1C23),
    surfaceVariant = Color(0xFFF5DFE7),
    onSurfaceVariant = Color(0xFF69525D),
    surfaceDim = Color(0xFFE5D6D9),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFF1F5),
    surfaceContainer = Color(0xFFFBEAF0),
    surfaceContainerHigh = Color(0xFFF8E5EC),
    surfaceContainerHighest = Color(0xFFF5DFE7),
    outline = Color(0xFF90727D),
    outlineVariant = Color(0xFFE8D1DB),
    inversePrimary = Color(0xFFFFADCA),
)

private val PeachBloomDark = appDarkColorScheme(
    fixedColors = PeachBloomFixed,
    primary = Color(0xFFFFADCA),
    onPrimary = Color(0xFF5F1137),
    primaryContainer = Color(0xFF602640),
    onPrimaryContainer = Color(0xFFFFD9E3),
    secondary = Color(0xFFE5BDC7),
    onSecondary = Color(0xFF432930),
    secondaryContainer = Color(0xFF5B3F47),
    onSecondaryContainer = Color(0xFFFFD9E1),
    tertiary = Color(0xFFEEBD91),
    onTertiary = Color(0xFF48290E),
    tertiaryContainer = Color(0xFF63401F),
    onTertiaryContainer = Color(0xFFFFDCC1),
    background = Color(0xFF1D1319),
    onBackground = Color(0xFFF8E6ED),
    surface = Color(0xFF1D1319),
    surfaceVariant = Color(0xFF473641),
    onSurfaceVariant = Color(0xFFD8BBC8),
    surfaceBright = Color(0xFF473641),
    surfaceDim = Color(0xFF1D1319),
    surfaceContainerLowest = Color(0xFF291D24),
    surfaceContainerLow = Color(0xFF24181F),
    surfaceContainer = Color(0xFF30222B),
    surfaceContainerHigh = Color(0xFF3A2A34),
    surfaceContainerHighest = Color(0xFF473641),
    outline = Color(0xFFB195A1),
    outlineVariant = Color(0xFF55414A),
    inversePrimary = Color(0xFFA23F68),
)

private val VioletDuskLight = appLightColorScheme(
    fixedColors = VioletDuskFixed,
    primary = Color(0xFF7051AD),
    primaryContainer = Color(0xFFEDE4FF),
    onPrimaryContainer = Color(0xFF270C57),
    secondary = Color(0xFF655A70),
    secondaryContainer = Color(0xFFEBDDF7),
    onSecondaryContainer = Color(0xFF21182A),
    tertiary = Color(0xFF80515F),
    tertiaryContainer = Color(0xFFFFD9E2),
    onTertiaryContainer = Color(0xFF32101D),
    background = Color(0xFFFAF8FF),
    onBackground = Color(0xFF241F31),
    surfaceVariant = Color(0xFFE6E1F2),
    onSurfaceVariant = Color(0xFF5B546C),
    surfaceDim = Color(0xFFDDD8DF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF6F3FD),
    surfaceContainer = Color(0xFFF1EDF9),
    surfaceContainerHigh = Color(0xFFECE7F6),
    surfaceContainerHighest = Color(0xFFE6E1F2),
    outline = Color(0xFF81788E),
    outlineVariant = Color(0xFFDAD3E9),
    inversePrimary = Color(0xFFCEB5FF),
)

private val VioletDuskDark = appDarkColorScheme(
    fixedColors = VioletDuskFixed,
    primary = Color(0xFFCEB5FF),
    onPrimary = Color(0xFF3B246C),
    primaryContainer = Color(0xFF48366D),
    onPrimaryContainer = Color(0xFFEBDDFF),
    secondary = Color(0xFFCFC1DA),
    onSecondary = Color(0xFF362D40),
    secondaryContainer = Color(0xFF4D4357),
    onSecondaryContainer = Color(0xFFEBDDF7),
    tertiary = Color(0xFFF1B7C6),
    onTertiary = Color(0xFF4A2532),
    tertiaryContainer = Color(0xFF653B48),
    onTertiaryContainer = Color(0xFFFFD9E2),
    background = Color(0xFF16131E),
    onBackground = Color(0xFFEFE8FB),
    surface = Color(0xFF16131E),
    surfaceVariant = Color(0xFF3D394C),
    onSurfaceVariant = Color(0xFFCCC0DE),
    surfaceBright = Color(0xFF3D394C),
    surfaceDim = Color(0xFF16131E),
    surfaceContainerLowest = Color(0xFF211E2D),
    surfaceContainerLow = Color(0xFF1D1927),
    surfaceContainer = Color(0xFF282435),
    surfaceContainerHigh = Color(0xFF322E41),
    surfaceContainerHighest = Color(0xFF3D394C),
    outline = Color(0xFFA096B6),
    outlineVariant = Color(0xFF4A435F),
    inversePrimary = Color(0xFF7051AD),
)

private val OceanBlueLight = appLightColorScheme(
    fixedColors = OceanBlueFixed,
    primary = Color(0xFF285FAD),
    primaryContainer = Color(0xFFDDEBFF),
    onPrimaryContainer = Color(0xFF001B3D),
    secondary = Color(0xFF565F71),
    secondaryContainer = Color(0xFFDAE2F9),
    onSecondaryContainer = Color(0xFF131C2B),
    tertiary = Color(0xFF705573),
    tertiaryContainer = Color(0xFFFAD8FC),
    onTertiaryContainer = Color(0xFF29132D),
    background = Color(0xFFF5F8FE),
    onBackground = Color(0xFF172437),
    surfaceVariant = Color(0xFFDDE6F5),
    onSurfaceVariant = Color(0xFF4E5C71),
    surfaceDim = Color(0xFFD8DAE0),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF0F5FD),
    surfaceContainer = Color(0xFFEAF0FA),
    surfaceContainerHigh = Color(0xFFE4ECF8),
    surfaceContainerHighest = Color(0xFFDDE6F5),
    outline = Color(0xFF707E97),
    outlineVariant = Color(0xFFCBD9EB),
    inversePrimary = Color(0xFFA5C8FF),
)

private val OceanBlueDark = appDarkColorScheme(
    fixedColors = OceanBlueFixed,
    primary = Color(0xFFA5C8FF),
    onPrimary = Color(0xFF003064),
    primaryContainer = Color(0xFF1D3F6A),
    onPrimaryContainer = Color(0xFFD6E3FF),
    secondary = Color(0xFFBEC6DC),
    onSecondary = Color(0xFF283141),
    secondaryContainer = Color(0xFF3E4759),
    onSecondaryContainer = Color(0xFFDAE2F9),
    tertiary = Color(0xFFDDBCE0),
    onTertiary = Color(0xFF3F2843),
    tertiaryContainer = Color(0xFF573E5B),
    onTertiaryContainer = Color(0xFFFAD8FC),
    background = Color(0xFF0F1622),
    onBackground = Color(0xFFE2ECFD),
    surface = Color(0xFF0F1622),
    surfaceVariant = Color(0xFF324057),
    onSurfaceVariant = Color(0xFFB6C6DF),
    surfaceBright = Color(0xFF324057),
    surfaceDim = Color(0xFF0F1622),
    surfaceContainerLowest = Color(0xFF182232),
    surfaceContainerLow = Color(0xFF141D2B),
    surfaceContainer = Color(0xFF1D293B),
    surfaceContainerHigh = Color(0xFF273449),
    surfaceContainerHighest = Color(0xFF324057),
    outline = Color(0xFF8CA2C1),
    outlineVariant = Color(0xFF3C4E65),
    inversePrimary = Color(0xFF285FAD),
)

private val AmoledBlackDark = appDarkColorScheme(
    fixedColors = AmoledBlackFixed,
    primary = Color(0xFF86D8C6),
    onPrimary = Color(0xFF00382F),
    primaryContainer = Color(0xFF123F37),
    onPrimaryContainer = Color(0xFFA5F2DF),
    secondary = Color(0xFFB5CCC5),
    onSecondary = Color(0xFF203832),
    secondaryContainer = Color(0xFF283F39),
    onSecondaryContainer = Color(0xFFD1E8E0),
    tertiary = Color(0xFFA8CBE0),
    onTertiary = Color(0xFF0C3445),
    tertiaryContainer = Color(0xFF244555),
    onTertiaryContainer = Color(0xFFC4E7FC),
    background = Color(0xFF000000),
    onBackground = Color(0xFFE6E6E6),
    surface = Color(0xFF000000),
    surfaceVariant = Color(0xFF181818),
    onSurfaceVariant = Color(0xFFC7C7C7),
    surfaceBright = Color(0xFF181818),
    surfaceDim = Color(0xFF000000),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF080808),
    surfaceContainer = Color(0xFF080808),
    surfaceContainerHigh = Color(0xFF101010),
    surfaceContainerHighest = Color(0xFF181818),
    outline = Color(0xFF8E918F),
    outlineVariant = Color(0xFF3C403E),
    inversePrimary = Color(0xFF14675C),
)

private val themePalettes = mapOf(
    AppTheme.DAWN_WHITE to ThemePalette(
        light = DawnWhiteLight,
        dark = DawnWhiteDark,
    ),
    AppTheme.JADE_MIST to ThemePalette(
        light = JadeMistLight,
        dark = JadeMistDark,
    ),
    AppTheme.PEACH_BLOOM to ThemePalette(
        light = PeachBloomLight,
        dark = PeachBloomDark,
    ),
    AppTheme.VIOLET_DUSK to ThemePalette(
        light = VioletDuskLight,
        dark = VioletDuskDark,
    ),
    AppTheme.OCEAN_BLUE to ThemePalette(
        light = OceanBlueLight,
        dark = OceanBlueDark,
    ),
    AppTheme.AMOLED_BLACK to ThemePalette(
        light = AmoledBlackDark,
        dark = AmoledBlackDark,
        forceDarkTheme = true,
    ),
)

private val AppTheme.palette: ThemePalette
    get() = themePalettes.getValue(this)

private fun appLightColorScheme(
    fixedColors: FixedRoleColors,
    primary: Color,
    primaryContainer: Color,
    onPrimaryContainer: Color,
    secondary: Color,
    secondaryContainer: Color,
    onSecondaryContainer: Color,
    tertiary: Color,
    tertiaryContainer: Color,
    onTertiaryContainer: Color,
    background: Color,
    onBackground: Color,
    surfaceVariant: Color,
    onSurfaceVariant: Color,
    surfaceDim: Color,
    surfaceContainerLowest: Color,
    surfaceContainerLow: Color,
    surfaceContainer: Color,
    surfaceContainerHigh: Color,
    surfaceContainerHighest: Color,
    outline: Color,
    outlineVariant: Color,
    inversePrimary: Color,
): ColorScheme = lightColorScheme(
    primary = primary,
    onPrimary = Color.White,
    primaryContainer = primaryContainer,
    onPrimaryContainer = onPrimaryContainer,
    inversePrimary = inversePrimary,
    secondary = secondary,
    onSecondary = Color.White,
    secondaryContainer = secondaryContainer,
    onSecondaryContainer = onSecondaryContainer,
    tertiary = tertiary,
    onTertiary = Color.White,
    tertiaryContainer = tertiaryContainer,
    onTertiaryContainer = onTertiaryContainer,
    background = background,
    onBackground = onBackground,
    surface = background,
    onSurface = onBackground,
    surfaceVariant = surfaceVariant,
    onSurfaceVariant = onSurfaceVariant,
    surfaceTint = primary,
    inverseSurface = onBackground,
    inverseOnSurface = background,
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = outline,
    outlineVariant = outlineVariant,
    scrim = Color.Black,
    surfaceBright = surfaceContainerLowest,
    surfaceDim = surfaceDim,
    surfaceContainer = surfaceContainer,
    surfaceContainerHigh = surfaceContainerHigh,
    surfaceContainerHighest = surfaceContainerHighest,
    surfaceContainerLow = surfaceContainerLow,
    surfaceContainerLowest = surfaceContainerLowest,
    primaryFixed = fixedColors.primary,
    primaryFixedDim = fixedColors.primaryDim,
    onPrimaryFixed = fixedColors.onPrimary,
    onPrimaryFixedVariant = fixedColors.onPrimaryVariant,
    secondaryFixed = fixedColors.secondary,
    secondaryFixedDim = fixedColors.secondaryDim,
    onSecondaryFixed = fixedColors.onSecondary,
    onSecondaryFixedVariant = fixedColors.onSecondaryVariant,
    tertiaryFixed = fixedColors.tertiary,
    tertiaryFixedDim = fixedColors.tertiaryDim,
    onTertiaryFixed = fixedColors.onTertiary,
    onTertiaryFixedVariant = fixedColors.onTertiaryVariant,
)

private fun appDarkColorScheme(
    fixedColors: FixedRoleColors,
    primary: Color,
    onPrimary: Color,
    primaryContainer: Color,
    onPrimaryContainer: Color,
    secondary: Color,
    onSecondary: Color,
    secondaryContainer: Color,
    onSecondaryContainer: Color,
    tertiary: Color,
    onTertiary: Color,
    tertiaryContainer: Color,
    onTertiaryContainer: Color,
    background: Color,
    onBackground: Color,
    surface: Color,
    surfaceVariant: Color,
    onSurfaceVariant: Color,
    surfaceBright: Color,
    surfaceDim: Color,
    surfaceContainerLowest: Color,
    surfaceContainerLow: Color,
    surfaceContainer: Color,
    surfaceContainerHigh: Color,
    surfaceContainerHighest: Color,
    outline: Color,
    outlineVariant: Color,
    inversePrimary: Color,
): ColorScheme = darkColorScheme(
    primary = primary,
    onPrimary = onPrimary,
    primaryContainer = primaryContainer,
    onPrimaryContainer = onPrimaryContainer,
    inversePrimary = inversePrimary,
    secondary = secondary,
    onSecondary = onSecondary,
    secondaryContainer = secondaryContainer,
    onSecondaryContainer = onSecondaryContainer,
    tertiary = tertiary,
    onTertiary = onTertiary,
    tertiaryContainer = tertiaryContainer,
    onTertiaryContainer = onTertiaryContainer,
    background = background,
    onBackground = onBackground,
    surface = surface,
    onSurface = onBackground,
    surfaceVariant = surfaceVariant,
    onSurfaceVariant = onSurfaceVariant,
    surfaceTint = primary,
    inverseSurface = onBackground,
    inverseOnSurface = background,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = outline,
    outlineVariant = outlineVariant,
    scrim = Color.Black,
    surfaceBright = surfaceBright,
    surfaceDim = surfaceDim,
    surfaceContainer = surfaceContainer,
    surfaceContainerHigh = surfaceContainerHigh,
    surfaceContainerHighest = surfaceContainerHighest,
    surfaceContainerLow = surfaceContainerLow,
    surfaceContainerLowest = surfaceContainerLowest,
    primaryFixed = fixedColors.primary,
    primaryFixedDim = fixedColors.primaryDim,
    onPrimaryFixed = fixedColors.onPrimary,
    onPrimaryFixedVariant = fixedColors.onPrimaryVariant,
    secondaryFixed = fixedColors.secondary,
    secondaryFixedDim = fixedColors.secondaryDim,
    onSecondaryFixed = fixedColors.onSecondary,
    onSecondaryFixedVariant = fixedColors.onSecondaryVariant,
    tertiaryFixed = fixedColors.tertiary,
    tertiaryFixedDim = fixedColors.tertiaryDim,
    onTertiaryFixed = fixedColors.onTertiary,
    onTertiaryFixedVariant = fixedColors.onTertiaryVariant,
)

private val TokenFlowShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private val TokenFlowTypography = with(Typography()) {
    // Keep platform font fallback and scalable line metrics for mixed CJK and Latin copy.
    val pageTitle = titleLarge.copy(
        fontSize = 22.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.sp,
    )
    copy(
        headlineSmall = pageTitle,
        titleLarge = pageTitle,
        titleMedium = titleMedium.copy(fontSize = 17.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
        titleSmall = titleSmall.copy(fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
        bodyLarge = bodyLarge.copy(fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.sp),
        bodyMedium = bodyMedium.copy(fontSize = 14.sp, lineHeight = 21.sp, letterSpacing = 0.sp),
        bodySmall = bodySmall.copy(fontSize = 13.sp, lineHeight = 19.sp, letterSpacing = 0.sp),
        labelLarge = labelLarge.copy(fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.sp),
        labelMedium = labelMedium.copy(fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp),
        labelSmall = labelSmall.copy(fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp),
    )
}

@Composable
fun TokenFlowTheme(
    theme: AppTheme = AppTheme.DAWN_WHITE,
    darkTheme: Boolean? = null,
    content: @Composable () -> Unit,
) {
    val actualDarkTheme = resolveDarkTheme(theme, darkTheme ?: isSystemInDarkTheme())
    val colors = colorSchemeFor(theme, actualDarkTheme)
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            view.context.findActivity()?.window?.let { window ->
                window.statusBarColor = colors.background.toArgb()
                window.navigationBarColor = colors.background.toArgb()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    window.isNavigationBarContrastEnforced = false
                }
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !actualDarkTheme
                    isAppearanceLightNavigationBars = !actualDarkTheme
                }
            }
        }
    }

    CompositionLocalProvider(LocalTokenFlowDarkTheme provides actualDarkTheme) {
        MaterialTheme(
            colorScheme = colors,
            shapes = TokenFlowShapes,
            typography = TokenFlowTypography,
            content = content,
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
