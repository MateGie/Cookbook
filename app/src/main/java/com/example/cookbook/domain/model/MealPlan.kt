package com.example.cookbook.domain.model

data class MealPlan(
    val id: String,
    val date: String,
    val mealType: MealType,
    val recipeId: String,
    val recipeTitle: String,
    val updatedAt: Long = System.currentTimeMillis()
)
