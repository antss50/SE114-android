package vn.edu.uit.nearby.ui.listing.map

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import vn.edu.uit.nearby.BuildConfig
import vn.edu.uit.nearby.core.designsystem.BannerTone
import vn.edu.uit.nearby.core.designsystem.NearbyBanner
import vn.edu.uit.nearby.core.designsystem.NearbyCard
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.domain.model.MapListingPoint
import vn.edu.uit.nearby.ui.listing.components.ListingStatusPill
import vn.edu.uit.nearby.ui.listing.components.MapLibreMapContainer
import vn.edu.uit.nearby.ui.listing.components.formatListingPrice
import vn.edu.uit.nearby.ui.map.MyLocationButton
import vn.edu.uit.nearby.ui.map.MyLocationViewModel
import vn.edu.uit.nearby.ui.map.rememberLocateAction
import vn.edu.uit.nearby.ui.map.showMyLocation

@Composable
fun MapDiscoveryRoute(
    onBack: () -> Unit,
    onOpenListing: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MapDiscoveryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    MapDiscoveryScreen(
        state = uiState,
        onBack = onBack,
        onViewportChanged = viewModel::onViewportChanged,
        onSelectCategory = viewModel::selectCategory,
        onToggleFreeOnly = viewModel::toggleFreeOnly,
        onOpenListing = onOpenListing,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapDiscoveryScreen(
    state: MapDiscoveryUiState,
    onBack: () -> Unit,
    onViewportChanged: (MapDiscoveryViewModel.ViewportBounds) -> Unit,
    onSelectCategory: (Int?) -> Unit,
    onToggleFreeOnly: () -> Unit,
    onOpenListing: (String) -> Unit,
    modifier: Modifier = Modifier,
    myLocationViewModel: MyLocationViewModel = hiltViewModel()
) {
    val myLocation by myLocationViewModel.uiState.collectAsStateWithLifecycle()
    val locate = rememberLocateAction(myLocationViewModel)
    val currentOnViewportChanged by rememberUpdatedState(onViewportChanged)
    val currentOnOpenListing by rememberUpdatedState(onOpenListing)
    var styledMap by remember { mutableStateOf<MapLibreMap?>(null) }
    LaunchedEffect(styledMap, state.center) {
        styledMap?.cameraPosition = CameraPosition.Builder()
            .target(LatLng(state.center.latitude, state.center.longitude))
            .zoom(state.zoom.toDouble())
            .build()
    }

    LaunchedEffect(styledMap) {
        val map = styledMap ?: return@LaunchedEffect
        map.addOnCameraIdleListener {
            val region = map.projection.visibleRegion.latLngBounds
            currentOnViewportChanged(
                MapDiscoveryViewModel.ViewportBounds(
                    south = region.latitudeSouth,
                    west = region.longitudeWest,
                    north = region.latitudeNorth,
                    east = region.longitudeEast,
                    zoom = map.cameraPosition.zoom.toInt()
                )
            )
        }
        map.addOnMapClickListener { at -> map.openResultAt(at, currentOnOpenListing) }
    }
    LaunchedEffect(styledMap, state.points, state.clusters) {
        styledMap?.style?.showResults(state.points, state.clusters)
    }
    LaunchedEffect(styledMap, myLocation.fixes) {
        val map = styledMap ?: return@LaunchedEffect
        val mine = myLocation.location ?: return@LaunchedEffect
        map.style?.showMyLocation(mine)
        map.animateCamera(CameraUpdateFactory.newLatLng(LatLng(mine.latitude, mine.longitude)))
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
                title = { Text("Bản đồ tin quanh đây", style = MaterialTheme.typography.titleLarge) }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Map container matching docs/design/search/screen.png
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(260.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(NearbyColors.SurfaceContainer)
            ) {
                MapLibreMapContainer(
                    styleUrl = BuildConfig.MAP_STYLE_URL,
                    onMapReady = { styledMap = it }
                )
                MyLocationButton(
                    isLocating = myLocation.isLocating,
                    onClick = locate,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                )

                Surface(
                    shape = CircleShape,
                    color = Color(0xD9151D1A),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = NearbyColors.PureWhite,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Đang bật làm mờ vị trí 300 m",
                            style = MaterialTheme.typography.labelSmall,
                            color = NearbyColors.PureWhite
                        )
                    }
                }
            }

            // Filter strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = state.freeOnly,
                    onClick = onToggleFreeOnly,
                    label = { Text("Miễn phí") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NearbyColors.LeafGreen,
                        selectedLabelColor = NearbyColors.PureWhite
                    )
                )
                FilterChip(
                    selected = state.selectedCategoryId == null,
                    onClick = { onSelectCategory(null) },
                    label = { Text("Tất cả") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NearbyColors.LeafGreen.copy(alpha = 0.25f),
                        selectedLabelColor = NearbyColors.DeepPine
                    )
                )
                state.categories.forEach { cat ->
                    FilterChip(
                        selected = state.selectedCategoryId == cat.id,
                        onClick = { onSelectCategory(cat.id) },
                        label = { Text(cat.name) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NearbyColors.LeafGreen.copy(alpha = 0.25f),
                            selectedLabelColor = NearbyColors.DeepPine
                        )
                    )
                }
            }

            myLocation.message?.let {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    NearbyBanner(message = it, tone = BannerTone.WARNING)
                }
            }
            if (!state.errorMessage.isNullOrBlank()) {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    NearbyBanner(message = state.errorMessage, tone = BannerTone.ERROR)
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (state.isLoading) {
                    item(key = "loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = NearbyColors.LeafGreen)
                        }
                    }
                } else if (state.clusters.isNotEmpty()) {
                    item(key = "clusters_hint") {
                        NearbyBanner(
                            message = "Đang có ${state.clusters.sumOf { it.listings }} tin trong vùng nhìn thấy (${state.clusters.size} cụm). Phóng to bản đồ để xem từng tin.",
                            tone = BannerTone.INFO
                        )
                    }
                } else if (state.points.isEmpty()) {
                    item(key = "empty") {
                        NearbyCard {
                            Text(
                                text = "Chưa có tin đăng nào trong khung bản đồ hiện tại. Hãy di chuyển hoặc thu nhỏ bản đồ.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = NearbyColors.MutedSlate
                            )
                        }
                    }
                } else {
                    item(key = "count") {
                        Text(
                            text = "Tìm thấy ${state.points.size} tin trong vùng bản đồ",
                            style = MaterialTheme.typography.labelLarge,
                            color = NearbyColors.DeepPine
                        )
                    }
                    items(state.points, key = MapListingPoint::listingId) { point ->
                        Surface(
                            onClick = { onOpenListing(point.listingId) },
                            shape = RoundedCornerShape(16.dp),
                            color = NearbyColors.PureWhite,
                            border = BorderStroke(1.dp, NearbyColors.GhostGreenBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Place,
                                        contentDescription = null,
                                        tint = NearbyColors.DeepPine
                                    )
                                    Column {
                                        Text(
                                            text = formatListingPrice(point.priceVnd, point.priceVnd == 0L),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = NearbyColors.DeepPine
                                        )
                                        Text(
                                            text = "Bấm để xem chi tiết tin đăng",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = NearbyColors.MutedSlate
                                        )
                                    }
                                }
                                ListingStatusPill(status = point.status)
                            }
                        }
                    }
                }
            }
        }
    }
}

