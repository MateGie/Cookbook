package com.example.cookbook.testing

import com.example.cookbook.domain.model.MealPlan
import com.example.cookbook.domain.model.MealType
import com.example.cookbook.domain.model.Recipe
import com.example.cookbook.domain.model.RecipeHistoryEntry
import com.example.cookbook.domain.model.ShoppingItem
import com.example.cookbook.domain.repository.MealPlanRepository
import com.example.cookbook.domain.repository.RecipeRepository
import com.example.cookbook.domain.repository.ShoppingListRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.util.UUID

class FakeRecipeRepository(initialRecipes: List<Recipe> = emptyList()) : RecipeRepository {

    private val recipesFlow = MutableStateFlow(initialRecipes)
    private val historyFlow = MutableStateFlow<List<RecipeHistoryEntry>>(emptyList())

    override fun observeAllRecipes(): Flow<List<Recipe>> = recipesFlow

    override fun observeFavoriteRecipes(): Flow<List<Recipe>> =
        recipesFlow.map { list -> list.filter { it.isFavorite } }

    override fun observeRecipeById(id: String): Flow<Recipe?> =
        recipesFlow.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun getRecipeById(id: String): Recipe? =
        recipesFlow.value.firstOrNull { it.id == id }

    override suspend fun upsertRecipe(recipe: Recipe) {
        val current = recipesFlow.value.filterNot { it.id == recipe.id }
        recipesFlow.value = listOf(recipe) + current
    }

    override suspend fun deleteRecipe(id: String) {
        recipesFlow.value = recipesFlow.value.filterNot { it.id == id }
    }

    override suspend fun setFavorite(id: String, isFavorite: Boolean) {
        recipesFlow.value = recipesFlow.value.map {
            if (it.id == id) it.copy(isFavorite = isFavorite) else it
        }
    }

    override fun observeHistory(): Flow<List<RecipeHistoryEntry>> = historyFlow

    override suspend fun recordHistory(recipe: Recipe) {
        val entry = RecipeHistoryEntry(
            id = UUID.randomUUID().toString(),
            recipeId = recipe.id,
            recipeTitle = recipe.title,
            category = recipe.category
        )
        historyFlow.value = listOf(entry) + historyFlow.value.filterNot { it.recipeId == recipe.id }
    }

    override suspend fun clearHistory() {
        historyFlow.value = emptyList()
    }
}

class FakeShoppingListRepository : ShoppingListRepository {

    private val itemsFlow = MutableStateFlow<List<ShoppingItem>>(emptyList())

    override fun observeShoppingItems(): Flow<List<ShoppingItem>> = itemsFlow

    override suspend fun addOrMergeItem(
        name: String,
        amount: Double,
        unit: String,
        recipeSourceId: String?
    ) {
        val item = ShoppingItem(
            id = UUID.randomUUID().toString(),
            name = name,
            amount = amount,
            unit = unit,
            recipeSourceId = recipeSourceId
        )
        itemsFlow.value = itemsFlow.value + item
    }

    override suspend fun addIngredientsFromRecipes(recipes: List<Recipe>) {
        val added = recipes.flatMap { recipe ->
            recipe.ingredients.map { ing ->
                ShoppingItem(
                    id = UUID.randomUUID().toString(),
                    name = ing.name,
                    amount = ing.amount,
                    unit = ing.unit,
                    recipeSourceId = recipe.id
                )
            }
        }
        itemsFlow.value = itemsFlow.value + added
    }

    override suspend fun togglePurchased(id: String, isPurchased: Boolean) {
        itemsFlow.value = itemsFlow.value.map {
            if (it.id == id) it.copy(isPurchased = isPurchased) else it
        }
    }

    override suspend fun deleteItem(id: String) {
        itemsFlow.value = itemsFlow.value.filterNot { it.id == id }
    }

    override suspend fun clearPurchased() {
        itemsFlow.value = itemsFlow.value.filterNot { it.isPurchased }
    }

    override suspend fun clearAll() {
        itemsFlow.value = emptyList()
    }
}

class FakeMealPlanRepository : MealPlanRepository {

    private val plansFlow = MutableStateFlow<List<MealPlan>>(emptyList())

    override fun observeMealPlansInRange(
        startDate: String,
        endDate: String
    ): Flow<List<MealPlan>> =
        plansFlow.map { list -> list.filter { it.date in startDate..endDate }.sortedBy { it.date } }

    override suspend fun getMealPlansInRange(
        startDate: String,
        endDate: String
    ): List<MealPlan> =
        plansFlow.value.filter { it.date in startDate..endDate }.sortedBy { it.date }

    override suspend fun assignMeal(
        date: String,
        mealType: MealType,
        recipe: Recipe
    ) {
        val cleaned = plansFlow.value.filterNot { it.date == date && it.mealType == mealType }
        plansFlow.value = cleaned + MealPlan(
            id = UUID.randomUUID().toString(),
            date = date,
            mealType = mealType,
            recipeId = recipe.id,
            recipeTitle = recipe.title
        )
    }

    override suspend fun removeMeal(mealPlanId: String) {
        plansFlow.value = plansFlow.value.filterNot { it.id == mealPlanId }
    }

    override suspend fun clearWeek(startDate: String, endDate: String) {
        plansFlow.value = plansFlow.value.filterNot { it.date in startDate..endDate }
    }
}