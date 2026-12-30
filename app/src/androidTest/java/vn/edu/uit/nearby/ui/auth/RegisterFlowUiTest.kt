package vn.edu.uit.nearby.ui.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import vn.edu.uit.nearby.core.designsystem.NearbyTheme
import vn.edu.uit.nearby.domain.model.PasswordValidator
import vn.edu.uit.nearby.domain.model.PhoneFormatter
import vn.edu.uit.nearby.ui.auth.register.RegisterCompleteScreen
import vn.edu.uit.nearby.ui.auth.register.RegisterCompleteUiState
import vn.edu.uit.nearby.ui.auth.register.RegisterPhoneScreen
import vn.edu.uit.nearby.ui.auth.register.RegisterPhoneUiState

class RegisterFlowUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun registrationHappyPathEnablesSubmitAfterConsentsAndInputs() {
        var submittedStep1 = false
        var submittedStep2 = false

        composeRule.setContent {
            NearbyTheme {
                var onStep2 by remember { mutableStateOf(false) }
                var step1State by remember { mutableStateOf(RegisterPhoneUiState()) }
                var step2State by remember {
                    mutableStateOf(
                        RegisterCompleteUiState(
                            phone = "0912 345 678",
                            challengeId = "ch-1",
                            resendCountdownSeconds = 0L
                        )
                    )
                }

                if (!onStep2) {
                    RegisterPhoneScreen(
                        state = step1State,
                        onBack = {},
                        onPhoneChange = {
                            step1State = step1State.copy(phone = PhoneFormatter.formatAsUserTypes(it))
                        },
                        onTermsAcceptedChange = { step1State = step1State.copy(termsAccepted = it) },
                        onPrivacyAcceptedChange = { step1State = step1State.copy(privacyAccepted = it) },
                        onPushMarketingChange = { step1State = step1State.copy(pushMarketing = it) },
                        onSubmit = {
                            submittedStep1 = true
                            onStep2 = true
                        },
                        onLoginClick = {}
                    )
                } else {
                    RegisterCompleteScreen(
                        state = step2State,
                        onBack = {},
                        onOtpChange = { step2State = step2State.copy(otp = it) },
                        onDisplayNameChange = { step2State = step2State.copy(displayName = it) },
                        onPasswordChange = {
                            step2State = step2State.copy(
                                password = it,
                                passwordCheck = PasswordValidator.check(it)
                            )
                        },
                        onTermsAcceptedChange = {},
                        onPrivacyAcceptedChange = {},
                        onResendOtp = {},
                        onSubmit = { submittedStep2 = true },
                        onDismissRegisteredDialog = {},
                        onGoToLogin = {},
                        onGoToForgotPassword = {}
                    )
                }
            }
        }

        composeRule.onNodeWithText("Gửi mã").assertIsNotEnabled()
        composeRule.onNodeWithTag("phone_input").performTextInput("0912345678")
        composeRule.onNodeWithTag("terms_checkbox").performClick()
        composeRule.onNodeWithTag("privacy_checkbox").performClick()

        composeRule.onNodeWithText("Gửi mã").assertIsEnabled().performClick()
        assertTrue(submittedStep1)

        composeRule.onNodeWithTag("otp_input_field").performTextInput("123456")
        composeRule.onNodeWithTag("display_name_input").performTextInput("An Nguyễn")
        composeRule.onNodeWithTag("password_input").performTextInput("Secret123")
        composeRule.onNodeWithText("Đăng ký").assertIsEnabled().performClick()

        assertTrue(submittedStep2)
    }

    @Test
    fun otpResendCountdownDisablesButtonUntilZero() {
        composeRule.setContent {
            NearbyTheme {
                var state by remember {
                    mutableStateOf(
                        RegisterCompleteUiState(
                            phone = "0912 345 678",
                            challengeId = "ch-1",
                            resendCountdownSeconds = 45L
                        )
                    )
                }
                RegisterCompleteScreen(
                    state = state,
                    onBack = {},
                    onOtpChange = { state = state.copy(otp = it) },
                    onDisplayNameChange = { state = state.copy(displayName = it) },
                    onPasswordChange = { state = state.copy(password = it) },
                    onTermsAcceptedChange = {},
                    onPrivacyAcceptedChange = {},
                    onResendOtp = {},
                    onSubmit = {},
                    onDismissRegisteredDialog = {},
                    onGoToLogin = {},
                    onGoToForgotPassword = {}
                )
            }
        }

        composeRule.onNodeWithText("Gửi lại mã (45s)").assertIsDisplayed().assertIsNotEnabled()
        composeRule.onNodeWithContentDescription(
            "Ô nhập mã xác thực 6 chữ số, đã nhập 0 trên 6 số"
        ).assertIsDisplayed()
    }
}
