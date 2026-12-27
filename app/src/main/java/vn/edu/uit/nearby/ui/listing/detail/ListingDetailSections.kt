package vn.edu.uit.nearby.ui.listing.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.domain.model.ListingDetail
import vn.edu.uit.nearby.ui.listing.components.ListingPill
import vn.edu.uit.nearby.ui.listing.components.formatDistanceMeters
import vn.edu.uit.nearby.ui.listing.components.formatListingCondition
import vn.edu.uit.nearby.ui.listing.components.formatListingPostedAt
import vn.edu.uit.nearby.ui.listing.components.formatListingPrice

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProductHeaderCard(
    listing: ListingDetail,
    categoryName: String?
) {
    DetailSectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatListingPrice(listing.priceVnd, listing.free),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = NearbyColors.DeepPine
            )
            formatListingPostedAt(listing.postedAt)?.let { posted ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = NearbyColors.MutedSlate,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = posted,
                        style = MaterialTheme.typography.labelSmall,
                        color = NearbyColors.MutedSlate
                    )
                }
            }
        }
        Text(
            text = listing.title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = NearbyColors.CharcoalSlate
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!categoryName.isNullOrBlank()) {
                ListingPill(
                    label = categoryName,
                    background = NearbyColors.SurfaceLow,
                    contentColor = NearbyColors.DeepPine
                )
            }
            ListingPill(
                label = "Tình trạng: ${formatListingCondition(listing.condition)}",
                background = NearbyColors.SurfaceLow,
                contentColor = NearbyColors.DeepPine
            )
            if (listing.views > 0) {
                ListingPill(
                    label = "${listing.views} lượt xem · ${listing.favorites} lượt lưu",
                    background = NearbyColors.WarmAmberBg,
                    contentColor = NearbyColors.AmberTextDark
                )
            }
        }
    }
}

@Composable
internal fun ProductInfoGridCard(
    listing: ListingDetail,
    categoryName: String?
) {
    val statusLabel = when (listing.status) {
        "ACTIVE" -> "Đang bán"
        "RESERVED" -> "Đã giữ"
        "SOLD" -> "Đã bán"
        else -> "Tạm ẩn"
    }
    val specs = listOf(
        "Danh mục" to (categoryName ?: "Chưa phân loại"),
        "Tình trạng" to formatListingCondition(listing.condition),
        "Hình thức giá" to when {
            listing.free -> "Cho tặng miễn phí"
            listing.acceptOffers -> "Có nhận trả giá"
            else -> "Giá cố định"
        },
        "Trạng thái" to statusLabel,
        "Khu vực" to (listing.localityName?.takeIf { it.isNotBlank() } ?: "Quanh bạn"),
        "Khoảng cách" to (formatDistanceMeters(listing.distanceMeters) ?: "Trong khu vực")
    )

    DetailSectionCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Tune,
                contentDescription = null,
                tint = NearbyColors.DeepPine,
                modifier = Modifier.size(19.dp)
            )
            Text(
                text = "Thông tin sản phẩm",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = NearbyColors.CharcoalSlate
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            specs.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { (label, value) ->
                        ProductSpecTile(
                            label = label,
                            value = value,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductSpecTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(NearbyColors.SurfaceLow)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = NearbyColors.MutedSlate
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = NearbyColors.CharcoalSlate,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DescriptionSectionCard(listing: ListingDetail) {
    DetailSectionCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Description,
                contentDescription = null,
                tint = NearbyColors.DeepPine,
                modifier = Modifier.size(19.dp)
            )
            Text(
                text = "Mô tả từ người bán",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = NearbyColors.CharcoalSlate
            )
        }
        Text(
            text = listing.description?.takeIf { it.isNotBlank() }
                ?: "Người bán chưa thêm mô tả chi tiết cho sản phẩm này.",
            color = NearbyColors.MutedSlate,
            style = MaterialTheme.typography.bodyMedium
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (listing.acceptOffers && !listing.free) {
                ListingPill(
                    label = "✓ Có thể đề nghị giá",
                    background = NearbyColors.SurfaceLow,
                    contentColor = NearbyColors.DeepPine
                )
            }
            if (listing.free) {
                ListingPill(
                    label = "✓ Cho tặng miễn phí",
                    background = NearbyColors.SurfaceLow,
                    contentColor = NearbyColors.DeepPine
                )
            }
        }
    }
}

@Composable
internal fun SafeTransactionProtocolCard() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(NearbyColors.SurfaceContainer)
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(NearbyColors.DeepPine, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Shield,
                contentDescription = null,
                tint = NearbyColors.PureWhite,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
internal fun DetailSectionCard(content: @Composable () -> Unit) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = NearbyColors.PureWhite),
        border = BorderStroke(1.dp, NearbyColors.SubtleBorder.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            content()
        }
    }
}
