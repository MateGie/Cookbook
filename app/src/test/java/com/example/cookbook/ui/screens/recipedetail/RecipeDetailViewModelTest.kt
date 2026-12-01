package com.example.cookbook.ui.screens.recipedetail

import com.example.cookbook.domain.model.Ingredient
import com.example.cookbook.domain.model.Recipe
import com.example.cookbook.domain.model.RecipeCategory
import com.example.cookbook.testing.FakeRecipeRepository
import com.example.cookbook.testing.FakeShoppingListRepository
import com.example.cookbook.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RecipeDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val sampleRecipe = Recipe(
        id = "r-detail",
        title = "Tosty francuskie",
        description = "Słodkie tosty",
        category = RecipeCategory.BREAKFAST,
        prepTimeMinutes = 15,
        servings = 2,
        ingredients = listOf(
            Ingredient("Chleb tostowy", 4.0, "kromki"),
            Ingredient("Jajka", 2.0, "szt.")
        ),
        instructions = listOf("Namocz chleb w jajku", "Usmaż na maśle"),
        isFavorite = false,
        isUserCreated = true
    )

    @Test
    fun `opening recipe records history and supports favorite, shopping list, and delete`() = runTest {
        val recipeRepo = FakeRecipeRepository(listOf(sampleRecipe))
        val shoppingRepo = FakeShoppingListRepository()
        val viewModel = RecipeDetailViewModel("r-detail", recipeRepo, shoppingRepo)

        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher()) {
            viewModel.uiState.collect()
        }

        assertNotNull(viewModel.uiState.value.recipe)
        assertEquals(1, recipeRepo.observeHistory().first().size)

        viewModel.toggleFavorite()
        assertTrue(viewModel.uiState.value.recipe!!.isFavorite)

        viewModel.addIngredientsToShoppingList()
        assertEquals(2, shoppingRepo.observeShoppingItems().first().size)
        assertNotNull(viewModel.uiState.value.snackbarMessage)

        viewModel.deleteRecipe()
        assertTrue(viewModel.uiState.value.isDeleted)
        assertNull(recipeRepo.getRecipeById("r-detail"))

        collectJob.cancel()
    }
}
