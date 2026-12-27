package vn.edu.uit.nearby.ui.profile.publicprofile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import java.util.Locale
import vn.edu.uit.nearby.core.common.TimeFormatter
import vn.edu.uit.nearby.core.designsystem.BannerTone
import vn.edu.uit.nearby.core.designsystem.NearbyBanner
import vn.edu.uit.nearby.core.designsystem.NearbyCard
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.domain.model.ListingCard
import vn.edu.uit.nearby.domain.model.PublicSeller
import vn.edu.uit.nearby.ui.listing.components.ListingImage
import vn.edu.uit.nearby.ui.listing.components.ListingPill
import vn.edu.uit.nearby.ui.listing.components.ListingStatusPill
import vn.edu.uit.nearby.ui.listing.components.formatListingPrice
import vn.edu.uit.nearby.ui.listing.components.formatSellerTier

@Composable
fun PublicProfileRoute(
    userId: String,
    onBack: () -> Unit,
    onOpenListing: (String) -> Unit,
    onReportUser: () -> Unit,
    onReportReview: (reviewId: String) -> Unit,
    onDisputeReview: (reviewId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PublicProfileViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(userId) {
        viewModel.load(userId)
    }

    PublicProfileScreen(
        state = uiState,
        onBack = onBack,
        onOpenListing = onOpenListing,
        onLoadMoreListings = viewModel::loadMoreListings,
        onLoadMoreReviews = viewModel::loadMoreReviews,
        onRequestBlock = viewModel::requestBlockConfirm,
        onDismissBlock = viewModel::dismissBlockConfirm,
        onConfirmBlock = viewModel::confirmBlock,
        onReportUser = onReportUser,
        onReportReview = onReportReview,
        onDisputeReview = onDisputeReview,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublicProfileScreen(
    state: PublicProfileUiState,
    onBack: () -> Unit,
    onOpenListing: (String) -> Unit,
    onLoadMoreListings: () -> Unit,
    onLoadMoreReviews: () -> Unit,
    onRequestBlock: () -> Unit,
    onDismissBlock: () -> Unit,
    onConfirmBlock: () -> Unit,
    onReportUser: () -> Unit,
    onReportReview: (reviewId: String) -> Unit,
    onDisputeReview: (reviewId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val canBlock = state.seller != null &&
        !state.seller.deleted &&
        !state.isOwnProfile &&
        !state.isBlocked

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
                        text = "Hồ sơ thành viên",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                actions = {
                    if (state.seller != null && !state.seller.deleted && !state.isOwnProfile) {
                        IconButton(onClick = onReportUser) {
                            Icon(imageVector = Icons.Outlined.Flag, contentDescription = "Báo cáo người dùng")
                        }
                    }
                    if (canBlock) {
                        IconButton(
                            onClick = onRequestBlock,
                            enabled = !state.isBlocking,
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Block,
                                contentDescription = "Chặn người dùng",
                                tint = NearbyColors.BrickRed
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!state.infoMessage.isNullOrBlank()) {
                item(key = "info", span = { GridItemSpan(maxLineSpan) }) {
                    NearbyBanner(message = state.infoMessage, tone = BannerTone.INFO)
                }
            }
            if (!state.errorMessage.isNullOrBlank()) {
                item(key = "error", span = { GridItemSpan(maxLineSpan) }) {
                    NearbyBanner(message = state.errorMessage, tone = BannerTone.ERROR)
                }
            }
            if (state.isLoadingProfile) {
                item(key = "loading", span = { GridItemSpan(maxLineSpan) }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = NearbyColors.LeafGreen)
                    }
                }
            } else {
                state.seller?.let { seller ->
                    item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
                        PublicSellerHeaderCard(seller = seller)
                    }
                    if (!seller.deleted && !state.isBlocked) {
                        item(key = "reviews", span = { GridItemSpan(maxLineSpan) }) {
                            PublicReviewsSection(
                                reviews = state.reviews,
                                loading = state.isLoadingReviews,
                                failed = state.reviewsFailed,
                                hasMore = state.nextReviewsCursor != null,
                                onLoadMore = onLoadMoreReviews,
                                reviewActionLabel = if (state.isOwnProfile) "Khiếu nại đánh giá" else "Báo cáo đánh giá",
                                onReviewAction = if (state.isOwnProfile) onDisputeReview else onReportReview
                            )
                        }
                        item(key = "listings_title", span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                text = "Tin đang đăng (${state.listings.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = NearbyColors.CharcoalSlate
                            )
                        }
                        if (state.listings.isEmpty() && !state.isLoadingListings) {
                            item(key = "empty_listings", span = { GridItemSpan(maxLineSpan) }) {
                                NearbyCard {
                                    Text(
                                        text = "Người dùng hiện chưa có tin đăng khả dụng.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = NearbyColors.MutedSlate
                                    )
                                }
                            }
                        } else {
                            items(state.listings, key = ListingCard::id) { listing ->
                                PublicListingCard(
                                    listing = listing,
                                    onClick = { onOpenListing(listing.id) }
                                )
                            }
                        }
                        if (state.hasMoreListings) {
                            item(key = "more", span = { GridItemSpan(maxLineSpan) }) {
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (state.isLoadingListings) {
                                        CircularProgressIndicator(color = NearbyColors.LeafGreen)
                                    } else {
                                        FilledTonalButton(onClick = onLoadMoreListings) {
                                            Text("Tải thêm tin")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.showBlockConfirm) {
        AlertDialog(
            onDismissRequest = onDismissBlock,
            containerColor = NearbyColors.PureWhite,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = "Chặn người dùng này?",
                    style = MaterialTheme.typography.titleLarge,
                    color = NearbyColors.CharcoalSlate
                )
            },
            text = {
                Text(
                    text = "Tin đăng và hội thoại của người này sẽ bị ẩn khỏi bạn. Họ sẽ không nhận được thông báo về việc bị chặn.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NearbyColors.MutedSlate
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirmBlock) {
                    Text("Chặn", color = NearbyColors.BrickRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissBlock) {
                    Text("Huỷ", color = NearbyColors.DeepPine)
                }
            }
        )
    }
}

@Composable
private fun PublicSellerHeaderCard(seller: PublicSeller) {
    NearbyCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = NearbyColors.TonalGreenBg,
                    modifier = Modifier.size(64.dp)
                ) {
                    if (!seller.deleted && !seller.avatarUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = seller.avatarUrl,
                            contentDescription = seller.displayName,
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
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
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
                            text = if (seller.deleted) "Người dùng đã xoá" else seller.displayName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = NearbyColors.CharcoalSlate,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (!seller.deleted && seller.phoneVerified) {
                            Icon(
                                imageVector = Icons.Outlined.Verified,
                                contentDescription = "Đã xác minh số điện thoại",
                                tint = NearbyColors.OlivePrimaryText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    if (!seller.deleted && !seller.localityName.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = NearbyColors.OlivePrimaryText,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = seller.localityName,
                                style = MaterialTheme.typography.bodySmall,
                                color = NearbyColors.MutedSlate
                            )
                        }
                    }

                    if (!seller.deleted && !seller.joinedAt.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarToday,
                                contentDescription = null,
                                tint = NearbyColors.MutedSlate,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Tham gia từ ${TimeFormatter.formatMonthYear(seller.joinedAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = NearbyColors.MutedSlate
                            )
                        }
                    }
                }
            }

            if (!seller.deleted) {
                val rep = seller.reputation
                val scoreText = String.format(Locale.US, "%.1f", rep?.score ?: 50.0)
                val tierLabel = formatSellerTier(rep?.tier ?: "NEW")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ListingPill(
                        label = "$scoreText / 100 • $tierLabel",
                        background = NearbyColors.WarmAmberBg,
                        contentColor = NearbyColors.AmberTextDark
                    )
                    Text(
                        text = "${rep?.reviewCount ?: 0} đánh giá • ${rep?.completedCount ?: 0} giao dịch",
                        style = MaterialTheme.typography.bodySmall,
                        color = NearbyColors.MutedSlate
                    )
                }
            }
        }
    }
}

@Composable
private fun PublicListingCard(
    listing: ListingCard,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = NearbyColors.PureWhite),
        border = BorderStroke(1.dp, NearbyColors.SubtleBorder.copy(alpha = 0.6f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.12f)
        ) {
            ListingImage(
                url = listing.coverThumbnailUrl,
                contentDescription = listing.title,
                modifier = Modifier.fillMaxSize()
            )
            ListingStatusPill(
                status = listing.status,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
            )
        }
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = formatListingPrice(listing.priceVnd, listing.free),
                fontWeight = FontWeight.Bold,
                color = NearbyColors.DeepPine,
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                text = listing.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = NearbyColors.CharcoalSlate,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                minLines = 2
            )
        }
    }
}

