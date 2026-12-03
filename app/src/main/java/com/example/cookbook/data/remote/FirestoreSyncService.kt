package com.example.cookbook.data.remote

import com.example.cookbook.data.local.PreferencesStorage
import com.example.cookbook.data.local.dao.MealPlanDao
import com.example.cookbook.data.local.dao.RecipeDao
import com.example.cookbook.data.local.dao.ShoppingListDao
import com.example.cookbook.data.local.entity.MealPlanEntity
import com.example.cookbook.data.local.entity.RecipeEntity
import com.example.cookbook.data.local.entity.ShoppingItemEntity
import com.example.cookbook.domain.model.Ingredient
import com.example.cookbook.domain.model.MealType
import com.example.cookbook.domain.model.RecipeCategory
import com.example.cookbook.domain.repository.AuthRepository
import com.example.cookbook.domain.repository.SyncRepository
import com.example.cookbook.domain.repository.SyncSummary
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await

class FirestoreSyncService(
    private val authRepository: AuthRepository,
    private val recipeDao: RecipeDao,
    private val mealPlanDao: MealPlanDao,
    private val shoppingListDao: ShoppingListDao,
    private val preferences: PreferencesStorage,
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : SyncRepository {

    override suspend fun syncAll(): Result<SyncSummary> {
        val user = authRepository.currentUser.value
            ?: return Result.failure(IllegalStateException("Zaloguj się, aby zsynchronizować dane"))

        return try {
            val userDoc = firestore.collection(COLLECTION_USERS).document(user.uid)

            val recipesCount = syncRecipes(userDoc.collection(COLLECTION_RECIPES))
            val mealPlansCount = syncMealPlans(userDoc.collection(COLLECTION_MEAL_PLANS))
            val shoppingCount = syncShoppingItems(userDoc.collection(COLLECTION_SHOPPING_ITEMS))

            val now = System.currentTimeMillis()
            preferences.setLastSyncTimestamp(now)

            Result.success(
                SyncSummary(
                    recipesSynced = recipesCount,
                    mealPlansSynced = mealPlansCount,
                    shoppingItemsSynced = shoppingCount,
                    syncedAtMillis = now
                )
            )
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "Błąd synchronizacji z chmurą", e))
        }
    }

    private suspend fun syncRecipes(collection: CollectionReference): Int {
        val localRecipes = recipeDao.observeAll().first().associateBy { it.id }
        val remoteSnapshots = collection.get().await().documents
        val remoteRecipes = remoteSnapshots.mapNotNull { it.toRecipeEntity() }.associateBy { it.id }

        val allIds = localRecipes.keys + remoteRecipes.keys
        val batch = firestore.batch()
        var hasBatchWrites = false

        for (id in allIds) {
            val local = localRecipes[id]
            val remote = remoteRecipes[id]
            when {
                local != null && (remote == null || local.updatedAt > remote.updatedAt) -> {
                    batch.set(collection.document(id), local.toFirestoreMap())
                    hasBatchWrites = true
                }
                remote != null && (local == null || remote.updatedAt > local.updatedAt) -> {
                    recipeDao.upsert(remote)
                }
            }
        }

        if (hasBatchWrites) {
            batch.commit().await()
        }
        return allIds.size
    }

    private suspend fun syncMealPlans(collection: CollectionReference): Int {
        val localPlans = mealPlanDao.getInRange(MIN_DATE, MAX_DATE).associateBy { it.id }
        val remoteSnapshots = collection.get().await().documents
        val remotePlans = remoteSnapshots.mapNotNull { it.toMealPlanEntity() }.associateBy { it.id }

        val allIds = localPlans.keys + remotePlans.keys
        val batch = firestore.batch()
        var hasBatchWrites = false

        for (id in allIds) {
            val local = localPlans[id]
            val remote = remotePlans[id]
            when {
                local != null && (remote == null || local.updatedAt > remote.updatedAt) -> {
                    batch.set(collection.document(id), local.toFirestoreMap())
                    hasBatchWrites = true
                }
                remote != null && (local == null || remote.updatedAt > local.updatedAt) -> {
                    if (recipeDao.getById(remote.recipeId) != null) {
                        mealPlanDao.deleteBySlot(remote.date, remote.mealType)
                        mealPlanDao.upsert(remote)
                    }
                }
            }
        }

        if (hasBatchWrites) {
            batch.commit().await()
        }
        return allIds.size
    }

    private suspend fun syncShoppingItems(collection: CollectionReference): Int {
        val localItems = shoppingListDao.observeAll().first().associateBy { it.id }
        val remoteSnapshots = collection.get().await().documents
        val remoteItems = remoteSnapshots.mapNotNull { it.toShoppingItemEntity() }.associateBy { it.id }

        val allIds = localItems.keys + remoteItems.keys
        val batch = firestore.batch()
        var hasBatchWrites = false

        for (id in allIds) {
            val local = localItems[id]
            val remote = remoteItems[id]
            when {
                local != null && (remote == null || local.updatedAt > remote.updatedAt) -> {
                    batch.set(collection.document(id), local.toFirestoreMap())
                    hasBatchWrites = true
                }
                remote != null && (local == null || remote.updatedAt > local.updatedAt) -> {
                    shoppingListDao.upsert(remote)
                }
            }
        }

        if (hasBatchWrites) {
            batch.commit().await()
        }
        return allIds.size
    }

    private fun RecipeEntity.toFirestoreMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "title" to title,
        "description" to description,
        "category" to category.name,
        "prepTimeMinutes" to prepTimeMinutes,
        "servings" to servings,
        "difficulty" to difficulty,
        "ingredients" to ingredients.map {
            mapOf("name" to it.name, "amount" to it.amount, "unit" to it.unit)
        },
        "instructions" to instructions,
        "isFavorite" to isFavorite,
        "isUserCreated" to isUserCreated,
        "updatedAt" to updatedAt
    )

    private fun DocumentSnapshot.toRecipeEntity(): RecipeEntity? {
        val title = getString("title") ?: return null
        val categoryName = getString("category") ?: RecipeCategory.LUNCH.name
        val category = RecipeCategory.entries.firstOrNull { it.name == categoryName } ?: RecipeCategory.LUNCH

        val rawIngredients = get("ingredients") as? List<*> ?: emptyList<Any>()
        val ingredients = rawIngredients.mapNotNull { entry ->
            val map = entry as? Map<*, *> ?: return@mapNotNull null
            val name = map["name"] as? String ?: return@mapNotNull null
            val amount = (map["amount"] as? Number)?.toDouble() ?: 0.0
            val unit = map["unit"] as? String ?: ""
            Ingredient(name = name, amount = amount, unit = unit)
        }

        val rawInstructions = get("instructions") as? List<*> ?: emptyList<Any>()
        val instructions = rawInstructions.mapNotNull { it as? String }

        return RecipeEntity(
            id = getString("id") ?: id,
            title = title,
            description = getString("description").orEmpty(),
            category = category,
            prepTimeMinutes = (getLong("prepTimeMinutes") ?: 15L).toInt(),
            servings = (getLong("servings") ?: 2L).toInt(),
            difficulty = getString("difficulty") ?: "Średni",
            ingredients = ingredients,
            instructions = instructions,
            isFavorite = getBoolean("isFavorite") ?: false,
            isUserCreated = getBoolean("isUserCreated") ?: false,
            updatedAt = getLong("updatedAt") ?: 0L
        )
    }

    private fun MealPlanEntity.toFirestoreMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "date" to date,
        "mealType" to mealType.name,
        "recipeId" to recipeId,
        "recipeTitle" to recipeTitle,
        "updatedAt" to updatedAt
    )

    private fun DocumentSnapshot.toMealPlanEntity(): MealPlanEntity? {
        val date = getString("date") ?: return null
        val recipeId = getString("recipeId") ?: return null
        val recipeTitle = getString("recipeTitle") ?: return null
        val mealTypeName = getString("mealType") ?: MealType.LUNCH.name
        val mealType = MealType.entries.firstOrNull { it.name == mealTypeName } ?: MealType.LUNCH

        return MealPlanEntity(
            id = getString("id") ?: id,
            date = date,
            mealType = mealType,
            recipeId = recipeId,
            recipeTitle = recipeTitle,
            updatedAt = getLong("updatedAt") ?: 0L
        )
    }

    private fun ShoppingItemEntity.toFirestoreMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "name" to name,
        "amount" to amount,
        "unit" to unit,
        "isPurchased" to isPurchased,
        "recipeSourceId" to recipeSourceId,
        "updatedAt" to updatedAt
    )

    private fun DocumentSnapshot.toShoppingItemEntity(): ShoppingItemEntity? {
        val name = getString("name") ?: return null
        return ShoppingItemEntity(
            id = getString("id") ?: id,
            name = name,
            amount = getDouble("amount") ?: 1.0,
            unit = getString("unit") ?: "szt.",
            isPurchased = getBoolean("isPurchased") ?: false,
            recipeSourceId = getString("recipeSourceId"),
            updatedAt = getLong("updatedAt") ?: 0L
        )
    }

    private companion object {
        const val COLLECTION_USERS = "users"
        const val COLLECTION_RECIPES = "recipes"
        const val COLLECTION_MEAL_PLANS = "meal_plans"
        const val COLLECTION_SHOPPING_ITEMS = "shopping_items"
        const val MIN_DATE = "1970-01-01"
        const val MAX_DATE = "2100-12-31"
    }
}