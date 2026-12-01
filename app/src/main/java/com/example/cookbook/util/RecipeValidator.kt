package com.example.cookbook.util

import com.example.cookbook.domain.model.Ingredient

data class RecipeFormValidationResult(
    val titleError: String? = null,
    val prepTimeError: String? = null,
    val servingsError: String? = null,
    val ingredientsError: String? = null,
    val instructionsError: String? = null
) {
    val isValid: Boolean
        get() = titleError == null &&
            prepTimeError == null &&
            servingsError == null &&
            ingredientsError == null &&
            instructionsError == null
}

data class IngredientDraft(
    val id: String,
    val name: String = "",
    val amountText: String = "",
    val unit: String = "g"
)

object RecipeValidator {

    fun validate(
        title: String,
        prepTimeText: String,
        servingsText: String,
        ingredients: List<IngredientDraft>,
        instructions: List<String>
    ): RecipeFormValidationResult {
        val cleanTitle = title.trim()
        val titleError = when {
            cleanTitle.isEmpty() -> "Podaj nazwę przepisu"
            cleanTitle.length < 2 -> "Nazwa musi mieć co najmniej 2 znaki"
            cleanTitle.length > 100 -> "Nazwa nie może przekraczać 100 znaków"
            else -> null
        }

        val prepTime = prepTimeText.trim().toIntOrNull()
        val prepTimeError = when {
            prepTimeText.isBlank() -> "Podaj czas przygotowania"
            prepTime == null || prepTime <= 0 -> "Czas musi być liczbą większą od 0"
            prepTime > 1440 -> "Czas nie może przekraczać 1440 minut"
            else -> null
        }

        val servings = servingsText.trim().toIntOrNull()
        val servingsError = when {
            servingsText.isBlank() -> "Podaj liczbę porcji"
            servings == null || servings <= 0 -> "Liczba porcji musi być większa od 0"
            servings > 100 -> "Liczba porcji nie może przekraczać 100"
            else -> null
        }

        val nonEmptyIngredients = ingredients.filter {
            it.name.isNotBlank() || it.amountText.isNotBlank()
        }
        val ingredientsError = when {
            nonEmptyIngredients.isEmpty() -> "Dodaj co najmniej jeden składnik"
            nonEmptyIngredients.any { it.name.isBlank() } ->
                "Każdy składnik musi mieć podaną nazwę"
            nonEmptyIngredients.any {
                val parsed = it.amountText.trim().replace(',', '.').toDoubleOrNull()
                parsed == null || parsed <= 0.0
            } -> "Każdy składnik musi mieć poprawną ilość większą od 0"
            nonEmptyIngredients.any { it.unit.isBlank() } ->
                "Podaj jednostkę miary dla każdego składnika"
            else -> null
        }

        val nonEmptyInstructions = instructions.map { it.trim() }.filter { it.isNotEmpty() }
        val instructionsError = if (nonEmptyInstructions.isEmpty()) {
            "Dodaj co najmniej jeden krok przygotowania"
        } else {
            null
        }

        return RecipeFormValidationResult(
            titleError = titleError,
            prepTimeError = prepTimeError,
            servingsError = servingsError,
            ingredientsError = ingredientsError,
            instructionsError = instructionsError
        )
    }

    fun toIngredients(drafts: List<IngredientDraft>): List<Ingredient> {
        return drafts
            .filter { it.name.isNotBlank() }
            .map { draft ->
                Ingredient(
                    name = draft.name.trim(),
                    amount = draft.amountText.trim().replace(',', '.').toDoubleOrNull() ?: 0.0,
                    unit = draft.unit.trim()
                )
            }
    }
}
