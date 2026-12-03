package com.example.cookbook.di

import android.content.Context
import com.example.cookbook.data.local.CookbookDatabase
import com.example.cookbook.data.local.PreferencesStorage
import com.example.cookbook.data.local.UserPreferences
import com.example.cookbook.data.remote.FirebaseAuthRepository
import com.example.cookbook.data.remote.FirestoreSyncService
import com.example.cookbook.data.repository.MealPlanRepositoryImpl
import com.example.cookbook.data.repository.RecipeRepositoryImpl
import com.example.cookbook.data.repository.ShoppingListRepositoryImpl
import com.example.cookbook.domain.repository.AuthRepository
import com.example.cookbook.domain.repository.MealPlanRepository
import com.example.cookbook.domain.repository.RecipeRepository
import com.example.cookbook.domain.repository.ShoppingListRepository
import com.example.cookbook.domain.repository.SyncRepository

class AppContainer(context: Context) {

    private val database: CookbookDatabase by lazy {
        CookbookDatabase.getInstance(context)
    }

    val userPreferences: PreferencesStorage by lazy {
        UserPreferences(context.applicationContext)
    }

    val recipeRepositoryImpl: RecipeRepositoryImpl by lazy {
        RecipeRepositoryImpl(
            recipeDao = database.recipeDao(),
            historyDao = database.recipeHistoryDao()
        )
    }

    val recipeRepository: RecipeRepository
        get() = recipeRepositoryImpl

    val mealPlanRepository: MealPlanRepository by lazy {
        MealPlanRepositoryImpl(database.mealPlanDao())
    }

    val shoppingListRepository: ShoppingListRepository by lazy {
        ShoppingListRepositoryImpl(database.shoppingListDao())
    }

    val authRepository: AuthRepository by lazy {
        FirebaseAuthRepository()
    }

    val syncRepository: SyncRepository by lazy {
        FirestoreSyncService(
            authRepository = authRepository,
            recipeDao = database.recipeDao(),
            mealPlanDao = database.mealPlanDao(),
            shoppingListDao = database.shoppingListDao(),
            preferences = userPreferences
        )
    }
}