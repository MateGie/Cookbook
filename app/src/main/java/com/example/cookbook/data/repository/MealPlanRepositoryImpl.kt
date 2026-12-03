package com.example.cookbook.data.repository

import com.example.cookbook.data.local.dao.MealPlanDao
import com.example.cookbook.data.local.entity.MealPlanEntity
import com.example.cookbook.data.mapper.toDomain
import com.example.cookbook.data.remote.RemoteSyncHandler
import com.example.cookbook.domain.model.MealPlan
import com.example.cookbook.domain.model.MealType
import com.example.cookbook.domain.model.Recipe
import com.example.cookbook.domain.repository.MealPlanRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class MealPlanRepositoryImpl(
    private val mealPlanDao: MealPlanDao,
    private val remoteSyncHandler: RemoteSyncHandler? = null
) : MealPlanRepository {

    override fun observeMealPlansInRange(startDate: String, endDate: String): Flow<List<MealPlan>> =
        mealPlanDao.observeInRange(startDate, endDate).map { list -> list.map { it.toDomain() } }

    override suspend fun getMealPlansInRange(startDate: String, endDate: String): List<MealPlan> =
        mealPlanDao.getInRange(startDate, endDate).map { it.toDomain() }

    override suspend fun assignMeal(date: String, mealType: MealType, recipe: Recipe) {
        val replacedIds = if (remoteSyncHandler != null) {
            mealPlanDao.getInRange(date, date)
                .filter { it.mealType == mealType }
                .map { it.id }
        } else {
            emptyList()
        }
        val entity = MealPlanEntity(
            id = UUID.randomUUID().toString(),
            date = date,
            mealType = mealType,
            recipeId = recipe.id,
            recipeTitle = recipe.title,
            updatedAt = System.currentTimeMillis()
        )
        mealPlanDao.deleteBySlot(date = date, mealType = mealType)
        mealPlanDao.upsert(entity)
        if (replacedIds.isNotEmpty()) {
            remoteSyncHandler?.deleteMealPlans(replacedIds)
        }
        remoteSyncHandler?.upsertMealPlan(entity)
    }

    override suspend fun removeMeal(mealPlanId: String) {
        mealPlanDao.deleteById(mealPlanId)
        remoteSyncHandler?.deleteMealPlans(listOf(mealPlanId))
    }

    override suspend fun clearWeek(startDate: String, endDate: String) {
        val removedIds = if (remoteSyncHandler != null) {
            mealPlanDao.getInRange(startDate, endDate).map { it.id }
        } else {
            emptyList()
        }
        mealPlanDao.clearRange(startDate, endDate)
        if (removedIds.isNotEmpty()) {
            remoteSyncHandler?.deleteMealPlans(removedIds)
        }
    }
}