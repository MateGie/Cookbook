package com.example.cookbook.di

import android.content.Context
import com.example.cookbook.data.local.CookbookDatabase
import com.example.cookbook.data.repository.MealPlanRepositoryImpl
import com.example.cookbook.data.repository.RecipeRepositoryImpl
import com.example.cookbook.data.repository.ShoppingListRepositoryImpl
import com.example.cookbook.domain.repository.MealPlanRepository
import com.example.cookbook.domain.repository.RecipeRepository
import com.example.cookbook.domain.repository.ShoppingListRepository

class AppContainer(context: Context) {

    private val database: CookbookDatabase by lazy {
        CookbookDatabase.getInstance(context)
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
}
