package com.example.cookbook.domain.repository

import com.example.cookbook.domain.model.Recipe
import com.example.cookbook.domain.model.ShoppingItem
import kotlinx.coroutines.flow.Flow

interface ShoppingListRepository {
    fun observeShoppingItems(): Flow<List<ShoppingItem>>
    suspend fun addOrMergeItem(
        name: String,
        amount: Double,
        unit: String,
        recipeSourceId: String? = null
    )
    suspend fun addIngredientsFromRecipes(recipes: List<Recipe>)
    suspend fun togglePurchased(id: String, isPurchased: Boolean)
    suspend fun deleteItem(id: String)
    suspend fun clearPurchased()
    suspend fun clearAll()
}
