package vn.edu.uit.nearby.ui.chat.detail

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import vn.edu.uit.nearby.core.designsystem.BannerTone
import vn.edu.uit.nearby.core.designsystem.NearbyBanner
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.core.designsystem.NearbyPrimaryButton
import vn.edu.uit.nearby.core.designsystem.NearbyTextField
import vn.edu.uit.nearby.domain.model.ChatLimits
import vn.edu.uit.nearby.domain.model.DEFAULT_BROWSE_COORDINATES
import vn.edu.uit.nearby.ui.listing.components.CentrePinMap
import vn.edu.uit.nearby.ui.map.MyLocationButton
import vn.edu.uit.nearby.ui.map.MyLocationViewModel
import vn.edu.uit.nearby.ui.map.hasLocationPermission
import vn.edu.uit.nearby.ui.map.rememberLocateAction

/** A13: a point on the map and its name, sent into the conversation. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MeetingPlacePicker(
    snackbar: SnackbarHostState,
    onBack: () -> Unit,
    onSend: (latitude: Double, longitude: Double, placeName: String) -> Unit,
    myLocationViewModel: MyLocationViewModel = hiltViewModel()
) {
    var latitude by rememberSaveable { mutableDoubleStateOf(DEFAULT_BROWSE_COORDINATES.latitude) }
    var longitude by rememberSaveable { mutableDoubleStateOf(DEFAULT_BROWSE_COORDINATES.longitude) }
    var name by rememberSaveable { mutableStateOf("") }
    val myLocation by myLocationViewModel.uiState.collectAsStateWithLifecycle()
    val locate = rememberLocateAction(myLocationViewModel)
    val context = LocalContext.current
    var cameraMoves by rememberSaveable { mutableIntStateOf(0) }
    // Starts near the user when that needs no question; otherwise the button asks.
    var started by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!started && context.hasLocationPermission()) locate()
        started = true
    }
    // The fix that was there before this screen opened is old, so only a new one moves the map.
    var seenFixes by rememberSaveable { mutableIntStateOf(myLocation.fixes) }
    LaunchedEffect(myLocation.fixes) {
        val current = myLocation.location ?: return@LaunchedEffect
        if (myLocation.fixes == seenFixes) return@LaunchedEffect
        seenFixes = myLocation.fixes
        latitude = current.latitude
        longitude = current.longitude
        cameraMoves++
    }
    BackHandler(onBack = onBack)
    Scaffold(
        containerColor = NearbyColors.CanvasMint,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = NearbyColors.CanvasMint),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Quay lại trò chuyện")
                    }
                },
                title = { Text("Chọn điểm hẹn") }
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                myLocation.message?.let { NearbyBanner(message = it, tone = BannerTone.WARNING) }
                NearbyTextField(
                    value = name,
                    onValueChange = { name = it.take(ChatLimits.MAX_PLACE_NAME) },
                    label = "Tên điểm hẹn",
                    placeholder = "Ví dụ: Cổng chính UIT",
                    supportingText = "Chỉ hai bạn thấy điểm hẹn này."
                )
                NearbyPrimaryButton(
                    text = "Gửi điểm hẹn",
                    enabled = name.isNotBlank(),
                    onClick = { onSend(latitude, longitude, name) }
                )
            }
        }
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            CentrePinMap(
                latitude = latitude,
                longitude = longitude,
                cameraMoves = cameraMoves,
                onCentreChanged = { lat, lon ->
                    latitude = lat
                    longitude = lon
                }
            )
            MyLocationButton(
                isLocating = myLocation.isLocating,
                onClick = locate,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            )
        }
    }
}
