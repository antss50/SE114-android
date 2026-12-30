package vn.edu.uit.nearby.domain.model

object PhoneFormatter {

    /**
     * Formats Vietnamese phone inputs (`0912345678`, `84912345678`, `+84912345678`,
     * with spaces/dots/dashes) into `0912 345 678` for display. Non-phone inputs are kept trimmed.
     */
    fun formatForDisplay(raw: String): String {
        val compact = raw.replace(Regex("[\\s.\\-()]"), "")
        if (compact.isEmpty()) return ""
        if (compact.contains('@') || compact.any { it.isLetter() }) {
            return raw.trim()
        }

        val normalizedLocal = when {
            compact.startsWith("+84") -> "0" + compact.removePrefix("+84")
            compact.startsWith("84") && compact.length >= 10 -> "0" + compact.removePrefix("84")
            else -> compact
        }

        if (!normalizedLocal.all(Char::isDigit)) {
            return raw.trim()
        }

        return formatDigits(normalizedLocal)
    }

    /**
     * Keeps progressive grouping while the user types a phone number.
     */
    fun formatAsUserTypes(raw: String): String {
        val compact = raw.replace(Regex("[\\s.\\-]"), "")
        if (compact.isEmpty()) return ""
        if (compact.contains('@') || compact.any { it.isLetter() }) {
            return raw
        }

        val normalizedLocal = when {
            compact.startsWith("+84") && compact.length > 3 -> "0" + compact.removePrefix("+84")
            compact.startsWith("84") && compact.length >= 10 -> "0" + compact.removePrefix("84")
            compact.startsWith("+") -> return compact
            else -> compact
        }

        return if (normalizedLocal.all(Char::isDigit)) {
            formatDigits(normalizedLocal)
        } else {
            raw
        }
    }

    private fun formatDigits(digits: String): String = buildString {
        digits.forEachIndexed { index, ch ->
            if (index == 4 || index == 7) append(' ')
            append(ch)
        }
    }
}

