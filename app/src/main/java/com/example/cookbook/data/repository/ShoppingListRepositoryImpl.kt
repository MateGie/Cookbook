package com.example.cookbook.data.repository

import com.example.cookbook.data.local.dao.ShoppingListDao
import com.example.cookbook.data.local.entity.ShoppingItemEntity
import com.example.cookbook.data.mapper.toDomain
import com.example.cookbook.data.remote.RemoteSyncHandler
import com.example.cookbook.domain.model.Recipe
import com.example.cookbook.domain.model.ShoppingItem
import com.example.cookbook.domain.repository.ShoppingListRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

class ShoppingListRepositoryImpl(
    private val shoppingListDao: ShoppingListDao,
    private val remoteSyncHandler: RemoteSyncHandler? = null
) : ShoppingListRepository {

    override fun observeShoppingItems(): Flow<List<ShoppingItem>> =
        shoppingListDao.observeAll().map { items -> items.map { it.toDomain() } }

    override suspend fun addOrMergeItem(
        name: String,
        amount: Double,
        unit: String,
        recipeSourceId: String?
    ) {
        val cleanName = name.trim()
        val cleanUnit = unit.trim()
        if (cleanName.isEmpty() || amount <= 0.0) return

        val now = System.currentTimeMillis()
        val existingUnpurchased = shoppingListDao.getUnpurchased()
        val match = existingUnpurchased.firstOrNull {
            it.name.equals(cleanName, ignoreCase = true) &&
                it.unit.equals(cleanUnit, ignoreCase = true)
        }

        val entity = if (match != null) {
            match.copy(
                amount = match.amount + amount,
                updatedAt = now
            )
        } else {
            ShoppingItemEntity(
                id = UUID.randomUUID().toString(),
                name = cleanName,
                amount = amount,
                unit = cleanUnit,
                isPurchased = false,
                recipeSourceId = recipeSourceId,
                updatedAt = now
            )
        }
        shoppingListDao.upsert(entity)
        remoteSyncHandler?.upsertShoppingItems(listOf(entity))
    }

    override suspend fun addIngredientsFromRecipes(recipes: List<Recipe>) {
        if (recipes.isEmpty()) return
        val now = System.currentTimeMillis()
        val currentMap = shoppingListDao.getUnpurchased()
            .associateBy { key(it.name, it.unit) }
            .toMutableMap()
        val touchedKeys = mutableSetOf<String>()

        for (recipe in recipes) {
            for (ingredient in recipe.ingredients) {
                val cleanName = ingredient.name.trim()
                val cleanUnit = ingredient.unit.trim()
                if (cleanName.isEmpty() || ingredient.amount <= 0.0) continue

                val itemKey = key(cleanName, cleanUnit)
                val existing = currentMap[itemKey]
                currentMap[itemKey] = if (existing != null) {
                    existing.copy(
                        amount = existing.amount + ingredient.amount,
                        updatedAt = now
                    )
                } else {
                    ShoppingItemEntity(
                        id = UUID.randomUUID().toString(),
                        name = cleanName,
                        amount = ingredient.amount,
                        unit = cleanUnit,
                        isPurchased = false,
                        recipeSourceId = recipe.id,
                        updatedAt = now
                    )
                }
                touchedKeys.add(itemKey)
            }
        }

        if (currentMap.isNotEmpty()) {
            shoppingListDao.upsertAll(currentMap.values.toList())
        }
        if (remoteSyncHandler != null && touchedKeys.isNotEmpty()) {
            val changedItems = touchedKeys.mapNotNull { currentMap[it] }
            remoteSyncHandler.upsertShoppingItems(changedItems)
        }
    }

    override suspend fun togglePurchased(id: String, isPurchased: Boolean) {
        shoppingListDao.updatePurchased(
            id = id,
            isPurchased = isPurchased,
            updatedAt = System.currentTimeMillis()
        )
        if (remoteSyncHandler != null) {
            val updated = shoppingListDao.observeAll().first().firstOrNull { it.id == id }
            if (updated != null) {
                remoteSyncHandler.upsertShoppingItems(listOf(updated))
            }
        }
    }

    override suspend fun deleteItem(id: String) {
        shoppingListDao.deleteById(id)
        remoteSyncHandler?.deleteShoppingItems(listOf(id))
    }

    override suspend fun clearPurchased() {
        val purchasedIds = if (remoteSyncHandler != null) {
            shoppingListDao.observeAll().first()
                .filter { it.isPurchased }
                .map { it.id }
        } else {
            emptyList()
        }
        shoppingListDao.deletePurchased()
        if (purchasedIds.isNotEmpty()) {
            remoteSyncHandler?.deleteShoppingItems(purchasedIds)
        }
    }

    override suspend fun clearAll() {
        shoppingListDao.deleteAll()
        remoteSyncHandler?.clearAllShoppingItems()
    }

    private fun key(name: String, unit: String): String =
        "${name.trim().lowercase()}|${unit.trim().lowercase()}"
}