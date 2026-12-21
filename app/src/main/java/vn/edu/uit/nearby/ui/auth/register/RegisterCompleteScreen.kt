package vn.edu.uit.nearby.ui.auth.register

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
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
import vn.edu.uit.nearby.core.designsystem.NearbyOutlinedButton
import vn.edu.uit.nearby.core.designsystem.NearbyPrimaryButton
import vn.edu.uit.nearby.core.designsystem.NearbyTextField
import vn.edu.uit.nearby.core.designsystem.NearbyTheme
import vn.edu.uit.nearby.core.designsystem.OtpCodeInput
import vn.edu.uit.nearby.core.designsystem.PasswordStrengthIndicator
import vn.edu.uit.nearby.core.designsystem.passwordStrengthLabel
import vn.edu.uit.nearby.ui.auth.common.AuthErrorFormatter
import vn.edu.uit.nearby.ui.auth.otp.SmsUserConsentEffect

@Composable
fun RegisterCompleteRoute(
    phone: String,
    challengeId: String,
    resendAfterSeconds: Long,
    termsVersion: String,
    privacyVersion: String,
    pushMarketing: Boolean,
    onBack: () -> Unit,
    onBackToPhoneWithMessage: (String) -> Unit,
    onNavigateToLocationIntro: () -> Unit,
    onNavigateToLogin: (String) -> Unit,
    onNavigateToForgotPassword: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RegisterCompleteViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(phone, challengeId) {
        viewModel.initialize(
            phone = phone,
            challengeId = challengeId,
            resendAfterSeconds = resendAfterSeconds,
            termsVersion = termsVersion,
            privacyVersion = privacyVersion,
            pushMarketing = pushMarketing
        )
    }

    LaunchedEffect(Unit) {
        viewModel.navEvents.collect { event ->
            when (event) {
                RegisterCompleteNavEvent.ToLocationIntro -> onNavigateToLocationIntro()
                is RegisterCompleteNavEvent.BackToPhoneStep -> onBackToPhoneWithMessage(event.message)
                is RegisterCompleteNavEvent.ToLogin -> onNavigateToLogin(event.phone)
                is RegisterCompleteNavEvent.ToForgotPassword -> onNavigateToForgotPassword(event.phone)
            }
        }
    }

    SmsUserConsentEffect(
        restartKey = uiState.otpRestartSignal,
        onOtpExtracted = viewModel::onOtpChange
    )

    RegisterCompleteScreen(
        state = uiState,
        onBack = onBack,
        onOtpChange = viewModel::onOtpChange,
        onDisplayNameChange = viewModel::onDisplayNameChange,
        onPasswordChange = viewModel::onPasswordChange,
        onTermsAcceptedChange = viewModel::onTermsAcceptedChange,
        onPrivacyAcceptedChange = viewModel::onPrivacyAcceptedChange,
        onResendOtp = viewModel::resendOtp,
        onSubmit = viewModel::submit,
        onDismissRegisteredDialog = viewModel::dismissPhoneAlreadyRegisteredDialog,
        onGoToLogin = viewModel::goToLogin,
        onGoToForgotPassword = viewModel::goToForgotPassword,
        modifier = modifier
    )
}

@Composable
fun RegisterCompleteScreen(
    state: RegisterCompleteUiState,
    onBack: () -> Unit,
    onOtpChange: (String) -> Unit,
    onDisplayNameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTermsAcceptedChange: (Boolean) -> Unit,
    onPrivacyAcceptedChange: (Boolean) -> Unit,
    onResendOtp: () -> Unit,
    onSubmit: () -> Unit,
    onDismissRegisteredDialog: () -> Unit,
    onGoToLogin: () -> Unit,
    onGoToForgotPassword: () -> Unit,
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
                    text = "Bước 2/2 • Xác thực OTP",
                    style = MaterialTheme.typography.labelMedium,
                    color = NearbyColors.DeepPine,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        AuthBrandHeader(
            title = "Hoàn tất tài khoản",
            subtitle = "Nhập mã 6 chữ số gửi tới ${state.phone} cùng tên hiển thị và mật khẩu của bạn."
        )

        if (!state.infoMessage.isNullOrBlank()) {
            NearbyBanner(
                message = state.infoMessage,
                tone = BannerTone.SUCCESS
            )
        }

        if (!state.bannerMessage.isNullOrBlank()) {
            NearbyBanner(
                message = state.bannerMessage,
                tone = BannerTone.ERROR
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Mã xác thực SMS (6 số)",
                style = MaterialTheme.typography.labelLarge,
                color = NearbyColors.CharcoalSlate
            )

            OtpCodeInput(
                otp = state.otp,
                onOtpChange = onOtpChange,
                isError = !state.otpError.isNullOrBlank(),
                enabled = !state.isSubmitting
            )

            if (!state.otpError.isNullOrBlank()) {
                Text(
                    text = state.otpError,
                    style = MaterialTheme.typography.bodySmall,
                    color = NearbyColors.BrickRed
                )
            }

            val resendText = if (state.resendCountdownSeconds > 0L) {
                "Gửi lại mã (${AuthErrorFormatter.formatCountdown(state.resendCountdownSeconds)})"
            } else {
                "Gửi lại mã"
            }

            NearbyOutlinedButton(
                text = resendText,
                onClick = onResendOtp,
                enabled = state.canResend
            )
        }

        NearbyTextField(
            value = state.displayName,
            onValueChange = onDisplayNameChange,
            label = "Tên hiển thị",
            placeholder = "Ví dụ: An Nguyễn",
            supportingText = "Từ 2 đến 30 ký tự",
            errorText = state.displayNameError,
            fieldTestTag = "display_name_input",
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Badge,
                    contentDescription = null,
                    tint = NearbyColors.MutedSlate
                )
            },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next
            )
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            NearbyTextField(
                value = state.password,
                onValueChange = onPasswordChange,
                label = "Mật khẩu",
                placeholder = "Tạo mật khẩu an toàn",
                trailingLabel = passwordStrengthLabel(state.password, state.passwordCheck),
                errorText = state.passwordError,
                isPassword = true,
                fieldTestTag = "password_input",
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

            PasswordStrengthIndicator(
                password = state.password,
                checkResult = state.passwordCheck,
                serverViolations = state.passwordViolations
            )
        }

        if (state.showConsentCheckboxes) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = NearbyColors.SurfaceLow
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = state.termsAccepted,
                            onCheckedChange = onTermsAcceptedChange,
                            colors = CheckboxDefaults.colors(checkedColor = NearbyColors.LeafGreen)
                        )
                        Text(
                            text = "Đồng ý Điều khoản sử dụng (v${state.termsVersion})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NearbyColors.CharcoalSlate
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = state.privacyAccepted,
                            onCheckedChange = onPrivacyAcceptedChange,
                            colors = CheckboxDefaults.colors(checkedColor = NearbyColors.LeafGreen)
                        )
                        Text(
                            text = "Đồng ý Chính sách bảo mật (v${state.privacyVersion})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NearbyColors.CharcoalSlate
                        )
                    }
                    if (!state.consentError.isNullOrBlank()) {
                        Text(
                            text = state.consentError,
                            style = MaterialTheme.typography.bodySmall,
                            color = NearbyColors.BrickRed,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                    }
                }
            }
        }

        val submitLabel = if (state.rateLimitRemainingSeconds > 0L) {
            "Thử lại sau ${AuthErrorFormatter.formatCountdown(state.rateLimitRemainingSeconds)}"
        } else {
            "Đăng ký"
        }

        NearbyPrimaryButton(
            text = submitLabel,
            onClick = onSubmit,
            enabled = state.canSubmit,
            loading = state.isSubmitting,
            leadingIcon = Icons.Outlined.VerifiedUser
        )

        AuthSecurityStrip(
            text = "Mật khẩu được mã hoá an toàn • Phiên đăng nhập tự động bảo vệ bằng token xoay vòng."
        )

        AuthTrustFooter()
    }

    if (state.showPhoneAlreadyRegisteredDialog) {
        AlertDialog(
            onDismissRequest = onDismissRegisteredDialog,
            containerColor = NearbyColors.PureWhite,
            title = {
                Text(
                    text = "Số điện thoại đã được đăng ký",
                    style = MaterialTheme.typography.titleLarge,
                    color = NearbyColors.CharcoalSlate
                )
            },
            text = {
                Text(
                    text = "Số ${state.phone} đã có tài khoản trên Nearby. Bạn muốn đăng nhập hay khôi phục mật khẩu?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NearbyColors.MutedSlate
                )
            },
            confirmButton = {
                TextButton(onClick = onGoToLogin) {
                    Text("Đăng nhập", color = NearbyColors.OlivePrimaryText)
                }
            },
            dismissButton = {
                TextButton(onClick = onGoToForgotPassword) {
                    Text("Quên mật khẩu", color = NearbyColors.DeepPine)
                }
            }
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RegisterCompleteScreenPreview() {
    NearbyTheme {
        RegisterCompleteScreen(
            state = RegisterCompleteUiState(
                phone = "0912 345 678",
                challengeId = "challenge-1",
                otp = "123",
                displayName = "An Nguyễn",
                resendCountdownSeconds = 45L
            ),
            onBack = {},
            onOtpChange = {},
            onDisplayNameChange = {},
            onPasswordChange = {},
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
