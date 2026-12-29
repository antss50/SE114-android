package vn.edu.uit.nearby.core.designsystem

import androidx.compose.ui.text.AnnotatedString
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import vn.edu.uit.nearby.domain.model.PhoneFormatter

class TextInputTest {

    private fun grouped(digits: String) =
        ThousandsSeparatorTransformation.filter(AnnotatedString(digits))

    @Test
    fun priceIsGroupedByThousands() {
        val expected = mapOf(
            "" to "", "0" to "0", "500" to "500", "5000" to "5,000",
            "500000" to "500,000", "1000000000" to "1,000,000,000"
        )
        expected.forEach { (digits, shown) -> assertEquals(shown, grouped(digits).text.text) }
    }

    @Test
    fun priceCursorMapsBothWays() {
        val result = grouped("1500000")
        assertEquals(9, result.offsetMapping.originalToTransformed(7))
        assertEquals(7, result.offsetMapping.transformedToOriginal(9))
        (0..7).forEach {
            val shown = result.offsetMapping.originalToTransformed(it)
            assertEquals(it, result.offsetMapping.transformedToOriginal(shown))
        }
    }

    @Test
    fun cursorStaysAtTheEndWhileTypingAPhoneNumber() {
        var shown = ""
        "0912456873".forEach { digit ->
            val typed = shown + digit
            shown = PhoneFormatter.formatAsUserTypes(typed)
            assertEquals(shown.length, cursorAfterReformat(typed, typed.length, shown))
        }
        assertEquals("0912 456 873", shown)
    }

    @Test
    fun cursorStaysAfterADigitInsertedInTheMiddle() {
        // 09|12 456 -> 098|1 2456
        assertEquals(3, cursorAfterReformat("09812 456", 3, "0981 2456"))
    }

    @Test
    fun deletingTheSpaceMovesTheCursorBeforeIt() {
        assertEquals(4, cursorAfterReformat("0912456", 4, "0912 456"))
    }
}
