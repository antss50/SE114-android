package vn.edu.uit.nearby.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import vn.edu.uit.nearby.core.common.TimeFormatter
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.domain.model.PhoneFormatter
import vn.edu.uit.nearby.domain.model.UserArea
import vn.edu.uit.nearby.domain.model.UserProfile

@Composable
internal fun ActiveAreaTopPill(
    area: UserArea?,
    onClick: () -> Unit
) {
    val isVerified = area?.status == "VERIFIED"
    val isExpiring = area?.status == "EXPIRING"
    val dotColor = when {
        isVerified -> NearbyColors.LeafGreen
        isExpiring -> NearbyColors.WarmAmber
        else -> NearbyColors.OutlineSlate
    }
    val areaTitle = area?.localityName?.takeIf { it.isNotBlank() }
        ?: area?.label?.takeIf { it.isNotBlank() }
        ?: "Chưa có khu vực"
    val statusSuffix = when (area?.status) {
        "VERIFIED" -> " • Đã xác minh"
        "EXPIRING" -> " • Sắp hết hạn"
        "EXPIRED" -> " • Hết hạn"
        else -> ""
    }

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = NearbyColors.SurfaceLow,
        border = BorderStroke(1.dp, NearbyColors.GhostGreenBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = "$areaTitle$statusSuffix",
                style = MaterialTheme.typography.labelMedium,
                color = NearbyColors.DeepPine,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = null,
                tint = NearbyColors.DeepPine,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
internal fun ProfileHeroCard(
    profile: UserProfile,
    activeArea: UserArea?,
    onEditClick: () -> Unit,
    onAvatarClick: () -> Unit
) {
    val statusInfo = accountStatusUi(profile.status)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = NearbyColors.PureWhite,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, NearbyColors.GhostGreenBorder)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Soft decorative circle matching the reference hero card
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 28.dp, y = (-28).dp)
                    .size(124.dp)
                    .clip(CircleShape)
                    .background(NearbyColors.SurfaceLow)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Avatar with camera badge
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clickable(onClick = onAvatarClick)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = NearbyColors.TonalGreenBg,
                            border = BorderStroke(2.dp, NearbyColors.PureWhite),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (!profile.avatarUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = profile.avatarUrl,
                                    contentDescription = "Ảnh đại diện của ${profile.displayName}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                )
                            } else {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Person,
                                        contentDescription = null,
                                        tint = NearbyColors.DeepPine,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = NearbyColors.LeafGreen,
                            border = BorderStroke(2.dp, NearbyColors.PureWhite),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(26.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.PhotoCamera,
                                    contentDescription = "Đổi ảnh đại diện",
                                    tint = NearbyColors.PureWhite,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = profile.displayName,
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = NearbyColors.CharcoalSlate,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (profile.phoneVerified) {
                                        Icon(
                                            imageVector = Icons.Outlined.Verified,
                                            contentDescription = "Đã xác minh",
                                            tint = NearbyColors.OlivePrimaryText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                if (!profile.phone.isNullOrBlank()) {
                                    Text(
                                        text = PhoneFormatter.formatForDisplay(profile.phone),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NearbyColors.MutedSlate
                                    )
                                }

                                if (!profile.email.isNullOrBlank()) {
                                    Text(
                                        text = profile.email,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NearbyColors.MutedSlate,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Surface(
                                onClick = onEditClick,
                                shape = CircleShape,
                                color = NearbyColors.SurfaceContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = null,
                                        tint = NearbyColors.CharcoalSlate,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Sửa",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = NearbyColors.CharcoalSlate
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(statusInfo.dotColor)
                            )
                            Text(
                                text = statusInfo.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = statusInfo.textColor
                            )
                        }
                    }
                }

                HorizontalDivider(color = NearbyColors.SurfaceContainer)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = NearbyColors.OlivePrimaryText,
                            modifier = Modifier.size(16.dp)
                        )
                        val areaText = activeArea?.let {
                            it.localityName?.takeIf(String::isNotBlank) ?: it.label
                        } ?: "Chưa có khu vực hoạt động"
                        Text(
                            text = areaText,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Medium
                            ),
                            color = NearbyColors.CharcoalSlate,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )

                        activeArea?.let { area ->
                            val badge = areaExpiryBadge(area)
                            if (badge != null) {
                                Surface(
                                    shape = CircleShape,
                                    color = badge.bgColor
                                ) {
                                    Text(
                                        text = badge.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = badge.textColor,
                                        modifier = Modifier.padding(
                                            horizontal = 8.dp,
                                            vertical = 3.dp
                                        )
                                    )
                                }
                            }
                        }
                    }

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
                        val memberText = buildString {
                            append("Tham gia từ ")
                            append(TimeFormatter.formatMonthYear(profile.createdAt))
                            if (profile.phoneVerified) {
                                append(" • Đã xác minh SĐT")
                            }
                        }
                        Text(
                            text = memberText,
                            style = MaterialTheme.typography.bodySmall,
                            color = NearbyColors.MutedSlate
                        )
                    }

                    if (!profile.displayNameChangeAllowedAt.isNullOrBlank()) {
                        Text(
                            text = "Có thể đổi tên hiển thị sau ${
                                TimeFormatter.formatDate(profile.displayNameChangeAllowedAt)
                            }",
                            style = MaterialTheme.typography.bodySmall,
                            color = NearbyColors.OutlineSlate
                        )
                    }
                }
            }
        }
    }
}

private data class StatusBadgeUi(
    val label: String,
    val dotColor: Color,
    val textColor: Color
)

private data class PillBadgeUi(
    val label: String,
    val bgColor: Color,
    val textColor: Color
)

private fun accountStatusUi(status: String): StatusBadgeUi = when (status) {
    "ACTIVE" -> StatusBadgeUi(
        label = "ĐANG HOẠT ĐỘNG",
        dotColor = NearbyColors.LeafGreen,
        textColor = NearbyColors.OlivePrimaryText
    )
    "SUSPENDED" -> StatusBadgeUi(
        label = "TẠM KHOÁ",
        dotColor = NearbyColors.WarmAmber,
        textColor = NearbyColors.AmberTextDark
    )
    "PENDING_DELETION" -> StatusBadgeUi(
        label = "CHỜ XOÁ TÀI KHOẢN",
        dotColor = NearbyColors.WarmAmber,
        textColor = NearbyColors.AmberTextDark
    )
    "BANNED" -> StatusBadgeUi(
        label = "ĐÃ BỊ KHOÁ",
        dotColor = NearbyColors.BrickRed,
        textColor = NearbyColors.BrickRed
    )
    else -> StatusBadgeUi(
        label = status,
        dotColor = NearbyColors.OutlineSlate,
        textColor = NearbyColors.MutedSlate
    )
}

private fun areaExpiryBadge(area: UserArea): PillBadgeUi? = when (area.status) {
    "VERIFIED" -> {
        val days = area.expiresAt?.let { TimeFormatter.daysUntil(it) }
        if (days != null && days >= 0) {
            PillBadgeUi(
                label = "Còn $days ngày",
                bgColor = NearbyColors.TonalGreenBg,
                textColor = NearbyColors.DeepPine
            )
        } else {
            null
        }
    }
    "EXPIRING" -> PillBadgeUi(
        label = "Sắp hết hạn",
        bgColor = NearbyColors.WarmAmberBg,
        textColor = NearbyColors.AmberTextDark
    )
    "EXPIRED" -> PillBadgeUi(
        label = "Hết hạn",
        bgColor = NearbyColors.ErrorContainer,
        textColor = NearbyColors.OnErrorContainer
    )
    else -> null
}
