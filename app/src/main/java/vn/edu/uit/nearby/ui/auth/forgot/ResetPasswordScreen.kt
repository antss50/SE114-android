package vn.edu.uit.nearby.ui.auth.forgot

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockReset
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import vn.edu.uit.nearby.core.designsystem.AuthBrandHeader
import vn.edu.uit.nearby.core.designsystem.AuthSecurityStrip
import vn.edu.uit.nearby.core.designsystem.AuthTrustFooter
import vn.edu.uit.nearby.core.designsystem.BannerTone
import vn.edu.uit.nearby.core.designsystem.NearbyBanner
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.core.designsystem.NearbyPrimaryButton
import vn.edu.uit.nearby.core.designsystem.NearbyTextField
import vn.edu.uit.nearby.core.designsystem.NearbyTheme
import vn.edu.uit.nearby.core.designsystem.PasswordStrengthIndicator
import vn.edu.uit.nearby.core.designsystem.passwordStrengthLabel

@Composable
fun ResetPasswordRoute(
    resetToken: String,
    onBack: () -> Unit,
    onResetSuccessToLogin: (String) -> Unit,
    onTokenInvalidToForgot: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ResetPasswordViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(resetToken) {
        viewModel.initialize(resetToken)
    }

    LaunchedEffect(Unit) {
        viewModel.navEvents.collect { event ->
            when (event) {
                is ResetPasswordNavEvent.ToLoginSuccess -> onResetSuccessToLogin(event.message)
                is ResetPasswordNavEvent.BackToForgotStep -> onTokenInvalidToForgot(event.message)
            }
        }
    }

    ResetPasswordScreen(
        state = uiState,
        onBack = onBack,
        onNewPasswordChange = viewModel::onNewPasswordChange,
        onConfirmPasswordChange = viewModel::onConfirmPasswordChange,
        onSubmit = viewModel::submit,
        modifier = modifier
    )
}

@Composable
fun ResetPasswordScreen(
    state: ResetPasswordUiState,
    onBack: () -> Unit,
    onNewPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NearbyColors.CanvasMint)
            .safeDrawingPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Quay lại",
                    tint = NearbyColors.CharcoalSlate
                )
            }
            Surface(
                shape = CircleShape,
                color = NearbyColors.SurfaceContainer
            ) {
                Text(
                    text = "Đặt mật khẩu mới",
                    style = MaterialTheme.typography.labelMedium,
                    color = NearbyColors.DeepPine,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        AuthBrandHeader(
            title = "Tạo mật khẩu mới",
            subtitle = "Sau khi lưu mật khẩu mới, mọi phiên đăng nhập cũ sẽ được đăng xuất để bảo vệ tài khoản.",
            icon = Icons.Outlined.LockReset
        )

        if (!state.bannerMessage.isNullOrBlank()) {
            NearbyBanner(
                message = state.bannerMessage,
                tone = BannerTone.ERROR
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            NearbyTextField(
                value = state.newPassword,
                onValueChange = onNewPasswordChange,
                label = "Mật khẩu mới",
                placeholder = "Nhập mật khẩu mới",
                trailingLabel = passwordStrengthLabel(state.newPassword, state.passwordCheck),
                errorText = state.newPasswordError,
                isPassword = true,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = NearbyColors.MutedSlate
                    )
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Next
                )
            )

            PasswordStrengthIndicator(
                password = state.newPassword,
                checkResult = state.passwordCheck,
                serverViolations = state.passwordViolations
            )

            NearbyTextField(
                value = state.confirmPassword,
                onValueChange = onConfirmPasswordChange,
                label = "Nhập lại mật khẩu mới",
                placeholder = "Xác nhận lại mật khẩu",
                errorText = state.confirmPasswordError,
                isPassword = true,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.LockReset,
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
        }

        NearbyPrimaryButton(
            text = "Lưu mật khẩu mới",
            onClick = onSubmit,
            enabled = state.canSubmit,
            loading = state.isSubmitting,
            leadingIcon = Icons.Outlined.VerifiedUser
        )

        AuthSecurityStrip(
            text = "Mật khẩu được băm bảo mật • Mọi phiên đăng nhập trên thiết bị khác sẽ tự động thu hồi."
        )

        AuthTrustFooter()
    }
}

@Preview(showBackground = true)
@Composable
private fun ResetPasswordScreenPreview() {
    NearbyTheme {
        ResetPasswordScreen(
            state = ResetPasswordUiState(
                resetToken = "token-123"
            ),
            onBack = {},
            onNewPasswordChange = {},
            onConfirmPasswordChange = {},
            onSubmit = {}
        )
    }
}
