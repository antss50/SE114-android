package vn.edu.uit.nearby.domain.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PhoneFormatterAndPasswordValidatorTest {

    @Test
    fun `formatForDisplay normalizes Vietnamese phone variants`() {
        assertEquals("0912 345 678", PhoneFormatter.formatForDisplay("0912345678"))
        assertEquals("0912 345 678", PhoneFormatter.formatForDisplay("84912345678"))
        assertEquals("0912 345 678", PhoneFormatter.formatForDisplay("+84912345678"))
        assertEquals("0912 345 678", PhoneFormatter.formatForDisplay("0912.345-678"))
        assertEquals("an@example.com", PhoneFormatter.formatForDisplay("  an@example.com "))
    }

    @Test
    fun `formatAsUserTypes groups digits progressively without altering emails`() {
        assertEquals("0912 345 678", PhoneFormatter.formatAsUserTypes("+84912345678"))
        assertEquals("0912 34", PhoneFormatter.formatAsUserTypes("091234"))
        assertEquals("an@example.com", PhoneFormatter.formatAsUserTypes("an@example.com"))
    }

    @Test
    fun `password validator enforces length, letter+digit, and 72 UTF-8 byte limit`() {
        val tooShort = PasswordValidator.check("Abc123")
        assertFalse(tooShort.hasMinLength)
        assertFalse(tooShort.isValid)

        val noDigit = PasswordValidator.check("Abcdefgh")
        assertTrue(noDigit.hasMinLength)
        assertFalse(noDigit.hasLetterAndDigit)
        assertFalse(noDigit.isValid)

        val noLetter = PasswordValidator.check("12345678")
        assertFalse(noLetter.hasLetterAndDigit)
        assertFalse(noLetter.isValid)

        val tooManyBytes = PasswordValidator.check("a1" + "ệ".repeat(25))
        assertFalse(tooManyBytes.withinMaxUtf8Bytes)
        assertFalse(tooManyBytes.isValid)

        val valid = PasswordValidator.check("Secret123")
        assertTrue(valid.hasMinLength)
        assertTrue(valid.hasLetterAndDigit)
        assertTrue(valid.withinMaxUtf8Bytes)
        assertTrue(valid.isValid)
    }
}

