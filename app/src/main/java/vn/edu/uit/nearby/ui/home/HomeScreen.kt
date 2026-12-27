package vn.edu.uit.nearby.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.core.designsystem.NearbyPrimaryButton
import vn.edu.uit.nearby.core.designsystem.NearbyTheme
import vn.edu.uit.nearby.domain.model.ListingCard
import vn.edu.uit.nearby.domain.model.ListingCategory
import vn.edu.uit.nearby.domain.model.ListingCondition
import vn.edu.uit.nearby.domain.model.SearchSortOption
import vn.edu.uit.nearby.domain.model.UserArea
import vn.edu.uit.nearby.domain.model.UserProfile
import vn.edu.uit.nearby.ui.listing.components.ListingImage
import vn.edu.uit.nearby.ui.listing.components.ListingLoadingPanel
import vn.edu.uit.nearby.ui.listing.components.ListingMessagePanel
import vn.edu.uit.nearby.ui.listing.components.ListingPill
import vn.edu.uit.nearby.ui.listing.components.ListingStatusPill
import vn.edu.uit.nearby.ui.listing.components.formatDistanceMeters
import vn.edu.uit.nearby.ui.listing.components.formatListingPostedAt
import vn.edu.uit.nearby.ui.listing.components.formatListingPrice
import vn.edu.uit.nearby.ui.listing.components.formatSellerTier

@Composable
fun HomeRoute(
    onOpenProfile: () -> Unit,
    onOpenListing: (listingId: String, latitude: Double?, longitude: Double?) -> Unit,
    onOpenLogin: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenManageAreas: () -> Unit = {},
    onOpenCreateListing: () -> Unit = {},
    onOpenMapDiscovery: () -> Unit = {},
    onOpenAreaPicker: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    HomeScreen(
        state = uiState,
        onQueryChange = viewModel::updateQuery,
        onRefresh = { viewModel.refresh() },
        onLoadMore = viewModel::loadMore,
        onOpenListing = { listingId ->
            onOpenListing(listingId, uiState.resolvedLatitude, uiState.resolvedLongitude)
        },
        onOpenProfile = if (uiState.isGuest) onOpenLogin else onOpenProfile,
        onOpenManageAreas = if (uiState.isGuest) onOpenAreaPicker else onOpenManageAreas,
        onOpenAreaPicker = onOpenAreaPicker,
        onOpenCreateListing = if (uiState.isGuest) onOpenLogin else onOpenCreateListing,
        onOpenMapDiscovery = onOpenMapDiscovery,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: HomeUiState,
    onQueryChange: (FeedQuery) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenListing: (String) -> Unit,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenManageAreas: () -> Unit = {},
    onOpenCreateListing: () -> Unit = {},
    onOpenMapDiscovery: () -> Unit = {},
    onOpenAreaPicker: () -> Unit = {}
) {
    var showFilterSheet by remember { mutableStateOf(false) }
    val activeArea = state.profile?.areas?.firstOrNull { it.active }
        ?: state.profile?.areas?.firstOrNull()
    val areaLabel = when {
        activeArea != null -> activeArea.localityName ?: activeArea.label
        state.isGuest -> "Chọn khu vực"
        else -> "Chưa xác minh khu vực"
    }
    val gridState = rememberLazyGridState()

    Scaffold(
        modifier = modifier,
        containerColor = NearbyColors.WarmCream,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = NearbyColors.WarmCream,
                    titleContentColor = NearbyColors.CharcoalSlate
                ),
                title = {
                    Surface(
                        onClick = onOpenManageAreas,
                        shape = CircleShape,
                        color = NearbyColors.CreamSage,
                        border = BorderStroke(1.dp, NearbyColors.LeafGreen.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (activeArea != null) {
                                            NearbyColors.LeafGreen
                                        } else {
                                            NearbyColors.WarmAmber
                                        }
                                    )
                            )
                            Text(
                                text = areaLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = NearbyColors.DeepPine,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.Outlined.KeyboardArrowDown,
                                contentDescription = null,
                                tint = NearbyColors.DeepPine,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                },
                actions = {
                    Surface(
                        onClick = onOpenMapDiscovery,
                        shape = CircleShape,
                        color = NearbyColors.PureWhite,
                        border = BorderStroke(1.dp, NearbyColors.SubtleBorder),
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Map,
                                contentDescription = "Xem bản đồ tin đăng",
                                tint = NearbyColors.DeepPine,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Bản đồ",
                                style = MaterialTheme.typography.labelMedium,
                                color = NearbyColors.DeepPine,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onOpenCreateListing,
                containerColor = NearbyColors.LeafGreen,
                contentColor = NearbyColors.PureWhite,
                shape = CircleShape
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = "Đăng tin mới"
                )
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = NearbyColors.PureWhite,
                tonalElevation = 2.dp
            ) {
                NavigationBarItem(
                    selected = true,
                    onClick = {},
                    icon = {
                        Icon(
                            imageVector = Icons.Outlined.Explore,
                            contentDescription = "Khám phá"
                        )
                    },
                    label = { Text("Khám phá") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = NearbyColors.DeepPine,
                        selectedTextColor = NearbyColors.DeepPine,
                        indicatorColor = NearbyColors.ActiveNavIndicator
                    )
                )
                NavigationBarItem(
                    selected = false,
                    onClick = onOpenProfile,
                    icon = {
                        Icon(
                            imageVector = if (state.isGuest) {
                                Icons.AutoMirrored.Outlined.Login
                            } else {
                                Icons.Outlined.Person
                            },
                            contentDescription = if (state.isGuest) "Đăng nhập" else "Hồ sơ của tôi"
                        )
                    },
                    label = { Text(if (state.isGuest) "Đăng nhập" else "Hồ sơ") },
                    colors = NavigationBarItemDefaults.colors(
                        unselectedIconColor = NearbyColors.MutedSlate,
                        unselectedTextColor = NearbyColors.MutedSlate
                    )
                )
            }
        }
    ) { innerPadding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            state = gridState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 22.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "filters", span = { GridItemSpan(maxLineSpan) }) {
                FeedHeader(
                    state = state,
                    activeAreaLabel = activeArea?.localityName ?: activeArea?.label,
                    onQueryChange = onQueryChange,
                    onOpenFilters = { showFilterSheet = true },
                    onOpenAreaPicker = onOpenAreaPicker
                )
            }
            items(state.items, key = ListingCard::id) { listing ->
                FeedListingCard(
                    listing = listing,
                    onClick = { onOpenListing(listing.id) }
                )
            }
            item(key = "footer", span = { GridItemSpan(maxLineSpan) }) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        state.isLoading || state.isLoadingMore -> ListingLoadingPanel()
                        state.errorMessage != null -> ListingMessagePanel(
                            message = state.errorMessage,
                            actionLabel = if (state.nextCursor != null) "Tải lại từ đầu" else "Thử lại",
                            onAction = onRefresh
                        )
                        state.items.isEmpty() -> ListingMessagePanel(
                            message = "Chưa tìm thấy tin phù hợp trong bán kính này.",
                            actionLabel = if (state.suggestWiderRadius && state.query.radiusKm < 20) {
                                "Mở rộng bán kính"
                            } else {
                                null
                            },
                            onAction = {
                                if (state.suggestWiderRadius && state.query.radiusKm < 20) {
                                    onQueryChange(
                                        state.query.copy(radiusKm = (state.query.radiusKm + 4).coerceAtMost(20))
                                    )
                                }
                            }
                        )
                        state.nextCursor != null -> FilledTonalButton(onClick = onLoadMore) {
                            Text("Tải thêm tin gần đây")
                        }
                        else -> Text(
                            text = "Bạn đã xem hết tin trong khu vực",
                            color = NearbyColors.MutedSlate,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        SearchFilterBottomSheet(
            currentQuery = state.query,
            onDismiss = { showFilterSheet = false },
            onApply = { updated ->
                showFilterSheet = false
                onQueryChange(updated)
            }
        )
    }
}

@Composable
private fun FeedHeader(
    state: HomeUiState,
    activeAreaLabel: String?,
    onQueryChange: (FeedQuery) -> Unit,
    onOpenFilters: () -> Unit,
    onOpenAreaPicker: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val query = state.query

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = query.text,
                onValueChange = { onQueryChange(query.copy(text = it.take(100))) },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Tìm món đồ gần bạn") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = NearbyColors.MutedSlate
                    )
                },
                trailingIcon = {
                    if (query.text.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange(query.copy(text = "")) }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Xóa từ khóa",
                                tint = NearbyColors.MutedSlate
                            )
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                singleLine = true,
                shape = CircleShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = NearbyColors.PureWhite,
                    unfocusedContainerColor = NearbyColors.PureWhite,
                    focusedBorderColor = NearbyColors.LeafGreen,
                    unfocusedBorderColor = NearbyColors.SubtleBorder
                )
            )

            Surface(
                onClick = onOpenFilters,
                shape = CircleShape,
                color = NearbyColors.PureWhite,
                border = BorderStroke(1.dp, NearbyColors.SubtleBorder),
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    BadgedBox(
                        badge = {
                            if (query.activeFilterCount > 0) {
                                Badge(containerColor = NearbyColors.LeafGreen) {
                                    Text("${query.activeFilterCount}", color = NearbyColors.PureWhite)
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = "Bộ lọc tìm kiếm",
                            tint = NearbyColors.DeepPine
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(NearbyColors.SurfaceContainer, RoundedCornerShape(16.dp))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Icon(
                imageVector = Icons.Default.LocationOn,
                contentDescription = null,
                tint = NearbyColors.DeepPine
            )
            Column(Modifier.weight(1f)) {
                Text(
                    text = when {
                        state.usingActiveArea && !activeAreaLabel.isNullOrBlank() -> activeAreaLabel
                        state.locationSource == FeedLocationSource.CHOSEN -> "Khu vực bạn đã chọn"
                        state.locationSource == FeedLocationSource.DEFAULT -> "Quanh UIT, Thủ Đức (mặc định)"
                        else -> "Khu vực gần bạn"
                    },
                    color = NearbyColors.DeepPine,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Tìm trong bán kính ${query.radiusKm} km",
                    color = NearbyColors.MutedSlate,
                    style = MaterialTheme.typography.bodySmall
                )
                if (state.locationSource != null && !state.usingActiveArea) {
                    TextButton(
                        onClick = onOpenAreaPicker,
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text("Chọn khu vực trên bản đồ")
                    }
                }
            }
            FilterChip(
                selected = query.radiusKm == 4,
                onClick = {
                    onQueryChange(query.copy(radiusKm = if (query.radiusKm == 2) 4 else 2))
                },
                label = { Text(if (query.radiusKm == 2) "Mở rộng" else "Thu hẹp") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = NearbyColors.LeafGreen.copy(alpha = 0.25f),
                    selectedLabelColor = NearbyColors.DeepPine
                )
            )
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FeedCategoryChip(
                label = "Tất cả",
                selected = query.categoryId == null,
                onClick = { onQueryChange(query.copy(categoryId = null)) }
            )
            state.categories.forEach { category ->
                FeedCategoryChip(
                    label = category.name,
                    selected = query.categoryId == category.id,
                    onClick = { onQueryChange(query.copy(categoryId = category.id)) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Tin quanh đây",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = NearbyColors.CharcoalSlate
            )
            FeedCategoryChip(
                label = if (query.nearest) "Gần nhất" else "Mới nhất",
                selected = query.nearest,
                onClick = { onQueryChange(query.copy(nearest = !query.nearest)) }
            )
        }
    }
}

@Composable
private fun FeedCategoryChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        shape = CircleShape,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = NearbyColors.LeafGreen.copy(alpha = 0.28f),
            selectedLabelColor = NearbyColors.DeepPine
        )
    )
}

@Composable
private fun FeedListingCard(
    listing: ListingCard,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(17.dp),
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
            formatDistanceMeters(listing.distanceMeters)?.let { distance ->
                ListingPill(
                    label = distance,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp),
                    background = Color(0xDB151D1A),
                    contentColor = NearbyColors.PureWhite
                )
            }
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
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = NearbyColors.CharcoalSlate,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                minLines = 2
            )
            Text(
                text = listing.localityName ?: formatListingPostedAt(listing.postedAt).orEmpty(),
                color = NearbyColors.MutedSlate,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            ListingPill(label = formatSellerTier(listing.sellerTier))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SearchFilterBottomSheet(
    currentQuery: FeedQuery,
    onDismiss: () -> Unit,
    onApply: (FeedQuery) -> Unit
) {
    var radiusKm by remember { mutableStateOf(currentQuery.radiusKm.coerceIn(1, 20)) }
    var minPriceText by remember { mutableStateOf(currentQuery.minPrice?.toString().orEmpty()) }
    var maxPriceText by remember { mutableStateOf(currentQuery.maxPrice?.toString().orEmpty()) }
    var conditions by remember { mutableStateOf(currentQuery.conditions) }
    var freeOnly by remember { mutableStateOf(currentQuery.freeOnly) }
    var includeSold by remember { mutableStateOf(currentQuery.includeSold) }
    var sort by remember {
        mutableStateOf(if (currentQuery.nearest) SearchSortOption.NEAREST else currentQuery.sort)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = NearbyColors.PureWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Bộ lọc tìm kiếm",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = NearbyColors.CharcoalSlate
                )
                TextButton(
                    onClick = {
                        radiusKm = 2
                        minPriceText = ""
                        maxPriceText = ""
                        conditions = emptySet()
                        freeOnly = false
                        includeSold = false
                        sort = SearchSortOption.NEWEST
                    }
                ) {
                    Text("Đặt lại", color = NearbyColors.DeepPine)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Bán kính tìm kiếm: $radiusKm km (tối đa 20 km)",
                    style = MaterialTheme.typography.titleSmall,
                    color = NearbyColors.CharcoalSlate
                )
                Slider(
                    value = radiusKm.toFloat(),
                    onValueChange = { radiusKm = it.toInt().coerceIn(1, 20) },
                    valueRange = 1f..20f,
                    steps = 18
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Sắp xếp theo",
                    style = MaterialTheme.typography.titleSmall,
                    color = NearbyColors.CharcoalSlate
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SearchSortOption.entries.forEach { option ->
                        FilterChip(
                            selected = sort == option,
                            onClick = { sort = option },
                            label = { Text(option.labelVi) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NearbyColors.LeafGreen,
                                selectedLabelColor = NearbyColors.PureWhite
                            )
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Tình trạng sản phẩm",
                    style = MaterialTheme.typography.titleSmall,
                    color = NearbyColors.CharcoalSlate
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ListingCondition.entries.forEach { cond ->
                        val selected = cond in conditions
                        FilterChip(
                            selected = selected,
                            onClick = {
                                conditions = if (selected) conditions - cond else conditions + cond
                            },
                            label = { Text(cond.labelVi) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NearbyColors.LeafGreen.copy(alpha = 0.25f),
                                selectedLabelColor = NearbyColors.DeepPine
                            )
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = minPriceText,
                    onValueChange = { minPriceText = it.filter(Char::isDigit).take(10) },
                    label = { Text("Giá từ (VNĐ)") },
                    singleLine = true,
                    enabled = !freeOnly,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = maxPriceText,
                    onValueChange = { maxPriceText = it.filter(Char::isDigit).take(10) },
                    label = { Text("Đến (VNĐ)") },
                    singleLine = true,
                    enabled = !freeOnly,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Chỉ hiển thị đồ cho tặng miễn phí", style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = freeOnly,
                    onCheckedChange = { freeOnly = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = NearbyColors.PureWhite,
                        checkedTrackColor = NearbyColors.LeafGreen
                    )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Hiển thị cả tin đã bán", style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = includeSold,
                    onCheckedChange = { includeSold = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = NearbyColors.PureWhite,
                        checkedTrackColor = NearbyColors.LeafGreen
                    )
                )
            }

            NearbyPrimaryButton(
                text = "Áp dụng bộ lọc",
                onClick = {
                    onApply(
                        currentQuery.copy(
                            radiusKm = radiusKm,
                            minPrice = if (freeOnly) null else minPriceText.toLongOrNull(),
                            maxPrice = if (freeOnly) null else maxPriceText.toLongOrNull(),
                            conditions = conditions,
                            freeOnly = freeOnly,
                            includeSold = includeSold,
                            sort = sort,
                            nearest = sort == SearchSortOption.NEAREST
                        )
                    )
                }
            )
            Box(modifier = Modifier.padding(bottom = 16.dp))
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreview() {
    NearbyTheme {
        HomeScreen(
            state = HomeUiState(
                profile = UserProfile(
                    id = "1",
                    phone = "+84912345678",
                    email = "an@example.com",
                    displayName = "An Nguyễn",
                    avatarUrl = null,
                    role = "USER",
                    status = "ACTIVE",
                    areas = listOf(
                        UserArea(
                            id = "a1",
                            label = "Nhà",
                            localityName = "Linh Trung",
                            status = "VERIFIED",
                            active = true,
                            expiresAt = null
                        )
                    ),
                    phoneVerified = true,
                    emailVerified = true,
                    createdAt = "2026-10-18T03:00:00Z",
                    displayNameChangeAllowedAt = null
                ),
                categories = listOf(
                    ListingCategory(1, "Đồ gia dụng"),
                    ListingCategory(2, "Xe cộ")
                ),
                items = listOf(
                    ListingCard(
                        id = "l1",
                        title = "Xe đạp đường phố cũ còn mới",
                        priceVnd = 1850000,
                        free = false,
                        status = "ACTIVE",
                        coverThumbnailUrl = null,
                        distanceMeters = 600,
                        localityName = "Linh Trung",
                        postedAt = "2026-12-21T05:00:00Z",
                        sellerTier = "TRUSTED"
                    )
                ),
                isLoading = false,
                locationSource = FeedLocationSource.ACTIVE_AREA
            ),
            onQueryChange = {},
            onRefresh = {},
            onLoadMore = {},
            onOpenListing = {},
            onOpenProfile = {}
        )
    }
}
