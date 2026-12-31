package com.chatc.app.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidatorsTest {

    @Test
    fun emailValidation() {
        assertTrue(Validators.isValidEmail("user@chatc.app"))
        assertTrue(Validators.isValidEmail("  User.Name+tag@example.co.in "))
        assertFalse(Validators.isValidEmail("not-an-email"))
        assertFalse(Validators.isValidEmail("user@domain"))
        assertFalse(Validators.isValidEmail(""))
    }

    @Test
    fun usernameValidation() {
        assertTrue(Validators.isValidUsername("alice_01"))
        assertTrue(Validators.isValidUsername("ABC"))
        assertFalse(Validators.isValidUsername("ab"))
        assertFalse(Validators.isValidUsername("has space"))
        assertFalse(Validators.isValidUsername("dash-name"))
        assertNotNull(Validators.usernameError(""))
        assertNull(Validators.usernameError("valid_name"))
    }

    @Test
    fun passwordValidationAndStrength() {
        assertTrue(Validators.isValidPassword("secret123"))
        assertFalse(Validators.isValidPassword("secret"))
        assertFalse(Validators.isValidPassword("12345678"))
        assertEquals(0, Validators.passwordStrength(""))
        assertTrue(Validators.passwordStrength("Secret123!") >= 3)
        assertEquals(4, Validators.passwordStrength("VeryLongPass1!").let { it.coerceAtMost(4) })
    }

    @Test
    fun fullNameValidation() {
        assertTrue(Validators.isValidFullName("Aditi"))
        assertFalse(Validators.isValidFullName("A"))
        assertFalse(Validators.isValidFullName("   "))
    }
}
