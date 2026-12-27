package vn.edu.uit.nearby.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EditLocationAlt
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import vn.edu.uit.nearby.core.common.TimeFormatter
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.domain.model.UserArea

private const val MAX_OPERATING_AREAS = 2

@Composable
internal fun OperatingZonesSection(
    areas: List<UserArea>,
    onAreaClick: (UserArea) -> Unit,
    onManageAreasClick: () -> Unit
) {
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
                    imageVector = Icons.Outlined.Explore,
                    contentDescription = null,
                    tint = NearbyColors.OlivePrimaryText,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Khu vực hoạt động",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = NearbyColors.CharcoalSlate
                )
            }
            Text(
                text = "${areas.size}/$MAX_OPERATING_AREAS khu vực",
                style = MaterialTheme.typography.labelMedium,
                color = NearbyColors.MutedSlate
            )
        }

        if (areas.isEmpty()) {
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
                        shape = CircleShape,
                        color = NearbyColors.SurfaceLow,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = NearbyColors.OlivePrimaryText,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Chưa có khu vực nào",
                            style = MaterialTheme.typography.labelLarge,
                            color = NearbyColors.CharcoalSlate
                        )
                        Text(
                            text = "Xác minh vị trí để mua bán và trao đổi với hàng xóm gần bạn.",
                            style = MaterialTheme.typography.bodySmall,
                            color = NearbyColors.MutedSlate
                        )
                    }
                }
            }
        } else {
            areas.forEachIndexed { index, area ->
                OperatingZoneCard(
                    area = area,
                    isFirst = index == 0,
                    onClick = { onAreaClick(area) }
                )
            }
        }

        Button(
            onClick = onManageAreasClick,
            shape = CircleShape,
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = 0.dp,
                pressedElevation = 0.dp
            ),
            colors = ButtonDefaults.buttonColors(
                containerColor = NearbyColors.TonalGreenBg,
                contentColor = NearbyColors.DeepPine
            ),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.EditLocationAlt,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (areas.isEmpty()) "Xác minh khu vực ngay" else "Quản lý khu vực hoạt động",
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun OperatingZoneCard(
    area: UserArea,
    isFirst: Boolean,
    onClick: () -> Unit
) {
    val title = area.localityName?.takeIf { it.isNotBlank() } ?: area.label
    val tagText = when {
        area.active -> "Chính"
        !area.localityName.isNullOrBlank() && area.label.isNotBlank() -> area.label
        else -> null
    }
    val statusSubtitle = when (area.status) {
        "VERIFIED" -> {
            val days = area.expiresAt?.let { TimeFormatter.daysUntil(it) }
            when {
                days != null && days > 0 -> "Đang hoạt động • Còn $days ngày"
                area.expiresAt != null -> "Đang hoạt động • Đến ${TimeFormatter.formatDate(area.expiresAt)}"
                else -> "Đang hoạt động"
            }
        }
        "EXPIRING" -> {
            val dateText = area.expiresAt?.let(TimeFormatter::formatDate)
            if (dateText != null) "Sắp hết hạn ($dateText) • Cần gia hạn" else "Sắp hết hạn • Cần gia hạn"
        }
        "EXPIRED" -> "Đã hết hạn • Cần xác minh lại"
        else -> "Đang cập nhật"
    }

    val (iconBg, iconTint, trailingIcon, trailingTint) = when (area.status) {
        "VERIFIED" -> AreaVisualStyle(
            iconBg = if (area.active) NearbyColors.TonalGreenBg else NearbyColors.SurfaceContainer,
            iconTint = if (area.active) NearbyColors.DeepPine else NearbyColors.MutedSlate,
            trailingIcon = Icons.Outlined.CheckCircle,
            trailingTint = NearbyColors.OlivePrimaryText
        )
        "EXPIRING" -> AreaVisualStyle(
            iconBg = NearbyColors.WarmAmberBg,
            iconTint = NearbyColors.AmberTextDark,
            trailingIcon = Icons.Outlined.WarningAmber,
            trailingTint = NearbyColors.WarmAmber
        )
        else -> AreaVisualStyle(
            iconBg = NearbyColors.ErrorContainer,
            iconTint = NearbyColors.OnErrorContainer,
            trailingIcon = Icons.Outlined.ErrorOutline,
            trailingTint = NearbyColors.BrickRed
        )
    }

    val leadingIcon = when {
        area.label.contains("nhà", ignoreCase = true) || isFirst -> Icons.Outlined.Home
        else -> Icons.Outlined.Apartment
    }

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = NearbyColors.PureWhite,
        shadowElevation = 1.dp,
        border = BorderStroke(1.dp, NearbyColors.GhostGreenBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = iconBg,
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        color = NearbyColors.CharcoalSlate,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!tagText.isNullOrBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = NearbyColors.SurfaceContainer
                        ) {
                            Text(
                                text = tagText,
                                style = MaterialTheme.typography.labelSmall,
                                color = NearbyColors.MutedSlate,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = statusSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = NearbyColors.MutedSlate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                tint = trailingTint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

private data class AreaVisualStyle(
    val iconBg: Color,
    val iconTint: Color,
    val trailingIcon: ImageVector,
    val trailingTint: Color
)
