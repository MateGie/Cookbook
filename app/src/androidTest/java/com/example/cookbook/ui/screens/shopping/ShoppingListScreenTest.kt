package com.example.cookbook.ui.screens.shopping

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.cookbook.domain.model.ShoppingItem
import com.example.cookbook.ui.theme.CookbookTheme
import com.example.cookbook.util.ShoppingItemValidationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ShoppingListScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun shoppingListScreen_emptyState_triggersAddDialog() {
        var addOpened = false

        composeRule.setContent {
            CookbookTheme {
                ShoppingListScreenContent(
                    uiState = ShoppingListUiState(isLoading = false),
                    onOpenAddDialog = { addOpened = true },
                    onDismissAddDialog = {},
                    onNewItemNameChange = {},
                    onNewItemAmountChange = {},
                    onNewItemUnitChange = {},
                    onSubmitNewItem = {},
                    onTogglePurchased = {},
                    onDeleteItem = {},
                    onClearPurchased = {},
                    onClearAllConfirm = {},
                    onShareList = {},
                    onMessageShown = {}
                )
            }
        }

        composeRule.onNodeWithText("Lista zakupów jest pusta").assertIsDisplayed()
        composeRule.onNodeWithText("Dodaj produkt").performClick()
        assertTrue(addOpened)
    }

    @Test
    fun shoppingListScreen_displaysItems_togglesDeletesClearsAndShares() {
        val eggs = ShoppingItem("1", "Jajka", 6.0, "szt.", isPurchased = false, recipeSourceId = "seed-1")
        val butter = ShoppingItem("2", "Masło", 200.0, "g", isPurchased = true, recipeSourceId = null)

        var toggledId: String? = null
        var deletedId: String? = null
        var clearedPurchased = false
        var shared = false

        composeRule.setContent {
            CookbookTheme {
                ShoppingListScreenContent(
                    uiState = ShoppingListUiState(
                        unpurchasedItems = listOf(eggs),
                        purchasedItems = listOf(butter),
                        isLoading = false
                    ),
                    onOpenAddDialog = {},
                    onDismissAddDialog = {},
                    onNewItemNameChange = {},
                    onNewItemAmountChange = {},
                    onNewItemUnitChange = {},
                    onSubmitNewItem = {},
                    onTogglePurchased = { toggledId = it.id },
                    onDeleteItem = { deletedId = it.id },
                    onClearPurchased = { clearedPurchased = true },
                    onClearAllConfirm = {},
                    onShareList = { shared = true },
                    onMessageShown = {}
                )
            }
        }

        composeRule.onNodeWithText("1 / 2 kupione").assertIsDisplayed()
        composeRule.onNodeWithText("Jajka").performClick()
        assertEquals("1", toggledId)

        composeRule.onNodeWithContentDescription("Usuń Jajka").performClick()
        assertEquals("1", deletedId)

        composeRule.onNodeWithText("Wyczyść kupione").performClick()
        assertTrue(clearedPurchased)

        composeRule.onNodeWithContentDescription("Udostępnij listę zakupów").performClick()
        assertTrue(shared)
    }

    @Test
    fun shoppingListScreen_addDialogShowsValidationErrors() {
        var submitClicked = false

        composeRule.setContent {
            CookbookTheme {
                ShoppingListScreenContent(
                    uiState = ShoppingListUiState(
                        isLoading = false,
                        addItemForm = AddShoppingItemFormState(
                            isVisible = true,
                            validation = ShoppingItemValidationResult(
                                nameError = "Podaj nazwę produktu",
                                amountError = "Podaj ilość"
                            )
                        )
                    ),
                    onOpenAddDialog = {},
                    onDismissAddDialog = {},
                    onNewItemNameChange = {},
                    onNewItemAmountChange = {},
                    onNewItemUnitChange = {},
                    onSubmitNewItem = { submitClicked = true },
                    onTogglePurchased = {},
                    onDeleteItem = {},
                    onClearPurchased = {},
                    onClearAllConfirm = {},
                    onShareList = {},
                    onMessageShown = {}
                )
            }
        }

        composeRule.onNodeWithText("Podaj nazwę produktu").assertIsDisplayed()
        composeRule.onNodeWithText("Podaj ilość").assertIsDisplayed()
        composeRule.onNodeWithText("Dodaj").performClick()
        assertTrue(submitClicked)
    }
}