package vn.edu.uit.nearby.ui.listing.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.domain.model.ListingDetail
import vn.edu.uit.nearby.ui.listing.components.formatDistanceMeters

@Composable
internal fun ListingAreaSection(listing: ListingDetail) {
    val locality = listing.localityName?.takeIf { it.isNotBlank() } ?: "Khu vực gần bạn"
    val distance = formatDistanceMeters(listing.distanceMeters)
    val meetingSpot = listing.meetingSpot?.takeIf { it.isNotBlank() }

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
                AreaMapPreview(
                    label = if (meetingSpot != null) {
                        "$meetingSpot • Khu vực gần bạn"
                    } else {
                        "$locality • Bán kính ~300 m"
                    }
                )
            }
        }
    }
}

@Composable
private fun AreaMapPreview(label: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(104.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFE7F3E8)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Stylized neighborhood map blocks
            drawRoundRect(
                color = Color(0xFFD6EAD8),
                topLeft = Offset(size.width * 0.06f, size.height * 0.12f),
                size = Size(size.width * 0.24f, size.height * 0.34f),
                cornerRadius = CornerRadius(12f, 12f)
            )
            drawRoundRect(
                color = Color(0xFFCDE5D0),
                topLeft = Offset(size.width * 0.68f, size.height * 0.50f),
                size = Size(size.width * 0.26f, size.height * 0.38f),
                cornerRadius = CornerRadius(12f, 12f)
            )
            drawRoundRect(
                color = Color(0xFFDDF0DF),
                topLeft = Offset(size.width * 0.72f, size.height * 0.08f),
                size = Size(size.width * 0.20f, size.height * 0.28f),
                cornerRadius = CornerRadius(10f, 10f)
            )
            // Stylized roads
            drawLine(
                color = Color.White,
                start = Offset(0f, size.height * 0.56f),
                end = Offset(size.width, size.height * 0.42f),
                strokeWidth = 10f
            )
            drawLine(
                color = Color.White,
                start = Offset(size.width * 0.36f, 0f),
                end = Offset(size.width * 0.46f, size.height),
                strokeWidth = 10f
            )
            drawLine(
                color = Color.White.copy(alpha = 0.85f),
                start = Offset(size.width * 0.64f, 0f),
                end = Offset(size.width * 0.60f, size.height),
                strokeWidth = 6f
            )
            // Blurred ~300 m privacy zone circle
            val center = Offset(size.width * 0.5f, size.height * 0.5f)
            drawCircle(
                color = NearbyColors.LeafGreen.copy(alpha = 0.18f),
                radius = size.minDimension * 0.40f,
                center = center
            )
            drawCircle(
                color = NearbyColors.DeepPine.copy(alpha = 0.45f),
                radius = size.minDimension * 0.40f,
                center = center,
                style = Stroke(width = 2.5f)
            )
        }

        Surface(
            shape = CircleShape,
            color = NearbyColors.PureWhite.copy(alpha = 0.96f),
            shadowElevation = 2.dp,
            border = BorderStroke(1.dp, NearbyColors.SubtleBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Storefront,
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
    }
}
