package vn.edu.uit.nearby.ui.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.LocationOff
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.core.designsystem.NearbySecondaryButton

/**
 * Reusable F15 Trading Gate dialog showing unmet trading requirements (FR-ID-20)
 * and routing users to the exact screen that resolves each blocker.
 */
@Composable
fun TradingGateDialog(
    failures: List<String>,
    onDismiss: () -> Unit,
    onActionClick: (failureCode: String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (failures.isEmpty()) return

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        containerColor = NearbyColors.PureWhite,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = "Hoàn tất điều kiện giao dịch",
                style = MaterialTheme.typography.titleLarge,
                color = NearbyColors.CharcoalSlate
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Để đăng tin, nhắn tin hoặc đề nghị mua, bạn cần hoàn tất các bước sau:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NearbyColors.MutedSlate
                )
                failures.forEach { code ->
                    val item = describeGateFailure(code)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = NearbyColors.SurfaceLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    tint = NearbyColors.DeepPine,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = NearbyColors.CharcoalSlate
                                )
                            }
                            Text(
                                text = item.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = NearbyColors.MutedSlate
                            )
                            NearbySecondaryButton(
                                text = item.ctaLabel,
                                onClick = { onActionClick(code) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Đóng",
                    style = MaterialTheme.typography.labelLarge,
                    color = NearbyColors.DeepPine
                )
            }
        }
    )
}

private data class GateFailureUi(
    val icon: ImageVector,
    val title: String,
    val description: String,
    val ctaLabel: String
)

private fun describeGateFailure(code: String): GateFailureUi = when (code) {
    "ACCOUNT_RESTRICTED" -> GateFailureUi(
        icon = Icons.Outlined.Gavel,
        title = "Tài khoản đang bị hạn chế",
        description = "Tài khoản chưa ở trạng thái hoạt động bình thường.",
        ctaLabel = "Xem chi tiết xử phạt"
    )
    "PHONE_NOT_VERIFIED" -> GateFailureUi(
        icon = Icons.Outlined.PhoneAndroid,
        title = "Chưa xác minh số điện thoại",
        description = "Cần xác minh số điện thoại để tham gia giao dịch.",
        ctaLabel = "Kiểm tra tài khoản"
    )
    "NO_VALID_AREA" -> GateFailureUi(
        icon = Icons.Outlined.LocationOff,
        title = "Chưa có khu vực hoạt động",
        description = "Xác minh vị trí khu phố để kết nối với hàng xóm xung quanh.",
        ctaLabel = "Xác minh khu vực"
    )
    "AREA_EXPIRED" -> GateFailureUi(
        icon = Icons.Outlined.WarningAmber,
        title = "Khu vực hoạt động đã hết hạn",
        description = "Hãy gia hạn khu vực bằng GPS để tiếp tục giao dịch.",
        ctaLabel = "Gia hạn khu vực"
    )
    "CONSENT_MISSING" -> GateFailureUi(
        icon = Icons.Outlined.MyLocation,
        title = "Chưa đồng ý sử dụng vị trí",
        description = "Cần đồng ý điều khoản vị trí chính xác để xác minh khu vực.",
        ctaLabel = "Xem và đồng ý"
    )
    else -> GateFailureUi(
        icon = Icons.Outlined.WarningAmber,
        title = "Chưa đủ điều kiện giao dịch",
        description = "Vui lòng kiểm tra lại thông tin tài khoản của bạn.",
        ctaLabel = "Mở cài đặt"
    )
}

