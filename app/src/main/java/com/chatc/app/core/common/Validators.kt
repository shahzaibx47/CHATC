package com.chatc.app.core.common

object Validators {
    private val EMAIL = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val USERNAME = Regex("^[a-z0-9_]{3,24}$")

    fun isValidEmail(value: String): Boolean = EMAIL.matches(value.trim())

    fun isValidUsername(value: String): Boolean = USERNAME.matches(value.trim().lowercase())

    fun isValidFullName(value: String): Boolean = value.trim().length in 2..60

    /** At least 8 characters, one letter and one digit. */
    fun isValidPassword(value: String): Boolean =
        value.length >= 8 && value.any { it.isLetter() } && value.any { it.isDigit() }

    fun passwordStrength(value: String): Int {
        if (value.isEmpty()) return 0
        var score = 0
        if (value.length >= 8) score++
        if (value.any { it.isLetter() } && value.any { it.isDigit() }) score++
        if (value.length >= 12) score++
        if (value.any { !it.isLetterOrDigit() }) score++
        return score.coerceIn(0, 4)
    }

    fun usernameError(value: String): String? = when {
        value.isBlank() -> "Username is required"
        !isValidUsername(value) -> "3-24 chars: lowercase letters, numbers, underscore"
        else -> null
    }
}
