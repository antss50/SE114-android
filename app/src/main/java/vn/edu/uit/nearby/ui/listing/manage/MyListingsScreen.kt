package vn.edu.uit.nearby.ui.listing.manage

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import vn.edu.uit.nearby.core.designsystem.BannerTone
import vn.edu.uit.nearby.core.designsystem.NearbyBanner
import vn.edu.uit.nearby.core.designsystem.NearbyCard
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.core.designsystem.NearbyPrimaryButton
import vn.edu.uit.nearby.domain.model.MyListingItem
import vn.edu.uit.nearby.ui.listing.components.ListingImage
import vn.edu.uit.nearby.ui.listing.components.ListingStatusPill
import vn.edu.uit.nearby.ui.listing.components.formatListingPrice

@Composable
fun MyListingsRoute(
    onBack: () -> Unit,
    onCreateListing: () -> Unit,
    onEditListing: (String) -> Unit,
    onOpenListing: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MyListingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.refresh()
    }

    MyListingsScreen(
        state = uiState,
        onBack = onBack,
        onCreateListing = onCreateListing,
        onSelectTab = viewModel::selectTab,
        onLoadMore = viewModel::loadMore,
        onOpenListing = onOpenListing,
        onEditListing = onEditListing,
        onHide = viewModel::hide,
        onUnhide = viewModel::unhide,
        onBump = viewModel::bump,
        onRequestSoldOutside = viewModel::requestSoldOutside,
        onDismissSoldOutside = viewModel::dismissSoldOutside,
        onConfirmSoldOutside = viewModel::confirmSoldOutside,
        onRequestDelete = viewModel::requestDelete,
        onDismissDelete = viewModel::dismissDelete,
        onConfirmDelete = viewModel::confirmDelete,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyListingsScreen(
    state: MyListingsUiState,
    onBack: () -> Unit,
    onCreateListing: () -> Unit,
    onSelectTab: (MyListingsTab) -> Unit,
    onLoadMore: () -> Unit,
    onOpenListing: (String) -> Unit,
    onEditListing: (String) -> Unit,
    onHide: (MyListingItem) -> Unit,
    onUnhide: (MyListingItem) -> Unit,
    onBump: (MyListingItem) -> Unit,
    onRequestSoldOutside: (MyListingItem) -> Unit,
    onDismissSoldOutside: () -> Unit,
    onConfirmSoldOutside: () -> Unit,
    onRequestDelete: (MyListingItem) -> Unit,
    onDismissDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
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
                title = { Text("Tin đăng của tôi", style = MaterialTheme.typography.titleLarge) }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCreateListing,
                containerColor = NearbyColors.LeafGreen,
                contentColor = NearbyColors.PureWhite
            ) {
                Icon(imageVector = Icons.Outlined.Add, contentDescription = "Đăng tin mới")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            ScrollableTabRow(
                selectedTabIndex = MyListingsTab.entries.indexOf(state.selectedTab),
                containerColor = NearbyColors.CanvasMint,
                contentColor = NearbyColors.DeepPine,
                edgePadding = 12.dp
            ) {
                MyListingsTab.entries.forEach { tab ->
                    val count = tab.statuses.sumOf { state.countsByStatus[it] ?: 0 }
                    Tab(
                        selected = state.selectedTab == tab,
                        onClick = { onSelectTab(tab) },
                        text = { Text("${tab.labelVi} ($count)") }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!state.bannerMessage.isNullOrBlank()) {
                    item(key = "banner") {
                        NearbyBanner(
                            message = state.bannerMessage,
                            tone = if (state.isBannerError) BannerTone.ERROR else BannerTone.SUCCESS
                        )
                    }
                }

                if (state.isLoading) {
                    item(key = "loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = NearbyColors.LeafGreen)
                        }
                    }
                } else if (state.items.isEmpty()) {
                    item(key = "empty") {
                        NearbyCard {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = "Bạn chưa có tin nào trong mục này.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NearbyColors.MutedSlate
                                )
                                NearbyPrimaryButton(
                                    text = "Đăng tin ngay",
                                    onClick = onCreateListing
                                )
                            }
                        }
                    }
                } else {
                    items(state.items, key = MyListingItem::id) { item ->
                        MyListingRowCard(
                            item = item,
                            isMutating = state.isMutating,
                            onOpen = { onOpenListing(item.id) },
                            onEdit = { onEditListing(item.id) },
                            onHide = { onHide(item) },
                            onUnhide = { onUnhide(item) },
                            onBump = { onBump(item) },
                            onSoldOutside = { onRequestSoldOutside(item) },
                            onDelete = { onRequestDelete(item) }
                        )
                    }

                    if (state.hasMore) {
                        item(key = "load_more") {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                if (state.isLoadingMore) {
                                    CircularProgressIndicator(color = NearbyColors.LeafGreen)
                                } else {
                                    FilledTonalButton(onClick = onLoadMore) {
                                        Text("Tải thêm")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    state.deletingItem?.let { item ->
        AlertDialog(
            onDismissRequest = onDismissDelete,
            containerColor = NearbyColors.PureWhite,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Xoá tin đăng?", color = NearbyColors.BrickRed) },
            text = { Text("Tin \"${item.title}\" sẽ không còn hiển thị với mọi người.") },
            confirmButton = {
                TextButton(onClick = onConfirmDelete) {
                    Text("Xoá tin", color = NearbyColors.BrickRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDelete) {
                    Text("Huỷ", color = NearbyColors.DeepPine)
                }
            }
        )
    }

    state.soldOutsideItem?.let { item ->
        AlertDialog(
            onDismissRequest = onDismissSoldOutside,
            containerColor = NearbyColors.PureWhite,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Đánh dấu đã bán ngoài app?") },
            text = { Text("Tin \"${item.title}\" sẽ chuyển sang trạng thái Đã bán.") },
            confirmButton = {
                TextButton(onClick = onConfirmSoldOutside) {
                    Text("Xác nhận", color = NearbyColors.DeepPine, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissSoldOutside) {
                    Text("Huỷ", color = NearbyColors.MutedSlate)
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MyListingRowCard(
    item: MyListingItem,
    isMutating: Boolean,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onHide: () -> Unit,
    onUnhide: () -> Unit,
    onBump: () -> Unit,
    onSoldOutside: () -> Unit,
    onDelete: () -> Unit
) {
    NearbyCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpen),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                ListingImage(
                    url = item.coverThumbnailUrl,
                    contentDescription = item.title,
                    modifier = Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ListingStatusPill(status = item.status)
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = NearbyColors.CharcoalSlate,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = formatListingPrice(item.priceVnd, item.free),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = NearbyColors.DeepPine
                    )
                    Text(
                        text = "${item.views} lượt xem • ${item.favorites} lưu • ${item.chats} chat • ${item.openOffers} đề nghị",
                        style = MaterialTheme.typography.bodySmall,
                        color = NearbyColors.MutedSlate
                    )
                    if (item.status == "HIDDEN" && item.hiddenReason != null && item.hiddenReason != "OWNER") {
                        val reasonText = when (item.hiddenReason) {
                            "AREA_REMOVED" -> "Đã ẩn do khu vực bị xoá"
                            "SANCTION" -> "Đã ẩn do tài khoản bị hạn chế"
                            else -> "Đã ẩn (${item.hiddenReason})"
                        }
                        Text(
                            text = reasonText,
                            style = MaterialTheme.typography.labelSmall,
                            color = NearbyColors.AmberTextDark
                        )
                    }
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (item.status == "ACTIVE" || item.status == "RESERVED" || item.status == "HIDDEN") {
                    OutlinedButton(onClick = onEdit, enabled = !isMutating) {
                        Text("Sửa")
                    }
                }
                if (item.status == "ACTIVE") {
                    OutlinedButton(onClick = onBump, enabled = !isMutating) {
                        Text("Đẩy tin")
                    }
                    OutlinedButton(onClick = onHide, enabled = !isMutating) {
                        Text("Ẩn")
                    }
                    OutlinedButton(onClick = onSoldOutside, enabled = !isMutating) {
                        Text("Đã bán")
                    }
                }
                if (item.status == "HIDDEN" && item.hiddenReason == "OWNER") {
                    OutlinedButton(onClick = onUnhide, enabled = !isMutating) {
                        Text("Hiện lại")
                    }
                }
                if (item.status == "ACTIVE" || item.status == "HIDDEN") {
                    OutlinedButton(
                        onClick = onDelete,
                        enabled = !isMutating,
                        border = BorderStroke(1.dp, NearbyColors.BrickRed.copy(alpha = 0.5f))
                    ) {
                        Text("Xoá", color = NearbyColors.BrickRed)
                    }
                }
            }
        }
    }
}

