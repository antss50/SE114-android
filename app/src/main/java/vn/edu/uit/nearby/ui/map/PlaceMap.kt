package vn.edu.uit.nearby.ui.map

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import vn.edu.uit.nearby.BuildConfig
import vn.edu.uit.nearby.core.designsystem.BannerTone
import vn.edu.uit.nearby.core.designsystem.NearbyBanner
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.core.designsystem.NearbyOutlinedButton
import vn.edu.uit.nearby.domain.model.Coordinates
import vn.edu.uit.nearby.ui.listing.components.MapLibreMapContainer

/** How far a listing's public point may be from the real one (BR-05). */
internal const val LISTING_BLUR_METERS = 300.0

private const val PLACE_ZOOM = 15.0
private const val AREA_ZOOM = 14.0

/**
 * One place on the map. With [areaRadiusMeters] it is drawn as an area instead of a dot, because
 * the exact spot is not public. [rangeMeters] draws a circle around the dot. [myLocation] is added in
 * blue and the camera then shows both; without a [place] it is the only thing shown.
 */
@Composable
internal fun PlaceMap(
    place: Coordinates?,
    modifier: Modifier = Modifier,
    areaRadiusMeters: Double? = null,
    rangeMeters: Double? = null,
    myLocation: Coordinates? = null,
    fixes: Int = 0,
    interactive: Boolean = true
) {
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    val edge = with(LocalDensity.current) { (if (interactive) 56.dp else 24.dp).roundToPx() }
    LaunchedEffect(map, place, areaRadiusMeters, rangeMeters) {
        val ready = map ?: return@LaunchedEffect
        val target = place ?: return@LaunchedEffect
        ready.style?.let { style ->
            (areaRadiusMeters ?: rangeMeters)?.let { style.showArea(target, it) }
            if (areaRadiusMeters == null) style.showPlace(target)
        }
        val zoom = if (areaRadiusMeters != null) AREA_ZOOM else PLACE_ZOOM
        ready.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(target.latitude, target.longitude), zoom))
    }
    LaunchedEffect(map, place, myLocation, fixes) {
        val ready = map ?: return@LaunchedEffect
        val mine = myLocation ?: return@LaunchedEffect
        ready.style?.showMyLocation(mine)
        if (place == null) {
            ready.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(mine.latitude, mine.longitude), PLACE_ZOOM))
            return@LaunchedEffect
        }
        val corners = circleAround(place, areaRadiusMeters ?: rangeMeters ?: 100.0) + mine
        val bounds = LatLngBounds.Builder()
            .includes(corners.map { LatLng(it.latitude, it.longitude) })
            .build()
        val update = CameraUpdateFactory.newLatLngBounds(bounds, edge)
        if (interactive) ready.animateCamera(update) else ready.moveCamera(update)
    }
    MapLibreMapContainer(
        styleUrl = BuildConfig.MAP_STYLE_URL,
        onMapReady = { map = it },
        modifier = modifier,
        interactive = interactive
    )
}

/** A still [map] inside a card; a tap anywhere on it opens the full one. */
@Composable
internal fun PlaceMapPreview(onOpen: () -> Unit, map: @Composable () -> Unit) {
    val label = "Bấm để xem bản đồ"
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(NearbyColors.SurfaceLow),
        contentAlignment = Alignment.TopEnd
    ) {
        map()
        Surface(
            shape = CircleShape,
            color = NearbyColors.PureWhite.copy(alpha = 0.96f),
            modifier = Modifier.padding(10.dp),
            shadowElevation = 2.dp,
            border = BorderStroke(1.dp, NearbyColors.SubtleBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Map,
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
        // On top, because both the map and the label would otherwise take the touches.
        Box(
            Modifier
                .fillMaxSize()
                .clickable(onClickLabel = "Xem bản đồ", role = Role.Button, onClick = onOpen)
                .semantics { contentDescription = label }
        )
    }
}

/**
 * Full-screen map of a listing or a meeting point, together with where the user is now, or with
 * [checkedInAt] when the map is about a past check-in.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlaceMapDialog(
    title: String,
    placeName: String,
    place: Coordinates?,
    onDismiss: () -> Unit,
    areaRadiusMeters: Double? = null,
    rangeMeters: Double? = null,
    checkedInAt: Coordinates? = null,
    viewModel: MyLocationViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val locate = rememberLocateAction(viewModel)
    val context = LocalContext.current
    LaunchedEffect(viewModel) { if (checkedInAt == null) locate() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        // The dialog has its own window, which starts with white status bar icons.
        val view = LocalView.current
        SideEffect {
            (view.parent as? DialogWindowProvider)?.window?.let { window ->
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
            }
        }
        Scaffold(
            containerColor = NearbyColors.CanvasMint,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = NearbyColors.CanvasMint),
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Đóng bản đồ")
                        }
                    },
                    title = { Text(title) }
                )
            },
            bottomBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(placeName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = when {
                            checkedInAt != null && place == null -> "Chấm xanh dương là nơi bạn check-in."
                            checkedInAt != null ->
                                "Chấm đỏ là điểm hẹn, vòng xanh lá là phạm vi check-in. Chấm xanh dương là nơi bạn check-in."
                            areaRadiusMeters != null ->
                                "Vùng xanh lá là khu vực gần đúng của tin, bán kính ~${areaRadiusMeters.toInt()} m. Chấm xanh dương là vị trí của bạn."
                            else -> "Chấm đỏ là điểm hẹn. Chấm xanh dương là vị trí của bạn."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = NearbyColors.MutedSlate
                    )
                    state.message?.let { NearbyBanner(message = it, tone = BannerTone.WARNING) }
                    if (place != null) {
                        NearbyOutlinedButton(
                            text = "Chỉ đường bằng ứng dụng bản đồ",
                            onClick = { openMapApp(context, placeName, place) }
                        )
                    }
                }
            }
        ) { padding ->
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                PlaceMap(
                    place = place,
                    areaRadiusMeters = areaRadiusMeters,
                    rangeMeters = rangeMeters,
                    myLocation = checkedInAt ?: state.location,
                    fixes = state.fixes
                )
                if (checkedInAt == null) {
                    MyLocationButton(
                        isLocating = state.isLocating,
                        onClick = locate,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun MyLocationButton(isLocating: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    SmallFloatingActionButton(
        onClick = onClick,
        containerColor = NearbyColors.PureWhite,
        contentColor = NearbyColors.DeepPine,
        modifier = modifier.size(48.dp)
    ) {
        if (isLocating) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
        } else {
            Icon(Icons.Default.MyLocation, contentDescription = "Tới vị trí hiện tại của tôi")
        }
    }
}

private fun openMapApp(context: Context, name: String, place: Coordinates) {
    val point = "${place.latitude},${place.longitude}"
    val uri = Uri.parse("geo:$point?q=$point(${Uri.encode(name)})")
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "Máy chưa có ứng dụng bản đồ.", Toast.LENGTH_SHORT).show()
    }
}
