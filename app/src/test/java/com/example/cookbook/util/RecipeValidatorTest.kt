package com.example.cookbook.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipeValidatorTest {

    @Test
    fun `valid form passes validation and converts decimal comma amounts`() {
        val ingredients = listOf(
            IngredientDraft(id = "1", name = "Mąka", amountText = "250,5", unit = "g"),
            IngredientDraft(id = "2", name = "", amountText = "", unit = "g") // blank trailing row ignored
        )
        val result = RecipeValidator.validate(
            title = "Naleśniki",
            prepTimeText = "20",
            servingsText = "4",
            ingredients = ingredients,
            instructions = listOf("Wymieszaj składniki", "  ")
        )

        assertTrue(result.isValid)
        val parsed = RecipeValidator.toIngredients(ingredients)
        assertEquals(1, parsed.size)
        assertEquals("Mąka", parsed.first().name)
        assertEquals(250.5, parsed.first().amount, 0.001)
    }

    @Test
    fun `empty or too short title fails validation`() {
        val emptyResult = RecipeValidator.validate(
            title = " ",
            prepTimeText = "10",
            servingsText = "2",
            ingredients = listOf(IngredientDraft("1", "Jajko", "1", "szt.")),
            instructions = listOf("Usmaż")
        )
        assertFalse(emptyResult.isValid)
        assertNotNull(emptyResult.titleError)

        val shortResult = RecipeValidator.validate(
            title = "A",
            prepTimeText = "10",
            servingsText = "2",
            ingredients = listOf(IngredientDraft("1", "Jajko", "1", "szt.")),
            instructions = listOf("Usmaż")
        )
        assertFalse(shortResult.isValid)
        assertNotNull(shortResult.titleError)
    }

    @Test
    fun `invalid prepTime or servings fails validation`() {
        val result = RecipeValidator.validate(
            title = "Zupa",
            prepTimeText = "0",
            servingsText = "-2",
            ingredients = listOf(IngredientDraft("1", "Woda", "500", "ml")),
            instructions = listOf("Zagotuj")
        )

        assertFalse(result.isValid)
        assertNotNull(result.prepTimeError)
        assertNotNull(result.servingsError)
        assertNull(result.ingredientsError)
        assertNull(result.instructionsError)
    }

    @Test
    fun `missing ingredients or invalid ingredient amount fails validation`() {
        val noIngredients = RecipeValidator.validate(
            title = "Zupa",
            prepTimeText = "15",
            servingsText = "2",
            ingredients = listOf(IngredientDraft("1", "", "", "g")),
            instructions = listOf("Gotuj")
        )
        assertFalse(noIngredients.isValid)
        assertNotNull(noIngredients.ingredientsError)

        val badAmount = RecipeValidator.validate(
            title = "Zupa",
            prepTimeText = "15",
            servingsText = "2",
            ingredients = listOf(IngredientDraft("1", "Woda", "abc", "ml")),
            instructions = listOf("Gotuj")
        )
        assertFalse(badAmount.isValid)
        assertNotNull(badAmount.ingredientsError)
    }

    @Test
    fun `empty instructions fail validation`() {
        val result = RecipeValidator.validate(
            title = "Zupa",
            prepTimeText = "15",
            servingsText = "2",
            ingredients = listOf(IngredientDraft("1", "Woda", "500", "ml")),
            instructions = listOf("  ", "")
        )

        assertFalse(result.isValid)
        assertNotNull(result.instructionsError)
    }
}
