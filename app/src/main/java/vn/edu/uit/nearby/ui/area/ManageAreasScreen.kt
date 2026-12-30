package vn.edu.uit.nearby.ui.area

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.outlined.AddLocationAlt
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import vn.edu.uit.nearby.domain.model.AreaRangeLevel
import vn.edu.uit.nearby.domain.model.VerifiedArea

private const val MAX_AREAS = 2

@Composable
fun ManageAreasRoute(
    onBack: () -> Unit,
    onAddNewArea: () -> Unit,
    onRenewArea: (areaId: String, areaLabel: String) -> Unit,
    onReplaceArea: (replaceAreaId: String, replaceAreaLabel: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ManageAreasViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.refresh()
    }

    ManageAreasScreen(
        state = uiState,
        onBack = onBack,
        onRefresh = viewModel::refresh,
        onAddOrReplaceClick = {
            if (uiState.areas.size >= MAX_AREAS) {
                viewModel.openReplaceChoiceDialog()
            } else {
                onAddNewArea()
            }
        },
        onRenewArea = onRenewArea,
        onSelectActiveAndRange = viewModel::selectActiveAreaAndRange,
        onOpenRename = viewModel::openRenameDialog,
        onRenameInputChange = viewModel::onRenameInputChange,
        onDismissRename = viewModel::dismissRenameDialog,
        onConfirmRename = viewModel::confirmRename,
        onRequestDelete = viewModel::requestDeleteArea,
        onDismissDelete = viewModel::dismissDeleteDialog,
        onConfirmDelete = viewModel::confirmDeleteArea,
        onDismissReplaceChoice = viewModel::dismissReplaceChoiceDialog,
        onChooseReplaceArea = { area ->
            viewModel.dismissReplaceChoiceDialog()
            onReplaceArea(area.id, area.label)
        },
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageAreasScreen(
    state: ManageAreasUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onAddOrReplaceClick: () -> Unit,
    onRenewArea: (areaId: String, areaLabel: String) -> Unit,
    onSelectActiveAndRange: (VerifiedArea, AreaRangeLevel) -> Unit,
    onOpenRename: (VerifiedArea) -> Unit,
    onRenameInputChange: (String) -> Unit,
    onDismissRename: () -> Unit,
    onConfirmRename: () -> Unit,
    onRequestDelete: (VerifiedArea) -> Unit,
    onDismissDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
    onDismissReplaceChoice: () -> Unit,
    onChooseReplaceArea: (VerifiedArea) -> Unit,
    modifier: Modifier = Modifier
) {
    val validCount = state.areas.count { it.isSelectable }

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
                        text = "Khu vực hoạt động",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                actions = {
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Tải lại khu vực"
                        )
                    }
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
            // Header aligned with gps-verification design
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Shield,
                            contentDescription = null,
                            tint = NearbyColors.OlivePrimaryText,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "BẢO VỆ VÀNH ĐAI SIÊU ĐỊA PHƯƠNG",
                            style = MaterialTheme.typography.labelSmall,
                            color = NearbyColors.OlivePrimaryText
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = NearbyColors.SurfaceLow,
                        border = BorderStroke(1.dp, NearbyColors.GhostGreenBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (validCount > 0) NearbyColors.LeafGreen else NearbyColors.WarmAmber
                                    )
                            )
                            Text(
                                text = "Hoạt động $validCount / $MAX_AREAS vị trí",
                                style = MaterialTheme.typography.labelSmall,
                                color = NearbyColors.DeepPine
                            )
                        }
                    }
                }

                Text(
                    text = "Khu vực đã xác minh của bạn (Tối đa $MAX_AREAS/$MAX_AREAS)",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = NearbyColors.CharcoalSlate
                )
                Text(
                    text = "Để ngăn chặn gian lận và lừa đảo giao dịch, bạn chỉ có thể đăng tin và trò chuyện tại những khu vực bạn thực sự sinh sống hoặc thường xuyên lui tới.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NearbyColors.MutedSlate
                )
            }

            if (!state.bannerMessage.isNullOrBlank()) {
                NearbyBanner(
                    message = state.bannerMessage,
                    tone = if (state.isBannerError) BannerTone.ERROR else BannerTone.SUCCESS
                )
            }

            if (state.isLoading && state.areas.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = NearbyColors.LeafGreen)
                }
            } else if (state.areas.isEmpty()) {
                NearbyCard {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AddLocationAlt,
                            contentDescription = null,
                            tint = NearbyColors.OlivePrimaryText,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "Bạn chưa xác minh khu vực nào",
                            style = MaterialTheme.typography.titleMedium,
                            color = NearbyColors.CharcoalSlate
                        )
                        Text(
                            text = "Xác minh vị trí hiện tại bằng GPS để mở khoá đăng tin, nhắn tin và giao dịch trong khu phố.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NearbyColors.MutedSlate
                        )
                        NearbyPrimaryButton(
                            text = "Xác minh khu vực đầu tiên",
                            onClick = onAddOrReplaceClick,
                            leadingIcon = Icons.Outlined.GpsFixed
                        )
                    }
                }
            } else {
                state.areas.forEach { area ->
                    VerifiedAreaCard(
                        area = area,
                        isMutating = state.isMutating,
                        onSelectActiveAndRange = { range -> onSelectActiveAndRange(area, range) },
                        onRenewClick = { onRenewArea(area.id, area.label) },
                        onRenameClick = { onOpenRename(area) },
                        onDeleteClick = { onRequestDelete(area) }
                    )
                }

                NearbyPrimaryButton(
                    text = if (state.areas.size >= MAX_AREAS) {
                        "Thay thế một khu vực bằng vị trí mới"
                    } else {
                        "Thêm khu vực mới (Slot ${state.areas.size + 1}/$MAX_AREAS)"
                    },
                    onClick = onAddOrReplaceClick,
                    enabled = !state.isMutating,
                    leadingIcon = Icons.Outlined.GpsFixed
                )
            }

            // Geofence explanation callout matching design
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = NearbyColors.SurfaceLow,
                border = BorderStroke(1.dp, NearbyColors.GhostGreenBorder)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = NearbyColors.DeepPine,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Vì sao áp dụng hàng rào địa lý",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = NearbyColors.CharcoalSlate
                        )
                        Text(
                            text = "Mỗi khu vực có hiệu lực 30 ngày (nhắc gia hạn trước 3 ngày) và hỗ trợ tối đa 5 lần thử xác minh/ngày, 3 lần thay đổi khu vực trong 30 ngày. Toạ độ chính xác của bạn không bao giờ hiển thị công khai.",
                            style = MaterialTheme.typography.bodySmall,
                            color = NearbyColors.MutedSlate
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // Rename dialog
    state.renamingArea?.let { area ->
        AlertDialog(
            onDismissRequest = onDismissRename,
            containerColor = NearbyColors.PureWhite,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Đổi tên khu vực", style = MaterialTheme.typography.titleLarge) },
            text = {
                NearbyTextField(
                    value = state.renameInput,
                    onValueChange = onRenameInputChange,
                    label = "Nhãn khu vực",
                    placeholder = "VD: Nhà, Công ty, KTX...",
                    errorText = state.renameError,
                    supportingText = "Từ 1 đến 30 ký tự (hiện tại: ${area.label})"
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirmRename, enabled = !state.isMutating) {
                    Text("Lưu", color = NearbyColors.DeepPine, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissRename) {
                    Text("Huỷ", color = NearbyColors.MutedSlate)
                }
            }
        )
    }

    // Delete confirm dialog (FA3)
    state.deletingArea?.let { area ->
        AlertDialog(
            onDismissRequest = onDismissDelete,
            containerColor = NearbyColors.PureWhite,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Xoá khu vực \"${area.label}\"?", color = NearbyColors.BrickRed) },
            text = {
                Text(
                    text = "Các tin đăng thuộc khu vực này sẽ bị ẩn. Bạn không thể xoá nếu khu vực còn giao dịch đang mở.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NearbyColors.MutedSlate
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirmDelete, enabled = !state.isMutating) {
                    Text("Xoá khu vực", color = NearbyColors.BrickRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDelete) {
                    Text("Huỷ", color = NearbyColors.DeepPine)
                }
            }
        )
    }

    // Replace choice dialog (FA3 when already 2 areas)
    if (state.showReplaceChoiceDialog) {
        AlertDialog(
            onDismissRequest = onDismissReplaceChoice,
            containerColor = NearbyColors.PureWhite,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Chọn khu vực cần thay thế") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Bạn đã có đủ $MAX_AREAS khu vực. Chọn một khu vực để thay bằng vị trí GPS mới (các tin thuộc khu vực cũ sẽ bị ẩn):",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NearbyColors.MutedSlate
                    )
                    state.areas.forEach { area ->
                        NearbyOutlinedButton(
                            text = "Thay thế \"${area.label}\" (Slot ${area.slot})",
                            onClick = { onChooseReplaceArea(area) }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissReplaceChoice) {
                    Text("Đóng", color = NearbyColors.DeepPine)
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VerifiedAreaCard(
    area: VerifiedArea,
    isMutating: Boolean,
    onSelectActiveAndRange: (AreaRangeLevel) -> Unit,
    onRenewClick: () -> Unit,
    onRenameClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val (pillBg, pillText, pillLabel) = when (area.status) {
        "VERIFIED" -> Triple(
            NearbyColors.TonalGreenBg,
            NearbyColors.DeepPine,
            if (area.active) "Đang hoạt động • Đã xác minh" else "Đã xác minh"
        )
        "EXPIRING" -> Triple(
            NearbyColors.WarmAmberBg,
            NearbyColors.AmberTextDark,
            "Sắp hết hạn"
        )
        else -> Triple(
            NearbyColors.ErrorContainer,
            NearbyColors.BrickRed,
            "Đã hết hạn"
        )
    }

    NearbyCard(
        borderColor = if (area.active) NearbyColors.LeafGreen.copy(alpha = 0.55f) else NearbyColors.GhostGreenBorder
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = CircleShape, color = pillBg) {
                    Text(
                        text = pillLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = pillText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onRenameClick,
                        enabled = !isMutating,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Đổi tên khu vực",
                            tint = NearbyColors.MutedSlate,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onDeleteClick,
                        enabled = !isMutating,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Xoá khu vực",
                            tint = NearbyColors.BrickRed,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (area.slot == 1) NearbyColors.TonalGreenBg else NearbyColors.WarmAmberBg,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (area.slot == 1) Icons.Outlined.Home else Icons.Outlined.Apartment,
                            contentDescription = null,
                            tint = if (area.slot == 1) NearbyColors.DeepPine else NearbyColors.AmberTitleDark,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = area.label,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = NearbyColors.CharcoalSlate,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = area.localityName?.takeIf { it.isNotBlank() }
                        ?: "Khu vực slot ${area.slot}"
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = NearbyColors.MutedSlate
                    )
                }
            }

            // Info strip: Range & Expiry
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = NearbyColors.SurfaceLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Bán kính vành đai",
                            style = MaterialTheme.typography.labelSmall,
                            color = NearbyColors.MutedSlate
                        )
                        Text(
                            text = "${area.rangeLevel.radiusKm} km (${area.rangeLevel.apiValue})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = NearbyColors.DeepPine
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Hiệu lực đến",
                            style = MaterialTheme.typography.labelSmall,
                            color = NearbyColors.MutedSlate
                        )
                        Text(
                            text = area.expiresAt?.let(TimeFormatter::formatDate) ?: "—",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (area.status == "VERIFIED") NearbyColors.CharcoalSlate else NearbyColors.AmberTextDark
                        )
                    }
                }
            }

            if (area.isSelectable) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (area.active) {
                            "Phạm vi lọc bảng tin hiện tại:"
                        } else {
                            "Chọn phạm vi để kích hoạt khu vực này:"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = NearbyColors.MutedSlate
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AreaRangeLevel.entries.forEach { level ->
                            val selected = area.active && area.rangeLevel == level
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectActiveAndRange(level) },
                                enabled = !isMutating,
                                label = { Text(level.labelVi) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NearbyColors.LeafGreen.copy(alpha = 0.25f),
                                    selectedLabelColor = NearbyColors.DeepPine
                                )
                            )
                        }
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = NearbyColors.BrickRed,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Khu vực đã hết hạn — cần gia hạn GPS để tiếp tục giao dịch.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NearbyColors.BrickRed
                    )
                }
            }

            HorizontalDivider(color = NearbyColors.SurfaceContainer)

            if (area.status == "VERIFIED") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NearbySecondaryButton(
                        text = "Xác minh lại GPS",
                        onClick = onRenewClick,
                        enabled = !isMutating,
                        modifier = Modifier.weight(1f)
                    )
                    if (!area.active) {
                        NearbyOutlinedButton(
                            text = "Dùng khu vực này",
                            onClick = { onSelectActiveAndRange(area.rangeLevel) },
                            enabled = !isMutating,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                NearbyPrimaryButton(
                    text = "Gia hạn qua GPS",
                    onClick = onRenewClick,
                    enabled = !isMutating,
                    leadingIcon = Icons.Outlined.GpsFixed
                )
            }
        }
    }
}

