package vn.edu.uit.nearby.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import vn.edu.uit.nearby.ui.listing.components.formatSellerTier
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.domain.model.UserProfile
import java.util.Locale

@Composable
internal fun TrustScoreCard(
    profile: UserProfile,
    onInfoClick: () -> Unit
) {
    val reputation = profile.reputation
    val ranked = reputation != null && reputation.tier != "NEW"
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = NearbyColors.PureWhite,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, NearbyColors.GhostGreenBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "ĐIỂM UY TÍN KHU PHỐ",
                            style = MaterialTheme.typography.labelSmall,
                            color = NearbyColors.AmberTextDark
                        )
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "Thông tin điểm uy tín",
                            tint = NearbyColors.MutedSlate,
                            modifier = Modifier
                                .size(15.dp)
                                .clickable(onClick = onInfoClick)
                        )
                    }

                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = reputation?.let { "%.1f".format(Locale.US, it.score) } ?: "—",
                            style = MaterialTheme.typography.headlineLarge,
                            color = NearbyColors.OlivePrimaryText
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "/ 100",
                            style = MaterialTheme.typography.titleMedium,
                            color = NearbyColors.MutedSlate,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NearbyColors.WarmAmberBg,
                    border = BorderStroke(1.dp, NearbyColors.AmberBadgeBg)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.EmojiEvents,
                            contentDescription = null,
                            tint = NearbyColors.WarmAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = formatSellerTier(reputation?.tier ?: "NEW"),
                                style = MaterialTheme.typography.labelMedium,
                                color = NearbyColors.AmberTitleDark
                            )
                            Text(
                                text = if (ranked) "Đã xếp hạng" else "Cần 3 đánh giá để xếp hạng",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Normal
                                ),
                                color = NearbyColors.AmberTextDark
                            )
                        }
                    }
                }
            }

            // Tier progress bar
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(NearbyColors.SurfaceContainer)
                ) {
                    if (ranked) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((reputation.score / 100.0).toFloat().coerceIn(0f, 1f))
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(NearbyColors.LeafGreen)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Cần lưu ý",
                        style = MaterialTheme.typography.labelSmall,
                        color = NearbyColors.MutedSlate
                    )
                    Text(
                        text = "Uy tín",
                        style = MaterialTheme.typography.labelSmall,
                        color = NearbyColors.OlivePrimaryText
                    )
                    Text(
                        text = "Rất uy tín",
                        style = MaterialTheme.typography.labelSmall,
                        color = NearbyColors.MutedSlate
                    )
                }
            }

            // 2x2 metrics grid
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TrustMetricTile(
                        icon = Icons.Outlined.SwapHoriz,
                        iconTint = NearbyColors.OlivePrimaryText,
                        label = "Giao dịch",
                        value = reputation?.takeIf { it.completedCount > 0 }?.completedCount?.toString() ?: "—",
                        caption = if ((reputation?.completedCount ?: 0) > 0) "Đã hoàn tất" else "Chưa có giao dịch",
                        modifier = Modifier.weight(1f)
                    )
                    TrustMetricTile(
                        icon = Icons.Outlined.StarOutline,
                        iconTint = NearbyColors.WarmAmber,
                        label = "Đánh giá",
                        value = reputation?.takeIf { it.reviewCount > 0 }?.reviewCount?.toString() ?: "—",
                        caption = if ((reputation?.reviewCount ?: 0) > 0) "Đánh giá đã công bố" else "Chưa có đánh giá",
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TrustMetricTile(
                        icon = Icons.Outlined.PhoneAndroid,
                        iconTint = NearbyColors.DeepPine,
                        label = "Số điện thoại",
                        value = if (profile.phoneVerified) "Đã xác minh" else "Chưa xác minh",
                        caption = if (profile.phoneVerified) "Tài khoản chính chủ" else "Cần xác minh SĐT",
                        modifier = Modifier.weight(1f)
                    )
                    val emailValue = when {
                        profile.email.isNullOrBlank() -> "Chưa liên kết"
                        profile.emailVerified -> "Đã xác minh"
                        else -> "Chờ xác minh"
                    }
                    val emailCaption = when {
                        profile.email.isNullOrBlank() -> "Thêm để bảo vệ tài khoản"
                        profile.emailVerified -> "Hỗ trợ khôi phục nhanh"
                        else -> "Kiểm tra hộp thư đến"
                    }
                    TrustMetricTile(
                        icon = Icons.Outlined.Email,
                        iconTint = if (profile.emailVerified) {
                            NearbyColors.DeepPine
                        } else {
                            NearbyColors.WarmAmber
                        },
                        label = "Email",
                        value = emailValue,
                        caption = emailCaption,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // User-friendly note replacing technical algorithm box
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = NearbyColors.SurfaceLow
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = NearbyColors.OlivePrimaryText,
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .size(16.dp)
                    )
                    Text(
                        text = "Điểm uy tín được cập nhật tự động sau mỗi giao dịch hoàn tất và đánh giá từ hàng xóm quanh bạn.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NearbyColors.MutedSlate
                    )
                }
            }
        }
    }
}

@Composable
private fun TrustMetricTile(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    value: String,
    caption: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = NearbyColors.SurfaceLow
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = NearbyColors.MutedSlate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = NearbyColors.CharcoalSlate,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.bodySmall,
                color = NearbyColors.MutedSlate,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
