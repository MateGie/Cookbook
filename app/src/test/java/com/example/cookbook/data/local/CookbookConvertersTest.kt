package com.example.cookbook.data.local

import com.example.cookbook.domain.model.Ingredient
import com.example.cookbook.domain.model.MealType
import com.example.cookbook.domain.model.RecipeCategory
import org.junit.Assert.assertEquals
import org.junit.Test

class CookbookConvertersTest {

    private val converters = CookbookConverters()

    @Test
    fun `ingredients round trip preserves special characters`() {
        val original = listOf(
            Ingredient(name = "Mąka | typ 450", amount = 250.5, unit = "g"),
            Ingredient(name = "Sos 100% pomidorowy\nbez cukru", amount = 2.0, unit = "łyżki")
        )

        val serialized = converters.fromIngredients(original)
        val deserialized = converters.toIngredients(serialized)

        assertEquals(original, deserialized)
    }

    @Test
    fun `string list round trip preserves newlines and separators`() {
        val original = listOf(
            "Krok 1: wymieszaj 50% składników | odstaw.",
            "Krok 2:\nPiecz przez 20 minut."
        )

        val serialized = converters.fromStringList(original)
        val deserialized = converters.toStringList(serialized)

        assertEquals(original, deserialized)
    }

    @Test
    fun `empty serialized strings return empty lists`() {
        assertEquals(emptyList<Ingredient>(), converters.toIngredients(""))
        assertEquals(emptyList<String>(), converters.toStringList(""))
    }

    @Test
    fun `enum converters handle unknown values gracefully`() {
        assertEquals(RecipeCategory.LUNCH, converters.toCategory("UNKNOWN_VALUE"))
        assertEquals(MealType.LUNCH, converters.toMealType("UNKNOWN_VALUE"))
    }
}
