package com.example.cookbook.ui.screens.planner

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.cookbook.data.local.SeedData
import com.example.cookbook.data.mapper.toDomain
import com.example.cookbook.domain.model.MealPlan
import com.example.cookbook.domain.model.MealType
import com.example.cookbook.ui.theme.CookbookTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class MealPlannerScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun buildSampleDays(today: LocalDate, assignedLunch: MealPlan? = null): List<DayPlanUiModel> {
        val monday = LocalDate.of(2026, 11, 30)
        return (0L..6L).map { offset ->
            val date = monday.plusDays(offset)
            DayPlanUiModel(
                date = date,
                isoDate = date.toString(),
                dayName = date.dayOfWeek.polishFullName(),
                shortDayName = date.dayOfWeek.polishShortName(),
                dayNumber = date.dayOfMonth.toString(),
                formattedDate = "%02d.%02d".format(date.dayOfMonth, date.monthValue),
                isToday = date == today,
                mealsByType = if (date == today && assignedLunch != null) {
                    mapOf(MealType.LUNCH to assignedLunch)
                } else {
                    emptyMap()
                }
            )
        }
    }

    @Test
    fun mealPlannerScreen_assignsRecipeFromBottomSheet_andGeneratesShoppingList() {
        val today = LocalDate.of(2026, 12, 2)
        val recipes = SeedData.initialRecipes().take(2).map { it.toDomain() }
        var assignedRecipeId: String? = null
        var assignedMealType: MealType? = null
        var shoppingListGenerated = false

        composeRule.setContent {
            CookbookTheme {
                MealPlannerScreenContent(
                    uiState = MealPlannerUiState(
                        weekStartDate = LocalDate.of(2026, 11, 30),
                        weekRangeLabel = "30.11 – 06.12.2026",
                        isCurrentWeek = true,
                        days = buildSampleDays(today),
                        selectedDate = today,
                        availableRecipes = recipes,
                        plannedMealsCount = 0,
                        isLoading = false
                    ),
                    onSelectDate = {},
                    onPreviousWeek = {},
                    onNextWeek = {},
                    onGoToCurrentWeek = {},
                    onAssignMeal = { _, type, recipe ->
                        assignedMealType = type
                        assignedRecipeId = recipe.id
                    },
                    onRemoveMeal = {},
                    onClearWeekConfirm = {},
                    onGenerateShoppingList = { shoppingListGenerated = true },
                    onRecipeClick = {},
                    onNavigateToShoppingList = {},
                    onMessageShown = {}
                )
            }
        }

        composeRule.onNodeWithText("30.11 – 06.12.2026").assertIsDisplayed()
        composeRule.onNodeWithText("Śniadanie").performClick()

        composeRule.onNodeWithText("Wybierz przepis: Śniadanie").assertIsDisplayed()
        composeRule.onNodeWithText(recipes.first().title).performClick()

        assertEquals(MealType.BREAKFAST, assignedMealType)
        assertEquals(recipes.first().id, assignedRecipeId)

        composeRule.onNode(hasScrollAction())
            .performScrollToNode(hasText("Wygeneruj listę zakupów z tego tygodnia"))
        composeRule.onNodeWithText("Wygeneruj listę zakupów z tego tygodnia").performClick()
        assertTrue(shoppingListGenerated)
    }

    @Test
    fun mealPlannerScreen_displaysAssignedMeal_andRemovesIt() {
        val today = LocalDate.of(2026, 12, 2)
        val lunchPlan = MealPlan(
            id = "mp-lunch",
            date = today.toString(),
            mealType = MealType.LUNCH,
            recipeId = "seed-3",
            recipeTitle = "Makaron z kurczakiem i pesto bazyliowym"
        )
        var removedPlanId: String? = null
        var openedRecipeId: String? = null

        composeRule.setContent {
            CookbookTheme {
                MealPlannerScreenContent(
                    uiState = MealPlannerUiState(
                        weekStartDate = LocalDate.of(2026, 11, 30),
                        weekRangeLabel = "30.11 – 06.12.2026",
                        isCurrentWeek = true,
                        days = buildSampleDays(today, assignedLunch = lunchPlan),
                        selectedDate = today,
                        availableRecipes = emptyList(),
                        plannedMealsCount = 1,
                        isLoading = false
                    ),
                    onSelectDate = {},
                    onPreviousWeek = {},
                    onNextWeek = {},
                    onGoToCurrentWeek = {},
                    onAssignMeal = { _, _, _ -> },
                    onRemoveMeal = { removedPlanId = it },
                    onClearWeekConfirm = {},
                    onGenerateShoppingList = {},
                    onRecipeClick = { openedRecipeId = it },
                    onNavigateToShoppingList = {},
                    onMessageShown = {}
                )
            }
        }

        composeRule.onNodeWithText(lunchPlan.recipeTitle).assertIsDisplayed()
        composeRule.onNodeWithText(lunchPlan.recipeTitle).performClick()
        assertEquals("seed-3", openedRecipeId)

        composeRule.onNodeWithContentDescription("Usuń z planu: Obiad").performClick()
        assertEquals("mp-lunch", removedPlanId)
    }
}