package com.example.cookbook.domain.model

data class RecipeHistoryEntry(
    val id: String,
    val recipeId: String,
    val recipeTitle: String,
    val category: RecipeCategory,
    val viewedAt: Long = System.currentTimeMillis()
)
