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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.core.designsystem.NearbyPrimaryButton
import vn.edu.uit.nearby.core.designsystem.NearbyTextField
import vn.edu.uit.nearby.domain.model.ChatLimits
import vn.edu.uit.nearby.domain.model.DEFAULT_BROWSE_COORDINATES
import vn.edu.uit.nearby.ui.listing.components.CentrePinMap

/** A13: a point on the map and its name, sent into the conversation. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MeetingPlacePicker(
    snackbar: SnackbarHostState,
    onBack: () -> Unit,
    onSend: (latitude: Double, longitude: Double, placeName: String) -> Unit
) {
    var latitude by rememberSaveable { mutableDoubleStateOf(DEFAULT_BROWSE_COORDINATES.latitude) }
    var longitude by rememberSaveable { mutableDoubleStateOf(DEFAULT_BROWSE_COORDINATES.longitude) }
    var name by rememberSaveable { mutableStateOf("") }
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
                cameraMoves = 0,
                onCentreChanged = { lat, lon ->
                    latitude = lat
                    longitude = lon
                }
            )
        }
    }
}
