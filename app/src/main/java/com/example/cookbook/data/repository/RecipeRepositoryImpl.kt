package com.example.cookbook.data.repository

import com.example.cookbook.data.local.SeedData
import com.example.cookbook.data.local.dao.RecipeDao
import com.example.cookbook.data.local.dao.RecipeHistoryDao
import com.example.cookbook.data.local.entity.RecipeHistoryEntity
import com.example.cookbook.data.mapper.toDomain
import com.example.cookbook.data.mapper.toEntity
import com.example.cookbook.data.remote.RemoteSyncHandler
import com.example.cookbook.domain.model.Recipe
import com.example.cookbook.domain.model.RecipeHistoryEntry
import com.example.cookbook.domain.repository.RecipeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class RecipeRepositoryImpl(
    private val recipeDao: RecipeDao,
    private val historyDao: RecipeHistoryDao,
    private val remoteSyncHandler: RemoteSyncHandler? = null
) : RecipeRepository {

    suspend fun ensureSeeded() {
        if (recipeDao.count() == 0) {
            recipeDao.insertAllIgnore(SeedData.initialRecipes())
        }
    }

    override fun observeAllRecipes(): Flow<List<Recipe>> =
        recipeDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override fun observeFavoriteRecipes(): Flow<List<Recipe>> =
        recipeDao.observeFavorites().map { entities -> entities.map { it.toDomain() } }

    override fun observeRecipeById(id: String): Flow<Recipe?> =
        recipeDao.observeById(id).map { it?.toDomain() }

    override suspend fun getRecipeById(id: String): Recipe? =
        recipeDao.getById(id)?.toDomain()

    override suspend fun upsertRecipe(recipe: Recipe) {
        val entity = recipe.copy(updatedAt = System.currentTimeMillis()).toEntity()
        recipeDao.upsert(entity)
        remoteSyncHandler?.upsertRecipe(entity)
    }

    override suspend fun deleteRecipe(id: String) {
        recipeDao.deleteById(id)
        remoteSyncHandler?.deleteRecipe(id)
    }

    override suspend fun setFavorite(id: String, isFavorite: Boolean) {
        recipeDao.updateFavorite(id = id, isFavorite = isFavorite, updatedAt = System.currentTimeMillis())
        if (remoteSyncHandler != null) {
            recipeDao.getById(id)?.let { updated ->
                remoteSyncHandler.upsertRecipe(updated)
            }
        }
    }

    override fun observeHistory(): Flow<List<RecipeHistoryEntry>> =
        historyDao.observeRecent().map { entries -> entries.map { it.toDomain() } }

    override suspend fun recordHistory(recipe: Recipe) {
        historyDao.upsert(
            RecipeHistoryEntity(
                id = UUID.randomUUID().toString(),
                recipeId = recipe.id,
                recipeTitle = recipe.title,
                category = recipe.category,
                viewedAt = System.currentTimeMillis()
            )
        )
    }

    override suspend fun clearHistory() {
        historyDao.clearAll()
    }
}