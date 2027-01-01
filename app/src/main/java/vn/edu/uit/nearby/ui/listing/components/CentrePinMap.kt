package vn.edu.uit.nearby.ui.listing.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import vn.edu.uit.nearby.BuildConfig
import vn.edu.uit.nearby.core.designsystem.NearbyColors

private const val PICKER_ZOOM = 14.0
private val PIN_SIZE = 44.dp

/** The pin stays still and the map moves under it; the pin tip marks the middle of the map. */
@Composable
internal fun CentrePinMap(
    latitude: Double,
    longitude: Double,
    cameraMoves: Int,
    onCentreChanged: (Double, Double) -> Unit
) {
    val currentOnCentreChanged by rememberUpdatedState(onCentreChanged)
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    LaunchedEffect(map, cameraMoves) {
        map?.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(latitude, longitude), PICKER_ZOOM))
    }
    LaunchedEffect(map) {
        val ready = map ?: return@LaunchedEffect
        ready.addOnCameraIdleListener {
            ready.cameraPosition.target?.let { currentOnCentreChanged(it.latitude, it.longitude) }
        }
    }
    Box(contentAlignment = Alignment.Center) {
        MapLibreMapContainer(styleUrl = BuildConfig.MAP_STYLE_URL, onMapReady = { map = it })
        Icon(
            imageVector = Icons.Default.LocationOn,
            contentDescription = "Ghim vị trí đang chọn",
            tint = NearbyColors.BrickRed,
            modifier = Modifier
                .size(PIN_SIZE)
                .offset(y = -PIN_SIZE / 2)
        )
    }
}
