package vn.edu.uit.nearby.ui.listing.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.core.common.TimeFormatter
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import java.text.NumberFormat
import java.util.Locale

private val vietnameseLocale: Locale = Locale.forLanguageTag("vi-VN")

fun formatListingPrice(priceVnd: Long, free: Boolean): String =
    if (free || priceVnd <= 0L) {
        "Miễn phí"
    } else {
        "${NumberFormat.getIntegerInstance(vietnameseLocale).format(priceVnd)} ₫"
    }

fun formatDistanceMeters(distanceMeters: Long?): String? = distanceMeters?.let { meters ->
    if (meters < 1000L) {
        "$meters m"
    } else {
        String.format(vietnameseLocale, "%.1f km", meters / 1000.0)
    }
}

fun formatListingPostedAt(timestamp: String): String? =
    TimeFormatter.formatRelativeTime(timestamp)

fun formatListingCondition(condition: String): String = when (condition) {
    "NEW" -> "Mới"
    "LIKE_NEW" -> "Như mới"
    "USED" -> "Đã qua sử dụng"
    "WORN" -> "Có dấu hiệu sử dụng"
    else -> "Chưa rõ tình trạng"
}

fun formatSellerTier(tier: String): String = when (tier) {
    "HIGHLY_TRUSTED" -> "Rất uy tín"
    "TRUSTED" -> "Uy tín"
    "STANDARD" -> "Thành viên"
    "CAUTION" -> "Cần lưu ý"
    else -> "Thành viên mới"
}

fun formatListingError(error: DomainError): String = when (error) {
    DomainError.Network -> "Không kết nối được Nearby. Kiểm tra mạng và thử lại."
    is DomainError.NotFound -> "Tin này không còn hiển thị."
    is DomainError.RateLimited -> "Bạn thao tác hơi nhanh. Hãy thử lại sau."
    else -> "Nearby chưa tải được dữ liệu. Hãy thử lại."
}

@Composable
fun ListingImage(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    if (url.isNullOrBlank()) {
        ListingPhotoPlaceholder(modifier)
    } else {
        SubcomposeAsyncImage(
            model = url,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = ContentScale.Crop,
            loading = { ListingPhotoPlaceholder(Modifier.fillMaxSize()) },
            error = { ListingPhotoPlaceholder(Modifier.fillMaxSize()) }
        )
    }
}

@Composable
private fun ListingPhotoPlaceholder(modifier: Modifier) {
    Box(
        modifier = modifier.background(NearbyColors.SurfaceContainer),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.Storefront,
            contentDescription = null,
            tint = NearbyColors.MutedSlate,
            modifier = Modifier.size(30.dp)
        )
    }
}

@Composable
fun ListingPill(
    label: String,
    modifier: Modifier = Modifier,
    background: Color = NearbyColors.SurfaceContainer,
    contentColor: Color = NearbyColors.DeepPine
) {
    Text(
        text = label,
        modifier = modifier
            .clip(CircleShape)
            .background(background)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        color = contentColor,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold
    )
}

@Composable
fun ListingStatusPill(
    status: String,
    modifier: Modifier = Modifier
) {
    val label = when (status) {
        "ACTIVE" -> "Đang bán"
        "RESERVED" -> "Đã giữ"
        "SOLD" -> "Đã bán"
        else -> "Tạm ẩn"
    }
    val (background, contentColor) = when (status) {
        "RESERVED" -> NearbyColors.AmberBadgeBg to NearbyColors.AmberTextDark
        "SOLD" -> NearbyColors.SurfaceHighest to NearbyColors.MutedSlate
        else -> NearbyColors.LeafGreen.copy(alpha = 0.25f) to NearbyColors.DeepPine
    }
    ListingPill(
        label = label,
        modifier = modifier,
        background = background,
        contentColor = contentColor
    )
}

@Composable
fun ListingLoadingPanel(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.padding(24.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(28.dp),
            strokeWidth = 3.dp,
            color = NearbyColors.DeepPine
        )
    }
}

@Composable
fun ListingMessagePanel(
    message: String,
    actionLabel: String? = null,
    onAction: () -> Unit = {}
) {
    Column(
        modifier = Modifier.padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = message,
            color = NearbyColors.MutedSlate,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null) {
            TextButton(onClick = onAction) {
                Text(
                    text = actionLabel,
                    color = NearbyColors.OlivePrimaryText,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

