package vn.edu.uit.nearby.ui.listing.editor

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import vn.edu.uit.nearby.core.designsystem.BannerTone
import vn.edu.uit.nearby.core.designsystem.NearbyBanner
import vn.edu.uit.nearby.core.designsystem.NearbyCard
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.core.designsystem.NearbyOutlinedButton
import vn.edu.uit.nearby.core.designsystem.NearbyPrimaryButton
import vn.edu.uit.nearby.core.designsystem.NearbyTextField
import vn.edu.uit.nearby.core.designsystem.ThousandsSeparatorTransformation
import vn.edu.uit.nearby.domain.model.ListingCondition
import vn.edu.uit.nearby.ui.account.TradingGateDialog

@Composable
fun ListingEditorRoute(
    listingId: String?,
    onBack: () -> Unit,
    onListingSaved: (String) -> Unit,
    onOpenManageAreas: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ListingEditorViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(ListingEditorViewModel.MAX_IMAGES)
    ) { uris ->
        uris.forEach { uri ->
            val mime = context.contentResolver.getType(uri)
            val bytes = runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }.getOrNull()
            viewModel.onAddImage(mime, bytes)
        }
    }

    LaunchedEffect(listingId) {
        viewModel.initialize(listingId)
    }

    LaunchedEffect(Unit) {
        viewModel.navEvents.collect { event ->
            when (event) {
                is ListingEditorNavEvent.OpenListingDetail -> onListingSaved(event.listingId)
            }
        }
    }

    ListingEditorScreen(
        state = uiState,
        onBack = onBack,
        onPickImages = {
            imagePicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        },
        onRemoveImage = viewModel::removeImage,
        onMoveImageToCover = viewModel::moveImageToCover,
        onTitleChange = viewModel::onTitleChange,
        onDescriptionChange = viewModel::onDescriptionChange,
        onCategorySelect = viewModel::onCategorySelect,
        onConditionSelect = viewModel::onConditionSelect,
        onPriceChange = viewModel::onPriceChange,
        onToggleFree = viewModel::onToggleFree,
        onToggleAcceptOffers = viewModel::onToggleAcceptOffers,
        onMeetingSpotChange = viewModel::onMeetingSpotChange,
        onSelectArea = viewModel::onSelectArea,
        onCaptureGpsPin = viewModel::captureCurrentGpsPin,
        onSubmit = viewModel::submit,
        onDismissGateDialog = viewModel::dismissGateFailuresDialog,
        onGateAction = { code ->
            viewModel.dismissGateFailuresDialog()
            when (code) {
                "NO_VALID_AREA", "AREA_EXPIRED" -> onOpenManageAreas()
                else -> onOpenSettings()
            }
        },
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ListingEditorScreen(
    state: ListingEditorUiState,
    onBack: () -> Unit,
    onPickImages: () -> Unit,
    onRemoveImage: (String) -> Unit,
    onMoveImageToCover: (String) -> Unit,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onCategorySelect: (Int) -> Unit,
    onConditionSelect: (ListingCondition) -> Unit,
    onPriceChange: (String) -> Unit,
    onToggleFree: (Boolean) -> Unit,
    onToggleAcceptOffers: (Boolean) -> Unit,
    onMeetingSpotChange: (String) -> Unit,
    onSelectArea: (String) -> Unit,
    onCaptureGpsPin: () -> Unit,
    onSubmit: () -> Unit,
    onDismissGateDialog: () -> Unit,
    onGateAction: (String) -> Unit,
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
                        text = if (state.isEditMode) "Chỉnh sửa tin đăng" else "Biểu mẫu Đăng tin Mới",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            )
        }
    ) { innerPadding ->
        if (state.isLoadingInitial) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = NearbyColors.LeafGreen)
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Quota card adapted from docs/design/listing/screen.png
            state.eligibility?.let { eligibility ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = NearbyColors.SurfaceLow,
                    border = BorderStroke(1.dp, NearbyColors.GhostGreenBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Hạn mức đăng tin của bạn",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = NearbyColors.CharcoalSlate
                            )
                            val dailyText = eligibility.remainingToday?.let {
                                "Còn $it/${eligibility.dailyLimit ?: 3} tin hôm nay • "
                            }.orEmpty()
                            Text(
                                text = "${dailyText}Còn ${eligibility.remainingOpen}/${eligibility.maxOpenListings} tin đang mở",
                                style = MaterialTheme.typography.bodySmall,
                                color = NearbyColors.MutedSlate
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = if (eligibility.canPost) NearbyColors.TonalGreenBg else NearbyColors.WarmAmberBg
                        ) {
                            Text(
                                text = if (eligibility.canPost) "Sẵn sàng" else "Bị giới hạn",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (eligibility.canPost) NearbyColors.DeepPine else NearbyColors.AmberTextDark,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            if (!state.bannerMessage.isNullOrBlank()) {
                NearbyBanner(
                    message = state.bannerMessage,
                    tone = if (state.isBannerError) BannerTone.ERROR else BannerTone.SUCCESS
                )
            }

            // Photos section (1-10 images)
            NearbyCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Hình ảnh (${state.images.size}/${ListingEditorViewModel.MAX_IMAGES})",
                            style = MaterialTheme.typography.titleMedium,
                            color = NearbyColors.CharcoalSlate
                        )
                        Text(
                            text = "JPEG, PNG, WebP ≤ 5 MB",
                            style = MaterialTheme.typography.labelSmall,
                            color = NearbyColors.MutedSlate
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (state.images.size < ListingEditorViewModel.MAX_IMAGES) {
                            Surface(
                                onClick = onPickImages,
                                shape = RoundedCornerShape(16.dp),
                                color = NearbyColors.SurfaceLow,
                                border = BorderStroke(1.dp, NearbyColors.LeafGreen.copy(alpha = 0.45f)),
                                modifier = Modifier.size(104.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.AddPhotoAlternate,
                                        contentDescription = "Thêm ảnh",
                                        tint = NearbyColors.DeepPine,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Text(
                                        text = "Thêm ảnh",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NearbyColors.DeepPine
                                    )
                                }
                            }
                        }

                        state.images.forEachIndexed { index, img ->
                            DraftImageTile(
                                item = img,
                                isCover = index == 0,
                                onRemove = { onRemoveImage(img.localId) },
                                onSetCover = { onMoveImageToCover(img.localId) }
                            )
                        }
                    }

                    state.fieldErrors["images"]?.let { err ->
                        Text(text = err, style = MaterialTheme.typography.bodySmall, color = NearbyColors.BrickRed)
                    }
                }
            }

            // Title, Category, Condition
            NearbyCard {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    NearbyTextField(
                        value = state.title,
                        onValueChange = onTitleChange,
                        label = "Tiêu đề sản phẩm",
                        trailingLabel = "${state.title.length} / 100",
                        placeholder = "VD: Xe đạp đường phố còn mới 90%",
                        errorText = state.fieldErrors["title"]
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Danh mục",
                            style = MaterialTheme.typography.labelLarge,
                            color = NearbyColors.CharcoalSlate
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            state.categories.forEach { cat ->
                                FilterChip(
                                    selected = state.selectedCategoryId == cat.id,
                                    onClick = { onCategorySelect(cat.id) },
                                    label = { Text(cat.name) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NearbyColors.LeafGreen.copy(alpha = 0.25f),
                                        selectedLabelColor = NearbyColors.DeepPine
                                    )
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Tình trạng",
                            style = MaterialTheme.typography.labelLarge,
                            color = NearbyColors.CharcoalSlate
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ListingCondition.entries.forEach { cond ->
                                FilterChip(
                                    selected = state.condition == cond,
                                    onClick = { onConditionSelect(cond) },
                                    label = { Text(cond.labelVi) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NearbyColors.LeafGreen,
                                        selectedLabelColor = NearbyColors.PureWhite
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Price & Offers
            NearbyCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Giá niêm yết (VNĐ)",
                            style = MaterialTheme.typography.titleMedium,
                            color = NearbyColors.CharcoalSlate
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Cho tặng miễn phí",
                                style = MaterialTheme.typography.labelMedium,
                                color = NearbyColors.DeepPine
                            )
                            Switch(
                                checked = state.isFree,
                                onCheckedChange = onToggleFree,
                                enabled = !state.isReserved,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = NearbyColors.PureWhite,
                                    checkedTrackColor = NearbyColors.LeafGreen
                                )
                            )
                        }
                    }

                    NearbyTextField(
                        value = if (state.isFree) "0" else state.priceText,
                        onValueChange = onPriceChange,
                        label = "Giá bán (VNĐ)",
                        placeholder = "VD: 250,000",
                        enabled = !state.isFree && !state.isReserved,
                        errorText = state.fieldErrors["priceVnd"],
                        supportingText = if (state.isReserved) {
                            "Tin đang được giữ chỗ (RESERVED), không thể thay đổi giá."
                        } else null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        visualTransformation = ThousandsSeparatorTransformation
                    )

                    if (!state.isFree) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Nhận đề nghị thương lượng giá",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = NearbyColors.CharcoalSlate
                                )
                                Text(
                                    text = if (state.acceptOffers) "Người mua có thể đề nghị mức giá khác" else "Chỉ nhận đề nghị bằng đúng giá niêm yết",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NearbyColors.MutedSlate
                                )
                            }
                            Switch(
                                checked = state.acceptOffers,
                                onCheckedChange = onToggleAcceptOffers,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = NearbyColors.PureWhite,
                                    checkedTrackColor = NearbyColors.LeafGreen
                                )
                            )
                        }
                    }
                }
            }

            // Description
            NearbyCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Mô tả & Chi tiết",
                            style = MaterialTheme.typography.titleMedium,
                            color = NearbyColors.CharcoalSlate
                        )
                        Text(
                            text = "${state.description.length} / 2000",
                            style = MaterialTheme.typography.labelSmall,
                            color = NearbyColors.MutedSlate
                        )
                    }
                    OutlinedTextField(
                        value = state.description,
                        onValueChange = onDescriptionChange,
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 4,
                        maxLines = 8,
                        placeholder = { Text("Mô tả chi tiết tình trạng, kích thước, phụ kiện đi kèm...") },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = NearbyColors.PureWhite,
                            unfocusedContainerColor = NearbyColors.PureWhite,
                            focusedBorderColor = NearbyColors.LeafGreen,
                            unfocusedBorderColor = NearbyColors.SubtleBorder
                        )
                    )
                }
            }

            // Area, GPS Pin & Meeting Spot
            NearbyCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Vị trí đăng tin & Điểm gặp mặt",
                        style = MaterialTheme.typography.titleMedium,
                        color = NearbyColors.CharcoalSlate
                    )

                    if (!state.isEditMode && state.validAreas.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            state.validAreas.forEach { area ->
                                FilterChip(
                                    selected = state.selectedAreaId == area.id,
                                    onClick = { onSelectArea(area.id) },
                                    label = { Text("${area.label} (${area.rangeLevel.radiusKm} km)") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NearbyColors.LeafGreen.copy(alpha = 0.25f),
                                        selectedLabelColor = NearbyColors.DeepPine
                                    )
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = NearbyColors.SurfaceLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Shield,
                                contentDescription = null,
                                tint = NearbyColors.DeepPine,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Bảo vệ quyền riêng tư: Ghim phải nằm trong 1.500 m quanh khu vực đã xác minh. Hàng xóm chỉ thấy vòng tròn ước lượng ~300 m.",
                                style = MaterialTheme.typography.bodySmall,
                                color = NearbyColors.MutedSlate
                            )
                        }
                    }

                    NearbyOutlinedButton(
                        text = when {
                            state.isCapturingPin -> "Đang lấy vị trí GPS..."
                            state.pin != null -> "Đã ghim vị trí GPS • Cập nhật lại"
                            else -> "Lấy vị trí GPS hiện tại để ghim tin"
                        },
                        onClick = onCaptureGpsPin,
                        enabled = !state.isCapturingPin
                    )

                    NearbyTextField(
                        value = state.meetingSpot,
                        onValueChange = onMeetingSpotChange,
                        label = "Điểm gặp mặt gợi ý (tuỳ chọn)",
                        placeholder = "VD: Cổng KTX khu A, quán cà phê đầu ngõ...",
                        errorText = state.fieldErrors["meetingSpot"]
                    )
                }
            }

            NearbyPrimaryButton(
                text = if (state.isEditMode) "Lưu thay đổi" else "Đăng tin ngay",
                onClick = onSubmit,
                enabled = !state.hasUploadingImages && !state.isSubmitting,
                loading = state.isSubmitting,
                leadingIcon = Icons.Outlined.MyLocation
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    TradingGateDialog(
        failures = state.gateFailuresDialog,
        onDismiss = onDismissGateDialog,
        onActionClick = onGateAction
    )
}

@Composable
private fun DraftImageTile(
    item: DraftImageItem,
    isCover: Boolean,
    onRemove: () -> Unit,
    onSetCover: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(104.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(NearbyColors.SurfaceContainer)
            .clickable(enabled = !isCover && item.status == "READY", onClick = onSetCover)
    ) {
        if (!item.thumbnailUrl.isNullOrBlank()) {
            AsyncImage(
                model = item.thumbnailUrl,
                contentDescription = "Ảnh tin đăng",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (item.status == "UPLOADING") {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.35f)),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = NearbyColors.PureWhite,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(24.dp)
                )
            }
        } else if (item.status == "REJECTED" || item.status == "FAILED") {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(NearbyColors.BrickRed.copy(alpha = 0.72f))
                    .padding(6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Ảnh lỗi",
                    style = MaterialTheme.typography.labelSmall,
                    color = NearbyColors.PureWhite
                )
            }
        }

        if (isCover && item.status == "READY") {
            Surface(
                shape = CircleShape,
                color = NearbyColors.DeepPine,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
            ) {
                Text(
                    text = "Ảnh bìa",
                    style = MaterialTheme.typography.labelSmall,
                    color = NearbyColors.PureWhite,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        } else if (!isCover && item.status == "READY") {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.55f),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.StarOutline,
                    contentDescription = "Đặt làm ảnh bìa",
                    tint = NearbyColors.PureWhite,
                    modifier = Modifier
                        .padding(4.dp)
                        .size(14.dp)
                )
            }
        }

        Surface(
            onClick = onRemove,
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.6f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(5.dp)
                .size(22.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Xoá ảnh",
                    tint = NearbyColors.PureWhite,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

