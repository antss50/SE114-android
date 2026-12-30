package vn.edu.uit.nearby.domain.model

data class PasswordCheckResult(
    val hasMinLength: Boolean,
    val hasLetterAndDigit: Boolean,
    val withinMaxUtf8Bytes: Boolean
) {
    val isValid: Boolean
        get() = hasMinLength && hasLetterAndDigit && withinMaxUtf8Bytes
}

object PasswordValidator {
    private const val MIN_LENGTH = 8
    private const val MAX_UTF8_BYTES = 72

    fun check(password: String): PasswordCheckResult {
        val hasMinLength = password.length >= MIN_LENGTH
        val hasLetterAndDigit = password.any(Char::isLetter) && password.any(Char::isDigit)
        val withinMaxUtf8Bytes = password.isNotEmpty() &&
            password.toByteArray(Charsets.UTF_8).size <= MAX_UTF8_BYTES
        return PasswordCheckResult(
            hasMinLength = hasMinLength,
            hasLetterAndDigit = hasLetterAndDigit,
            withinMaxUtf8Bytes = withinMaxUtf8Bytes
        )
    }
}

