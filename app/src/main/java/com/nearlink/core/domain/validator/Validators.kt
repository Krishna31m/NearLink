package com.nearlink.core.domain.validator

import android.util.Patterns

sealed class ValidationResult {
    object Valid : ValidationResult()
    data class Invalid(val message: String) : ValidationResult()
}

class ValidateEmail {
    operator fun invoke(email: String): ValidationResult {
        if (email.isBlank()) return ValidationResult.Invalid("Email cannot be empty")
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) return ValidationResult.Invalid("Invalid email format")
        return ValidationResult.Valid
    }
}

class ValidatePassword {
    operator fun invoke(password: String): ValidationResult {
        if (password.length < 8) return ValidationResult.Invalid("Password must be at least 8 characters")
        if (!password.any { it.isDigit() }) return ValidationResult.Invalid("Password must contain at least one digit")
        if (!password.any { it.isLetter() }) return ValidationResult.Invalid("Password must contain at least one letter")
        return ValidationResult.Valid
    }
}

class ValidateFullName {
    operator fun invoke(name: String): ValidationResult {
        if (name.isBlank()) return ValidationResult.Invalid("Name cannot be empty")
        if (name.length < 2) return ValidationResult.Invalid("Name is too short")
        return ValidationResult.Valid
    }
}

data class PasswordStrength(val score: Float, val label: String, val color: Long)

fun evaluatePasswordStrength(password: String): PasswordStrength {
    if (password.isBlank()) return PasswordStrength(0f, "", 0xFF6B7280)
    var score = 0f
    if (password.length >= 8) score += 0.25f
    if (password.any { it.isUpperCase() }) score += 0.25f
    if (password.any { it.isLowerCase() }) score += 0.25f
    if (password.any { !it.isLetterOrDigit() }) score += 0.25f
    
    return when {
        score <= 0.25f -> PasswordStrength(score, "Weak", 0xFFEF4444)
        score <= 0.5f -> PasswordStrength(score, "Fair", 0xFFF59E0B)
        score <= 0.75f -> PasswordStrength(score, "Good", 0xFF3B82F6)
        else -> PasswordStrength(score, "Strong", 0xFF10B981)
    }
}
