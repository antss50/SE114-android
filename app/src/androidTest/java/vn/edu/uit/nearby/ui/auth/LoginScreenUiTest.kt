package vn.edu.uit.nearby.ui.auth

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test
import vn.edu.uit.nearby.core.designsystem.NearbyTheme
import vn.edu.uit.nearby.ui.auth.login.LoginScreen
import vn.edu.uit.nearby.ui.auth.login.LoginUiState

class LoginScreenUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun displaysInvalidCredentialsBannerAndFieldError() {
        composeRule.setContent {
            NearbyTheme {
                LoginScreen(
                    state = LoginUiState(
                        identifier = "0912 345 678",
                        password = "wrong",
                        identifierError = "Số điện thoại hoặc email không hợp lệ",
                        bannerMessage = "Số điện thoại, email hoặc mật khẩu không đúng."
                    ),
                    onIdentifierChange = {},
                    onPasswordChange = {},
                    onSubmit = {},
                    onForgotPasswordClick = {},
                    onRegisterClick = {}
                )
            }
        }

        composeRule.onNodeWithText("Số điện thoại, email hoặc mật khẩu không đúng.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Số điện thoại hoặc email không hợp lệ")
            .assertIsDisplayed()
    }

    @Test
    fun disablesLoginButtonDuringLockoutCountdown() {
        composeRule.setContent {
            NearbyTheme {
                LoginScreen(
                    state = LoginUiState(
                        identifier = "0912 345 678",
                        password = "Secret123",
                        lockoutRemainingSeconds = 120L,
                        bannerMessage = "Đăng nhập tạm bị khoá. Vui lòng thử lại sau 2:00."
                    ),
                    onIdentifierChange = {},
                    onPasswordChange = {},
                    onSubmit = {},
                    onForgotPasswordClick = {},
                    onRegisterClick = {}
                )
            }
        }

        composeRule.onNodeWithText("Thử lại sau 2:00")
            .assertIsDisplayed()
            .assertIsNotEnabled()
    }
}

