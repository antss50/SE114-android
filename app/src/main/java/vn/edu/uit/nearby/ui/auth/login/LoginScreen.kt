package vn.edu.uit.nearby.ui.auth.login

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import vn.edu.uit.nearby.core.designsystem.AuthBrandHeader
import vn.edu.uit.nearby.core.designsystem.AuthModeSegmentedSwitch
import vn.edu.uit.nearby.core.designsystem.AuthSecurityStrip
import vn.edu.uit.nearby.core.designsystem.AuthTrustFooter
import vn.edu.uit.nearby.core.designsystem.BannerTone
import vn.edu.uit.nearby.core.designsystem.NearbyBanner
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.core.designsystem.NearbyOutlinedButton
import vn.edu.uit.nearby.core.designsystem.NearbyPrimaryButton
import vn.edu.uit.nearby.core.designsystem.NearbyTextField
import vn.edu.uit.nearby.core.designsystem.NearbyTheme
import vn.edu.uit.nearby.ui.auth.common.AuthErrorFormatter

@Composable
fun LoginRoute(
    prefillIdentifier: String?,
    infoMessage: String?,
    onNavigateHome: () -> Unit,
    onNavigateRegister: () -> Unit,
    onNavigateForgotPassword: () -> Unit,
    onNavigateSanction: (reason: String?, suspendedUntil: String?, isBanned: Boolean) -> Unit,
    onContinueAsGuest: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: LoginViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(prefillIdentifier, infoMessage) {
        viewModel.applyInitialArgs(prefillIdentifier, infoMessage)
    }

    LaunchedEffect(Unit) {
        viewModel.navEvents.collect { event ->
            when (event) {
                LoginNavEvent.ToHome -> onNavigateHome()
                is LoginNavEvent.ToSanction -> onNavigateSanction(
                    event.reason,
                    event.suspendedUntil,
                    event.isBanned
                )
            }
        }
    }

    LoginScreen(
        state = uiState,
        onIdentifierChange = viewModel::onIdentifierChange,
        onPasswordChange = viewModel::onPasswordChange,
        onSubmit = viewModel::submit,
        onForgotPasswordClick = onNavigateForgotPassword,
        onRegisterClick = onNavigateRegister,
        onContinueAsGuest = onContinueAsGuest,
        modifier = modifier
    )
}

@Composable
fun LoginScreen(
    state: LoginUiState,
    onIdentifierChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onForgotPasswordClick: () -> Unit,
    onRegisterClick: () -> Unit,
    onContinueAsGuest: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NearbyColors.CanvasMint)
            .safeDrawingPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        AuthBrandHeader(
            title = "Chào mừng trở lại",
            subtitle = "Mua bán, trao đổi đồ cũ an toàn ngay trong khu vực đã xác minh."
        )

        AuthModeSegmentedSwitch(
            isRegisterSelected = false,
            onSelectRegister = onRegisterClick,
            onSelectLogin = {}
        )

        if (!state.infoBannerMessage.isNullOrBlank()) {
            NearbyBanner(
                message = state.infoBannerMessage,
                tone = BannerTone.INFO
            )
        }

        if (!state.bannerMessage.isNullOrBlank()) {
            NearbyBanner(
                message = state.bannerMessage,
                tone = BannerTone.ERROR
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            NearbyTextField(
                value = state.identifier,
                onValueChange = onIdentifierChange,
                label = "Số điện thoại hoặc email",
                placeholder = "0912 345 678 hoặc email@domain.com",
                trailingLabel = "Đã xác minh",
                errorText = state.identifierError,
                fieldTestTag = "login_identifier_input",
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.PersonOutline,
                        contentDescription = null,
                        tint = NearbyColors.MutedSlate
                    )
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                )
            )

            NearbyTextField(
                value = state.password,
                onValueChange = onPasswordChange,
                label = "Mật khẩu",
                placeholder = "Nhập mật khẩu của bạn",
                errorText = state.passwordError,
                isPassword = true,
                fieldTestTag = "login_password_input",
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = NearbyColors.MutedSlate
                    )
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = {
                    if (state.canSubmit) onSubmit()
                })
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onForgotPasswordClick) {
                    Text(
                        text = "Quên mật khẩu?",
                        style = MaterialTheme.typography.labelLarge,
                        color = NearbyColors.OlivePrimaryText
                    )
                }
            }
        }

        val buttonLabel = if (state.lockoutRemainingSeconds > 0L) {
            "Thử lại sau ${AuthErrorFormatter.formatCountdown(state.lockoutRemainingSeconds)}"
        } else {
            "Đăng nhập"
        }

        NearbyPrimaryButton(
            text = buttonLabel,
            onClick = onSubmit,
            enabled = state.canSubmit,
            loading = state.isSubmitting,
            leadingIcon = Icons.AutoMirrored.Outlined.Login
        )

        NearbyOutlinedButton(
            text = "Xem thử không cần đăng nhập",
            onClick = onContinueAsGuest
        )

        Spacer(modifier = Modifier.height(4.dp))

        AuthTrustFooter()
    }
}

@Preview(showBackground = true)
@Composable
private fun LoginScreenPreview() {
    NearbyTheme {
        LoginScreen(
            state = LoginUiState(
                identifier = "0912 345 678",
                infoBannerMessage = "Mật khẩu đã được đặt lại. Vui lòng đăng nhập."
            ),
            onIdentifierChange = {},
            onPasswordChange = {},
            onSubmit = {},
            onForgotPasswordClick = {},
            onRegisterClick = {}
        )
    }
}
