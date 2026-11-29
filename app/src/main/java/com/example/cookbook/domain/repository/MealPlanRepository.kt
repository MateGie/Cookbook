package com.example.cookbook.domain.repository

import com.example.cookbook.domain.model.MealPlan
import com.example.cookbook.domain.model.MealType
import com.example.cookbook.domain.model.Recipe
import kotlinx.coroutines.flow.Flow

interface MealPlanRepository {
    fun observeMealPlansInRange(startDate: String, endDate: String): Flow<List<MealPlan>>
    suspend fun getMealPlansInRange(startDate: String, endDate: String): List<MealPlan>
    suspend fun assignMeal(date: String, mealType: MealType, recipe: Recipe)
    suspend fun removeMeal(mealPlanId: String)
    suspend fun clearWeek(startDate: String, endDate: String)
}
