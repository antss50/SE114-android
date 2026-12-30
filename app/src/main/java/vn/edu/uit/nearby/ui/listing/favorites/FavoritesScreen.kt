package vn.edu.uit.nearby.ui.listing.favorites

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import vn.edu.uit.nearby.domain.model.FavoriteListingItem
import vn.edu.uit.nearby.ui.listing.components.ListingImage
import vn.edu.uit.nearby.ui.listing.components.formatListingPrice

@Composable
fun FavoritesRoute(
    onBack: () -> Unit,
    onOpenListing: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FavoritesViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.refresh()
    }

    FavoritesScreen(
        state = uiState,
        onBack = onBack,
        onOpenListing = onOpenListing,
        onLoadMore = viewModel::loadMore,
        onRemove = viewModel::removeFavorite,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    state: FavoritesUiState,
    onBack: () -> Unit,
    onOpenListing: (String) -> Unit,
    onLoadMore: () -> Unit,
    onRemove: (String) -> Unit,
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
                title = { Text("Tin đã lưu", style = MaterialTheme.typography.titleLarge) }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!state.errorMessage.isNullOrBlank()) {
                item(key = "err") {
                    NearbyBanner(message = state.errorMessage, tone = BannerTone.ERROR)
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
                        Text(
                            text = "Bạn chưa lưu tin đăng nào.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NearbyColors.MutedSlate
                        )
                    }
                }
            } else {
                items(state.items, key = FavoriteListingItem::listingId) { item ->
                    NearbyCard(
                        modifier = Modifier.alpha(if (item.available) 1f else 0.55f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = item.available) { onOpenListing(item.listingId) },
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ListingImage(
                                url = item.coverThumbnailUrl,
                                contentDescription = item.title,
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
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
                                if (!item.available) {
                                    Text(
                                        text = "Không còn khả dụng",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NearbyColors.BrickRed
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onRemove(item.listingId) },
                                enabled = item.listingId !in state.removingIds
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Favorite,
                                    contentDescription = "Bỏ lưu tin",
                                    tint = NearbyColors.BrickRed
                                )
                            }
                        }
                    }
                }

                if (state.hasMore) {
                    item(key = "more") {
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

