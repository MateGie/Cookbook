package com.example.cookbook.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShoppingItemValidatorTest {

    @Test
    fun `valid input with decimal comma passes validation`() {
        val result = ShoppingItemValidator.validate(
            name = "Mąka pszenna",
            amountText = "1,5",
            unit = "kg"
        )

        assertTrue(result.isValid)
        assertNull(result.nameError)
        assertNull(result.amountError)
        assertNull(result.unitError)
        assertEquals(1.5, ShoppingItemValidator.parseAmount("1,5")!!, 0.001)
    }

    @Test
    fun `blank or too short name fails validation`() {
        val empty = ShoppingItemValidator.validate("  ", "2", "szt.")
        assertFalse(empty.isValid)
        assertNotNull(empty.nameError)

        val tooShort = ShoppingItemValidator.validate("A", "2", "szt.")
        assertFalse(tooShort.isValid)
        assertNotNull(tooShort.nameError)
    }

    @Test
    fun `invalid amount or empty unit fails validation`() {
        val zeroAmount = ShoppingItemValidator.validate("Mleko", "0", "l")
        assertFalse(zeroAmount.isValid)
        assertNotNull(zeroAmount.amountError)

        val textAmount = ShoppingItemValidator.validate("Mleko", "abc", "l")
        assertFalse(textAmount.isValid)
        assertNotNull(textAmount.amountError)

        val emptyUnit = ShoppingItemValidator.validate("Mleko", "1", "   ")
        assertFalse(emptyUnit.isValid)
        assertNotNull(emptyUnit.unitError)
    }
}