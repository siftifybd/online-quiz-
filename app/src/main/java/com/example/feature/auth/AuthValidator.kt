package com.example.feature.auth

enum class PasswordStrength {
    EMPTY,
    WEAK,
    MEDIUM,
    STRONG
}

enum class AuthValidationError {
    NAME_REQUIRED,
    EMAIL_INVALID,
    PHONE_INVALID,
    PHONE_REQUIRED,
    PASSWORD_WEAK,
    PASSWORD_MISMATCH,
    TERMS_REQUIRED
}

object AuthValidator {
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val PHONE_ALLOWED_REGEX = Regex("^\\+?[0-9\\s\\-()]{6,20}$")

    fun validateFullName(name: String): AuthValidationError? {
        val clean = name.trim()
        return if (clean.length < 2) AuthValidationError.NAME_REQUIRED else null
    }

    fun validateEmail(email: String): AuthValidationError? {
        val clean = email.trim()
        return if (clean.isEmpty() || !EMAIL_REGEX.matches(clean)) AuthValidationError.EMAIL_INVALID else null
    }

    fun validatePhoneOptional(phone: String): AuthValidationError? = validatePhone(phone, required = false)

    fun validatePhone(phone: String, required: Boolean): AuthValidationError? {
        val clean = phone.trim()
        if (clean.isEmpty()) return if (required) AuthValidationError.PHONE_REQUIRED else null
        val digitCount = clean.count { it.isDigit() }
        return if (!PHONE_ALLOWED_REGEX.matches(clean) || digitCount < 6 || digitCount > 15) {
            AuthValidationError.PHONE_INVALID
        } else {
            null
        }
    }

    fun validatePasswordForRegistration(password: String): AuthValidationError? {
        val hasLetter = password.any { it.isLetter() }
        val hasDigit = password.any { it.isDigit() }
        return if (password.length < 8 || !hasLetter || !hasDigit) {
            AuthValidationError.PASSWORD_WEAK
        } else {
            null
        }
    }

    fun validatePasswordForLogin(password: String): AuthValidationError? {
        return if (password.isBlank()) AuthValidationError.PASSWORD_WEAK else null
    }

    fun validateConfirmPassword(password: String, confirmPassword: String): AuthValidationError? {
        return if (confirmPassword.isEmpty() || password != confirmPassword) {
            AuthValidationError.PASSWORD_MISMATCH
        } else {
            null
        }
    }

    fun validateTermsAccepted(accepted: Boolean): AuthValidationError? {
        return if (!accepted) AuthValidationError.TERMS_REQUIRED else null
    }

    fun evaluatePasswordStrength(password: String): PasswordStrength {
        if (password.isEmpty()) return PasswordStrength.EMPTY
        val hasLower = password.any { it.isLowerCase() }
        val hasUpper = password.any { it.isUpperCase() }
        val hasDigit = password.any { it.isDigit() }
        val hasSpecial = password.any { !it.isLetterOrDigit() }
        val score = listOf(
            password.length >= 8,
            password.length >= 10,
            hasLower && hasUpper,
            hasDigit,
            hasSpecial
        ).count { it }
        return when {
            password.length < 8 || (!hasLower && !hasUpper) || !hasDigit -> PasswordStrength.WEAK
            score >= 4 -> PasswordStrength.STRONG
            else -> PasswordStrength.MEDIUM
        }
    }
}
