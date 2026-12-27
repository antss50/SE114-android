package vn.edu.uit.nearby.ui.profile.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import vn.edu.uit.nearby.core.designsystem.BannerTone
import vn.edu.uit.nearby.core.designsystem.NearbyBanner
import vn.edu.uit.nearby.core.designsystem.NearbyCard
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.core.designsystem.NearbyOutlinedButton
import vn.edu.uit.nearby.core.designsystem.NearbyPrimaryButton
import vn.edu.uit.nearby.core.designsystem.NearbySecondaryButton
import vn.edu.uit.nearby.core.designsystem.NearbyTextField
import vn.edu.uit.nearby.core.designsystem.PasswordStrengthIndicator

@Composable
fun SettingsRoute(
    onBack: () -> Unit,
    onOpenBlockedUsers: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onAccountDeletedToLogin: (String) -> Unit,
    modifier: Modifier = Modifier,
    verifyEmailToken: String? = null,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(verifyEmailToken) {
        if (!verifyEmailToken.isNullOrBlank()) {
            viewModel.verifyEmailTokenIfNeeded(verifyEmailToken)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.navEvents.collect { event ->
            when (event) {
                is SettingsNavEvent.AccountDeletedToLogin -> onAccountDeletedToLogin(event.message)
            }
        }
    }

    SettingsScreen(
        state = uiState,
        onBack = onBack,
        onOpenBlockedUsers = onOpenBlockedUsers,
        onOpenNotificationSettings = onOpenNotificationSettings,
        onCurrentPasswordChange = viewModel::onCurrentPasswordChange,
        onNewPasswordChange = viewModel::onNewPasswordChange,
        onSubmitChangePassword = viewModel::submitChangePassword,
        onEmailInputChange = viewModel::onEmailInputChange,
        onSubmitUpdateEmail = viewModel::submitUpdateEmail,
        onResendEmailVerification = viewModel::resendVerificationEmail,
        onToggleLocationConsent = viewModel::toggleLocationConsent,
        onTogglePushMarketing = viewModel::togglePushMarketing,
        onOpenDeleteDialog = viewModel::openDeleteAccountDialog,
        onDismissDeleteDialog = viewModel::dismissDeleteAccountDialog,
        onDeletePasswordChange = viewModel::onDeletePasswordChange,
        onConfirmDeleteAccount = viewModel::confirmDeleteAccount,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onBack: () -> Unit,
    onOpenBlockedUsers: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onCurrentPasswordChange: (String) -> Unit,
    onNewPasswordChange: (String) -> Unit,
    onSubmitChangePassword: () -> Unit,
    onEmailInputChange: (String) -> Unit,
    onSubmitUpdateEmail: () -> Unit,
    onResendEmailVerification: () -> Unit,
    onToggleLocationConsent: (Boolean) -> Unit,
    onTogglePushMarketing: (Boolean) -> Unit,
    onOpenDeleteDialog: () -> Unit,
    onDismissDeleteDialog: () -> Unit,
    onDeletePasswordChange: (String) -> Unit,
    onConfirmDeleteAccount: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        containerColor = NearbyColors.CanvasMint,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = NearbyColors.CanvasMint,
                    titleContentColor = NearbyColors.CharcoalSlate
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Quay lại"
                        )
                    }
                },
                title = {
                    Text(
                        text = "Cài đặt & Quyền riêng tư",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!state.bannerMessage.isNullOrBlank()) {
                NearbyBanner(
                    message = state.bannerMessage,
                    tone = if (state.isBannerError) BannerTone.ERROR else BannerTone.SUCCESS
                )
            }

            if (state.showResendFromInvalidToken) {
                NearbySecondaryButton(
                    text = "Gửi lại email xác minh",
                    onClick = onResendEmailVerification,
                    enabled = !state.isResendingVerification
                )
            }

            // 1. Email & Verification (F8)
            NearbyCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val emailVerified = state.profile?.emailVerified == true
                    val hasEmail = !state.profile?.email.isNullOrBlank()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Email khôi phục & đăng nhập",
                            style = MaterialTheme.typography.titleMedium,
                            color = NearbyColors.CharcoalSlate
                        )
                        if (hasEmail) {
                            Text(
                                text = if (emailVerified) "Đã xác minh" else "Chưa xác minh",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (emailVerified) NearbyColors.OlivePrimaryText else NearbyColors.WarmAmber
                            )
                        }
                    }

                    NearbyTextField(
                        value = state.emailInput,
                        onValueChange = onEmailInputChange,
                        label = "Địa chỉ email",
                        placeholder = "ten@example.com",
                        errorText = state.emailError,
                        enabled = !state.isSavingEmail
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NearbyPrimaryButton(
                            text = "Lưu email",
                            onClick = onSubmitUpdateEmail,
                            loading = state.isSavingEmail,
                            modifier = Modifier.weight(1f)
                        )
                        if (hasEmail && !emailVerified) {
                            NearbyOutlinedButton(
                                text = "Gửi lại mã",
                                onClick = onResendEmailVerification,
                                enabled = !state.isResendingVerification,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 2. Change Password (F8)
            NearbyCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Đổi mật khẩu",
                        style = MaterialTheme.typography.titleMedium,
                        color = NearbyColors.CharcoalSlate
                    )

                    NearbyTextField(
                        value = state.currentPassword,
                        onValueChange = onCurrentPasswordChange,
                        label = "Mật khẩu hiện tại",
                        isPassword = true,
                        errorText = state.currentPasswordError,
                        enabled = !state.isChangingPassword
                    )

                    NearbyTextField(
                        value = state.newPassword,
                        onValueChange = onNewPasswordChange,
                        label = "Mật khẩu mới",
                        isPassword = true,
                        errorText = state.newPasswordError,
                        enabled = !state.isChangingPassword
                    )

                    PasswordStrengthIndicator(
                        password = state.newPassword,
                        checkResult = state.passwordCheck,
                        serverViolations = state.passwordViolations
                    )

                    NearbyPrimaryButton(
                        text = "Cập nhật mật khẩu",
                        onClick = onSubmitChangePassword,
                        loading = state.isChangingPassword
                    )
                }
            }

            // 3. Privacy & Consents (F9)
            NearbyCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Quyền riêng tư & Đồng ý",
                        style = MaterialTheme.typography.titleMedium,
                        color = NearbyColors.CharcoalSlate
                    )

                    ConsentSwitchRow(
                        title = "Vị trí chính xác (v${state.locationTermsVersion})",
                        subtitle = "Dùng khi xác minh khu vực hoạt động và check-in điểm hẹn.",
                        checked = state.locationConsentGranted,
                        enabled = !state.isUpdatingConsent,
                        onCheckedChange = onToggleLocationConsent
                    )

                    HorizontalDivider(color = NearbyColors.SurfaceContainer)

                    ConsentSwitchRow(
                        title = "Thông báo ưu đãi & tin tức",
                        subtitle = "Nhận thông báo tiếp thị qua push notification.",
                        checked = state.pushMarketingGranted,
                        enabled = !state.isUpdatingConsent,
                        onCheckedChange = onTogglePushMarketing
                    )

                    HorizontalDivider(color = NearbyColors.SurfaceContainer)

                    ConsentSwitchRow(
                        title = "Điều khoản & Chính sách bảo mật",
                        subtitle = "Bắt buộc để duy trì tài khoản Nearby.",
                        checked = true,
                        enabled = false,
                        onCheckedChange = {}
                    )
                }
            }

            // Notification settings (A30)
            NearbyCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable(onClick = onOpenNotificationSettings),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Notifications,
                        contentDescription = null,
                        tint = NearbyColors.CharcoalSlate,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Cài đặt thông báo",
                            style = MaterialTheme.typography.titleSmall,
                            color = NearbyColors.CharcoalSlate
                        )
                        Text(
                            text = "Chọn loại thông báo đẩy và giờ yên tĩnh.",
                            style = MaterialTheme.typography.bodySmall,
                            color = NearbyColors.MutedSlate
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = null,
                        tint = NearbyColors.MutedSlate
                    )
                }
            }

            // 4. Blocked Users (F10)
            NearbyCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable(onClick = onOpenBlockedUsers),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Block,
                        contentDescription = null,
                        tint = NearbyColors.CharcoalSlate,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Danh sách người dùng đã chặn",
                            style = MaterialTheme.typography.titleSmall,
                            color = NearbyColors.CharcoalSlate
                        )
                        Text(
                            text = "Quản lý và bỏ chặn các tài khoản bạn đã ẩn.",
                            style = MaterialTheme.typography.bodySmall,
                            color = NearbyColors.MutedSlate
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = null,
                        tint = NearbyColors.MutedSlate
                    )
                }
            }

            // 5. Delete Account (F11)
            NearbyCard(borderColor = NearbyColors.BrickRed.copy(alpha = 0.25f)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteForever,
                            contentDescription = null,
                            tint = NearbyColors.BrickRed,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Xoá tài khoản",
                            style = MaterialTheme.typography.titleMedium,
                            color = NearbyColors.BrickRed
                        )
                    }
                    Text(
                        text = "Tài khoản sẽ có thời gian ân hạn 7 ngày trước khi bị ẩn danh vĩnh viễn. Đăng nhập lại trong 7 ngày sẽ huỷ yêu cầu xoá.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NearbyColors.MutedSlate
                    )
                    NearbyOutlinedButton(
                        text = "Yêu cầu xoá tài khoản",
                        onClick = onOpenDeleteDialog,
                        borderColor = NearbyColors.BrickRed,
                        contentColor = NearbyColors.BrickRed
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (state.showDeleteDialog) {
        AlertDialog(
            onDismissRequest = onDismissDeleteDialog,
            containerColor = NearbyColors.PureWhite,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = "Xác nhận xoá tài khoản?",
                    style = MaterialTheme.typography.titleLarge,
                    color = NearbyColors.BrickRed
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Sau khi xác nhận, bạn sẽ bị đăng xuất khỏi mọi thiết bị. Tài khoản sẽ bị xoá vĩnh viễn sau 7 ngày nếu bạn không đăng nhập lại.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NearbyColors.MutedSlate
                    )
                    NearbyTextField(
                        value = state.deletePassword,
                        onValueChange = onDeletePasswordChange,
                        label = "Nhập mật khẩu hiện tại",
                        isPassword = true,
                        errorText = state.deletePasswordError,
                        enabled = !state.isDeletingAccount
                    )
                    if (state.deletionBlockers.isNotEmpty()) {
                        NearbyBanner(
                            title = "Chưa thể xoá tài khoản",
                            message = "Vui lòng xử lý xong các mục sau: ${state.deletionBlockers.joinToString(", ")}",
                            tone = BannerTone.WARNING
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = onConfirmDeleteAccount,
                    enabled = !state.isDeletingAccount
                ) {
                    Text(
                        text = if (state.isDeletingAccount) "Đang xử lý..." else "Xoá tài khoản",
                        color = NearbyColors.BrickRed,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismissDeleteDialog,
                    enabled = !state.isDeletingAccount
                ) {
                    Text("Huỷ", color = NearbyColors.DeepPine)
                }
            }
        )
    }
}

@Composable
private fun ConsentSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = NearbyColors.CharcoalSlate
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = NearbyColors.MutedSlate
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = NearbyColors.PureWhite,
                checkedTrackColor = NearbyColors.LeafGreen
            )
        )
    }
}

