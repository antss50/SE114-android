package vn.edu.uit.nearby.ui.listing.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import vn.edu.uit.nearby.core.common.TimeFormatter
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.domain.model.ListingDetail
import vn.edu.uit.nearby.domain.model.PublicSeller
import vn.edu.uit.nearby.ui.listing.components.ListingImage
import vn.edu.uit.nearby.ui.listing.components.ListingPill
import vn.edu.uit.nearby.ui.listing.components.formatSellerTier

@Composable
internal fun SellerProfileCard(
    listing: ListingDetail,
    seller: PublicSeller?,
    onViewReputation: () -> Unit
) {
    val displayName = seller?.displayName?.takeIf { it.isNotBlank() } ?: "Thành viên Nearby"
    val effectiveTier = seller?.reputation?.tier ?: listing.seller.tier
    val effectiveScore = seller?.reputation?.score ?: listing.seller.score
    val reviewCount = seller?.reputation?.reviewCount ?: 0
    val completedCount = seller?.reputation?.completedCount ?: 0
    val joinedLabel = seller?.joinedAt?.let { TimeFormatter.formatMonthYear(it) }

    DetailSectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(modifier = Modifier.size(48.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(NearbyColors.LeafGreen.copy(alpha = 0.28f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (!seller?.avatarUrl.isNullOrBlank()) {
                        ListingImage(
                            url = seller.avatarUrl,
                            contentDescription = displayName,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = displayName.trim().take(1).uppercase(),
                            color = NearbyColors.DeepPine,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(13.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(NearbyColors.PureWhite)
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(NearbyColors.LeafGreen)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = NearbyColors.CharcoalSlate,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    ListingPill(
                        label = formatSellerTier(effectiveTier),
                        background = NearbyColors.AmberBadgeBg,
                        contentColor = NearbyColors.AmberTextDark
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (seller?.phoneVerified == true) {
                            Icons.Outlined.Verified
                        } else {
                            Icons.Outlined.CheckCircle
                        },
                        contentDescription = null,
                        tint = NearbyColors.OlivePrimaryText,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (seller?.phoneVerified == true) {
                            "Đã xác minh số điện thoại"
                        } else {
                            "Thành viên cộng đồng Nearby"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = NearbyColors.MutedSlate,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            effectiveScore?.let { score ->
                Column(horizontalAlignment = Alignment.End) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "${score.toInt()}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = NearbyColors.DeepPine
                        )
                        Text(
                            text = "/100",
                            style = MaterialTheme.typography.labelSmall,
                            color = NearbyColors.MutedSlate,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                    Text(
                        text = "Điểm tin cậy",
                        style = MaterialTheme.typography.labelSmall,
                        color = NearbyColors.MutedSlate
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(NearbyColors.SurfaceLow)
                .padding(vertical = 12.dp, horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SellerStatItem(
                value = "$reviewCount",
                label = "Đánh giá",
                modifier = Modifier.weight(1f)
            )
            SellerStatItem(
                value = "$completedCount",
                label = "Giao dịch",
                modifier = Modifier.weight(1f)
            )
            SellerStatItem(
                value = if (seller?.phoneVerified == true) "Đã xác minh" else "Cơ bản",
                label = "Số điện thoại",
                valueColor = NearbyColors.DeepPine,
                modifier = Modifier.weight(1f)
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (!joinedLabel.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarToday,
                        contentDescription = null,
                        tint = NearbyColors.MutedSlate,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Tham gia Nearby từ tháng $joinedLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = NearbyColors.MutedSlate
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = NearbyColors.MutedSlate,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Hoạt động tại ${listing.localityName ?: "khu vực quanh bạn"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = NearbyColors.MutedSlate
                )
            }
        }

        Surface(
            onClick = onViewReputation,
            shape = CircleShape,
            color = NearbyColors.SurfaceContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Xem uy tín công khai & giao dịch trước đây",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = NearbyColors.DeepPine
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = NearbyColors.DeepPine,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun SellerStatItem(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    valueColor: Color = NearbyColors.CharcoalSlate
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = NearbyColors.MutedSlate,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
