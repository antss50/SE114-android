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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Sms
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
import vn.edu.uit.nearby.core.designsystem.NearbyTheme
import vn.edu.uit.nearby.core.designsystem.OtpCodeInput
import vn.edu.uit.nearby.ui.auth.common.AuthErrorFormatter
import vn.edu.uit.nearby.ui.auth.otp.SmsUserConsentEffect

@Composable
fun ForgotPasswordOtpRoute(
    phone: String,
    challengeId: String,
    resendAfterSeconds: Long,
    onBack: () -> Unit,
    onBackWithMessage: (String) -> Unit,
    onNavigateToResetPassword: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ForgotPasswordOtpViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(phone, challengeId) {
        viewModel.initialize(phone, challengeId, resendAfterSeconds)
    }

    LaunchedEffect(Unit) {
        viewModel.navEvents.collect { event ->
            when (event) {
                is ForgotPasswordOtpNavEvent.ToResetPassword ->
                    onNavigateToResetPassword(event.resetToken)
                is ForgotPasswordOtpNavEvent.BackToForgotStep ->
                    onBackWithMessage(event.message)
            }
        }
    }

    SmsUserConsentEffect(
        restartKey = uiState.otpRestartSignal,
        onOtpExtracted = viewModel::onOtpChange
    )

    ForgotPasswordOtpScreen(
        state = uiState,
        onBack = onBack,
        onOtpChange = viewModel::onOtpChange,
        onResendOtp = viewModel::resendOtp,
        onSubmit = viewModel::submit,
        modifier = modifier
    )
}

@Composable
fun ForgotPasswordOtpScreen(
    state: ForgotPasswordOtpUiState,
    onBack: () -> Unit,
    onOtpChange: (String) -> Unit,
    onResendOtp: () -> Unit,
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
                    text = "Xác thực OTP",
                    style = MaterialTheme.typography.labelMedium,
                    color = NearbyColors.DeepPine,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        AuthBrandHeader(
            title = "Nhập mã khôi phục",
            subtitle = "Số điện thoại: ${state.phone}",
            icon = Icons.Outlined.Sms
        )

        NearbyBanner(
            message = state.infoMessage,
            tone = BannerTone.INFO
        )

        if (!state.bannerMessage.isNullOrBlank()) {
            NearbyBanner(
                message = state.bannerMessage,
                tone = BannerTone.ERROR
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Mã xác thực SMS (6 số)",
                style = MaterialTheme.typography.labelLarge,
                color = NearbyColors.CharcoalSlate
            )

            OtpCodeInput(
                otp = state.otp,
                onOtpChange = onOtpChange,
                isError = !state.otpError.isNullOrBlank(),
                enabled = !state.isSubmitting,
                onDone = { if (state.canSubmit) onSubmit() }
            )

            if (!state.otpError.isNullOrBlank()) {
                Text(
                    text = state.otpError,
                    style = MaterialTheme.typography.bodySmall,
                    color = NearbyColors.BrickRed
                )
            }

            val resendLabel = if (state.resendCountdownSeconds > 0L) {
                "Gửi lại mã (${AuthErrorFormatter.formatCountdown(state.resendCountdownSeconds)})"
            } else {
                "Gửi lại mã"
            }

            NearbyOutlinedButton(
                text = resendLabel,
                onClick = onResendOtp,
                enabled = state.canResend
            )
        }

        NearbyPrimaryButton(
            text = "Xác nhận mã",
            onClick = onSubmit,
            enabled = state.canSubmit,
            loading = state.isSubmitting,
            leadingIcon = Icons.Outlined.VerifiedUser
        )

        AuthSecurityStrip(
            text = "Mã OTP có hiệu lực 5 phút và tối đa 5 lần nhập sai."
        )

        AuthTrustFooter()
    }
}

@Preview(showBackground = true)
@Composable
private fun ForgotPasswordOtpScreenPreview() {
    NearbyTheme {
        ForgotPasswordOtpScreen(
            state = ForgotPasswordOtpUiState(
                phone = "0912 345 678",
                otp = "1234",
                resendCountdownSeconds = 32L
            ),
            onBack = {},
            onOtpChange = {},
            onResendOtp = {},
            onSubmit = {}
        )
    }
}
