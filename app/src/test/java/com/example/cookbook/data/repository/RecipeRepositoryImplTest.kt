package com.example.cookbook.data.repository

import com.example.cookbook.data.local.dao.RecipeDao
import com.example.cookbook.data.local.dao.RecipeHistoryDao
import com.example.cookbook.data.local.entity.RecipeEntity
import com.example.cookbook.data.local.entity.RecipeHistoryEntity
import com.example.cookbook.domain.model.Ingredient
import com.example.cookbook.domain.model.Recipe
import com.example.cookbook.domain.model.RecipeCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipeRepositoryImplTest {

    private class FakeRecipeDao : RecipeDao {
        private val store = MutableStateFlow<Map<String, RecipeEntity>>(emptyMap())

        override fun observeAll(): Flow<List<RecipeEntity>> =
            store.map { it.values.sortedByDescending { entity -> entity.updatedAt } }

        override fun observeFavorites(): Flow<List<RecipeEntity>> =
            store.map { map ->
                map.values.filter { it.isFavorite }.sortedByDescending { it.updatedAt }
            }

        override fun observeById(id: String): Flow<RecipeEntity?> =
            store.map { it[id] }

        override suspend fun getById(id: String): RecipeEntity? = store.value[id]

        override suspend fun count(): Int = store.value.size

        override suspend fun upsert(recipe: RecipeEntity) {
            store.value = store.value + (recipe.id to recipe)
        }

        override suspend fun insertAllIgnore(recipes: List<RecipeEntity>) {
            val next = store.value.toMutableMap()
            recipes.forEach { recipe ->
                next.putIfAbsent(recipe.id, recipe)
            }
            store.value = next
        }

        override suspend fun deleteById(id: String) {
            store.value = store.value - id
        }

        override suspend fun updateFavorite(id: String, isFavorite: Boolean, updatedAt: Long) {
            val existing = store.value[id] ?: return
            store.value = store.value + (id to existing.copy(isFavorite = isFavorite, updatedAt = updatedAt))
        }
    }

    private class FakeRecipeHistoryDao : RecipeHistoryDao {
        private val entries = MutableStateFlow<List<RecipeHistoryEntity>>(emptyList())

        override fun observeRecent(): Flow<List<RecipeHistoryEntity>> =
            entries.map { it.sortedByDescending { e -> e.viewedAt }.take(30) }

        override suspend fun upsert(entry: RecipeHistoryEntity) {
            entries.value = entries.value.filterNot { it.recipeId == entry.recipeId } + entry
        }

        override suspend fun clearAll() {
            entries.value = emptyList()
        }
    }

    private fun sampleRecipe(id: String = "r1", title: String = "Zupa pomidorowa") = Recipe(
        id = id,
        title = title,
        description = "Klasyczna zupa",
        category = RecipeCategory.LUNCH,
        prepTimeMinutes = 25,
        servings = 4,
        ingredients = listOf(Ingredient("Pomidory", 500.0, "g")),
        instructions = listOf("Ugotuj pomidory"),
        isFavorite = false,
        isUserCreated = true
    )

    @Test
    fun `ensureSeeded populates empty database and is idempotent`() = runTest {
        val repo = RecipeRepositoryImpl(FakeRecipeDao(), FakeRecipeHistoryDao())

        repo.ensureSeeded()
        val firstCount = repo.observeAllRecipes().first().size
        assertTrue(firstCount >= 8)

        repo.upsertRecipe(sampleRecipe(id = "custom-1"))
        repo.ensureSeeded()
        assertEquals(firstCount + 1, repo.observeAllRecipes().first().size)
    }

    @Test
    fun `upsert, getById, setFavorite and delete work as expected`() = runTest {
        val repo = RecipeRepositoryImpl(FakeRecipeDao(), FakeRecipeHistoryDao())
        val recipe = sampleRecipe()

        repo.upsertRecipe(recipe)
        assertNotNull(repo.getRecipeById("r1"))
        assertFalse(repo.observeRecipeById("r1").first()!!.isFavorite)

        repo.setFavorite("r1", true)
        assertTrue(repo.observeRecipeById("r1").first()!!.isFavorite)
        assertEquals(1, repo.observeFavoriteRecipes().first().size)

        repo.deleteRecipe("r1")
        assertNull(repo.getRecipeById("r1"))
    }

    @Test
    fun `recordHistory deduplicates by recipeId and clearHistory removes all entries`() = runTest {
        val repo = RecipeRepositoryImpl(FakeRecipeDao(), FakeRecipeHistoryDao())
        val r1 = sampleRecipe("r1", "Zupa")
        val r2 = sampleRecipe("r2", "Naleśniki")

        repo.recordHistory(r1)
        repo.recordHistory(r2)
        repo.recordHistory(r1)

        val history = repo.observeHistory().first()
        assertEquals(2, history.size)
        assertEquals(setOf("r1", "r2"), history.map { it.recipeId }.toSet())

        repo.clearHistory()
        assertTrue(repo.observeHistory().first().isEmpty())
    }
}
