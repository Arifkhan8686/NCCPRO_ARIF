package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.UserPreferencesDataStore
import com.example.ui.settings.SettingsScreen
import com.example.ui.settings.SettingsViewModel
import com.example.ui.theme.AppAccentColor
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.NavyVoid
import com.example.ui.theme.NccProTheme
import com.example.ui.theme.ProGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.resolveNccProPalette
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ThemeSettingsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun allThemeModesAndAccentColorsResolveDistinctHighContrastPalettes() {
        val darkNavy = resolveNccProPalette(AppThemeMode.DARK_NAVY, AppAccentColor.GOLD, isSystemInDarkTheme = true)
        val oledBlack = resolveNccProPalette(AppThemeMode.MIDNIGHT_BLACK, AppAccentColor.GOLD, isSystemInDarkTheme = true)
        val lightMode = resolveNccProPalette(AppThemeMode.LIGHT, AppAccentColor.GOLD, isSystemInDarkTheme = false)
        val systemDark = resolveNccProPalette(AppThemeMode.SYSTEM, AppAccentColor.EMERALD, isSystemInDarkTheme = true)
        val systemLight = resolveNccProPalette(AppThemeMode.SYSTEM, AppAccentColor.PURPLE, isSystemInDarkTheme = false)

        assertFalse(darkNavy.isLight)
        assertEquals(Color(0xFF070C18), darkNavy.navyVoid)

        assertFalse(oledBlack.isLight)
        assertEquals(Color(0xFF000000), oledBlack.navyVoid)

        assertTrue(lightMode.isLight)
        assertEquals(Color(0xFFF4F7FC), lightMode.navyVoid)
        assertEquals(Color(0xFF0D1526), lightMode.textPrimary)

        // System Default follows Android system dark/light state
        assertFalse(systemDark.isLight)
        assertTrue(systemLight.isLight)

        // Distinct accent harmonies
        val accents = AppAccentColor.entries.map {
            resolveNccProPalette(AppThemeMode.DARK_NAVY, it, isSystemInDarkTheme = true).proGold
        }.toSet()
        assertEquals(4, accents.size)
    }

    @Test
    fun themeModeAndAccentColorPersistAcrossReadsInDataStore() = runBlocking {
        val context: Context = ApplicationProvider.getApplicationContext()
        val dataStore = UserPreferencesDataStore(context)

        for (mode in AppThemeMode.entries) {
            dataStore.setThemeMode(mode)
            assertEquals(mode, dataStore.preferencesFlow.first().themeMode)
        }
        for (accent in AppAccentColor.entries) {
            dataStore.setAccentColor(accent)
            assertEquals(accent, dataStore.preferencesFlow.first().accentColor)
        }

        // Restore defaults cleanly
        dataStore.setThemeMode(AppThemeMode.DARK_NAVY)
        dataStore.setAccentColor(AppAccentColor.GOLD)
    }

    @Test
    fun studioSettingsAppearanceCardClicksPersistAndLiveThemeSwitchesCleanly() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val dataStore = UserPreferencesDataStore(context)
        runBlocking {
            dataStore.setThemeMode(AppThemeMode.DARK_NAVY)
            dataStore.setAccentColor(AppAccentColor.GOLD)
        }

        val viewModel = SettingsViewModel(dataStore, context)
        var activeTheme by mutableStateOf(AppThemeMode.DARK_NAVY)
        var activeAccent by mutableStateOf(AppAccentColor.GOLD)

        composeRule.setContent {
            NccProTheme(
                themeMode = activeTheme,
                accentColor = activeAccent,
            ) {
                SettingsScreen(viewModel = viewModel)
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("Appearance & Theme").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_appearance_card").assertIsDisplayed()

        // Click Midnight Black + Emerald inside Studio Settings and verify ViewModel persists to DataStore
        composeRule.onNodeWithTag("settings_theme_midnight_black").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_accent_emerald").performScrollTo().performClick()
        composeRule.waitForIdle()

        val afterMidnight = runBlocking {
            val deadline = System.currentTimeMillis() + 5_000L
            var prefs = dataStore.preferencesFlow.first()
            while (
                (prefs.themeMode != AppThemeMode.MIDNIGHT_BLACK || prefs.accentColor != AppAccentColor.EMERALD) &&
                System.currentTimeMillis() < deadline
            ) {
                kotlinx.coroutines.delay(50L)
                prefs = dataStore.preferencesFlow.first()
            }
            prefs
        }
        assertEquals(AppThemeMode.MIDNIGHT_BLACK, afterMidnight.themeMode)
        assertEquals(AppAccentColor.EMERALD, afterMidnight.accentColor)

        // Apply Midnight Black + Emerald to live NccProTheme and verify reactive studio tokens
        activeTheme = afterMidnight.themeMode
        activeAccent = afterMidnight.accentColor
        composeRule.waitForIdle()
        assertEquals(Color(0xFF000000), NavyVoid)

        // Click Light Mode + Purple and verify dark ink text & updated accent
        composeRule.onNodeWithTag("settings_theme_light").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_accent_purple").performScrollTo().performClick()
        composeRule.waitForIdle()

        val afterLight = runBlocking {
            val deadline = System.currentTimeMillis() + 5_000L
            var prefs = dataStore.preferencesFlow.first()
            while (
                (prefs.themeMode != AppThemeMode.LIGHT || prefs.accentColor != AppAccentColor.PURPLE) &&
                System.currentTimeMillis() < deadline
            ) {
                kotlinx.coroutines.delay(50L)
                prefs = dataStore.preferencesFlow.first()
            }
            prefs
        }
        assertEquals(AppThemeMode.LIGHT, afterLight.themeMode)
        assertEquals(AppAccentColor.PURPLE, afterLight.accentColor)

        activeTheme = afterLight.themeMode
        activeAccent = afterLight.accentColor
        composeRule.waitForIdle()
        assertEquals(Color(0xFFF4F7FC), NavyVoid)
        assertEquals(Color(0xFF0D1526), TextPrimary)
        assertNotEquals(Color(0xFFF5C542), ProGold)

        // Restore default Dark Navy + Gold cleanly
        runBlocking {
            dataStore.setThemeMode(AppThemeMode.DARK_NAVY)
            dataStore.setAccentColor(AppAccentColor.GOLD)
        }
        activeTheme = AppThemeMode.DARK_NAVY
        activeAccent = AppAccentColor.GOLD
        composeRule.waitForIdle()
    }
}
