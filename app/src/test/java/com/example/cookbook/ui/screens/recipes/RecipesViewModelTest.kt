package com.example.cookbook.ui.screens.recipes

import com.example.cookbook.data.local.SeedData
import com.example.cookbook.data.mapper.toDomain
import com.example.cookbook.domain.model.Ingredient
import com.example.cookbook.domain.model.Recipe
import com.example.cookbook.domain.model.RecipeCategory
import com.example.cookbook.testing.FakeRecipeRepository
import com.example.cookbook.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RecipesViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun createSampleRecipes(): List<Recipe> {
        val seeded = SeedData.initialRecipes().map { it.toDomain() }
        val custom = Recipe(
            id = "custom-1",
            title = "Kanapka z awokado i jajkiem",
            description = "Szybka przekąska",
            category = RecipeCategory.BREAKFAST,
            prepTimeMinutes = 8,
            servings = 1,
            ingredients = listOf(
                Ingredient("Jajka", 2.0, "szt."),
                Ingredient("Awokado", 1.0, "szt.")
            ),
            instructions = listOf("Zrób grzankę i dodaj składniki."),
            isFavorite = false,
            isUserCreated = true
        )
        return seeded + custom
    }

    @Test
    fun `search query filters by title and ingredient name`() = runTest {
        val repo = FakeRecipeRepository(createSampleRecipes())
        val viewModel = RecipesViewModel(repo)
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher()) {
            viewModel.uiState.collect()
        }

        viewModel.onSearchQueryChange("awokado")
        val results = viewModel.uiState.value.recipes
        assertEquals(1, results.size)
        assertEquals("custom-1", results.first().id)

        viewModel.onSearchQueryChange("")
        assertEquals(createSampleRecipes().size, viewModel.uiState.value.recipes.size)
        collectJob.cancel()
    }

    @Test
    fun `tab, category, and ingredient filters compose together and clearAllFilters resets state`() = runTest {
        val repo = FakeRecipeRepository(createSampleRecipes())
        val viewModel = RecipesViewModel(repo)
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher()) {
            viewModel.uiState.collect()
        }

        viewModel.onFilterTabSelected(RecipeFilterTab.FAVORITES)
        assertTrue(viewModel.uiState.value.recipes.all { it.isFavorite })

        viewModel.onFilterTabSelected(RecipeFilterTab.MY_RECIPES)
        assertEquals(listOf("custom-1"), viewModel.uiState.value.recipes.map { it.id })

        viewModel.onFilterTabSelected(RecipeFilterTab.ALL)
        viewModel.onCategorySelected(RecipeCategory.BREAKFAST)
        assertTrue(viewModel.uiState.value.recipes.all { it.category == RecipeCategory.BREAKFAST })

        viewModel.onToggleIngredientFilter("Jajka")
        viewModel.onToggleIngredientFilter("Awokado")
        assertEquals(listOf("custom-1"), viewModel.uiState.value.recipes.map { it.id })

        viewModel.clearAllFilters()
        assertFalse(viewModel.uiState.value.hasActiveFilters)
        assertEquals(createSampleRecipes().size, viewModel.uiState.value.recipes.size)
        collectJob.cancel()
    }

    @Test
    fun `toggleFavorite updates recipe state`() = runTest {
        val repo = FakeRecipeRepository(createSampleRecipes())
        val viewModel = RecipesViewModel(repo)
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher()) {
            viewModel.uiState.collect()
        }

        val target = viewModel.uiState.value.recipes.first { it.id == "custom-1" }
        assertFalse(target.isFavorite)

        viewModel.toggleFavorite(target)
        assertTrue(viewModel.uiState.value.recipes.first { it.id == "custom-1" }.isFavorite)
        collectJob.cancel()
    }
}
