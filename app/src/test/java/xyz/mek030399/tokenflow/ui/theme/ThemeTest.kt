package xyz.mek030399.tokenflow.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeTest {
    @Test
    fun storageValuesRoundTripAndUnknownValuesFallBackToDawnWhite() {
        AppTheme.entries.forEach { theme ->
            assertEquals(theme, AppTheme.fromStorageValue(theme.storageValue))
            assertEquals(3, theme.previewColors.size)
        }

        assertEquals(AppTheme.DAWN_WHITE, AppTheme.fromStorageValue(null))
        assertEquals(AppTheme.DAWN_WHITE, AppTheme.fromStorageValue(""))
        assertEquals(AppTheme.DAWN_WHITE, AppTheme.fromStorageValue("legacy_theme"))
    }

    @Test
    fun firstFiveThemesFollowSystemAndAmoledAlwaysResolvesDark() {
        AppTheme.entries.filterNot { it == AppTheme.AMOLED_BLACK }.forEach { theme ->
            assertFalse(resolveDarkTheme(theme, systemDark = false))
            assertTrue(resolveDarkTheme(theme, systemDark = true))
        }

        assertTrue(resolveDarkTheme(AppTheme.AMOLED_BLACK, systemDark = false))
        assertTrue(resolveDarkTheme(AppTheme.AMOLED_BLACK, systemDark = true))
    }

    @Test
    fun colorSchemesUseSpecifiedLightAndDarkAnchors() {
        val anchors = mapOf(
            AppTheme.DAWN_WHITE to Anchors(
                lightBackground = Color(0xFFF7F9F8),
                lightPrimary = Color(0xFF14675C),
                darkBackground = Color(0xFF101615),
                darkPrimary = Color(0xFF89D8C6),
            ),
            AppTheme.JADE_MIST to Anchors(
                lightBackground = Color(0xFFF2FAF6),
                lightPrimary = Color(0xFF00765B),
                darkBackground = Color(0xFF0B1914),
                darkPrimary = Color(0xFF72E2BC),
            ),
            AppTheme.PEACH_BLOOM to Anchors(
                lightBackground = Color(0xFFFFF7F9),
                lightPrimary = Color(0xFFA23F68),
                darkBackground = Color(0xFF1D1319),
                darkPrimary = Color(0xFFFFADCA),
            ),
            AppTheme.VIOLET_DUSK to Anchors(
                lightBackground = Color(0xFFFAF8FF),
                lightPrimary = Color(0xFF7051AD),
                darkBackground = Color(0xFF16131E),
                darkPrimary = Color(0xFFCEB5FF),
            ),
            AppTheme.OCEAN_BLUE to Anchors(
                lightBackground = Color(0xFFF5F8FE),
                lightPrimary = Color(0xFF285FAD),
                darkBackground = Color(0xFF0F1622),
                darkPrimary = Color(0xFFA5C8FF),
            ),
        )

        anchors.forEach { (theme, expected) ->
            val light = colorSchemeFor(theme, dark = false)
            val dark = colorSchemeFor(theme, dark = true)
            assertEquals(expected.lightBackground, light.background)
            assertEquals(expected.lightPrimary, light.primary)
            assertEquals(expected.darkBackground, dark.background)
            assertEquals(expected.darkPrimary, dark.primary)
        }
    }

    @Test
    fun dawnCardsFieldsAndSelectionUseDistinctSurfaces() {
        val light = AppTheme.DAWN_WHITE.colorScheme(darkTheme = false)
        val dark = AppTheme.DAWN_WHITE.colorScheme(darkTheme = true)
        assertEquals(Color.White, light.surfaceContainerLowest)
        assertEquals(Color(0xFF19221F), dark.surfaceContainerLowest)
        assertEquals(Color(0xFFEDF2F0), light.surfaceContainer)
        assertEquals(Color(0xFF1E2926), dark.surfaceContainer)
        assertEquals(Color(0xFFD9F1E9), light.primaryContainer)
        assertEquals(Color(0xFF21473D), dark.primaryContainer)
    }

    @Test
    fun previewSwatchesTrackTheActualSchemeIncludingForcedBlack() {
        AppTheme.entries.forEach { theme ->
            assertEquals(theme.previewColors, theme.previewColors(darkTheme = false))
            for (dark in listOf(false, true)) {
                val scheme = theme.colorScheme(dark)
                assertEquals(
                    listOf(scheme.primary, scheme.primaryContainer, scheme.background),
                    theme.previewColors(dark),
                )
            }
        }
    }

    @Test
    fun amoledSchemeIsAlwaysTheSameTrueBlackScheme() {
        val requestedLight = colorSchemeFor(AppTheme.AMOLED_BLACK, dark = false)
        val requestedDark = colorSchemeFor(AppTheme.AMOLED_BLACK, dark = true)

        assertSame(requestedLight, requestedDark)
        assertEquals(Color.Black, requestedLight.background)
        assertEquals(Color.Black, requestedLight.surface)
        assertEquals(Color.Black, requestedLight.surfaceDim)
        assertEquals(Color.Black, requestedLight.surfaceContainerLowest)
        assertEquals(Color(0xFF080808), requestedLight.surfaceContainerLow)
        assertEquals(Color(0xFF101010), requestedLight.surfaceContainerHigh)
        assertEquals(Color(0xFF86D8C6), requestedLight.primary)
    }

    @Test
    fun semanticContentRolesMeetNormalTextContrast() {
        AppTheme.entries.forEach { theme ->
            val schemes = if (theme.forcesDarkTheme) {
                listOf("dark" to colorSchemeFor(theme, dark = true))
            } else {
                listOf(
                    "light" to colorSchemeFor(theme, dark = false),
                    "dark" to colorSchemeFor(theme, dark = true),
                )
            }
            schemes.forEach { (mode, scheme) ->
                assertRoleContrast(theme, mode, "background", scheme.onBackground, scheme.background)
                assertRoleContrast(theme, mode, "surface", scheme.onSurface, scheme.surface)
                assertRoleContrast(theme, mode, "surfaceVariant", scheme.onSurfaceVariant, scheme.surfaceVariant)
                assertRoleContrast(theme, mode, "primary", scheme.onPrimary, scheme.primary)
                assertRoleContrast(theme, mode, "primaryContainer", scheme.onPrimaryContainer, scheme.primaryContainer)
                assertRoleContrast(theme, mode, "secondary", scheme.onSecondary, scheme.secondary)
                assertRoleContrast(theme, mode, "secondaryContainer", scheme.onSecondaryContainer, scheme.secondaryContainer)
                assertRoleContrast(theme, mode, "tertiary", scheme.onTertiary, scheme.tertiary)
                assertRoleContrast(theme, mode, "tertiaryContainer", scheme.onTertiaryContainer, scheme.tertiaryContainer)
                assertRoleContrast(theme, mode, "error", scheme.onError, scheme.error)
                assertRoleContrast(theme, mode, "errorContainer", scheme.onErrorContainer, scheme.errorContainer)
                val surfaces = mapOf(
                    "page" to scheme.background,
                    "card" to scheme.surfaceContainerLowest,
                    "low" to scheme.surfaceContainerLow,
                    "field" to scheme.surfaceContainer,
                    "high" to scheme.surfaceContainerHigh,
                    "highest" to scheme.surfaceContainerHighest,
                    "selection" to scheme.primaryContainer,
                )
                for ((name, background) in surfaces) {
                    assertRoleContrast(theme, mode, "$name/body", scheme.onSurface, background)
                    assertRoleContrast(theme, mode, "$name/supporting", scheme.onSurfaceVariant, background)
                    assertRoleContrast(theme, mode, "$name/link", scheme.primary, background)
                    assertRoleContrast(theme, mode, "$name/outline", scheme.outline, background, MINIMUM_CONTROL_CONTRAST)
                }
            }
        }
    }

    @Test
    fun fixedRolesAreThemeStableAndMeetContrastOnBothFixedSurfaces() {
        AppTheme.entries.forEach { theme ->
            val light = colorSchemeFor(theme, dark = false)
            val dark = colorSchemeFor(theme, dark = true)
            assertEquals(light.primaryFixed, dark.primaryFixed)
            assertEquals(light.primaryFixedDim, dark.primaryFixedDim)
            assertEquals(light.onPrimaryFixed, dark.onPrimaryFixed)
            assertEquals(light.onPrimaryFixedVariant, dark.onPrimaryFixedVariant)
            assertEquals(light.secondaryFixed, dark.secondaryFixed)
            assertEquals(light.secondaryFixedDim, dark.secondaryFixedDim)
            assertEquals(light.onSecondaryFixed, dark.onSecondaryFixed)
            assertEquals(light.onSecondaryFixedVariant, dark.onSecondaryFixedVariant)
            assertEquals(light.tertiaryFixed, dark.tertiaryFixed)
            assertEquals(light.tertiaryFixedDim, dark.tertiaryFixedDim)
            assertEquals(light.onTertiaryFixed, dark.onTertiaryFixed)
            assertEquals(light.onTertiaryFixedVariant, dark.onTertiaryFixedVariant)

            assertFixedContrast(theme, "primary", light.onPrimaryFixed, light.onPrimaryFixedVariant, light.primaryFixed, light.primaryFixedDim)
            assertFixedContrast(theme, "secondary", light.onSecondaryFixed, light.onSecondaryFixedVariant, light.secondaryFixed, light.secondaryFixedDim)
            assertFixedContrast(theme, "tertiary", light.onTertiaryFixed, light.onTertiaryFixedVariant, light.tertiaryFixed, light.tertiaryFixedDim)
        }
    }

    private fun assertFixedContrast(
        theme: AppTheme,
        role: String,
        onFixed: Color,
        onFixedVariant: Color,
        fixed: Color,
        fixedDim: Color,
    ) {
        assertRoleContrast(theme, "fixed", "$role/onFixed", onFixed, fixed)
        assertRoleContrast(theme, "fixedDim", "$role/onFixed", onFixed, fixedDim)
        assertRoleContrast(theme, "fixed", "$role/onFixedVariant", onFixedVariant, fixed)
        assertRoleContrast(theme, "fixedDim", "$role/onFixedVariant", onFixedVariant, fixedDim)
    }

    private fun assertRoleContrast(
        theme: AppTheme,
        mode: String,
        role: String,
        foreground: Color,
        background: Color,
        minimum: Float = MINIMUM_NORMAL_TEXT_CONTRAST,
    ) {
        val contrast = contrastRatio(foreground, background)
        assertTrue(
            "${theme.storageValue} $mode $role contrast was $contrast",
            contrast >= minimum,
        )
    }

    private fun contrastRatio(first: Color, second: Color): Float {
        val lighter = maxOf(first.luminance(), second.luminance())
        val darker = minOf(first.luminance(), second.luminance())
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    private data class Anchors(
        val lightBackground: Color,
        val lightPrimary: Color,
        val darkBackground: Color,
        val darkPrimary: Color,
    )

    private companion object {
        const val MINIMUM_NORMAL_TEXT_CONTRAST = 4.5f
        const val MINIMUM_CONTROL_CONTRAST = 3f
    }
}
