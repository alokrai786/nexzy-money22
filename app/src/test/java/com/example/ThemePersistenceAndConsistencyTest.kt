package com.example

import android.content.Context
import android.content.res.Configuration
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.model.FinancialDashboardState
import com.example.security.FirebaseAppCheckManager
import com.example.ui.screens.CalculatorsScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileTabScreen
import com.example.ui.screens.RemindersScreen
import com.example.ui.screens.SavedTabScreen
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalThemeMode
import com.example.ui.theme.NexzyMoneyTheme
import com.example.utils.ThemeManager
import com.example.utils.ThemeMode
import com.google.firebase.FirebaseApp
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ThemePersistenceAndConsistencyTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("nexzy_theme_preferences", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseAppCheckManager.configureAppCheck(context, null)
        }
    }

    @After
    fun tearDown() {
        context.getSharedPreferences("nexzy_theme_preferences", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun `fresh install defaults to Light mode without overwriting preferences`() {
        val prefs = context.getSharedPreferences("nexzy_theme_preferences", Context.MODE_PRIVATE)
        assertFalse(prefs.contains("user_theme_mode"))

        val resolvedMode = ThemeManager.getThemeMode(context)
        assertEquals(ThemeMode.LIGHT, resolvedMode)
        assertFalse(ThemeManager.isDarkTheme(context, resolvedMode))
        assertFalse(
            "Reading default theme must not write or overwrite preferences",
            prefs.contains("user_theme_mode")
        )
    }

    @Test
    fun `existing saved Light Dark and System preferences are preserved across reads`() {
        ThemeManager.setThemeMode(context, ThemeMode.DARK)
        assertEquals(ThemeMode.DARK, ThemeManager.getThemeMode(context))
        assertTrue(ThemeManager.isDarkTheme(context))

        ThemeManager.setThemeMode(context, ThemeMode.LIGHT)
        assertEquals(ThemeMode.LIGHT, ThemeManager.getThemeMode(context))
        assertFalse(ThemeManager.isDarkTheme(context))

        ThemeManager.setThemeMode(context, ThemeMode.SYSTEM)
        assertEquals(ThemeMode.SYSTEM, ThemeManager.getThemeMode(context))

        val nightContext = context.createConfigurationContext(
            Configuration(context.resources.configuration).apply {
                uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or Configuration.UI_MODE_NIGHT_YES
            }
        )
        val dayContext = context.createConfigurationContext(
            Configuration(context.resources.configuration).apply {
                uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or Configuration.UI_MODE_NIGHT_NO
            }
        )
        assertTrue(ThemeManager.isDarkTheme(nightContext, ThemeMode.SYSTEM))
        assertFalse(ThemeManager.isDarkTheme(dayContext, ThemeMode.SYSTEM))
    }

    @Test
    fun `invalid persisted theme value safely falls back to Light mode`() {
        context.getSharedPreferences("nexzy_theme_preferences", Context.MODE_PRIVATE)
            .edit()
            .putString("user_theme_mode", "UNKNOWN_MODE")
            .commit()

        assertEquals(ThemeMode.LIGHT, ThemeManager.getThemeMode(context))
    }

    @Test
    fun `NexzyMoneyTheme uses Light mode by default and applies Midnight Indigo primary, Emerald secondary, and Gold tertiary`() {
        var resolvedDark = true
        var resolvedMode: ThemeMode? = null
        var lightPrimary = Color.Unspecified
        var lightSecondary = Color.Unspecified
        var lightTertiary = Color.Unspecified

        composeTestRule.setContent {
            NexzyMoneyTheme {
                resolvedDark = LocalIsDarkTheme.current
                resolvedMode = LocalThemeMode.current
                lightPrimary = MaterialTheme.colorScheme.primary
                lightSecondary = MaterialTheme.colorScheme.secondary
                lightTertiary = MaterialTheme.colorScheme.tertiary
            }
        }
        composeTestRule.waitForIdle()

        assertFalse(resolvedDark)
        assertEquals(ThemeMode.LIGHT, resolvedMode)
        assertEquals(Color(0xFF1E2A78), lightPrimary)
        assertEquals(Color(0xFF0FA968), lightSecondary)
        assertEquals(Color(0xFFF2B233), lightTertiary)
    }

    @Test
    fun `NexzyMoneyTheme applies Midnight Indigo primary, Emerald secondary, and Gold tertiary in Dark mode`() {
        var resolvedDark = false
        var resolvedMode: ThemeMode? = null
        var darkPrimary = Color.Unspecified
        var darkSecondary = Color.Unspecified
        var darkTertiary = Color.Unspecified

        composeTestRule.setContent {
            NexzyMoneyTheme(themeMode = ThemeMode.DARK) {
                resolvedDark = LocalIsDarkTheme.current
                resolvedMode = LocalThemeMode.current
                darkPrimary = MaterialTheme.colorScheme.primary
                darkSecondary = MaterialTheme.colorScheme.secondary
                darkTertiary = MaterialTheme.colorScheme.tertiary
            }
        }
        composeTestRule.waitForIdle()

        assertTrue(resolvedDark)
        assertEquals(ThemeMode.DARK, resolvedMode)
        assertEquals(Color(0xFF8FA2FF), darkPrimary)
        assertEquals(Color(0xFF35D38F), darkSecondary)
        assertEquals(Color(0xFFFFC857), darkTertiary)
    }

    @Test
    fun `profile theme selector updates themeMode and persists across restart`() {
        var currentMode by mutableStateOf(ThemeManager.getThemeMode(context))
        var isDarkObserved = false

        composeTestRule.setContent {
            NexzyMoneyTheme(themeMode = currentMode) {
                isDarkObserved = LocalIsDarkTheme.current
                ProfileTabScreen(
                    themeMode = currentMode,
                    onSelectThemeMode = { selected ->
                        currentMode = selected
                        ThemeManager.setThemeMode(context, selected)
                    },
                    onOpenCloudAccount = {},
                    onOpenSecuritySettings = {},
                    onNavigateToTab = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        assertFalse(isDarkObserved)

        composeTestRule.onNodeWithTag("profile_theme_dark").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(ThemeMode.DARK, ThemeManager.getThemeMode(context))
        assertTrue(isDarkObserved)

        composeTestRule.onNodeWithTag("profile_theme_system").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(ThemeMode.SYSTEM, ThemeManager.getThemeMode(context))

        composeTestRule.onNodeWithTag("profile_theme_light").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(ThemeMode.LIGHT, ThemeManager.getThemeMode(context))
        assertFalse(isDarkObserved)
    }

    @Test
    fun `key primary screens render cleanly in both Light and Dark themes`() {
        var themeMode by mutableStateOf(ThemeMode.LIGHT)

        composeTestRule.setContent {
            NexzyMoneyTheme(themeMode = themeMode) {
                HomeScreen(
                    dashboardState = FinancialDashboardState(),
                    onDashboardStateChange = {},
                    onOpenCalculator = {},
                    onViewAllCalculators = {},
                    onOpenGuides = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_screen").assertIsDisplayed()

        themeMode = ThemeMode.DARK
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_screen").assertIsDisplayed()
    }

    @Test
    fun `calculators history saved and reminders screens render in Light and Dark themes`() {
        var themeMode by mutableStateOf(ThemeMode.LIGHT)
        var screenIndex by mutableStateOf(0)

        composeTestRule.setContent {
            NexzyMoneyTheme(themeMode = themeMode) {
                when (screenIndex) {
                    0 -> CalculatorsScreen(onSelectCalculator = {})
                    1 -> HistoryScreen(isPrimaryDestination = true)
                    2 -> SavedTabScreen()
                    else -> RemindersScreen()
                }
            }
        }

        // Verify Light Mode across all 4 secondary/tab screens
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("calculators_screen").assertIsDisplayed()

        screenIndex = 1
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("history_screen").assertIsDisplayed()

        screenIndex = 2
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("saved_tab_screen").assertIsDisplayed()

        screenIndex = 3
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("fab_add_reminder").assertIsDisplayed()

        // Switch to Dark Mode and re-verify
        themeMode = ThemeMode.DARK
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("fab_add_reminder").assertIsDisplayed()

        screenIndex = 0
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("calculators_screen").assertIsDisplayed()
    }
}
