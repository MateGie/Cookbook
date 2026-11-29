package com.example.cookbook.domain.model

data class ShoppingItem(
    val id: String,
    val name: String,
    val amount: Double,
    val unit: String,
    val isPurchased: Boolean = false,
    val recipeSourceId: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
)
