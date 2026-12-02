package com.example.cookbook.util

data class ShoppingItemValidationResult(
    val nameError: String? = null,
    val amountError: String? = null,
    val unitError: String? = null
) {
    val isValid: Boolean
        get() = nameError == null && amountError == null && unitError == null
}

object ShoppingItemValidator {

    fun validate(
        name: String,
        amountText: String,
        unit: String
    ): ShoppingItemValidationResult {
        val cleanName = name.trim()
        val nameError = when {
            cleanName.isEmpty() -> "Podaj nazwę produktu"
            cleanName.length < 2 -> "Nazwa musi mieć co najmniej 2 znaki"
            cleanName.length > 80 -> "Nazwa nie może przekraczać 80 znaków"
            else -> null
        }

        val parsedAmount = parseAmount(amountText)
        val amountError = when {
            amountText.isBlank() -> "Podaj ilość"
            parsedAmount == null || parsedAmount <= 0.0 -> "Ilość musi być liczbą większą od 0"
            parsedAmount > 100_000.0 -> "Wartość jest zbyt duża"
            else -> null
        }

        val cleanUnit = unit.trim()
        val unitError = when {
            cleanUnit.isEmpty() -> "Podaj jednostkę (np. szt., g, ml)"
            cleanUnit.length > 20 -> "Jednostka jest zbyt długa"
            else -> null
        }

        return ShoppingItemValidationResult(
            nameError = nameError,
            amountError = amountError,
            unitError = unitError
        )
    }

    fun parseAmount(amountText: String): Double? {
        return amountText.trim().replace(',', '.').toDoubleOrNull()
    }
}