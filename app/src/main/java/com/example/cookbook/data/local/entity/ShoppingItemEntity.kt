package com.example.cookbook.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "shopping_items")
data class ShoppingItemEntity(
    @PrimaryKey val id: String,
    val name: String,
    val amount: Double,
    val unit: String,
    val isPurchased: Boolean,
    val recipeSourceId: String?,
    val updatedAt: Long
)
