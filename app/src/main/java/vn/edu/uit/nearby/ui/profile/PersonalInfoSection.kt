package vn.edu.uit.nearby.ui.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.PhoneAndroid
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.domain.model.PayoutAccount
import vn.edu.uit.nearby.domain.model.PhoneFormatter
import vn.edu.uit.nearby.domain.model.UserProfile

/** What the profile knows about the bank account that receives money. */
sealed interface PayoutInfo {
    data object Loading : PayoutInfo
    data object Failed : PayoutInfo
    data object Missing : PayoutInfo
    data class Saved(val account: PayoutAccount) : PayoutInfo

    companion object {
        /** A failed reload keeps the account that is already on screen. */
        fun from(result: AppResult<PayoutAccount?>, previous: PayoutInfo): PayoutInfo = when (result) {
            is AppResult.Success -> result.data?.let(::Saved) ?: Missing
            is AppResult.Error -> if (previous is Saved || previous is Missing) previous else Failed
        }
    }
}

/** The value of one personal detail and, when there is something to say, its status. */
internal data class InfoText(val value: String, val status: String? = null, val needsAction: Boolean = false)

internal fun phoneInfo(profile: UserProfile): InfoText = when {
    profile.phone.isNullOrBlank() -> InfoText("Chưa có số điện thoại")
    profile.phoneVerified -> InfoText(PhoneFormatter.formatForDisplay(profile.phone), "Đã xác minh")
    else -> InfoText(PhoneFormatter.formatForDisplay(profile.phone), "Chưa xác minh", needsAction = true)
}

internal fun emailInfo(profile: UserProfile): InfoText = when {
    profile.email.isNullOrBlank() -> InfoText("Thêm email để khôi phục tài khoản", "Chưa có", needsAction = true)
    profile.emailVerified -> InfoText(profile.email, "Đã xác minh")
    else -> InfoText(profile.email, "Chờ xác minh", needsAction = true)
}

internal fun payoutInfo(info: PayoutInfo): InfoText = when (info) {
    PayoutInfo.Loading -> InfoText("Đang tải…")
    PayoutInfo.Failed -> InfoText("Chưa tải được, chạm để thử lại")
    PayoutInfo.Missing -> InfoText("Thêm để nhận chuyển khoản VietQR", "Chưa có", needsAction = true)
    is PayoutInfo.Saved -> InfoText("${info.account.bankName} ${info.account.maskedAccountNumber}")
}

/** Phone, email and bank account at a glance; every row leads to where it is managed. */
@Composable
internal fun PersonalInfoSection(
    profile: UserProfile,
    payout: PayoutInfo,
    onOpenPersonalInfo: () -> Unit,
    onOpenPayoutAccount: () -> Unit
) {
    MenuGroup(title = "THÔNG TIN CÁ NHÂN") {
        InfoRow(Icons.Outlined.PhoneAndroid, "Số điện thoại", phoneInfo(profile), onOpenPersonalInfo)
        MenuDivider()
        InfoRow(Icons.Outlined.Email, "Email", emailInfo(profile), onOpenPersonalInfo)
        MenuDivider()
        InfoRow(Icons.Outlined.AccountBalance, "Tài khoản nhận tiền", payoutInfo(payout), onOpenPayoutAccount)
    }
}

@Composable
internal fun MenuDivider() {
    HorizontalDivider(color = NearbyColors.SurfaceContainer, modifier = Modifier.padding(horizontal = 16.dp))
}

/** A label with its current value. Without [onClick] the row is read-only and shows no arrow. */
@Composable
internal fun InfoRow(
    icon: ImageVector,
    label: String,
    info: InfoText,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = NearbyColors.OutlineSlate,
            modifier = Modifier.size(20.dp)
        )
    }
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(shape = CircleShape, color = NearbyColors.SurfaceLow, modifier = Modifier.size(40.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = NearbyColors.DeepPine, modifier = Modifier.size(20.dp))
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = NearbyColors.MutedSlate)
            Text(
                text = info.value,
                style = MaterialTheme.typography.labelLarge,
                color = NearbyColors.CharcoalSlate,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        info.status?.let { StatusChip(it, info.needsAction) }
        if (onClick != null) trailing()
    }
}

@Composable
private fun StatusChip(text: String, needsAction: Boolean) {
    val background: Color = if (needsAction) NearbyColors.WarmAmberBg else NearbyColors.TonalGreenBg
    Surface(shape = CircleShape, color = background) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (needsAction) NearbyColors.AmberTextDark else NearbyColors.DeepPine,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
