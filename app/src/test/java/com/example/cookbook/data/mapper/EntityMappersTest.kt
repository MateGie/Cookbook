package com.example.cookbook.data.mapper

import com.example.cookbook.data.local.entity.RecipeHistoryEntity
import com.example.cookbook.domain.model.Ingredient
import com.example.cookbook.domain.model.MealPlan
import com.example.cookbook.domain.model.MealType
import com.example.cookbook.domain.model.Recipe
import com.example.cookbook.domain.model.RecipeCategory
import com.example.cookbook.domain.model.ShoppingItem
import org.junit.Assert.assertEquals
import org.junit.Test

class EntityMappersTest {

    @Test
    fun `recipe domain to entity and back preserves all fields`() {
        val domain = Recipe(
            id = "r-1",
            title = "Pierogi ruskie",
            description = "Domowe pierogi",
            category = RecipeCategory.LUNCH,
            prepTimeMinutes = 60,
            servings = 4,
            difficulty = "Średni",
            ingredients = listOf(Ingredient("Mąka", 500.0, "g")),
            instructions = listOf("Zagnieć ciasto", "Ulep pierogi"),
            isFavorite = true,
            isUserCreated = true,
            updatedAt = 123456789L
        )

        val mappedBack = domain.toEntity().toDomain()
        assertEquals(domain, mappedBack)
    }

    @Test
    fun `meal plan domain to entity and back preserves all fields`() {
        val domain = MealPlan(
            id = "mp-1",
            date = "2026-11-30",
            mealType = MealType.DINNER,
            recipeId = "r-1",
            recipeTitle = "Pierogi ruskie",
            updatedAt = 987654321L
        )

        assertEquals(domain, domain.toEntity().toDomain())
    }

    @Test
    fun `shopping item domain to entity and back preserves all fields`() {
        val domain = ShoppingItem(
            id = "si-1",
            name = "Mąka",
            amount = 1.5,
            unit = "kg",
            isPurchased = true,
            recipeSourceId = "r-1",
            updatedAt = 555555L
        )

        assertEquals(domain, domain.toEntity().toDomain())
    }

    @Test
    fun `recipe history entity maps to domain correctly`() {
        val entity = RecipeHistoryEntity(
            id = "h-1",
            recipeId = "r-1",
            recipeTitle = "Pierogi ruskie",
            category = RecipeCategory.LUNCH,
            viewedAt = 777777L
        )

        val domain = entity.toDomain()
        assertEquals("h-1", domain.id)
        assertEquals("r-1", domain.recipeId)
        assertEquals("Pierogi ruskie", domain.recipeTitle)
        assertEquals(RecipeCategory.LUNCH, domain.category)
        assertEquals(777777L, domain.viewedAt)
    }
}
