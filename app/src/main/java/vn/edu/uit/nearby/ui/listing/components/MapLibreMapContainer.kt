package vn.edu.uit.nearby.ui.listing.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.maplibre.android.MapLibre
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import vn.edu.uit.nearby.core.designsystem.NearbyColors

/**
 * The one place that owns a [MapView]. [onMapReady] runs once the style is loaded, so callers can
 * add sources and layers right away. Set [interactive] to false for a still preview in a list.
 */
@Composable
internal fun MapLibreMapContainer(
    styleUrl: String,
    onMapReady: (MapLibreMap) -> Unit,
    modifier: Modifier = Modifier,
    interactive: Boolean = true
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnMapReady by rememberUpdatedState(onMapReady)
    var loadFailed by remember { mutableStateOf(false) }
    val mapView = remember {
        MapLibre.getInstance(context)
        MapView(context).apply { onCreate(null) }
    }
    fun loadStyle() {
        loadFailed = false
        mapView.getMapAsync { map ->
            map.uiSettings.setAllGesturesEnabled(interactive)
            map.setStyle(styleUrl)
            // Unlike the callback of setStyle, this one survives a failed first try.
            map.getStyle { currentOnMapReady(map) }
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        mapView.addOnDidFailLoadingMapListener { loadFailed = true }
        // MapLibre keeps retrying by itself, so the map can appear without a tap on the button.
        mapView.addOnDidFinishLoadingStyleListener { loadFailed = false }
        loadStyle()
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            // Also when only the map leaves the screen, which the lifecycle does not report.
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        AndroidView(factory = { mapView }, modifier = Modifier.fillMaxSize())
        if (loadFailed) {
            Surface(color = NearbyColors.PureWhite, shape = RoundedCornerShape(12.dp)) {
                Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Chưa tải được bản đồ. Hãy kiểm tra kết nối mạng.")
                    TextButton(onClick = ::loadStyle) { Text("Tải lại bản đồ") }
                }
            }
        }
    }
}
