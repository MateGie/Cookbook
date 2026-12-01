package com.example.cookbook.data.repository

import com.example.cookbook.data.local.dao.ShoppingListDao
import com.example.cookbook.data.local.entity.ShoppingItemEntity
import com.example.cookbook.domain.model.Ingredient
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

class ShoppingListRepositoryImplTest {

    private class FakeShoppingListDao : ShoppingListDao {
        private val items = MutableStateFlow<Map<String, ShoppingItemEntity>>(emptyMap())

        override fun observeAll(): Flow<List<ShoppingItemEntity>> =
            items.map { map ->
                map.values.sortedWith(
                    compareBy<ShoppingItemEntity> { it.isPurchased }
                        .thenByDescending { it.updatedAt }
                )
            }

        override suspend fun getUnpurchased(): List<ShoppingItemEntity> =
            items.value.values.filterNot { it.isPurchased }

        override suspend fun upsert(item: ShoppingItemEntity) {
            items.value = items.value + (item.id to item)
        }

        override suspend fun upsertAll(items: List<ShoppingItemEntity>) {
            val next = this.items.value.toMutableMap()
            items.forEach { next[it.id] = it }
            this.items.value = next
        }

        override suspend fun updatePurchased(id: String, isPurchased: Boolean, updatedAt: Long) {
            val existing = items.value[id] ?: return
            items.value = items.value + (id to existing.copy(isPurchased = isPurchased, updatedAt = updatedAt))
        }

        override suspend fun deleteById(id: String) {
            items.value = items.value - id
        }

        override suspend fun deletePurchased() {
            items.value = items.value.filterValues { !it.isPurchased }
        }

        override suspend fun deleteAll() {
            items.value = emptyMap()
        }
    }

    @Test
    fun `addOrMergeItem merges unpurchased items case-insensitively and ignores invalid inputs`() = runTest {
        val repo = ShoppingListRepositoryImpl(FakeShoppingListDao())

        repo.addOrMergeItem("  ", 1.0, "szt.")
        repo.addOrMergeItem("Mleko", 0.0, "ml")
        assertTrue(repo.observeShoppingItems().first().isEmpty())

        repo.addOrMergeItem("Jajka", 4.0, "szt.")
        repo.addOrMergeItem("jajka", 2.0, "SZT.")

        val items = repo.observeShoppingItems().first()
        assertEquals(1, items.size)
        assertEquals(6.0, items.first().amount, 0.001)
    }

    @Test
    fun `addOrMergeItem creates separate entry if existing item is already purchased`() = runTest {
        val repo = ShoppingListRepositoryImpl(FakeShoppingListDao())

        repo.addOrMergeItem("Masło", 100.0, "g")
        val firstId = repo.observeShoppingItems().first().first().id
        repo.togglePurchased(firstId, true)

        repo.addOrMergeItem("Masło", 50.0, "g")
        val items = repo.observeShoppingItems().first()
        assertEquals(2, items.size)
        assertEquals(50.0, items.first { !it.isPurchased }.amount, 0.001)
    }

    @Test
    fun `addIngredientsFromRecipes aggregates matching ingredients across recipes`() = runTest {
        val repo = ShoppingListRepositoryImpl(FakeShoppingListDao())
        val r1 = Recipe(
            id = "r1",
            title = "Śniadanie",
            description = "",
            category = RecipeCategory.BREAKFAST,
            prepTimeMinutes = 10,
            servings = 1,
            ingredients = listOf(
                Ingredient("Jajka", 2.0, "szt."),
                Ingredient("Mleko", 100.0, "ml")
            ),
            instructions = listOf("Krok 1")
        )
        val r2 = Recipe(
            id = "r2",
            title = "Deser",
            description = "",
            category = RecipeCategory.DESSERT,
            prepTimeMinutes = 20,
            servings = 2,
            ingredients = listOf(
                Ingredient("jajka", 3.0, "szt."),
                Ingredient("Mąka", 200.0, "g")
            ),
            instructions = listOf("Krok 1")
        )

        repo.addIngredientsFromRecipes(listOf(r1, r2))

        val items = repo.observeShoppingItems().first()
        assertEquals(3, items.size)
        assertEquals(5.0, items.first { it.name.equals("Jajka", ignoreCase = true) }.amount, 0.001)
        assertEquals(100.0, items.first { it.name == "Mleko" }.amount, 0.001)
        assertEquals(200.0, items.first { it.name == "Mąka" }.amount, 0.001)
    }

    @Test
    fun `clearPurchased and clearAll work correctly`() = runTest {
        val repo = ShoppingListRepositoryImpl(FakeShoppingListDao())

        repo.addOrMergeItem("Chleb", 1.0, "szt.")
        repo.addOrMergeItem("Ser", 200.0, "g")
        val all = repo.observeShoppingItems().first()
        val chleb = all.first { it.name == "Chleb" }
        repo.togglePurchased(chleb.id, true)

        repo.clearPurchased()
        val remaining = repo.observeShoppingItems().first()
        assertEquals(1, remaining.size)
        assertEquals("Ser", remaining.first().name)

        repo.clearAll()
        assertTrue(repo.observeShoppingItems().first().isEmpty())
    }
}
