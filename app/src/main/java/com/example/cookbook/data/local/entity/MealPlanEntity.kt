package com.example.cookbook.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.cookbook.domain.model.MealType

@Entity(
    tableName = "meal_plans",
    foreignKeys = [
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["recipeId"]),
        Index(value = ["date", "mealType"], unique = true)
    ]
)
data class MealPlanEntity(
    @PrimaryKey val id: String,
    val date: String,
    val mealType: MealType,
    val recipeId: String,
    val recipeTitle: String,
    val updatedAt: Long
)
