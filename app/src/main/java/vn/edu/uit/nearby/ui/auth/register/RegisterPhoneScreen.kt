package vn.edu.uit.nearby.ui.auth.register

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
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
import vn.edu.uit.nearby.core.designsystem.NearbyPrimaryButton
import vn.edu.uit.nearby.core.designsystem.NearbyTextField
import vn.edu.uit.nearby.core.designsystem.NearbyTheme
import vn.edu.uit.nearby.core.designsystem.NearbyTrustCalloutCard
import vn.edu.uit.nearby.ui.auth.common.AuthErrorFormatter

private enum class PolicySheetType {
    TERMS,
    PRIVACY
}

@Composable
fun RegisterPhoneRoute(
    initialBannerMessage: String?,
    onBack: () -> Unit,
    onNavigateToLogin: () -> Unit,
    onNavigateToOtp: (RegisterPhoneNavEvent.ToOtpStep) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RegisterPhoneViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(initialBannerMessage) {
        viewModel.applyInitialBanner(initialBannerMessage)
    }

    LaunchedEffect(Unit) {
        viewModel.navEvents.collect { event ->
            when (event) {
                is RegisterPhoneNavEvent.ToOtpStep -> onNavigateToOtp(event)
            }
        }
    }

    RegisterPhoneScreen(
        state = uiState,
        onBack = onBack,
        onPhoneChange = viewModel::onPhoneChange,
        onTermsAcceptedChange = viewModel::onTermsAcceptedChange,
        onPrivacyAcceptedChange = viewModel::onPrivacyAcceptedChange,
        onPushMarketingChange = viewModel::onPushMarketingChange,
        onSubmit = viewModel::submit,
        onLoginClick = onNavigateToLogin,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterPhoneScreen(
    state: RegisterPhoneUiState,
    onBack: () -> Unit,
    onPhoneChange: (String) -> Unit,
    onTermsAcceptedChange: (Boolean) -> Unit,
    onPrivacyAcceptedChange: (Boolean) -> Unit,
    onPushMarketingChange: (Boolean) -> Unit,
    onSubmit: () -> Unit,
    onLoginClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activePolicySheet by remember { mutableStateOf<PolicySheetType?>(null) }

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
            title = "Tham gia chợ khu phố tin cậy",
            subtitle = "Mua bán, trao đổi đồ cũ an toàn ngay trong khu vực đã xác minh."
        )

        AuthModeSegmentedSwitch(
            isRegisterSelected = true,
            onSelectRegister = {},
            onSelectLogin = onLoginClick
        )

        if (!state.bannerMessage.isNullOrBlank()) {
            NearbyBanner(
                message = state.bannerMessage,
                tone = BannerTone.ERROR
            )
        }

        NearbyTextField(
            value = state.phone,
            onValueChange = onPhoneChange,
            label = "Số điện thoại",
            placeholder = "0912 345 678",
            trailingLabel = "",
            supportingText = "",
            errorText = state.phoneError,
            fieldTestTag = "phone_input",
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.PhoneAndroid,
                    contentDescription = null,
                    tint = NearbyColors.MutedSlate
                )
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Phone,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = {
                if (state.canSubmit) onSubmit()
            })
        )

        NearbyTrustCalloutCard(
            title = "Xác thực danh tính thật",
            badgeText = "SMS OTP",
            description = "Mã xác thực 6 chữ số gửi qua SMS giúp đảm bảo mỗi tài khoản là người dùng thật trong khu phố."
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = NearbyColors.SurfaceLow
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ConsentCheckboxRow(
                    checked = state.termsAccepted,
                    onCheckedChange = onTermsAcceptedChange,
                    prefix = "Tôi đồng ý với ",
                    linkText = "Điều khoản sử dụng",
                    checkboxTag = "terms_checkbox",
                    checkboxDescription = "Đồng ý Điều khoản sử dụng",
                    onLinkClick = { activePolicySheet = PolicySheetType.TERMS }
                )

                ConsentCheckboxRow(
                    checked = state.privacyAccepted,
                    onCheckedChange = onPrivacyAcceptedChange,
                    prefix = "Tôi đồng ý với ",
                    linkText = "Chính sách bảo mật",
                    checkboxTag = "privacy_checkbox",
                    checkboxDescription = "Đồng ý Chính sách bảo mật",
                    onLinkClick = { activePolicySheet = PolicySheetType.PRIVACY }
                )

                if (!state.consentError.isNullOrBlank()) {
                    Text(
                        text = state.consentError,
                        style = MaterialTheme.typography.bodySmall,
                        color = NearbyColors.BrickRed,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }

                HorizontalDivider(
                    color = NearbyColors.SubtleBorder,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable { onPushMarketingChange(!state.pushMarketing) }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Nhận thông báo ưu đãi & tin rao trong khu vực",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NearbyColors.CharcoalSlate
                        )
                        Text(
                            text = "",
                            style = MaterialTheme.typography.bodySmall,
                            color = NearbyColors.MutedSlate
                        )
                    }
                    Switch(
                        checked = state.pushMarketing,
                        onCheckedChange = onPushMarketingChange,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = NearbyColors.PureWhite,
                            checkedTrackColor = NearbyColors.LeafGreen
                        )
                    )
                }
            }
        }

        val buttonLabel = if (state.rateLimitRemainingSeconds > 0L) {
            "Gửi lại sau ${AuthErrorFormatter.formatCountdown(state.rateLimitRemainingSeconds)}"
        } else {
            "Gửi mã"
        }

        NearbyPrimaryButton(
            text = buttonLabel,
            onClick = onSubmit,
            enabled = state.canSubmit,
            loading = state.isSubmitting,
            leadingIcon = Icons.Outlined.Sms
        )

        AuthTrustFooter()
    }

    activePolicySheet?.let { sheet ->
        ModalBottomSheet(
            onDismissRequest = { activePolicySheet = null },
            containerColor = NearbyColors.PureWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (sheet == PolicySheetType.TERMS) {
                        "Điều khoản sử dụng"
                    } else {
                        "Chính sách bảo mật "
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = NearbyColors.CharcoalSlate
                )
                Text(
                    text = if (sheet == PolicySheetType.TERMS) {
                        "Khi sử dụng Nearby, bạn cam kết cung cấp thông tin trung thực, giao dịch văn minh với hàng xóm và tuân thủ các quy định an toàn cộng đồng của nền tảng."
                    } else {
                        "Nearby chỉ sử dụng số điện thoại để xác minh tài khoản và bảo vệ an toàn cộng đồng. Dữ liệu vị trí chính xác chỉ được thu thập khi bạn cấp quyền rõ ràng ở bước thiết lập khu vực."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = NearbyColors.MutedSlate
                )
                Spacer(modifier = Modifier.height(8.dp))
                NearbyPrimaryButton(
                    text = "Đã hiểu",
                    onClick = { activePolicySheet = null }
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun ConsentCheckboxRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    prefix: String,
    linkText: String,
    checkboxTag: String,
    checkboxDescription: String,
    onLinkClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(
                checkedColor = NearbyColors.LeafGreen,
                checkmarkColor = NearbyColors.PureWhite
            ),
            modifier = Modifier
                .testTag(checkboxTag)
                .semantics { contentDescription = checkboxDescription }
        )
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = prefix,
                style = MaterialTheme.typography.bodyMedium,
                color = NearbyColors.CharcoalSlate
            )
            Text(
                text = linkText,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = TextDecoration.Underline
                ),
                color = NearbyColors.OlivePrimaryText,
                modifier = Modifier.clickable(onClick = onLinkClick)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RegisterPhoneScreenPreview() {
    NearbyTheme {
        RegisterPhoneScreen(
            state = RegisterPhoneUiState(
                phone = "0912 345 678",
                termsAccepted = true,
                privacyAccepted = false
            ),
            onBack = {},
            onPhoneChange = {},
            onTermsAcceptedChange = {},
            onPrivacyAcceptedChange = {},
            onPushMarketingChange = {},
            onSubmit = {},
            onLoginClick = {}
        )
    }
}
