package com.example.cookbook.data.local

import com.example.cookbook.domain.model.RecipeCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SeedDataTest {

    @Test
    fun `seed recipes have unique ids and valid data`() {
        val recipes = SeedData.initialRecipes()
        assertTrue(recipes.size >= 8)
        assertEquals(recipes.size, recipes.map { it.id }.distinct().size)

        recipes.forEach { recipe ->
            assertTrue("Title blank for ${recipe.id}", recipe.title.isNotBlank())
            assertTrue("Prep time <= 0 for ${recipe.id}", recipe.prepTimeMinutes > 0)
            assertTrue("Servings <= 0 for ${recipe.id}", recipe.servings > 0)
            assertTrue("No ingredients for ${recipe.id}", recipe.ingredients.isNotEmpty())
            assertTrue("No instructions for ${recipe.id}", recipe.instructions.isNotEmpty())
        }
    }

    @Test
    fun `seed recipes cover all recipe categories`() {
        val categories = SeedData.initialRecipes().map { it.category }.toSet()
        assertEquals(RecipeCategory.entries.toSet(), categories)
    }
}
