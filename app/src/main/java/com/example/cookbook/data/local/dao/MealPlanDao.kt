package com.example.cookbook.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.cookbook.data.local.entity.MealPlanEntity
import com.example.cookbook.domain.model.MealType
import kotlinx.coroutines.flow.Flow

@Dao
interface MealPlanDao {
    @Query("SELECT * FROM meal_plans WHERE date BETWEEN :startDate AND :endDate ORDER BY date ASC")
    fun observeInRange(startDate: String, endDate: String): Flow<List<MealPlanEntity>>

    @Query("SELECT * FROM meal_plans WHERE date BETWEEN :startDate AND :endDate ORDER BY date ASC")
    suspend fun getInRange(startDate: String, endDate: String): List<MealPlanEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(mealPlan: MealPlanEntity)

    @Query("DELETE FROM meal_plans WHERE date = :date AND mealType = :mealType")
    suspend fun deleteBySlot(date: String, mealType: MealType)

    @Query("DELETE FROM meal_plans WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM meal_plans WHERE date BETWEEN :startDate AND :endDate")
    suspend fun clearRange(startDate: String, endDate: String)
}
