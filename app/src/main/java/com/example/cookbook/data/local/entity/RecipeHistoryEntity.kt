package com.example.cookbook.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.cookbook.domain.model.RecipeCategory

@Entity(
    tableName = "recipe_history",
    foreignKeys = [
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["recipeId"], unique = true),
        Index(value = ["viewedAt"])
    ]
)
data class RecipeHistoryEntity(
    @PrimaryKey val id: String,
    val recipeId: String,
    val recipeTitle: String,
    val category: RecipeCategory,
    val viewedAt: Long
)
