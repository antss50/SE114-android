package vn.edu.uit.nearby.ui.area

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import vn.edu.uit.nearby.core.common.TimeFormatter
import vn.edu.uit.nearby.core.designsystem.BannerTone
import vn.edu.uit.nearby.core.designsystem.NearbyBanner
import vn.edu.uit.nearby.core.designsystem.NearbyCard
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.core.designsystem.NearbyOutlinedButton
import vn.edu.uit.nearby.core.designsystem.NearbyPrimaryButton
import vn.edu.uit.nearby.core.designsystem.NearbySecondaryButton
import vn.edu.uit.nearby.core.designsystem.NearbyTextField
import vn.edu.uit.nearby.ui.auth.common.AuthErrorFormatter
import kotlin.math.roundToInt

@Composable
fun VerifyAreaRoute(
    mode: VerifyAreaMode,
    targetAreaId: String?,
    targetAreaLabel: String?,
    onBack: () -> Unit,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: VerifyAreaViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var permissionDenied by remember { mutableStateOf(false) }

    val hasFineLocationPermission = {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true
        permissionDenied = !granted
        if (granted) {
            viewModel.captureFreshFix()
        }
    }

    LaunchedEffect(mode, targetAreaId, targetAreaLabel) {
        viewModel.initialize(mode, targetAreaId, targetAreaLabel)
    }

    LaunchedEffect(uiState.hasLocationConsent) {
        if (uiState.hasLocationConsent && uiState.capturedFix == null && !uiState.isCapturingFix) {
            if (hasFineLocationPermission()) {
                viewModel.captureFreshFix()
            }
        }
    }

    VerifyAreaScreen(
        state = uiState,
        permissionDenied = permissionDenied,
        onBack = onBack,
        onGrantConsent = viewModel::grantLocationConsent,
        onCaptureFix = {
            if (hasFineLocationPermission()) {
                permissionDenied = false
                viewModel.captureFreshFix()
            } else {
                permissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
        },
        onLabelChange = viewModel::onLabelInputChange,
        onSubmit = viewModel::submitVerification,
        onSwitchToNewArea = { viewModel.switchToMode(VerifyAreaMode.NEW) },
        onSwitchToReplaceArea = {
            viewModel.switchToMode(
                VerifyAreaMode.REPLACE,
                targetAreaId = uiState.targetAreaId,
                targetAreaLabel = uiState.targetAreaLabel
            )
        },
        onSaveLabelAfterSuccess = viewModel::saveLabelAfterVerification,
        onDone = onFinished,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerifyAreaScreen(
    state: VerifyAreaUiState,
    permissionDenied: Boolean,
    onBack: () -> Unit,
    onGrantConsent: () -> Unit,
    onCaptureFix: () -> Unit,
    onLabelChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onSwitchToNewArea: () -> Unit,
    onSwitchToReplaceArea: () -> Unit,
    onSaveLabelAfterSuccess: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val screenTitle = when (state.mode) {
        VerifyAreaMode.NEW -> "Xác minh khu vực mới"
        VerifyAreaMode.RENEW -> "Gia hạn khu vực"
        VerifyAreaMode.REPLACE -> "Thay thế khu vực"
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
                title = { Text(text = screenTitle, style = MaterialTheme.typography.titleLarge) }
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
            if (state.isCheckingConsent) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = NearbyColors.LeafGreen)
                }
            } else if (state.verifiedArea != null) {
                // Success state + optional rename (FA1 step 4)
                NearbyCard(borderColor = NearbyColors.LeafGreen.copy(alpha = 0.5f)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = NearbyColors.LeafGreen,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = when {
                                    state.mode == VerifyAreaMode.NEW && state.wasRenewed ->
                                        "Đã gia hạn khu vực hiện có"
                                    state.wasRenewed ->
                                        "Gia hạn khu vực thành công!"
                                    else ->
                                        "Xác minh khu vực thành công!"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = NearbyColors.DeepPine
                            )
                        }

                        val expirySuffix = state.verifiedArea.expiresAt
                            ?.let { ", hiệu lực đến ${TimeFormatter.formatDate(it)}" }
                            .orEmpty()
                        Text(
                            text = if (state.mode == VerifyAreaMode.NEW && state.wasRenewed) {
                                "Vị trí GPS hiện tại nằm trong bán kính 1.500 m quanh \"${state.verifiedArea.label}\", nên hệ thống đã tự động gia hạn khu vực này$expirySuffix thay vì tạo mới trùng lặp."
                            } else {
                                "Khu vực \"${state.verifiedArea.label}\" đã được kích hoạt với bán kính ${state.verifiedArea.rangeLevel.radiusKm} km$expirySuffix."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = NearbyColors.CharcoalSlate
                        )

                        if (state.mode == VerifyAreaMode.NEW && state.wasRenewed) {
                            Text(
                                text = "Mẹo: Để thêm khu vực thứ 2, vị trí GPS cần cách khu vực hiện tại hơn 1,5 km.",
                                style = MaterialTheme.typography.bodySmall,
                                color = NearbyColors.MutedSlate
                            )
                        }

                        if (!state.wasRenewed) {
                            NearbyTextField(
                                value = state.labelInput,
                                onValueChange = onLabelChange,
                                label = "Đặt tên gợi nhớ cho khu vực",
                                placeholder = "VD: Nhà, Công ty, KTX..."
                            )
                            if (state.labelSaved) {
                                NearbyBanner(
                                    message = "Đã lưu tên khu vực.",
                                    tone = BannerTone.SUCCESS
                                )
                            } else {
                                NearbySecondaryButton(
                                    text = if (state.isSavingLabel) "Đang lưu tên..." else "Lưu tên khu vực",
                                    onClick = onSaveLabelAfterSuccess,
                                    enabled = !state.isSavingLabel && state.labelInput.isNotBlank()
                                )
                            }
                        }

                        NearbyPrimaryButton(
                            text = "Hoàn tất",
                            onClick = onDone
                        )
                    }
                }
            } else if (!state.hasLocationConsent) {
                // F9 consent gate before GPS
                NearbyCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Cần đồng ý sử dụng vị trí chính xác",
                            style = MaterialTheme.typography.titleMedium,
                            color = NearbyColors.CharcoalSlate
                        )
                        Text(
                            text = "Nearby sử dụng vị trí GPS chính xác tại thời điểm này để xác minh bạn đang ở trong khu vực hoạt động (Điều khoản vị trí v${state.locationTermsVersion}). Toạ độ chính xác không bao giờ hiển thị cho người dùng khác.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NearbyColors.MutedSlate
                        )
                        NearbyPrimaryButton(
                            text = "Đồng ý điều khoản vị trí",
                            onClick = onGrantConsent,
                            loading = state.isGrantingConsent
                        )
                    }
                }
            } else {
                if (permissionDenied) {
                    NearbyBanner(
                        title = "Chưa có quyền vị trí chính xác",
                        message = "Vui lòng cấp quyền vị trí chính xác (Fine Location) trong cài đặt để xác minh khu vực.",
                        tone = BannerTone.WARNING
                    )
                }

                if (!state.errorMessage.isNullOrBlank()) {
                    NearbyBanner(
                        message = state.errorMessage,
                        tone = BannerTone.ERROR
                    )
                }

                if (state.guidanceMessages.isNotEmpty()) {
                    NearbyBanner(
                        title = "Tín hiệu GPS chưa đạt yêu cầu",
                        message = state.guidanceMessages.joinToString("\n") { "• ${it.message}" },
                        tone = BannerTone.WARNING
                    )
                }

                state.outOfRenewRadiusMeters?.let { meters ->
                    NearbyCard(borderColor = NearbyColors.WarmAmber.copy(alpha = 0.6f)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Bạn đang cách khu vực khoảng $meters m",
                                style = MaterialTheme.typography.titleMedium,
                                color = NearbyColors.AmberTitleDark
                            )
                            Text(
                                text = "Gia hạn yêu cầu đứng trong bán kính 1.500 m quanh tâm khu vực cũ. Bạn có thể thêm khu vực mới hoặc thay thế khu vực này.",
                                style = MaterialTheme.typography.bodySmall,
                                color = NearbyColors.MutedSlate
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                NearbySecondaryButton(
                                    text = "Thêm khu vực mới",
                                    onClick = onSwitchToNewArea,
                                    modifier = Modifier.weight(1f)
                                )
                                NearbyOutlinedButton(
                                    text = "Thay thế khu vực",
                                    onClick = onSwitchToReplaceArea,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                if (state.mode != VerifyAreaMode.NEW && !state.targetAreaLabel.isNullOrBlank()) {
                    NearbyBanner(
                        message = if (state.mode == VerifyAreaMode.RENEW) {
                            "Đang gia hạn cho khu vực: ${state.targetAreaLabel}"
                        } else {
                            "Vị trí mới sẽ thay thế khu vực: ${state.targetAreaLabel}"
                        },
                        tone = BannerTone.INFO
                    )
                }

                // GPS Integrity & Anti-Spoofing Card matching docs/design/gps-verification/screen.png
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = NearbyColors.SurfaceLow,
                    border = BorderStroke(1.dp, NearbyColors.GhostGreenBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = NearbyColors.TonalGreenBg,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Shield,
                                        contentDescription = null,
                                        tint = NearbyColors.DeepPine,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "Tính toàn vẹn GPS & Chống giả mạo",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = NearbyColors.CharcoalSlate
                                )
                                Text(
                                    text = "Kiểm tra tín hiệu thực tế trước khi gửi xác minh",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NearbyColors.MutedSlate
                                )
                            }
                        }

                        val fix = state.capturedFix
                        val accuracyOk = fix != null && fix.accuracyMeters <= 100.0
                        val mockOk = fix != null && !fix.mockLocation

                        GpsIntegrityCheckRow(
                            title = "Trình giả lập vị trí",
                            subtitle = when {
                                fix == null -> "Chưa kiểm tra tín hiệu"
                                mockOk -> "Đã tắt • Dữ liệu GPS gốc từ thiết bị"
                                else -> "Phát hiện vị trí giả lập (Mock Location)"
                            },
                            badge = when {
                                fix == null -> "Chờ"
                                mockOk -> "Đạt"
                                else -> "Lỗi"
                            },
                            isOk = mockOk
                        )

                        GpsIntegrityCheckRow(
                            title = "Độ chính xác ngang GPS",
                            subtitle = when {
                                fix == null -> "Yêu cầu sai số ≤ 100 m"
                                accuracyOk -> "Đạt chuẩn xác minh (≤ 100 m)"
                                else -> "Sai số quá lớn — hãy ra khu vực thoáng ngoài trời"
                            },
                            badge = when {
                                fix == null -> "Chờ"
                                else -> "${fix.accuracyMeters.roundToInt()} m"
                            },
                            isOk = accuracyOk
                        )

                        GpsIntegrityCheckRow(
                            title = "Hạn mức xác minh khu vực",
                            subtitle = "Tối đa 5 lần thử/ngày • 3 lần thay đổi khu vực/30 ngày",
                            badge = "Tuân thủ",
                            isOk = true
                        )

                        NearbyOutlinedButton(
                            text = if (state.isCapturingFix) "Đang lấy tín hiệu GPS..." else "Cập nhật tín hiệu GPS hiện tại",
                            onClick = onCaptureFix,
                            enabled = !state.isCapturingFix && !state.isSubmitting
                        )
                    }
                }

                if (state.mode != VerifyAreaMode.RENEW) {
                    NearbyCard {
                        NearbyTextField(
                            value = state.labelInput,
                            onValueChange = onLabelChange,
                            label = "Tên khu vực (tuỳ chọn)",
                            placeholder = "VD: Nhà, Công ty, KTX Khu A..."
                        )
                    }
                }

                val submitLabel = when {
                    state.cooldownSeconds > 0L ->
                        "Thử lại sau ${AuthErrorFormatter.formatCountdown(state.cooldownSeconds)}"
                    state.mode == VerifyAreaMode.RENEW -> "Gia hạn khu vực tại đây"
                    state.mode == VerifyAreaMode.REPLACE -> "Xác minh & thay thế tại đây"
                    else -> "Xác minh tại đây"
                }

                NearbyPrimaryButton(
                    text = submitLabel,
                    onClick = onSubmit,
                    enabled = state.capturedFix != null && state.cooldownSeconds == 0L && !state.isCapturingFix,
                    loading = state.isSubmitting,
                    leadingIcon = Icons.Outlined.MyLocation
                )

                if (state.areaLimitReached) {
                    NearbyOutlinedButton(
                        text = "Quay lại quản lý khu vực",
                        onClick = onBack
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun GpsIntegrityCheckRow(
    title: String,
    subtitle: String,
    badge: String,
    isOk: Boolean
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = NearbyColors.PureWhite,
        border = BorderStroke(1.dp, NearbyColors.SubtleBorder.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (isOk) Icons.Outlined.CheckCircle else Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = if (isOk) NearbyColors.LeafGreen else NearbyColors.WarmAmber,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = NearbyColors.CharcoalSlate
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = NearbyColors.MutedSlate
                )
            }
            Surface(
                shape = CircleShape,
                color = if (isOk) NearbyColors.TonalGreenBg else NearbyColors.WarmAmberBg
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isOk) NearbyColors.DeepPine else NearbyColors.AmberTextDark,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

