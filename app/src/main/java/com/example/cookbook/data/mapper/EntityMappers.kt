package com.example.cookbook.data.mapper

import com.example.cookbook.data.local.entity.MealPlanEntity
import com.example.cookbook.data.local.entity.RecipeEntity
import com.example.cookbook.data.local.entity.RecipeHistoryEntity
import com.example.cookbook.data.local.entity.ShoppingItemEntity
import com.example.cookbook.domain.model.MealPlan
import com.example.cookbook.domain.model.Recipe
import com.example.cookbook.domain.model.RecipeHistoryEntry
import com.example.cookbook.domain.model.ShoppingItem

fun RecipeEntity.toDomain(): Recipe = Recipe(
    id = id,
    title = title,
    description = description,
    category = category,
    prepTimeMinutes = prepTimeMinutes,
    servings = servings,
    difficulty = difficulty,
    ingredients = ingredients,
    instructions = instructions,
    isFavorite = isFavorite,
    isUserCreated = isUserCreated,
    updatedAt = updatedAt
)

fun Recipe.toEntity(): RecipeEntity = RecipeEntity(
    id = id,
    title = title,
    description = description,
    category = category,
    prepTimeMinutes = prepTimeMinutes,
    servings = servings,
    difficulty = difficulty,
    ingredients = ingredients,
    instructions = instructions,
    isFavorite = isFavorite,
    isUserCreated = isUserCreated,
    updatedAt = updatedAt
)

fun MealPlanEntity.toDomain(): MealPlan = MealPlan(
    id = id,
    date = date,
    mealType = mealType,
    recipeId = recipeId,
    recipeTitle = recipeTitle,
    updatedAt = updatedAt
)

fun MealPlan.toEntity(): MealPlanEntity = MealPlanEntity(
    id = id,
    date = date,
    mealType = mealType,
    recipeId = recipeId,
    recipeTitle = recipeTitle,
    updatedAt = updatedAt
)

fun ShoppingItemEntity.toDomain(): ShoppingItem = ShoppingItem(
    id = id,
    name = name,
    amount = amount,
    unit = unit,
    isPurchased = isPurchased,
    recipeSourceId = recipeSourceId,
    updatedAt = updatedAt
)

fun ShoppingItem.toEntity(): ShoppingItemEntity = ShoppingItemEntity(
    id = id,
    name = name,
    amount = amount,
    unit = unit,
    isPurchased = isPurchased,
    recipeSourceId = recipeSourceId,
    updatedAt = updatedAt
)

fun RecipeHistoryEntity.toDomain(): RecipeHistoryEntry = RecipeHistoryEntry(
    id = id,
    recipeId = recipeId,
    recipeTitle = recipeTitle,
    category = category,
    viewedAt = viewedAt
)
