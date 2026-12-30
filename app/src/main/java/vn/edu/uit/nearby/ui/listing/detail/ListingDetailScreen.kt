package vn.edu.uit.nearby.ui.listing.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.core.designsystem.NearbyTheme
import vn.edu.uit.nearby.domain.model.ListingDetail
import vn.edu.uit.nearby.domain.model.PublicSeller
import vn.edu.uit.nearby.domain.model.PublicSellerReputation
import vn.edu.uit.nearby.domain.model.SellerSummary
import vn.edu.uit.nearby.ui.account.TradingGateDialog
import vn.edu.uit.nearby.ui.chat.StartChatUiState
import vn.edu.uit.nearby.ui.chat.StartChatViewModel
import vn.edu.uit.nearby.ui.listing.components.ListingLoadingPanel
import vn.edu.uit.nearby.ui.listing.components.ListingMessagePanel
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
    onOpenConversation: (String) -> Unit = {},
    onOpenConversations: () -> Unit = {},
    onOpenLogin: () -> Unit = {},
    onOpenManageAreas: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onReport: (listingId: String) -> Unit = {},
    viewModel: ListingDetailViewModel = hiltViewModel(),
    startChatViewModel: StartChatViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val startChat by startChatViewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(startChat) {
        when (val state = startChat) {
            is StartChatUiState.Opened -> {
                startChatViewModel.reset()
                onOpenConversation(state.conversationId)
            }
            StartChatUiState.NeedsLogin -> {
                startChatViewModel.reset()
                onOpenLogin()
            }
            is StartChatUiState.Failed -> {
                snackbarHostState.showSnackbar(state.message)
                startChatViewModel.reset()
            }
            else -> Unit
        }
    }
    (startChat as? StartChatUiState.GateFailed)?.let { gate ->
        TradingGateDialog(
            failures = gate.reasons,
            onDismiss = startChatViewModel::reset,
            onActionClick = { code ->
                startChatViewModel.reset()
                when (code) {
                    "NO_VALID_AREA", "AREA_EXPIRED" -> onOpenManageAreas()
                    else -> onOpenSettings()
                }
            }
        )
    }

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
        onMessageSeller = startChatViewModel::open,
        onOpenConversations = onOpenConversations,
        onReport = onReport,
        snackbarHostState = snackbarHostState,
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
    onOpenTransactions: () -> Unit = {},
    onMessageSeller: (String) -> Unit = {},
    onOpenConversations: () -> Unit = {},
    onReport: (listingId: String) -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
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
                            if (listing.actions?.report?.enabled == true) {
                                IconButton(onClick = { onReport(listing.id) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Flag,
                                        contentDescription = "Báo cáo tin đăng",
                                        tint = NearbyColors.CharcoalSlate
                                    )
                                }
                            }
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
                    onMessageSeller = {
                        if (state.listing.actions?.ownListing == true) {
                            onOpenConversations()
                        } else {
                            onMessageSeller(state.listing.id)
                        }
                    }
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
