package com.example.cookbook.ui.screens.recipes

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso.closeSoftKeyboard
import com.example.cookbook.data.local.SeedData
import com.example.cookbook.data.mapper.toDomain
import com.example.cookbook.domain.model.RecipeCategory
import com.example.cookbook.ui.screens.recipedetail.RecipeDetailScreenContent
import com.example.cookbook.ui.screens.recipedetail.RecipeDetailUiState
import com.example.cookbook.ui.screens.recipedetail.RecipeEditorScreenContent
import com.example.cookbook.ui.screens.recipedetail.RecipeEditorUiState
import com.example.cookbook.ui.theme.CookbookTheme
import com.example.cookbook.util.IngredientDraft
import com.example.cookbook.util.RecipeFormValidationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class RecipesFlowTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun recipesScreen_displaysRecipesAndTriggersSearchAndFilters() {
        val sample = SeedData.initialRecipes().take(2).map { it.toDomain() }
        var capturedQuery = ""
        var selectedCategory: RecipeCategory? = null
        var clickedRecipeId: String? = null

        composeRule.setContent {
            var searchQuery by remember { mutableStateOf("") }
            CookbookTheme {
                RecipesScreenContent(
                    uiState = RecipesUiState(
                        recipes = sample,
                        searchQuery = searchQuery,
                        isLoading = false
                    ),
                    onSearchQueryChange = {
                        searchQuery = it
                        capturedQuery = it
                    },
                    onFilterTabSelected = {},
                    onCategorySelected = { selectedCategory = it },
                    onToggleIngredientFilter = {},
                    onClearFilters = {},
                    onToggleFavorite = {},
                    onRecipeClick = { clickedRecipeId = it },
                    onAddRecipeClick = {},
                    onErrorShown = {}
                )
            }
        }

        composeRule.onNodeWithText(sample.first().title).assertIsDisplayed()
        composeRule.onNodeWithText("Szukaj przepisu lub składnika...").performTextInput("Jajka")
        closeSoftKeyboard()
        assertEquals("Jajka", capturedQuery)

        composeRule.onNodeWithText("Obiad").performClick()
        assertEquals(RecipeCategory.LUNCH, selectedCategory)

        composeRule.onNodeWithText(sample.first().title).performClick()
        assertEquals(sample.first().id, clickedRecipeId)
    }

    @Test
    fun recipesScreen_emptyWithFilters_showsClearFiltersButton() {
        var cleared = false

        composeRule.setContent {
            CookbookTheme {
                RecipesScreenContent(
                    uiState = RecipesUiState(
                        recipes = emptyList(),
                        searchQuery = "nieistnieje",
                        isLoading = false
                    ),
                    onSearchQueryChange = {},
                    onFilterTabSelected = {},
                    onCategorySelected = {},
                    onToggleIngredientFilter = {},
                    onClearFilters = { cleared = true },
                    onToggleFavorite = {},
                    onRecipeClick = {},
                    onAddRecipeClick = {},
                    onErrorShown = {}
                )
            }
        }

        composeRule.onNodeWithText("Brak przepisów spełniających kryteria").assertIsDisplayed()
        composeRule.onNodeWithText("Wyczyść filtry").performClick()
        assertTrue(cleared)
    }

    @Test
    fun recipeDetailScreen_displaysDetailsAndConfirmsDelete() {
        val sample = SeedData.initialRecipes().first().toDomain()
        var addedToShopping = false
        var deleted = false

        composeRule.setContent {
            CookbookTheme {
                RecipeDetailScreenContent(
                    uiState = RecipeDetailUiState(recipe = sample, isLoading = false),
                    onNavigateBack = {},
                    onEditClick = {},
                    onToggleFavorite = {},
                    onAddToShoppingList = { addedToShopping = true },
                    onDeleteConfirm = { deleted = true },
                    onMessageShown = {}
                )
            }
        }

        composeRule.onNodeWithText(sample.title).assertIsDisplayed()
        composeRule.onNodeWithText("Dodaj składniki do listy zakupów").performClick()
        assertTrue(addedToShopping)

        composeRule.onNodeWithContentDescription("Usuń przepis").performClick()
        composeRule.onNodeWithText("Usuń przepis").assertIsDisplayed()
        composeRule.onNodeWithText("Usuń").performClick()
        assertTrue(deleted)
    }

    @Test
    fun recipeEditorScreen_displaysValidationErrors_andSubmitsOnSave() {
        var saveClicked = false

        composeRule.setContent {
            CookbookTheme {
                RecipeEditorScreenContent(
                    uiState = RecipeEditorUiState(
                        title = "Omlet",
                        ingredients = listOf(IngredientDraft("1", "Jajka", "3", "szt.")),
                        instructions = listOf("Usmaż na patelni"),
                        validation = RecipeFormValidationResult(
                            titleError = "Podaj nazwę przepisu",
                            ingredientsError = "Dodaj co najmniej jeden składnik"
                        )
                    ),
                    onNavigateBack = {},
                    onTitleChange = {},
                    onDescriptionChange = {},
                    onCategoryChange = {},
                    onPrepTimeChange = {},
                    onServingsChange = {},
                    onDifficultyChange = {},
                    onAddIngredientRow = {},
                    onUpdateIngredient = { _, _, _, _ -> },
                    onRemoveIngredientRow = {},
                    onAddInstructionStep = {},
                    onUpdateInstructionStep = { _, _ -> },
                    onRemoveInstructionStep = {},
                    onSaveClick = { saveClicked = true },
                    onErrorShown = {}
                )
            }
        }

        composeRule.onNodeWithText("Podaj nazwę przepisu").assertIsDisplayed()
        composeRule.onNodeWithText("Dodaj co najmniej jeden składnik").assertIsDisplayed()
        composeRule.onNodeWithText("Zapisz przepis").performScrollTo().performClick()
        assertTrue(saveClicked)
    }
}
