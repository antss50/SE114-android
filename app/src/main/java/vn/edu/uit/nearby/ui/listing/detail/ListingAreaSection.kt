package vn.edu.uit.nearby.ui.listing.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.domain.model.ListingDetail
import vn.edu.uit.nearby.ui.listing.components.formatDistanceMeters
import vn.edu.uit.nearby.ui.map.LISTING_BLUR_METERS
import vn.edu.uit.nearby.ui.map.PlaceMap
import vn.edu.uit.nearby.ui.map.PlaceMapDialog
import vn.edu.uit.nearby.ui.map.PlaceMapPreview

@Composable
internal fun ListingAreaSection(listing: ListingDetail) {
    val locality = listing.localityName?.takeIf { it.isNotBlank() } ?: "Khu vực gần bạn"
    val distance = formatDistanceMeters(listing.distanceMeters)
    val meetingSpot = listing.meetingSpot?.takeIf { it.isNotBlank() }
    // The owner sees the same blurred area as everyone else.
    val place = listing.publicPoint ?: listing.pin
    var showMap by rememberSaveable { mutableStateOf(false) }
    if (showMap && place != null) {
        PlaceMapDialog(
            title = "Vị trí tin đăng",
            placeName = meetingSpot ?: locality,
            place = place,
            areaRadiusMeters = LISTING_BLUR_METERS,
            onDismiss = { showMap = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(NearbyColors.SurfaceContainer)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(NearbyColors.LeafGreen, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = NearbyColors.PureWhite,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Trong khu vực của bạn",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = NearbyColors.CharcoalSlate
                )
                Text(
                    text = if (distance != null) {
                        "$locality • Cách khoảng $distance"
                    } else {
                        locality
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = NearbyColors.MutedSlate
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = NearbyColors.PureWhite,
            border = BorderStroke(1.dp, NearbyColors.SubtleBorder.copy(alpha = 0.7f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = meetingSpot ?: locality,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = NearbyColors.CharcoalSlate
                )
                Text(
                    text = if (meetingSpot != null) {
                        "Điểm hẹn do người bán gợi ý. Vị trí hiển thị trên bản đồ được làm mờ trong bán kính ~300 m để bảo vệ quyền riêng tư."
                    } else {
                        "Vị trí hiển thị được làm mờ trong bán kính ~300 m để bảo vệ quyền riêng tư. Hãy chọn điểm gặp mặt công khai khi giao dịch."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = NearbyColors.MutedSlate
                )
                if (place == null) {
                    Text(
                        text = "Tin này chưa có vị trí trên bản đồ.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NearbyColors.MutedSlate
                    )
                } else {
                    PlaceMapPreview(onOpen = { showMap = true }) {
                        PlaceMap(place = place, areaRadiusMeters = LISTING_BLUR_METERS, interactive = false)
                    }
                }
            }
        }
    }
}
