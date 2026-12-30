package vn.edu.uit.nearby.core.designsystem

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

/** Shows `500000` as `500,000`. The field value itself stays digits only. */
object ThousandsSeparatorTransformation : VisualTransformation {

    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text
        if (digits.length <= 3 || !digits.all(Char::isDigit)) {
            return TransformedText(text, OffsetMapping.Identity)
        }

        // Offsets in the original text that have a separator right after them.
        val breaks = (1 until digits.length).filter { (digits.length - it) % 3 == 0 }
        val grouped = buildString {
            digits.forEachIndexed { index, digit ->
                if (index in breaks) append(',')
                append(digit)
            }
        }
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int =
                offset + breaks.count { it < offset }

            override fun transformedToOriginal(offset: Int): Int =
                offset - grouped.take(offset).count { it == ',' }
        }
        return TransformedText(AnnotatedString(grouped), mapping)
    }
}

/**
 * Where the cursor belongs after [typed] was reformatted into [formatted]: it keeps the same number
 * of non-space characters to its right, so typing at the end stays at the end.
 */
internal fun cursorAfterReformat(typed: String, cursor: Int, formatted: String): Int {
    val charsAfter = typed.drop(cursor).count { !it.isWhitespace() }
    if (charsAfter == 0) return formatted.length
    return (0..formatted.length).first { offset ->
        formatted.drop(offset).count { !it.isWhitespace() } <= charsAfter
    }
}
