package com.example.cookbook.data.local

import androidx.room.TypeConverter
import com.example.cookbook.domain.model.Ingredient
import com.example.cookbook.domain.model.MealType
import com.example.cookbook.domain.model.RecipeCategory

class CookbookConverters {

    @TypeConverter
    fun fromCategory(category: RecipeCategory): String = category.name

    @TypeConverter
    fun toCategory(value: String): RecipeCategory =
        RecipeCategory.entries.firstOrNull { it.name == value } ?: RecipeCategory.LUNCH

    @TypeConverter
    fun fromMealType(mealType: MealType): String = mealType.name

    @TypeConverter
    fun toMealType(value: String): MealType =
        MealType.entries.firstOrNull { it.name == value } ?: MealType.LUNCH

    @TypeConverter
    fun fromIngredients(ingredients: List<Ingredient>): String {
        return ingredients.joinToString(separator = RECORD_SEP) { item ->
            listOf(
                escape(item.name),
                item.amount.toString(),
                escape(item.unit)
            ).joinToString(FIELD_SEP)
        }
    }

    @TypeConverter
    fun toIngredients(serialized: String): List<Ingredient> {
        if (serialized.isBlank()) return emptyList()
        return serialized.split(RECORD_SEP).mapNotNull { record ->
            val parts = record.split(FIELD_SEP)
            if (parts.size != 3) return@mapNotNull null
            Ingredient(
                name = unescape(parts[0]),
                amount = parts[1].toDoubleOrNull() ?: 0.0,
                unit = unescape(parts[2])
            )
        }
    }

    @TypeConverter
    fun fromStringList(items: List<String>): String {
        return items.joinToString(separator = RECORD_SEP) { escape(it) }
    }

    @TypeConverter
    fun toStringList(serialized: String): List<String> {
        if (serialized.isBlank()) return emptyList()
        return serialized.split(RECORD_SEP).map { unescape(it) }
    }

    private fun escape(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                '%' -> sb.append("%25")
                '|' -> sb.append("%7C")
                '\n' -> sb.append("%0A")
                '\r' -> sb.append("%0D")
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun unescape(input: String): String {
        val sb = StringBuilder(input.length)
        var i = 0
        while (i < input.length) {
            if (input[i] == '%' && i + 2 < input.length) {
                when (input.substring(i, i + 3)) {
                    "%25" -> {
                        sb.append('%')
                        i += 3
                        continue
                    }
                    "%7C" -> {
                        sb.append('|')
                        i += 3
                        continue
                    }
                    "%0A" -> {
                        sb.append('\n')
                        i += 3
                        continue
                    }
                    "%0D" -> {
                        sb.append('\r')
                        i += 3
                        continue
                    }
                }
            }
            sb.append(input[i])
            i++
        }
        return sb.toString()
    }

    private companion object {
        const val FIELD_SEP = "|"
        const val RECORD_SEP = "\n"
    }
}
