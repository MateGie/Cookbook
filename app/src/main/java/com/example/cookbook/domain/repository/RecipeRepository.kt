package com.example.cookbook.domain.repository

import com.example.cookbook.domain.model.Recipe
import com.example.cookbook.domain.model.RecipeHistoryEntry
import kotlinx.coroutines.flow.Flow

interface RecipeRepository {
    fun observeAllRecipes(): Flow<List<Recipe>>
    fun observeFavoriteRecipes(): Flow<List<Recipe>>
    fun observeRecipeById(id: String): Flow<Recipe?>
    suspend fun getRecipeById(id: String): Recipe?
    suspend fun upsertRecipe(recipe: Recipe)
    suspend fun deleteRecipe(id: String)
    suspend fun setFavorite(id: String, isFavorite: Boolean)

    fun observeHistory(): Flow<List<RecipeHistoryEntry>>
    suspend fun recordHistory(recipe: Recipe)
    suspend fun clearHistory()
}
