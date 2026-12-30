package vn.edu.uit.nearby.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import vn.edu.uit.nearby.core.designsystem.NearbyColors

/** The account screens in three groups; personal details live in [PersonalInfoSection]. */
@Composable
internal fun AccountSection(
    isLoggingOut: Boolean,
    onSettingsClick: () -> Unit,
    onTransactionHistoryClick: () -> Unit,
    onSavedItemsClick: () -> Unit,
    onReviewsAboutMeClick: () -> Unit,
    onReportsClick: () -> Unit,
    onDisputesClick: () -> Unit,
    onSanctionsClick: () -> Unit,
    onPaymentsClick: () -> Unit,
    onLogoutClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        MenuGroup(title = "MUA BÁN") {
            AccountMenuRow(
                icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                title = "Lịch sử giao dịch & đánh giá",
                subtitle = "Xem các giao dịch và nhận xét của bạn",
                onClick = onTransactionHistoryClick
            )
            MenuDivider()
            AccountMenuRow(
                icon = Icons.Outlined.Payments,
                title = "Lịch sử thanh toán",
                subtitle = "Chuyển khoản bạn đã trả và đã nhận",
                onClick = onPaymentsClick
            )
            MenuDivider()
            AccountMenuRow(
                icon = Icons.Outlined.FavoriteBorder,
                iconBg = NearbyColors.WarmAmberBg,
                iconTint = NearbyColors.WarmAmber,
                title = "Tin đã lưu",
                subtitle = "Danh sách món đồ bạn đã đánh dấu",
                onClick = onSavedItemsClick
            )
            MenuDivider()
            AccountMenuRow(
                icon = Icons.Outlined.StarBorder,
                title = "Đánh giá về tôi",
                subtitle = "Xem và khiếu nại đánh giá chưa đúng",
                onClick = onReviewsAboutMeClick
            )
        }

        MenuGroup(title = "BÁO CÁO & KHIẾU NẠI") {
            AccountMenuRow(
                icon = Icons.Outlined.Flag,
                title = "Báo cáo của tôi",
                subtitle = "Trạng thái các báo cáo bạn đã gửi",
                onClick = onReportsClick
            )
            MenuDivider()
            AccountMenuRow(
                icon = Icons.Outlined.Balance,
                title = "Khiếu nại của tôi",
                subtitle = "Giao dịch, đánh giá và lịch hẹn có tranh chấp",
                onClick = onDisputesClick
            )
            MenuDivider()
            AccountMenuRow(
                icon = Icons.Outlined.Gavel,
                title = "Cảnh cáo và xử phạt",
                subtitle = "Xem quyết định và gửi kháng nghị",
                onClick = onSanctionsClick
            )
        }

        MenuGroup(title = "CÀI ĐẶT") {
            AccountMenuRow(
                icon = Icons.Outlined.Settings,
                title = "Cài đặt & Quyền riêng tư",
                subtitle = "Mật khẩu, thông báo, đồng ý vị trí, danh sách chặn",
                onClick = onSettingsClick
            )
            MenuDivider()
            AccountMenuRow(
                icon = Icons.AutoMirrored.Outlined.Logout,
                iconBg = NearbyColors.ErrorContainer,
                iconTint = NearbyColors.BrickRed,
                title = if (isLoggingOut) "Đang đăng xuất…" else "Đăng xuất",
                subtitle = "Thoát tài khoản trên thiết bị này",
                titleColor = NearbyColors.BrickRed,
                trailingIcon = Icons.AutoMirrored.Outlined.Logout,
                trailingTint = NearbyColors.BrickRed,
                enabled = !isLoggingOut,
                onClick = onLogoutClick
            )
        }
    }
}

@Composable
internal fun MenuGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = NearbyColors.MutedSlate,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = NearbyColors.PureWhite,
            shadowElevation = 2.dp,
            border = BorderStroke(1.dp, NearbyColors.GhostGreenBorder)
        ) {
            Column(modifier = Modifier.fillMaxWidth(), content = content)
        }
    }
}

@Composable
private fun AccountMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    iconBg: Color = NearbyColors.SurfaceLow,
    iconTint: Color = NearbyColors.DeepPine,
    titleColor: Color = NearbyColors.CharcoalSlate,
    trailingIcon: ImageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
    trailingTint: Color = NearbyColors.OutlineSlate,
    enabled: Boolean = true
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = iconBg,
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = titleColor
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = NearbyColors.MutedSlate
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
