package vn.edu.uit.nearby.ui.profile.edit

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import coil3.compose.AsyncImage
import vn.edu.uit.nearby.core.designsystem.BannerTone
import vn.edu.uit.nearby.core.designsystem.NearbyBanner
import vn.edu.uit.nearby.core.designsystem.NearbyCard
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.core.designsystem.NearbyOutlinedButton
import vn.edu.uit.nearby.core.designsystem.NearbyPrimaryButton
import vn.edu.uit.nearby.core.designsystem.NearbyTextField
import vn.edu.uit.nearby.core.designsystem.NearbyTheme
import vn.edu.uit.nearby.domain.model.UserProfile
import vn.edu.uit.nearby.ui.profile.InfoRow
import vn.edu.uit.nearby.ui.profile.InfoText
import vn.edu.uit.nearby.ui.profile.MenuDivider
import vn.edu.uit.nearby.ui.profile.MenuGroup
import vn.edu.uit.nearby.ui.profile.PayoutInfo
import vn.edu.uit.nearby.ui.profile.emailInfo
import vn.edu.uit.nearby.ui.profile.payoutInfo
import vn.edu.uit.nearby.ui.profile.phoneInfo

@Composable
fun EditProfileRoute(
    onBack: () -> Unit,
    onOpenPayoutAccount: () -> Unit,
    onOpenManageAreas: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EditProfileViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) { viewModel.refreshPayoutAccount() }
    }
    val context = LocalContext.current

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val contentResolver = context.contentResolver
            val mimeType = contentResolver.getType(uri)
            val bytes = runCatching {
                contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }.getOrNull()
            viewModel.onAvatarSelected(mimeType, bytes)
        }
    }

    EditProfileScreen(
        state = uiState,
        onBack = onBack,
        onDisplayNameChange = viewModel::onDisplayNameChange,
        onSaveName = viewModel::saveDisplayName,
        onPickAvatar = {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        },
        onRemoveAvatar = viewModel::removeAvatar,
        onToggleEditor = viewModel::toggleEditor,
        onEmailChange = viewModel::onEmailChange,
        onSaveEmail = viewModel::saveEmail,
        onResendVerification = viewModel::resendVerificationEmail,
        onOpenPayoutAccount = onOpenPayoutAccount,
        onOpenManageAreas = onOpenManageAreas,
        onOpenSettings = onOpenSettings,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileScreen(
    state: EditProfileUiState,
    onBack: () -> Unit,
    onDisplayNameChange: (String) -> Unit,
    onSaveName: () -> Unit,
    onPickAvatar: () -> Unit,
    onRemoveAvatar: () -> Unit,
    onToggleEditor: (EditableInfo) -> Unit,
    onEmailChange: (String) -> Unit,
    onSaveEmail: () -> Unit,
    onResendVerification: () -> Unit,
    onOpenPayoutAccount: () -> Unit,
    onOpenManageAreas: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scroll = rememberScrollState()
    // The banner is at the top, out of sight when a lower editor was just saved.
    LaunchedEffect(state.bannerMessage) {
        if (state.bannerMessage != null) scroll.animateScrollTo(0)
    }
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
                        text = "Thông tin cá nhân",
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
                .imePadding()
                .verticalScroll(scroll)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!state.bannerMessage.isNullOrBlank()) {
                NearbyBanner(
                    message = state.bannerMessage,
                    tone = if (state.isBannerError) BannerTone.ERROR else BannerTone.SUCCESS
                )
            }

            NearbyCard {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Ảnh đại diện",
                        style = MaterialTheme.typography.titleMedium,
                        color = NearbyColors.CharcoalSlate,
                        modifier = Modifier.align(Alignment.Start)
                    )

                    Box(
                        modifier = Modifier.size(104.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = NearbyColors.TonalGreenBg,
                            border = BorderStroke(2.dp, NearbyColors.LeafGreen.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            val avatarUrl = state.profile?.avatarUrl
                            if (!avatarUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = avatarUrl,
                                    contentDescription = "Ảnh đại diện hiện tại",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                )
                            } else {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Person,
                                        contentDescription = null,
                                        tint = NearbyColors.DeepPine,
                                        modifier = Modifier.size(48.dp)
                                    )
                                }
                            }
                        }

                        if (state.isUploadingAvatar || state.isRemovingAvatar) {
                            CircularProgressIndicator(
                                color = NearbyColors.LeafGreen,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }

                    Text(
                        text = "Hỗ trợ định dạng JPEG, PNG hoặc WebP, dung lượng tối đa 5 MB.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NearbyColors.MutedSlate
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NearbyOutlinedButton(
                            text = "Chọn ảnh mới",
                            onClick = onPickAvatar,
                            enabled = !state.isUploadingAvatar && !state.isRemovingAvatar,
                            modifier = Modifier.weight(1f)
                        )
                        if (!state.profile?.avatarUrl.isNullOrBlank()) {
                            TextButton(
                                onClick = onRemoveAvatar,
                                enabled = !state.isUploadingAvatar && !state.isRemovingAvatar,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Xoá ảnh đại diện",
                                    tint = NearbyColors.BrickRed,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Xoá ảnh",
                                    color = NearbyColors.BrickRed,
                                    modifier = Modifier.padding(start = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            state.profile?.let { profile ->
                MenuGroup(title = "CƠ BẢN") {
                    InfoRow(
                        icon = Icons.Outlined.Person,
                        label = "Tên hiển thị",
                        info = InfoText(profile.displayName),
                        onClick = { onToggleEditor(EditableInfo.NAME) },
                        trailing = { EditorToggle(state.editing == EditableInfo.NAME) }
                    )
                    AnimatedVisibility(visible = state.editing == EditableInfo.NAME) {
                        NameEditor(state, onDisplayNameChange, onSaveName)
                    }
                    MenuDivider()
                    val area = profile.areas.firstOrNull { it.active } ?: profile.areas.firstOrNull()
                    InfoRow(
                        icon = Icons.Outlined.LocationOn,
                        label = "Khu vực hoạt động",
                        info = InfoText(
                            area?.let { it.localityName?.takeIf(String::isNotBlank) ?: it.label } ?: "Chưa có khu vực"
                        ),
                        onClick = onOpenManageAreas
                    )
                }

                MenuGroup(title = "LIÊN HỆ & ĐĂNG NHẬP") {
                    InfoRow(
                        icon = Icons.Outlined.PhoneAndroid,
                        label = "Số điện thoại",
                        info = phoneInfo(profile),
                        onClick = null
                    )
                    Text(
                        text = "Bạn dùng số này để đăng nhập. Nearby chưa hỗ trợ đổi số điện thoại.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NearbyColors.MutedSlate,
                        modifier = Modifier.padding(start = 68.dp, end = 16.dp, bottom = 14.dp)
                    )
                    MenuDivider()
                    InfoRow(
                        icon = Icons.Outlined.Email,
                        label = "Email",
                        info = emailInfo(profile),
                        onClick = { onToggleEditor(EditableInfo.EMAIL) },
                        trailing = {
                            EditorToggle(
                                open = state.editing == EditableInfo.EMAIL,
                                action = if (profile.email.isNullOrBlank()) "Thêm" else "Sửa"
                            )
                        }
                    )
                    AnimatedVisibility(visible = state.editing == EditableInfo.EMAIL) {
                        EmailEditor(state, onEmailChange, onSaveEmail)
                    }
                    if (!profile.email.isNullOrBlank() && !profile.emailVerified && state.editing != EditableInfo.EMAIL) {
                        TextButton(
                            onClick = onResendVerification,
                            enabled = !state.isResendingVerification,
                            modifier = Modifier.padding(start = 56.dp, bottom = 6.dp)
                        ) {
                            Text("Gửi lại email xác minh", color = NearbyColors.DeepPine)
                        }
                    }
                    MenuDivider()
                    InfoRow(
                        icon = Icons.Outlined.Lock,
                        label = "Mật khẩu",
                        info = InfoText("Đổi trong Cài đặt & Quyền riêng tư"),
                        onClick = onOpenSettings
                    )
                }

                MenuGroup(title = "NHẬN TIỀN") {
                    InfoRow(
                        icon = Icons.Outlined.AccountBalance,
                        label = "Tài khoản ngân hàng",
                        info = payoutInfo(state.payout),
                        onClick = onOpenPayoutAccount
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun EditorToggle(open: Boolean, action: String = "Sửa") {
    Text(
        text = if (open) "Đóng" else action,
        style = MaterialTheme.typography.labelLarge,
        color = NearbyColors.DeepPine
    )
}

@Composable
private fun NameEditor(state: EditProfileUiState, onChange: (String) -> Unit, onSave: () -> Unit) {
    EditorColumn {
        NearbyTextField(
            value = state.displayName,
            onValueChange = onChange,
            label = "Tên hiển thị mới",
            placeholder = "Nhập tên từ 2 đến 30 ký tự",
            enabled = !state.isNameLocked && !state.isSavingName,
            errorText = state.displayNameError,
            supportingText = if (state.isNameLocked && !state.nameLockedUntilText.isNullOrBlank()) {
                "Có thể đổi tên sau ${state.nameLockedUntilText}"
            } else {
                "Tên hiển thị có thể thay đổi mỗi 30 ngày một lần."
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onSave() }),
            fieldTestTag = "edit_display_name_field"
        )
        NearbyPrimaryButton(
            text = "Lưu tên hiển thị",
            onClick = onSave,
            enabled = !state.isNameLocked && state.displayName.trim().length >= 2 &&
                state.displayName.trim() != state.profile?.displayName,
            loading = state.isSavingName
        )
    }
}

@Composable
private fun EmailEditor(state: EditProfileUiState, onChange: (String) -> Unit, onSave: () -> Unit) {
    EditorColumn {
        NearbyTextField(
            value = state.emailInput,
            onValueChange = onChange,
            label = "Địa chỉ email",
            placeholder = "ten@example.com",
            errorText = state.emailError,
            supportingText = "Nearby sẽ gửi liên kết xác minh tới địa chỉ này.",
            enabled = !state.isSavingEmail,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onSave() }),
            fieldTestTag = "edit_email_field"
        )
        NearbyPrimaryButton(text = "Lưu email", onClick = onSave, loading = state.isSavingEmail)
    }
}

@Composable
private fun EditorColumn(content: @Composable ColumnScope.() -> Unit) {
    val focus = remember { FocusRequester() }
    // Focusing the field also scrolls it above the keyboard.
    LaunchedEffect(Unit) { focus.requestFocus() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focus)
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}

@Preview(showBackground = true, heightDp = 1100)
@Composable
private fun EditProfileScreenPreview() {
    NearbyTheme {
        EditProfileScreen(
            state = EditProfileUiState(
                profile = UserProfile(
                    id = "1",
                    phone = "+84912345678",
                    email = "an@example.com",
                    displayName = "An Nguyễn",
                    avatarUrl = null,
                    role = "USER",
                    status = "ACTIVE",
                    areas = emptyList(),
                    phoneVerified = true,
                    emailVerified = true,
                    createdAt = "2026-10-18T03:00:00Z",
                    displayNameChangeAllowedAt = "2027-01-10T00:00:00Z"
                ),
                displayName = "An Nguyễn",
                payout = PayoutInfo.Missing,
                editing = EditableInfo.NAME,
                isNameLocked = true,
                nameLockedUntilText = "10/01/2027"
            ),
            onBack = {},
            onDisplayNameChange = {},
            onSaveName = {},
            onPickAvatar = {},
            onRemoveAvatar = {},
            onToggleEditor = {},
            onEmailChange = {},
            onSaveEmail = {},
            onResendVerification = {},
            onOpenPayoutAccount = {},
            onOpenManageAreas = {},
            onOpenSettings = {}
        )
    }
}

