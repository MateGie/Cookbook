package com.example.cookbook.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.cookbook.domain.model.Ingredient
import com.example.cookbook.domain.model.RecipeCategory

@Entity(tableName = "recipes")
data class RecipeEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val category: RecipeCategory,
    val prepTimeMinutes: Int,
    val servings: Int,
    val difficulty: String,
    val ingredients: List<Ingredient>,
    val instructions: List<String>,
    val isFavorite: Boolean,
    val isUserCreated: Boolean,
    val updatedAt: Long
)
