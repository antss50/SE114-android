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
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.HorizontalDivider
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
    onPayoutAccountClick: () -> Unit,
    onLogoutClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "TÀI KHOẢN & TIỆN ÍCH",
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
            Column(modifier = Modifier.fillMaxWidth()) {
                AccountMenuRow(
                    icon = Icons.Outlined.Settings,
                    iconBg = NearbyColors.SurfaceLow,
                    iconTint = NearbyColors.DeepPine,
                    title = "Cài đặt & Quyền riêng tư",
                    subtitle = "Mật khẩu, email, đồng ý vị trí, danh sách chặn",
                    onClick = onSettingsClick
                )
                HorizontalDivider(
                    color = NearbyColors.SurfaceContainer,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                AccountMenuRow(
                    icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                    iconBg = NearbyColors.SurfaceLow,
                    iconTint = NearbyColors.DeepPine,
                    title = "Lịch sử giao dịch & đánh giá",
                    subtitle = "Xem các giao dịch và nhận xét của bạn",
                    onClick = onTransactionHistoryClick
                )
                HorizontalDivider(
                    color = NearbyColors.SurfaceContainer,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                AccountMenuRow(
                    icon = Icons.Outlined.Payments,
                    iconBg = NearbyColors.SurfaceLow,
                    iconTint = NearbyColors.DeepPine,
                    title = "Lịch sử thanh toán",
                    subtitle = "Chuyển khoản bạn đã trả và đã nhận",
                    onClick = onPaymentsClick
                )
                HorizontalDivider(
                    color = NearbyColors.SurfaceContainer,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                AccountMenuRow(
                    icon = Icons.Outlined.AccountBalance,
                    iconBg = NearbyColors.SurfaceLow,
                    iconTint = NearbyColors.DeepPine,
                    title = "Tài khoản nhận tiền",
                    subtitle = "Tài khoản ngân hàng để người mua trả bằng VietQR",
                    onClick = onPayoutAccountClick
                )
                HorizontalDivider(
                    color = NearbyColors.SurfaceContainer,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                AccountMenuRow(
                    icon = Icons.Outlined.FavoriteBorder,
                    iconBg = NearbyColors.WarmAmberBg,
                    iconTint = NearbyColors.WarmAmber,
                    title = "Tin đã lưu",
                    subtitle = "Danh sách món đồ bạn đã đánh dấu",
                    onClick = onSavedItemsClick
                )
                HorizontalDivider(
                    color = NearbyColors.SurfaceContainer,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                AccountMenuRow(
                    icon = Icons.Outlined.StarBorder,
                    iconBg = NearbyColors.SurfaceLow,
                    iconTint = NearbyColors.DeepPine,
                    title = "Đánh giá về tôi",
                    subtitle = "Xem và khiếu nại đánh giá chưa đúng",
                    onClick = onReviewsAboutMeClick
                )
                HorizontalDivider(
                    color = NearbyColors.SurfaceContainer,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                AccountMenuRow(
                    icon = Icons.Outlined.Flag,
                    iconBg = NearbyColors.SurfaceLow,
                    iconTint = NearbyColors.DeepPine,
                    title = "Báo cáo của tôi",
                    subtitle = "Trạng thái các báo cáo bạn đã gửi",
                    onClick = onReportsClick
                )
                HorizontalDivider(
                    color = NearbyColors.SurfaceContainer,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                AccountMenuRow(
                    icon = Icons.Outlined.Balance,
                    iconBg = NearbyColors.SurfaceLow,
                    iconTint = NearbyColors.DeepPine,
                    title = "Khiếu nại của tôi",
                    subtitle = "Giao dịch, đánh giá và lịch hẹn có tranh chấp",
                    onClick = onDisputesClick
                )
                HorizontalDivider(
                    color = NearbyColors.SurfaceContainer,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                AccountMenuRow(
                    icon = Icons.Outlined.Gavel,
                    iconBg = NearbyColors.SurfaceLow,
                    iconTint = NearbyColors.DeepPine,
                    title = "Cảnh cáo và xử phạt",
                    subtitle = "Xem quyết định và gửi kháng nghị",
                    onClick = onSanctionsClick
                )
                HorizontalDivider(
                    color = NearbyColors.SurfaceContainer,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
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
}

@Composable
private fun AccountMenuRow(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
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
