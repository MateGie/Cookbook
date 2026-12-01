package com.example.cookbook.data.repository

import com.example.cookbook.data.local.dao.MealPlanDao
import com.example.cookbook.data.local.entity.MealPlanEntity
import com.example.cookbook.domain.model.Ingredient
import com.example.cookbook.domain.model.MealType
import com.example.cookbook.domain.model.Recipe
import com.example.cookbook.domain.model.RecipeCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MealPlanRepositoryImplTest {

    private class FakeMealPlanDao : MealPlanDao {
        private val items = MutableStateFlow<List<MealPlanEntity>>(emptyList())

        override fun observeInRange(startDate: String, endDate: String): Flow<List<MealPlanEntity>> =
            items.map { list ->
                list.filter { it.date in startDate..endDate }.sortedBy { it.date }
            }

        override suspend fun getInRange(startDate: String, endDate: String): List<MealPlanEntity> =
            items.value.filter { it.date in startDate..endDate }.sortedBy { it.date }

        override suspend fun upsert(mealPlan: MealPlanEntity) {
            items.value = items.value.filterNot { it.id == mealPlan.id } + mealPlan
        }

        override suspend fun deleteBySlot(date: String, mealType: MealType) {
            items.value = items.value.filterNot { it.date == date && it.mealType == mealType }
        }

        override suspend fun deleteById(id: String) {
            items.value = items.value.filterNot { it.id == id }
        }

        override suspend fun clearRange(startDate: String, endDate: String) {
            items.value = items.value.filterNot { it.date in startDate..endDate }
        }
    }

    private fun recipe(id: String, title: String) = Recipe(
        id = id,
        title = title,
        description = "",
        category = RecipeCategory.LUNCH,
        prepTimeMinutes = 20,
        servings = 2,
        ingredients = listOf(Ingredient("Składnik", 1.0, "szt.")),
        instructions = listOf("Krok 1")
    )

    @Test
    fun `assignMeal replaces existing recipe in the same slot`() = runTest {
        val repo = MealPlanRepositoryImpl(FakeMealPlanDao())

        repo.assignMeal("2026-11-30", MealType.LUNCH, recipe("r1", "Makaron"))
        repo.assignMeal("2026-11-30", MealType.LUNCH, recipe("r2", "Risotto"))

        val plans = repo.getMealPlansInRange("2026-11-30", "2026-12-06")
        assertEquals(1, plans.size)
        assertEquals("r2", plans.first().recipeId)
        assertEquals("Risotto", plans.first().recipeTitle)
    }

    @Test
    fun `observeMealPlansInRange filters dates and clearWeek clears only range`() = runTest {
        val repo = MealPlanRepositoryImpl(FakeMealPlanDao())

        repo.assignMeal("2026-11-30", MealType.BREAKFAST, recipe("r1", "Owsianka"))
        repo.assignMeal("2026-12-02", MealType.DINNER, recipe("r2", "Sałatka"))
        repo.assignMeal("2026-12-10", MealType.LUNCH, recipe("r3", "Zupa"))

        val weekPlans = repo.observeMealPlansInRange("2026-11-30", "2026-12-06").first()
        assertEquals(2, weekPlans.size)

        repo.removeMeal(weekPlans.first().id)
        assertEquals(1, repo.getMealPlansInRange("2026-11-30", "2026-12-06").size)

        repo.clearWeek("2026-11-30", "2026-12-06")
        assertTrue(repo.getMealPlansInRange("2026-11-30", "2026-12-06").isEmpty())
        assertEquals(1, repo.getMealPlansInRange("2026-12-07", "2026-12-13").size)
    }
}
