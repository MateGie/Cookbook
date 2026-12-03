package com.example.cookbook.domain.repository

data class SyncSummary(
    val recipesSynced: Int,
    val mealPlansSynced: Int,
    val shoppingItemsSynced: Int,
    val syncedAtMillis: Long
)

interface SyncRepository {
    suspend fun syncAll(): Result<SyncSummary>
}