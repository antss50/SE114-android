package vn.edu.uit.nearby.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.ui.listing.manage.MyListingsTab

/** Headline and supporting line of the "Tin đăng của tôi" card. */
internal fun myListingsText(summary: MyListingsSummary?, loadFailed: Boolean): Pair<String, String> = when {
    summary == null && loadFailed -> "Chưa tải được tin đăng" to "Bấm tải lại ở góc trên để thử lại."
    summary == null -> "Đang tải tin đăng…" to "Tin bạn đang bán, đã bán và đã ẩn."
    summary.total == 0 ->
        "Chưa có tin đăng nào" to "Đăng bán hoặc chia sẻ đồ cũ với hàng xóm quanh khu vực của bạn."
    else -> {
        val count = { tab: MyListingsTab -> summary.countsByTab[tab] ?: 0 }
        val others = MyListingsTab.entries
            .filter { it != MyListingsTab.SELLING && count(it) > 0 }
            .joinToString(" • ") { "${count(it)} ${it.labelVi.lowercase()}" }
        "${count(MyListingsTab.SELLING)} tin đang bán" to others.ifEmpty { "Bấm \"Xem tất cả\" để quản lý tin." }
    }
}

@Composable
internal fun MyListingsSection(
    summary: MyListingsSummary?,
    loadFailed: Boolean,
    onViewAllClick: () -> Unit
) {
    val (headline, supporting) = myListingsText(summary, loadFailed)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Storefront,
                    contentDescription = null,
                    tint = NearbyColors.OlivePrimaryText,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Tin đăng của tôi",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = NearbyColors.CharcoalSlate
                )
                if (summary != null) {
                    Surface(
                        shape = CircleShape,
                        color = NearbyColors.SurfaceContainer
                    ) {
                        Text(
                            text = summary.total.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = NearbyColors.MutedSlate,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onViewAllClick)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Xem tất cả",
                    style = MaterialTheme.typography.labelMedium,
                    color = NearbyColors.OlivePrimaryText
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = null,
                    tint = NearbyColors.OlivePrimaryText,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = NearbyColors.PureWhite,
            shadowElevation = 1.dp,
            border = BorderStroke(1.dp, NearbyColors.GhostGreenBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NearbyColors.SurfaceLow,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Storefront,
                            contentDescription = null,
                            tint = NearbyColors.OlivePrimaryText,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = headline,
                        style = MaterialTheme.typography.labelLarge,
                        color = NearbyColors.CharcoalSlate
                    )
                    Text(
                        text = supporting,
                        style = MaterialTheme.typography.bodySmall,
                        color = NearbyColors.MutedSlate
                    )
                }
            }
        }
    }
}
