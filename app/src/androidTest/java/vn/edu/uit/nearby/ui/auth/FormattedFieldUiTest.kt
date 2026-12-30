package vn.edu.uit.nearby.ui.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.TextRange
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import vn.edu.uit.nearby.core.designsystem.NearbyTextField
import vn.edu.uit.nearby.core.designsystem.NearbyTheme
import vn.edu.uit.nearby.core.designsystem.ThousandsSeparatorTransformation
import vn.edu.uit.nearby.domain.model.PhoneFormatter

class FormattedFieldUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun semantics() = composeRule.onNodeWithTag("field").fetchSemanticsNode().config

    @Test
    fun cursorStaysAtTheEndWhileThePhoneNumberIsGrouped() {
        var phone by mutableStateOf("")
        composeRule.setContent {
            NearbyTheme {
                NearbyTextField(
                    value = phone,
                    onValueChange = { phone = PhoneFormatter.formatAsUserTypes(it) },
                    label = "SĐT",
                    fieldTestTag = "field"
                )
            }
        }
        "0912456873".forEach {
            composeRule.onNodeWithTag("field").performTextInput(it.toString())
            composeRule.waitForIdle()
            assertEquals(TextRange(phone.length), semantics()[SemanticsProperties.TextSelectionRange])
        }
        assertEquals("0912 456 873", phone)
    }

    @Test
    fun priceIsShownGroupedButKeptAsDigits() {
        var price by mutableStateOf("")
        composeRule.setContent {
            NearbyTheme {
                NearbyTextField(
                    value = price,
                    onValueChange = { price = it.filter(Char::isDigit) },
                    label = "Giá",
                    fieldTestTag = "field",
                    visualTransformation = ThousandsSeparatorTransformation
                )
            }
        }
        "500000".forEach { composeRule.onNodeWithTag("field").performTextInput(it.toString()) }
        composeRule.waitForIdle()
        assertEquals("500000", price)
        assertEquals("500,000", semantics()[SemanticsProperties.EditableText].text)
    }
}
