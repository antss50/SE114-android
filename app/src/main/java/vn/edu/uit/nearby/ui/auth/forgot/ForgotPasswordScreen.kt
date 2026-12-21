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
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.LockReset
import androidx.compose.material.icons.outlined.MarkEmailRead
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
import vn.edu.uit.nearby.core.designsystem.NearbyOutlinedButton
import vn.edu.uit.nearby.core.designsystem.NearbyPrimaryButton
import vn.edu.uit.nearby.core.designsystem.NearbyTextField
import vn.edu.uit.nearby.core.designsystem.NearbyTheme
import vn.edu.uit.nearby.ui.auth.common.AuthErrorFormatter

@Composable
fun ForgotPasswordRoute(
    prefillIdentifier: String?,
    bannerMessage: String?,
    onBack: () -> Unit,
    onNavigateToOtp: (phone: String, challengeId: String, resendAfterSeconds: Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ForgotPasswordViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(prefillIdentifier, bannerMessage) {
        viewModel.applyInitialArgs(prefillIdentifier, bannerMessage)
    }

    LaunchedEffect(Unit) {
        viewModel.navEvents.collect { event ->
            when (event) {
                is ForgotPasswordNavEvent.ToOtpVerify -> onNavigateToOtp(
                    event.phone,
                    event.challengeId,
                    event.resendAfterSeconds
                )
            }
        }
    }

    ForgotPasswordScreen(
        state = uiState,
        onBack = onBack,
        onIdentifierChange = viewModel::onIdentifierChange,
        onSubmit = viewModel::submit,
        modifier = modifier
    )
}

@Composable
fun ForgotPasswordScreen(
    state: ForgotPasswordUiState,
    onBack: () -> Unit,
    onIdentifierChange: (String) -> Unit,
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
                    text = "Khôi phục mật khẩu",
                    style = MaterialTheme.typography.labelMedium,
                    color = NearbyColors.DeepPine,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        AuthBrandHeader(
            title = "Quên mật khẩu?",
            subtitle = "Nhập số điện thoại để nhận mã OTP qua SMS, hoặc email đã xác minh để nhận liên kết đặt lại.",
            icon = Icons.Outlined.LockReset
        )

        if (!state.bannerMessage.isNullOrBlank()) {
            NearbyBanner(
                message = state.bannerMessage,
                tone = BannerTone.ERROR
            )
        }

        if (!state.emailSentTo.isNullOrBlank()) {
            NearbyBanner(
                title = "Kiểm tra hộp thư",
                message = "Nếu địa chỉ ${state.emailSentTo} đã được xác minh, bạn sẽ nhận được liên kết đặt lại mật khẩu có hiệu lực trong 30 phút.",
                tone = BannerTone.SUCCESS
            )
        }

        NearbyTextField(
            value = state.identifier,
            onValueChange = onIdentifierChange,
            label = "Số điện thoại hoặc email đã xác minh",
            placeholder = "0912 345 678 hoặc email@domain.com",
            errorText = state.identifierError,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.MarkEmailRead,
                    contentDescription = null,
                    tint = NearbyColors.MutedSlate
                )
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = {
                if (state.canSubmit) onSubmit()
            })
        )

        val buttonLabel = if (state.rateLimitRemainingSeconds > 0L) {
            "Thử lại sau ${AuthErrorFormatter.formatCountdown(state.rateLimitRemainingSeconds)}"
        } else {
            "Tiếp tục"
        }

        NearbyPrimaryButton(
            text = buttonLabel,
            onClick = onSubmit,
            enabled = state.canSubmit,
            loading = state.isSubmitting,
            leadingIcon = Icons.AutoMirrored.Outlined.Send
        )

        NearbyOutlinedButton(
            text = "Quay lại đăng nhập",
            onClick = onBack
        )

        AuthSecurityStrip(
            text = "Liên kết đặt lại mật khẩu có hiệu lực 30 phút và chỉ sử dụng một lần."
        )

        AuthTrustFooter()
    }
}

@Preview(showBackground = true)
@Composable
private fun ForgotPasswordScreenPreview() {
    NearbyTheme {
        ForgotPasswordScreen(
            state = ForgotPasswordUiState(
                identifier = "an@example.com",
                emailSentTo = "an@example.com"
            ),
            onBack = {},
            onIdentifierChange = {},
            onSubmit = {}
        )
    }
}
