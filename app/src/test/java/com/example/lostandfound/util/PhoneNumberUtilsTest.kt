package com.example.lostandfound.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Covers [formatInternationalPhoneNumber]/[splitInternationalPhoneNumber]'s combine/split
 *  round-trip and their blank/legacy-value fallbacks. */
class PhoneNumberUtilsTest {

    @Test
    fun `formatInternationalPhoneNumber groups a 10-digit number as 4 plus 6`() {
        val formatted = formatInternationalPhoneNumber("+44", "7911123456")
        assertEquals("+44 7911 123456", formatted)
    }

    @Test
    fun `formatInternationalPhoneNumber strips non-digit characters from the local number`() {
        val formatted = formatInternationalPhoneNumber("+1", "(555) 123-4567")
        assertEquals("+1 5551 234567", formatted)
    }

    @Test
    fun `formatInternationalPhoneNumber leaves a short number ungrouped`() {
        val formatted = formatInternationalPhoneNumber("+44", "123")
        assertEquals("+44 123", formatted)
    }

    @Test
    fun `formatInternationalPhoneNumber returns null for a blank local number`() {
        assertNull(formatInternationalPhoneNumber("+44", ""))
        assertNull(formatInternationalPhoneNumber("+44", "   "))
    }

    @Test
    fun `splitInternationalPhoneNumber recovers the dial code and digits from a formatted number`() {
        val (dialCode, local) = splitInternationalPhoneNumber("+44 7911 123456")
        assertEquals("+44", dialCode)
        assertEquals("7911123456", local)
    }

    @Test
    fun `splitInternationalPhoneNumber prefers the longest matching dial code`() {
        // +234 (Nigeria) must not be misread as +2 or any other shorter prefix.
        val (dialCode, local) = splitInternationalPhoneNumber("+234 8011 234567")
        assertEquals("+234", dialCode)
        assertEquals("8011234567", local)
    }

    @Test
    fun `splitInternationalPhoneNumber falls back to the default code for a blank value`() {
        val (dialCode, local) = splitInternationalPhoneNumber("")
        assertEquals(DEFAULT_COUNTRY_CALLING_CODE, dialCode)
        assertEquals("", local)
    }

    @Test
    fun `splitInternationalPhoneNumber falls back to the default code for an unrecognized prefix`() {
        // A legacy value saved before this split existed, with an unlisted country code.
        val (dialCode, local) = splitInternationalPhoneNumber("+999123456")
        assertEquals(DEFAULT_COUNTRY_CALLING_CODE, dialCode)
        assertEquals("999123456", local)
    }

    @Test
    fun `format then split round-trips back to the original dial code and digits`() {
        val formatted = formatInternationalPhoneNumber("+234", "8011234567")!!
        val (dialCode, local) = splitInternationalPhoneNumber(formatted)
        assertEquals("+234", dialCode)
        assertEquals("8011234567", local)
    }
}
