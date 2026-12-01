package com.example.cookbook.ui.screens.recipedetail

import com.example.cookbook.domain.model.Ingredient
import com.example.cookbook.domain.model.Recipe
import com.example.cookbook.domain.model.RecipeCategory
import com.example.cookbook.testing.FakeRecipeRepository
import com.example.cookbook.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RecipeEditorViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `invalid recipe prevents save and sets validation errors`() = runTest {
        val repo = FakeRecipeRepository()
        val viewModel = RecipeEditorViewModel(recipeId = null, recipeRepository = repo)

        viewModel.saveRecipe()

        val state = viewModel.uiState.value
        assertFalse(state.savedSuccessfully)
        assertNotNull(state.validation.titleError)
        assertNotNull(state.validation.ingredientsError)
        assertNotNull(state.validation.instructionsError)
        assertTrue(repo.observeAllRecipes().first().isEmpty())
    }

    @Test
    fun `creating new recipe saves valid form to repository`() = runTest {
        val repo = FakeRecipeRepository()
        val viewModel = RecipeEditorViewModel(recipeId = null, recipeRepository = repo)

        viewModel.onTitleChange("Koktajl truskawkowy")
        viewModel.onDescriptionChange("Orzeźwiający koktajl")
        viewModel.onCategoryChange(RecipeCategory.SNACK)
        viewModel.onPrepTimeChange("5")
        viewModel.onServingsChange("2")
        val firstIngId = viewModel.uiState.value.ingredients.first().id
        viewModel.updateIngredient(firstIngId, name = "Truskawki", amountText = "200", unit = "g")
        viewModel.updateInstructionStep(0, "Zblenduj owoce z jogurtem.")

        viewModel.saveRecipe()

        assertTrue(viewModel.uiState.value.savedSuccessfully)
        val saved = repo.observeAllRecipes().first()
        assertEquals(1, saved.size)
        assertEquals("Koktajl truskawkowy", saved.first().title)
        assertTrue(saved.first().isUserCreated)
        assertEquals(RecipeCategory.SNACK, saved.first().category)
    }

    @Test
    fun `editing existing recipe pre-fills fields and preserves id and favorite status`() = runTest {
        val existing = Recipe(
            id = "existing-1",
            title = "Stary tytuł",
            description = "Opis",
            category = RecipeCategory.DINNER,
            prepTimeMinutes = 25,
            servings = 3,
            ingredients = listOf(Ingredient("Ryż", 150.0, "g")),
            instructions = listOf("Ugotuj ryż"),
            isFavorite = true,
            isUserCreated = false
        )
        val repo = FakeRecipeRepository(listOf(existing))
        val viewModel = RecipeEditorViewModel(recipeId = "existing-1", recipeRepository = repo)

        assertTrue(viewModel.uiState.value.isEditMode)
        assertEquals("Stary tytuł", viewModel.uiState.value.title)

        viewModel.onTitleChange("Nowy tytuł")
        viewModel.saveRecipe()

        assertTrue(viewModel.uiState.value.savedSuccessfully)
        val updated = repo.getRecipeById("existing-1")!!
        assertEquals("Nowy tytuł", updated.title)
        assertTrue(updated.isFavorite)
        assertFalse(updated.isUserCreated)
    }
}
