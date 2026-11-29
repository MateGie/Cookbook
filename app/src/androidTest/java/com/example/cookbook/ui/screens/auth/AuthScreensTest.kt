package com.example.cookbook.ui.screens.auth

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.espresso.Espresso.closeSoftKeyboard
import com.example.cookbook.ui.theme.CookbookTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AuthScreensTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun loginScreen_showsValidationErrorsOnInvalidInput_andSucceedsOnValidInput() {
        var loginSucceeded = false
        var guestClicked = false

        composeRule.setContent {
            CookbookTheme {
                LoginScreen(
                    onLoginSuccess = { loginSucceeded = true },
                    onNavigateToRegister = {},
                    onContinueAsGuest = { guestClicked = true }
                )
            }
        }

        composeRule.onNodeWithText("Zaloguj się").performClick()
        composeRule.onNodeWithText("Podaj adres e-mail").assertIsDisplayed()
        composeRule.onNodeWithText("Podaj hasło").assertIsDisplayed()

        composeRule.onNodeWithText("Adres e-mail").performTextInput("jan@example.com")
        composeRule.onNodeWithText("Hasło").performTextInput("haslo123")
        composeRule.onNodeWithText("Zaloguj się").performClick()
        assertTrue(loginSucceeded)

        composeRule.onNodeWithText("Kontynuuj bez konta").performClick()
        assertTrue(guestClicked)
    }

    @Test
    fun registerScreen_validatesMismatchedPasswords_andSubmitsValidForm() {
        var registerSucceeded = false

        composeRule.setContent {
            CookbookTheme {
                RegisterScreen(
                    onRegisterSuccess = { registerSucceeded = true },
                    onNavigateBack = {}
                )
            }
        }

        composeRule.onNodeWithText("Imię lub nazwa użytkownika").performTextInput("Jan")
        composeRule.onNodeWithText("Adres e-mail").performTextInput("jan@example.com")
        composeRule.onNodeWithText("Hasło").performTextInput("haslo123")
        composeRule.onNodeWithText("Powtórz hasło").performTextInput("inne123")
        closeSoftKeyboard()
        composeRule.onNodeWithText("Zarejestruj się").performScrollTo().performClick()

        composeRule.onNodeWithText("Hasła nie są identyczne").assertIsDisplayed()
        assertFalse(registerSucceeded)

        composeRule.onNodeWithText("Powtórz hasło").performTextReplacement("haslo123")
        closeSoftKeyboard()
        composeRule.onNodeWithText("Zarejestruj się").performScrollTo().performClick()
        assertTrue(registerSucceeded)
    }
}
