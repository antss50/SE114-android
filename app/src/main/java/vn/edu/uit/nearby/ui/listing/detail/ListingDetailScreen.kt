package vn.edu.uit.nearby.ui.listing.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import vn.edu.uit.nearby.core.common.TimeFormatter
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.core.designsystem.NearbyTheme
import vn.edu.uit.nearby.domain.model.ListingDetail
import vn.edu.uit.nearby.domain.model.PublicSeller
import vn.edu.uit.nearby.domain.model.PublicSellerReputation
import vn.edu.uit.nearby.domain.model.SellerSummary
import vn.edu.uit.nearby.ui.listing.components.ListingImage
import vn.edu.uit.nearby.ui.listing.components.ListingLoadingPanel
import vn.edu.uit.nearby.ui.listing.components.ListingMessagePanel
import vn.edu.uit.nearby.ui.listing.components.ListingPill
import vn.edu.uit.nearby.ui.listing.components.ListingStatusPill
import vn.edu.uit.nearby.ui.listing.components.formatDistanceMeters
import vn.edu.uit.nearby.ui.listing.components.formatListingCondition
import vn.edu.uit.nearby.ui.listing.components.formatListingPostedAt
import vn.edu.uit.nearby.ui.listing.components.formatListingPrice
import vn.edu.uit.nearby.ui.listing.components.formatSellerTier
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import vn.edu.uit.nearby.ui.transaction.MakeOfferDialog

@Composable
fun ListingDetailRoute(
    listingId: String,
    latitude: Double?,
    longitude: Double?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenSellerProfile: (String) -> Unit = {},
    onEditListing: (String) -> Unit = {},
    onOpenTransaction: (String) -> Unit = {},
    onOpenTransactions: () -> Unit = {},
    viewModel: ListingDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(listingId, latitude, longitude) {
        viewModel.load(listingId = listingId, latitude = latitude, longitude = longitude)
    }

    ListingDetailScreen(
        state = uiState,
        onBack = onBack,
        onRetry = viewModel::retry,
        onToggleFavorite = viewModel::toggleFavorite,
        onOpenSellerProfile = onOpenSellerProfile,
        onEditListing = onEditListing,
        onOpenTransaction = onOpenTransaction,
        onOpenTransactions = onOpenTransactions,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListingDetailScreen(
    state: ListingDetailUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onToggleFavorite: () -> Unit = {},
    onOpenSellerProfile: (String) -> Unit = {},
    onEditListing: (String) -> Unit = {},
    onOpenTransaction: (String) -> Unit = {},
    onOpenTransactions: () -> Unit = {}
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var showOfferDialog by rememberSaveable { mutableStateOf(false) }
    if (showOfferDialog && state is ListingDetailUiState.Loaded) {
        MakeOfferDialog(
            listing = state.listing,
            onDismiss = { showOfferDialog = false },
            onOfferOpen = { transactionId ->
                showOfferDialog = false
                onOpenTransaction(transactionId)
            }
        )
    }
    val coroutineScope = rememberCoroutineScope()

    fun showComingSoon(message: String) {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = NearbyColors.WarmCream,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = NearbyColors.WarmCream,
                    titleContentColor = NearbyColors.CharcoalSlate
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Quay lại danh sách",
                            tint = NearbyColors.CharcoalSlate
                        )
                    }
                },
                title = {
                    Text(
                        text = "Chi tiết tin",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    if (state is ListingDetailUiState.Loaded) {
                        val listing = state.listing
                        if (listing.actions?.ownListing == true) {
                            IconButton(onClick = { onEditListing(listing.id) }) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Sửa tin đăng",
                                    tint = NearbyColors.DeepPine
                                )
                            }
                        } else {
                            IconButton(
                                onClick = onToggleFavorite,
                                enabled = !state.isTogglingFavorite
                            ) {
                                Icon(
                                    imageVector = if (listing.savedByViewer) {
                                        Icons.Filled.Favorite
                                    } else {
                                        Icons.Outlined.FavoriteBorder
                                    },
                                    contentDescription = if (listing.savedByViewer) "Bỏ lưu tin" else "Lưu tin",
                                    tint = if (listing.savedByViewer) NearbyColors.BrickRed else NearbyColors.CharcoalSlate
                                )
                            }
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (state is ListingDetailUiState.Loaded) {
                ListingDetailFooter(
                    listing = state.listing,
                    seller = state.seller,
                    onMakeOffer = {
                        if (state.listing.actions?.ownListing == true) onOpenTransactions() else showOfferDialog = true
                    },
                    onMessageSeller = { showComingSoon("Tính năng nhắn tin đang được phát triển.") }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (state) {
                ListingDetailUiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        ListingLoadingPanel()
                    }
                }
                is ListingDetailUiState.Failed -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        ListingMessagePanel(
                            message = state.message,
                            actionLabel = "Thử lại",
                            onAction = onRetry
                        )
                    }
                }
                is ListingDetailUiState.Loaded -> {
                    key(state.listing.id) {
                        ListingDetailContent(
                            listing = state.listing,
                            seller = state.seller,
                            categoryName = state.categoryName,
                            onViewSellerReputation = {
                                onOpenSellerProfile(state.listing.seller.id)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ListingDetailContent(
    listing: ListingDetail,
    seller: PublicSeller?,
    categoryName: String?,
    onViewSellerReputation: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "photo") {
            ListingGallery(listing = listing)
        }
        item(key = "product") {
            ProductHeaderCard(listing = listing, categoryName = categoryName)
        }
        item(key = "area") {
            ListingAreaSection(listing = listing)
        }
        item(key = "specs") {
            ProductInfoGridCard(listing = listing, categoryName = categoryName)
        }
        item(key = "description") {
            DescriptionSectionCard(listing = listing)
        }
        item(key = "seller") {
            SellerProfileCard(
                listing = listing,
                seller = seller,
                onViewReputation = onViewSellerReputation
            )
        }
        item(key = "safety") {
            SafeTransactionProtocolCard()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProductHeaderCard(
    listing: ListingDetail,
    categoryName: String?
) {
    DetailSectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatListingPrice(listing.priceVnd, listing.free),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = NearbyColors.DeepPine
            )
            formatListingPostedAt(listing.postedAt)?.let { posted ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = NearbyColors.MutedSlate,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = posted,
                        style = MaterialTheme.typography.labelSmall,
                        color = NearbyColors.MutedSlate
                    )
                }
            }
        }
        Text(
            text = listing.title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = NearbyColors.CharcoalSlate
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!categoryName.isNullOrBlank()) {
                ListingPill(
                    label = categoryName,
                    background = NearbyColors.SurfaceLow,
                    contentColor = NearbyColors.DeepPine
                )
            }
            ListingPill(
                label = "Tình trạng: ${formatListingCondition(listing.condition)}",
                background = NearbyColors.SurfaceLow,
                contentColor = NearbyColors.DeepPine
            )
            if (listing.views > 0) {
                ListingPill(
                    label = "${listing.views} lượt xem · ${listing.favorites} lượt lưu",
                    background = NearbyColors.WarmAmberBg,
                    contentColor = NearbyColors.AmberTextDark
                )
            }
        }
    }
}

@Composable
private fun ListingAreaSection(listing: ListingDetail) {
    val locality = listing.localityName?.takeIf { it.isNotBlank() } ?: "Khu vực gần bạn"
    val distance = formatDistanceMeters(listing.distanceMeters)
    val meetingSpot = listing.meetingSpot?.takeIf { it.isNotBlank() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(NearbyColors.SurfaceContainer)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(NearbyColors.LeafGreen, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = NearbyColors.PureWhite,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Trong khu vực của bạn",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = NearbyColors.CharcoalSlate
                )
                Text(
                    text = if (distance != null) {
                        "$locality • Cách khoảng $distance"
                    } else {
                        locality
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = NearbyColors.MutedSlate
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = NearbyColors.PureWhite,
            border = BorderStroke(1.dp, NearbyColors.SubtleBorder.copy(alpha = 0.7f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = meetingSpot ?: locality,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = NearbyColors.CharcoalSlate
                )
                Text(
                    text = if (meetingSpot != null) {
                        "Điểm hẹn do người bán gợi ý. Vị trí hiển thị trên bản đồ được làm mờ trong bán kính ~300 m để bảo vệ quyền riêng tư."
                    } else {
                        "Vị trí hiển thị được làm mờ trong bán kính ~300 m để bảo vệ quyền riêng tư. Hãy chọn điểm gặp mặt công khai khi giao dịch."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = NearbyColors.MutedSlate
                )
                AreaMapPreview(
                    label = if (meetingSpot != null) {
                        "$meetingSpot • Khu vực gần bạn"
                    } else {
                        "$locality • Bán kính ~300 m"
                    }
                )
            }
        }
    }
}

@Composable
private fun AreaMapPreview(label: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(104.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFE7F3E8)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Stylized neighborhood map blocks
            drawRoundRect(
                color = Color(0xFFD6EAD8),
                topLeft = Offset(size.width * 0.06f, size.height * 0.12f),
                size = Size(size.width * 0.24f, size.height * 0.34f),
                cornerRadius = CornerRadius(12f, 12f)
            )
            drawRoundRect(
                color = Color(0xFFCDE5D0),
                topLeft = Offset(size.width * 0.68f, size.height * 0.50f),
                size = Size(size.width * 0.26f, size.height * 0.38f),
                cornerRadius = CornerRadius(12f, 12f)
            )
            drawRoundRect(
                color = Color(0xFFDDF0DF),
                topLeft = Offset(size.width * 0.72f, size.height * 0.08f),
                size = Size(size.width * 0.20f, size.height * 0.28f),
                cornerRadius = CornerRadius(10f, 10f)
            )
            // Stylized roads
            drawLine(
                color = Color.White,
                start = Offset(0f, size.height * 0.56f),
                end = Offset(size.width, size.height * 0.42f),
                strokeWidth = 10f
            )
            drawLine(
                color = Color.White,
                start = Offset(size.width * 0.36f, 0f),
                end = Offset(size.width * 0.46f, size.height),
                strokeWidth = 10f
            )
            drawLine(
                color = Color.White.copy(alpha = 0.85f),
                start = Offset(size.width * 0.64f, 0f),
                end = Offset(size.width * 0.60f, size.height),
                strokeWidth = 6f
            )
            // Blurred ~300 m privacy zone circle
            val center = Offset(size.width * 0.5f, size.height * 0.5f)
            drawCircle(
                color = NearbyColors.LeafGreen.copy(alpha = 0.18f),
                radius = size.minDimension * 0.40f,
                center = center
            )
            drawCircle(
                color = NearbyColors.DeepPine.copy(alpha = 0.45f),
                radius = size.minDimension * 0.40f,
                center = center,
                style = Stroke(width = 2.5f)
            )
        }

        Surface(
            shape = CircleShape,
            color = NearbyColors.PureWhite.copy(alpha = 0.96f),
            shadowElevation = 2.dp,
            border = BorderStroke(1.dp, NearbyColors.SubtleBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Storefront,
                    contentDescription = null,
                    tint = NearbyColors.DeepPine,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = NearbyColors.CharcoalSlate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ProductInfoGridCard(
    listing: ListingDetail,
    categoryName: String?
) {
    val statusLabel = when (listing.status) {
        "ACTIVE" -> "Đang bán"
        "RESERVED" -> "Đã giữ"
        "SOLD" -> "Đã bán"
        else -> "Tạm ẩn"
    }
    val specs = listOf(
        "Danh mục" to (categoryName ?: "Chưa phân loại"),
        "Tình trạng" to formatListingCondition(listing.condition),
        "Hình thức giá" to when {
            listing.free -> "Cho tặng miễn phí"
            listing.acceptOffers -> "Có nhận trả giá"
            else -> "Giá cố định"
        },
        "Trạng thái" to statusLabel,
        "Khu vực" to (listing.localityName?.takeIf { it.isNotBlank() } ?: "Quanh bạn"),
        "Khoảng cách" to (formatDistanceMeters(listing.distanceMeters) ?: "Trong khu vực")
    )

    DetailSectionCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Tune,
                contentDescription = null,
                tint = NearbyColors.DeepPine,
                modifier = Modifier.size(19.dp)
            )
            Text(
                text = "Thông tin sản phẩm",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = NearbyColors.CharcoalSlate
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            specs.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { (label, value) ->
                        ProductSpecTile(
                            label = label,
                            value = value,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductSpecTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(NearbyColors.SurfaceLow)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = NearbyColors.MutedSlate
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = NearbyColors.CharcoalSlate,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DescriptionSectionCard(listing: ListingDetail) {
    DetailSectionCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Description,
                contentDescription = null,
                tint = NearbyColors.DeepPine,
                modifier = Modifier.size(19.dp)
            )
            Text(
                text = "Mô tả từ người bán",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = NearbyColors.CharcoalSlate
            )
        }
        Text(
            text = listing.description?.takeIf { it.isNotBlank() }
                ?: "Người bán chưa thêm mô tả chi tiết cho sản phẩm này.",
            color = NearbyColors.MutedSlate,
            style = MaterialTheme.typography.bodyMedium
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (listing.acceptOffers && !listing.free) {
                ListingPill(
                    label = "✓ Có thể đề nghị giá",
                    background = NearbyColors.SurfaceLow,
                    contentColor = NearbyColors.DeepPine
                )
            }
            if (listing.free) {
                ListingPill(
                    label = "✓ Cho tặng miễn phí",
                    background = NearbyColors.SurfaceLow,
                    contentColor = NearbyColors.DeepPine
                )
            }
        }
    }
}

@Composable
private fun SellerProfileCard(
    listing: ListingDetail,
    seller: PublicSeller?,
    onViewReputation: () -> Unit
) {
    val displayName = seller?.displayName?.takeIf { it.isNotBlank() } ?: "Thành viên Nearby"
    val effectiveTier = seller?.reputation?.tier ?: listing.seller.tier
    val effectiveScore = seller?.reputation?.score ?: listing.seller.score
    val reviewCount = seller?.reputation?.reviewCount ?: 0
    val completedCount = seller?.reputation?.completedCount ?: 0
    val joinedLabel = seller?.joinedAt?.let { TimeFormatter.formatMonthYear(it) }

    DetailSectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(modifier = Modifier.size(48.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(NearbyColors.LeafGreen.copy(alpha = 0.28f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (!seller?.avatarUrl.isNullOrBlank()) {
                        ListingImage(
                            url = seller.avatarUrl,
                            contentDescription = displayName,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = displayName.trim().take(1).uppercase(),
                            color = NearbyColors.DeepPine,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(13.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(NearbyColors.PureWhite)
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(NearbyColors.LeafGreen)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = NearbyColors.CharcoalSlate,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    ListingPill(
                        label = formatSellerTier(effectiveTier),
                        background = NearbyColors.AmberBadgeBg,
                        contentColor = NearbyColors.AmberTextDark
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (seller?.phoneVerified == true) {
                            Icons.Outlined.Verified
                        } else {
                            Icons.Outlined.CheckCircle
                        },
                        contentDescription = null,
                        tint = NearbyColors.OlivePrimaryText,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (seller?.phoneVerified == true) {
                            "Đã xác minh số điện thoại"
                        } else {
                            "Thành viên cộng đồng Nearby"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = NearbyColors.MutedSlate,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            effectiveScore?.let { score ->
                Column(horizontalAlignment = Alignment.End) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "${score.toInt()}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = NearbyColors.DeepPine
                        )
                        Text(
                            text = "/100",
                            style = MaterialTheme.typography.labelSmall,
                            color = NearbyColors.MutedSlate,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                    Text(
                        text = "Điểm tin cậy",
                        style = MaterialTheme.typography.labelSmall,
                        color = NearbyColors.MutedSlate
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(NearbyColors.SurfaceLow)
                .padding(vertical = 12.dp, horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SellerStatItem(
                value = "$reviewCount",
                label = "Đánh giá",
                modifier = Modifier.weight(1f)
            )
            SellerStatItem(
                value = "$completedCount",
                label = "Giao dịch",
                modifier = Modifier.weight(1f)
            )
            SellerStatItem(
                value = if (seller?.phoneVerified == true) "Đã xác minh" else "Cơ bản",
                label = "Số điện thoại",
                valueColor = NearbyColors.DeepPine,
                modifier = Modifier.weight(1f)
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (!joinedLabel.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarToday,
                        contentDescription = null,
                        tint = NearbyColors.MutedSlate,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Tham gia Nearby từ tháng $joinedLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = NearbyColors.MutedSlate
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = NearbyColors.MutedSlate,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Hoạt động tại ${listing.localityName ?: "khu vực quanh bạn"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = NearbyColors.MutedSlate
                )
            }
        }

        Surface(
            onClick = onViewReputation,
            shape = CircleShape,
            color = NearbyColors.SurfaceContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Xem uy tín công khai & giao dịch trước đây",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = NearbyColors.DeepPine
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = NearbyColors.DeepPine,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun SellerStatItem(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    valueColor: Color = NearbyColors.CharcoalSlate
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = NearbyColors.MutedSlate,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SafeTransactionProtocolCard() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(NearbyColors.SurfaceContainer)
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(NearbyColors.DeepPine, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Shield,
                contentDescription = null,
                tint = NearbyColors.PureWhite,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ListingDetailFooter(
    listing: ListingDetail,
    seller: PublicSeller?,
    onMakeOffer: () -> Unit,
    onMessageSeller: () -> Unit
) {
    val sellerShortName = seller?.displayName
        ?.trim()
        ?.split(" ")
        ?.lastOrNull()
        ?.takeIf { it.isNotBlank() }
        ?: "người bán"

    Surface(
        color = NearbyColors.PureWhite,
        shadowElevation = 8.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(color = NearbyColors.SubtleBorder)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = "TỔNG CỘNG",
                        style = MaterialTheme.typography.labelSmall,
                        color = NearbyColors.MutedSlate,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = formatListingPrice(listing.priceVnd, listing.free),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = NearbyColors.DeepPine
                    )
                }

                if (listing.status == "ACTIVE" || listing.actions?.ownListing == true) {
                    Surface(
                        onClick = onMakeOffer,
                        shape = CircleShape,
                        color = NearbyColors.LeafGreenPressed,
                        border = BorderStroke(1.dp, NearbyColors.SubtleBorder)
                    ) {
                        Text(
                            text = when {
                                listing.actions?.ownListing == true -> "Đề nghị"
                                listing.acceptOffers && !listing.free -> "Trả giá"
                                else -> "Mua"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = NearbyColors.PureWhite,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                        )
                    }
                }

                Button(
                    onClick = onMessageSeller,
                    modifier = Modifier.weight(1f),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NearbyColors.DeepPine,
                        contentColor = NearbyColors.PureWhite
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Nhắn tin với $sellerShortName",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ListingGallery(listing: ListingDetail) {
    val photos = listing.images
    val pagerState = rememberPagerState { photos.size }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.22f)
            .clip(RoundedCornerShape(20.dp))
    ) {
        if (photos.isEmpty()) {
            ListingImage(
                url = null,
                contentDescription = listing.title,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                key = { photos[it].id }
            ) { index ->
                val photo = photos[index]
                ListingImage(
                    url = photo.largeUrl.ifBlank { photo.thumbnailUrl },
                    contentDescription = "Ảnh ${index + 1} của ${listing.title}",
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        ListingStatusPill(
            status = listing.status,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(11.dp)
        )
        if (photos.isNotEmpty()) {
            ListingPill(
                label = "${pagerState.currentPage + 1} / ${photos.size}",
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(11.dp),
                background = Color(0xDB151D1A),
                contentColor = NearbyColors.PureWhite
            )
        }
        formatDistanceMeters(listing.distanceMeters)?.let { distance ->
            ListingPill(
                label = "Gần bạn · $distance",
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(11.dp),
                background = NearbyColors.PureWhite,
                contentColor = NearbyColors.DeepPine
            )
        }
    }
}

@Composable
private fun DetailSectionCard(content: @Composable () -> Unit) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = NearbyColors.PureWhite),
        border = BorderStroke(1.dp, NearbyColors.SubtleBorder.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            content()
        }
    }
}

@Preview(showBackground = true, heightDp = 1600)
@Composable
private fun ListingDetailScreenPreview() {
    NearbyTheme {
        ListingDetailScreen(
            state = ListingDetailUiState.Loaded(
                listing = ListingDetail(
                    id = "l1",
                    title = "Xe đạp đua Zullo cổ điển",
                    description = "Xe đạp khung thép dành cho đường phố. Khung và phanh còn hoạt động tốt. Bạn có thể xem và thử xe trước khi quyết định.",
                    status = "ACTIVE",
                    categoryId = 5,
                    condition = "USED",
                    priceVnd = 2450000,
                    free = false,
                    acceptOffers = true,
                    meetingSpot = "Cổng chính ĐH CNTT",
                    images = emptyList(),
                    distanceMeters = 400,
                    localityName = "Linh Trung",
                    seller = SellerSummary(id = "u1", tier = "HIGHLY_TRUSTED", score = 94.0),
                    views = 42,
                    favorites = 7,
                    postedAt = "2026-12-21T04:00:00Z"
                ),
                seller = PublicSeller(
                    displayName = "Minh Trần",
                    avatarUrl = null,
                    phoneVerified = true,
                    joinedAt = "2025-05-01T00:00:00Z",
                    reputation = PublicSellerReputation(
                        score = 94.0,
                        tier = "HIGHLY_TRUSTED",
                        reviewCount = 36,
                        completedCount = 38
                    )
                ),
                categoryName = "Xe cộ"
            ),
            onBack = {},
            onRetry = {}
        )
    }
}
