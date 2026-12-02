package com.example.cookbook.ui.screens.planner

import com.example.cookbook.domain.model.Ingredient
import com.example.cookbook.domain.model.MealType
import com.example.cookbook.domain.model.Recipe
import com.example.cookbook.domain.model.RecipeCategory
import com.example.cookbook.testing.FakeMealPlanRepository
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class MealPlannerViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val fixedToday = LocalDate.of(2026, 12, 2) // Środa

    private val sampleBreakfast = Recipe(
        id = "r-1",
        title = "Owsianka",
        description = "",
        category = RecipeCategory.BREAKFAST,
        prepTimeMinutes = 10,
        servings = 1,
        ingredients = listOf(
            Ingredient("Płatki owsiane", 60.0, "g"),
            Ingredient("Mleko", 250.0, "ml")
        ),
        instructions = listOf("Ugotuj")
    )

    private val sampleLunch = Recipe(
        id = "r-2",
        title = "Makaron z pesto",
        description = "",
        category = RecipeCategory.LUNCH,
        prepTimeMinutes = 20,
        servings = 2,
        ingredients = listOf(
            Ingredient("Makaron", 200.0, "g"),
            Ingredient("Pesto", 90.0, "g")
        ),
        instructions = listOf("Ugotuj i wymieszaj")
    )

    @Test
    fun `initial state loads 7 days from Monday and allows week navigation`() = runTest {
        val viewModel = MealPlannerViewModel(
            mealPlanRepository = FakeMealPlanRepository(),
            recipeRepository = FakeRecipeRepository(listOf(sampleBreakfast, sampleLunch)),
            shoppingListRepository = FakeShoppingListRepository(),
            todayProvider = { fixedToday }
        )
        val job = backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        val state = viewModel.uiState.value
        assertEquals(7, state.days.size)
        assertEquals(LocalDate.of(2026, 11, 30), state.weekStartDate)
        assertEquals(fixedToday, state.selectedDate)
        assertTrue(state.isCurrentWeek)

        viewModel.nextWeek()
        assertEquals(LocalDate.of(2026, 12, 7), viewModel.uiState.value.weekStartDate)
        assertFalse(viewModel.uiState.value.isCurrentWeek)

        viewModel.goToCurrentWeek()
        assertEquals(LocalDate.of(2026, 11, 30), viewModel.uiState.value.weekStartDate)
        assertEquals(fixedToday, viewModel.uiState.value.selectedDate)
        job.cancel()
    }

    @Test
    fun `assignMeal, generateShoppingListForWeek and clearCurrentWeek work end-to-end`() = runTest {
        val mealRepo = FakeMealPlanRepository()
        val recipeRepo = FakeRecipeRepository(listOf(sampleBreakfast, sampleLunch))
        val shoppingRepo = FakeShoppingListRepository()
        val viewModel = MealPlannerViewModel(
            mealPlanRepository = mealRepo,
            recipeRepository = recipeRepo,
            shoppingListRepository = shoppingRepo,
            todayProvider = { fixedToday }
        )
        val job = backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        viewModel.generateShoppingListForWeek()
        assertFalse(viewModel.uiState.value.showGoToShoppingAction)
        assertTrue(shoppingRepo.observeShoppingItems().first().isEmpty())

        viewModel.assignMeal("2026-12-02", MealType.BREAKFAST, sampleBreakfast)
        viewModel.assignMeal("2026-12-03", MealType.LUNCH, sampleLunch)
        assertEquals(2, viewModel.uiState.value.plannedMealsCount)

        viewModel.generateShoppingListForWeek()
        assertTrue(viewModel.uiState.value.showGoToShoppingAction)
        assertNotNull(viewModel.uiState.value.snackbarMessage)
        assertEquals(4, shoppingRepo.observeShoppingItems().first().size)

        viewModel.clearCurrentWeek()
        assertEquals(0, viewModel.uiState.value.plannedMealsCount)
        job.cancel()
    }
}