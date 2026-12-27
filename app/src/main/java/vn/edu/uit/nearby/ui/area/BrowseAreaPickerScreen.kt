package vn.edu.uit.nearby.ui.area

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import vn.edu.uit.nearby.BuildConfig
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.core.designsystem.NearbyPrimaryButton
import vn.edu.uit.nearby.ui.listing.components.MapLibreMapContainer

private const val PICKER_ZOOM = 14.0
private val PIN_SIZE = 44.dp

private val LOCATION_PERMISSIONS = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION
)

@Composable
fun BrowseAreaPickerRoute(
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BrowseAreaPickerViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        if (granted.values.any { it }) viewModel.moveToCurrentLocation() else viewModel.locationPermissionDenied()
    }

    LaunchedEffect(viewModel) { viewModel.saved.collect { onDone() } }

    BrowseAreaPickerScreen(
        state = state,
        onBack = onDone,
        onMapCentreChanged = viewModel::onMapCentreChanged,
        onMoveToCurrentLocation = {
            val granted = LOCATION_PERMISSIONS.any {
                ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
            }
            if (granted) viewModel.moveToCurrentLocation() else permissionLauncher.launch(LOCATION_PERMISSIONS)
        },
        onConfirm = viewModel::confirm,
        onUseDeviceLocation = viewModel::useDeviceLocation,
        onMessageShown = viewModel::consumeMessage,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowseAreaPickerScreen(
    state: BrowseAreaPickerUiState,
    onBack: () -> Unit,
    onMapCentreChanged: (latitude: Double, longitude: Double) -> Unit,
    onMoveToCurrentLocation: () -> Unit,
    onConfirm: () -> Unit,
    onUseDeviceLocation: () -> Unit,
    onMessageShown: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            onMessageShown()
        }
    }
    Scaffold(
        modifier = modifier,
        containerColor = NearbyColors.CanvasMint,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = NearbyColors.CanvasMint),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                title = { Text("Chọn khu vực xem tin") }
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Kéo bản đồ để đặt ghim vào nơi bạn muốn xem tin. Lựa chọn chỉ lưu trên máy này.",
                    style = MaterialTheme.typography.bodySmall,
                    color = NearbyColors.MutedSlate
                )
                NearbyPrimaryButton(
                    text = "Xem tin quanh đây",
                    onClick = onConfirm,
                    loading = state.isSaving,
                    enabled = state.selected != null && !state.isSaving
                )
                if (state.hasSavedChoice) {
                    TextButton(onClick = onUseDeviceLocation, enabled = !state.isSaving) {
                        Text("Bỏ lựa chọn, dùng vị trí của máy")
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.Center
        ) {
            if (state.cameraTarget == null) {
                CircularProgressIndicator(color = NearbyColors.LeafGreen)
                return@Box
            }
            CentrePinMap(
                latitude = state.cameraTarget.latitude,
                longitude = state.cameraTarget.longitude,
                cameraMoves = state.cameraMoves,
                onCentreChanged = onMapCentreChanged
            )
            SmallFloatingActionButton(
                onClick = onMoveToCurrentLocation,
                containerColor = NearbyColors.PureWhite,
                contentColor = NearbyColors.DeepPine,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .size(48.dp)
            ) {
                if (state.isLocating) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.MyLocation, contentDescription = "Tới vị trí hiện tại của tôi")
                }
            }
        }
    }
}

/** The pin stays still and the map moves under it; the pin tip marks the middle of the map. */
@Composable
private fun CentrePinMap(
    latitude: Double,
    longitude: Double,
    cameraMoves: Int,
    onCentreChanged: (Double, Double) -> Unit
) {
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    LaunchedEffect(map, cameraMoves) {
        map?.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(latitude, longitude), PICKER_ZOOM))
    }
    LaunchedEffect(map) {
        val ready = map ?: return@LaunchedEffect
        ready.addOnCameraIdleListener {
            ready.cameraPosition.target?.let { onCentreChanged(it.latitude, it.longitude) }
        }
    }
    Box(contentAlignment = Alignment.Center) {
        MapLibreMapContainer(styleUrl = BuildConfig.MAP_STYLE_URL, onMapReady = { map = it })
        Icon(
            imageVector = Icons.Default.LocationOn,
            contentDescription = "Ghim khu vực đang chọn",
            tint = NearbyColors.BrickRed,
            modifier = Modifier
                .size(PIN_SIZE)
                .offset(y = -PIN_SIZE / 2)
        )
    }
}
