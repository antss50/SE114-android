package vn.edu.uit.nearby.ui.chat.detail

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil3.compose.AsyncImage
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.domain.model.ChatImage
import vn.edu.uit.nearby.domain.model.ChatMessage
import vn.edu.uit.nearby.domain.model.ConversationListing
import vn.edu.uit.nearby.domain.model.MessageContent
import vn.edu.uit.nearby.domain.model.OutgoingContent
import vn.edu.uit.nearby.domain.model.OutgoingMessage
import vn.edu.uit.nearby.ui.chat.formatMessageTime
import vn.edu.uit.nearby.ui.listing.components.formatListingPrice

private val BUBBLE_MAX_WIDTH = 300.dp
private const val LONG_PRESS_LABEL = "Mở menu tin nhắn"

@Composable
internal fun ChatListingCard(listing: ConversationListing, status: String?, onClick: () -> Unit) {
    Surface(color = NearbyColors.PureWhite, onClick = onClick) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = listing.coverThumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(NearbyColors.SurfaceHigh)
            )
            Column(Modifier.weight(1f)) {
                Text(listing.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = formatListingPrice(listing.priceVnd, listing.priceVnd == 0L),
                    style = MaterialTheme.typography.bodyMedium,
                    color = NearbyColors.DeepPine
                )
            }
            listingStatusLabel(status)?.let {
                Text(it, style = MaterialTheme.typography.labelMedium, color = NearbyColors.AmberTextDark)
            }
        }
    }
}

private fun listingStatusLabel(status: String?): String? = when (status) {
    null, "ACTIVE" -> null
    "RESERVED" -> "Đã giữ chỗ"
    "SOLD" -> "Đã bán"
    else -> "Không còn hiển thị"
}

@Composable
internal fun DayLabel(day: String) {
    Text(
        text = day,
        style = MaterialTheme.typography.labelSmall,
        color = NearbyColors.MutedSlate,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    )
}

@Composable
internal fun MessageBubble(
    message: ChatMessage,
    mine: Boolean,
    seen: Boolean,
    onImageFailed: (url: String) -> Unit,
    onReport: () -> Unit,
    onOpenTransaction: (String) -> Unit
) {
    val content = message.content
    if (content is MessageContent.System) {
        SystemNote(content, onOpenTransaction)
        return
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (mine) Alignment.End else Alignment.Start
    ) {
        var menuOpen by remember { mutableStateOf(false) }
        val onLongPress: (() -> Unit)? = if (mine) null else ({ menuOpen = true })
        Box {
            BubbleSurface(mine, onLongPress) {
                when (content) {
                    is MessageContent.Text -> Text(content.body)
                    is MessageContent.Images -> ImageGroup(content.images, onImageFailed, onLongPress)
                    is MessageContent.Location ->
                        PlaceContent(content.placeName, content.latitude, content.longitude, onLongPress)
                    is MessageContent.System -> Unit
                }
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text("Báo cáo tin nhắn") },
                    onClick = {
                        menuOpen = false
                        onReport()
                    }
                )
            }
        }
        Text(
            text = formatMessageTime(message.createdAt) + if (seen) " • Đã xem" else "",
            style = MaterialTheme.typography.labelSmall,
            color = NearbyColors.MutedSlate
        )
    }
}

@Composable
internal fun PendingBubble(message: OutgoingMessage, onRetry: () -> Unit, onDiscard: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
        BubbleSurface(mine = true) {
            when (val content = message.content) {
                is OutgoingContent.Text -> Text(content.body)
                is OutgoingContent.Images -> Text("${content.imageIds.size} ảnh")
                is OutgoingContent.Location -> Text(content.placeName)
            }
        }
        if (message.failed) {
            Text(
                text = message.failure ?: "Chưa gửi được.",
                style = MaterialTheme.typography.labelSmall,
                color = NearbyColors.BrickRed
            )
            Row {
                TextButton(onClick = onDiscard) { Text("Xóa", color = NearbyColors.MutedSlate) }
                TextButton(onClick = onRetry) { Text("Thử lại") }
            }
        } else {
            Text("Đang gửi…", style = MaterialTheme.typography.labelSmall, color = NearbyColors.MutedSlate)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BubbleSurface(mine: Boolean, onLongPress: (() -> Unit)? = null, content: @Composable () -> Unit) {
    Surface(
        color = if (mine) NearbyColors.DeepPine else NearbyColors.PureWhite,
        contentColor = if (mine) Color.White else NearbyColors.CharcoalSlate,
        shape = RoundedCornerShape(
            topStart = 18.dp,
            topEnd = 18.dp,
            bottomStart = if (mine) 18.dp else 4.dp,
            bottomEnd = if (mine) 4.dp else 18.dp
        ),
        modifier = Modifier.widthIn(max = BUBBLE_MAX_WIDTH)
    ) {
        val pressable = if (onLongPress == null) {
            Modifier
        } else {
            Modifier.combinedClickable(onLongClickLabel = LONG_PRESS_LABEL, onLongClick = onLongPress, onClick = {})
        }
        Column(pressable.padding(horizontal = 14.dp, vertical = 10.dp)) { content() }
    }
}

@Composable
private fun SystemNote(content: MessageContent.System, onOpenTransaction: (String) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(NearbyColors.SurfaceHigh)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = content.body,
            style = MaterialTheme.typography.bodySmall,
            color = NearbyColors.MutedSlate,
            textAlign = TextAlign.Center
        )
        content.transactionId?.let { id ->
            TextButton(onClick = { onOpenTransaction(id) }) { Text("Xem giao dịch") }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun ImageGroup(images: List<ChatImage>, onFailed: (url: String) -> Unit, onLongPress: (() -> Unit)?) {
    var opened by remember { mutableStateOf<Int?>(null) }
    val size = if (images.size == 1) 220.dp else 120.dp
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        images.forEachIndexed { index, image ->
            AsyncImage(
                model = image.thumbnailUrl,
                contentDescription = "Ảnh ${index + 1} trên ${images.size}, bấm để phóng to",
                contentScale = ContentScale.Crop,
                onError = { onFailed(image.thumbnailUrl) },
                modifier = Modifier
                    .size(size)
                    .clip(RoundedCornerShape(10.dp))
                    .combinedClickable(
                        onLongClickLabel = LONG_PRESS_LABEL.takeIf { onLongPress != null },
                        onLongClick = onLongPress,
                        onClick = { opened = index }
                    )
            )
        }
    }
    opened?.let(images::getOrNull)?.let { image ->
        Dialog(onDismissRequest = { opened = null }) {
            AsyncImage(
                model = image.url,
                contentDescription = "Ảnh phóng to, bấm để đóng",
                contentScale = ContentScale.Fit,
                onError = { onFailed(image.url) },
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { opened = null }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlaceContent(name: String, latitude: Double, longitude: Double, onLongPress: (() -> Unit)?) {
    val context = LocalContext.current
    Row(
        modifier = Modifier.combinedClickable(
            onLongClickLabel = LONG_PRESS_LABEL.takeIf { onLongPress != null },
            onLongClick = onLongPress,
            onClick = { openMap(context, name, latitude, longitude) }
        ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(Icons.Default.LocationOn, contentDescription = null)
        Column {
            Text(name, fontWeight = FontWeight.SemiBold)
            Text("Điểm hẹn • Mở bản đồ", style = MaterialTheme.typography.bodySmall)
        }
    }
}

private fun openMap(context: Context, name: String, latitude: Double, longitude: Double) {
    val uri = Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude(${Uri.encode(name)})")
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "Máy chưa có ứng dụng bản đồ.", Toast.LENGTH_SHORT).show()
    }
}
