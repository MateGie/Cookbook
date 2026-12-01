package com.example.cookbook.domain.model

data class Recipe(
    val id: String,
    val title: String,
    val description: String,
    val category: RecipeCategory,
    val prepTimeMinutes: Int,
    val servings: Int,
    val difficulty: String = "Średni",
    val ingredients: List<Ingredient>,
    val instructions: List<String>,
    val isFavorite: Boolean = false,
    val isUserCreated: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)
