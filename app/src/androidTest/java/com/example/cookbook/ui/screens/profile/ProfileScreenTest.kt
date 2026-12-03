package com.example.cookbook.ui.screens.profile

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.cookbook.domain.model.AuthUser
import com.example.cookbook.domain.model.RecipeCategory
import com.example.cookbook.domain.model.RecipeHistoryEntry
import com.example.cookbook.domain.model.ThemeMode
import com.example.cookbook.ui.theme.CookbookTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ProfileScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun profileScreen_guestMode_displaysLoginAndRegisterButtons() {
        var loginClicked = false
        var registerClicked = false

        composeRule.setContent {
            CookbookTheme {
                ProfileScreenContent(
                    uiState = ProfileUiState(user = null),
                    onNavigateToLogin = { loginClicked = true },
                    onNavigateToRegister = { registerClicked = true },
                    onSyncNow = {},
                    onThemeModeSelected = {},
                    onRecipeClick = {},
                    onClearHistory = {},
                    onLogoutClick = {},
                    onMessageShown = {}
                )
            }
        }

        composeRule.onNodeWithText("Tryb lokalny (Gość)").assertIsDisplayed()
        composeRule.onNodeWithText("Zaloguj się").performClick()
        assertTrue(loginClicked)

        composeRule.onNodeWithText("Utwórz konto").performClick()
        assertTrue(registerClicked)
    }

    @Test
    fun profileScreen_loggedIn_triggersSyncThemeSelectionAndHistoryClick() {
        val historyEntry = RecipeHistoryEntry(
            id = "h-1",
            recipeId = "seed-1",
            recipeTitle = "Jajecznica ze szczypiorkiem",
            category = RecipeCategory.BREAKFAST,
            viewedAt = 1_764_000_000_000L
        )
        var syncClicked = false
        var selectedTheme: ThemeMode? = null
        var clickedRecipeId: String? = null

        composeRule.setContent {
            CookbookTheme {
                ProfileScreenContent(
                    uiState = ProfileUiState(
                        user = AuthUser("uid-1", "dawid@example.com", "Dawid"),
                        totalRecipesCount = 8,
                        favoriteRecipesCount = 3,
                        customRecipesCount = 1,
                        history = listOf(historyEntry),
                        themeMode = ThemeMode.SYSTEM
                    ),
                    onNavigateToLogin = {},
                    onNavigateToRegister = {},
                    onSyncNow = { syncClicked = true },
                    onThemeModeSelected = { selectedTheme = it },
                    onRecipeClick = { clickedRecipeId = it },
                    onClearHistory = {},
                    onLogoutClick = {},
                    onMessageShown = {}
                )
            }
        }

        composeRule.onNodeWithText("Dawid").assertIsDisplayed()
        composeRule.onNodeWithText("Synchronizuj teraz").performClick()
        assertTrue(syncClicked)

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Motyw aplikacji"))
        composeRule.onNodeWithText("Ciemny").performClick()
        assertEquals(ThemeMode.DARK, selectedTheme)

        composeRule.onNode(hasScrollAction())
            .performScrollToNode(hasText("Jajecznica ze szczypiorkiem"))
        composeRule.onNodeWithText("Jajecznica ze szczypiorkiem").performClick()
        assertEquals("seed-1", clickedRecipeId)
    }
}