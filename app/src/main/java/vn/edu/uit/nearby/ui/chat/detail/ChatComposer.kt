package vn.edu.uit.nearby.ui.chat.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AddLocationAlt
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.domain.model.ChatLimits

private const val COUNTER_FROM = 900

@Composable
internal fun ChatComposer(
    state: ChatUiState,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
    onPickImages: () -> Unit,
    onRetryImage: (String) -> Unit,
    onRemoveImage: (String) -> Unit,
    onPickPlace: () -> Unit
) {
    Surface(color = NearbyColors.PureWhite, shadowElevation = 4.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (state.images.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.images, key = { it.localId }) { image ->
                        ImageDraftTile(
                            image = image,
                            onRetry = { onRetryImage(image.localId) },
                            onRemove = { onRemoveImage(image.localId) }
                        )
                    }
                }
                state.images.firstNotNullOfOrNull { it.error }?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = NearbyColors.BrickRed)
                }
            }
            Row(verticalAlignment = Alignment.Bottom) {
                IconButton(onClick = onPickImages, enabled = state.images.size < ChatLimits.MAX_IMAGES) {
                    Icon(Icons.Outlined.Image, contentDescription = "Gửi ảnh", tint = NearbyColors.DeepPine)
                }
                IconButton(onClick = onPickPlace) {
                    Icon(Icons.Outlined.AddLocationAlt, contentDescription = "Gửi điểm hẹn", tint = NearbyColors.DeepPine)
                }
                OutlinedTextField(
                    value = state.draft,
                    onValueChange = onDraftChange,
                    placeholder = { Text("Nhắn tin…") },
                    maxLines = 5,
                    shape = RoundedCornerShape(24.dp),
                    isError = state.draft.length > ChatLimits.MAX_TEXT,
                    supportingText = if (state.draft.length >= COUNTER_FROM) {
                        { Text("${state.draft.length}/${ChatLimits.MAX_TEXT}") }
                    } else {
                        null
                    },
                    modifier = Modifier.weight(1f)
                )
                FilledIconButton(
                    onClick = onSend,
                    enabled = state.canSend,
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = NearbyColors.DeepPine),
                    modifier = Modifier
                        .padding(start = 4.dp)
                        .size(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Gửi")
                }
            }
        }
    }
}

@Composable
private fun ImageDraftTile(image: ImageDraft, onRetry: () -> Unit, onRemove: () -> Unit) {
    Box(
        modifier = Modifier
            .size(88.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(NearbyColors.SurfaceHigh),
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = image.previewUri,
            contentDescription = "Ảnh sắp gửi",
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(88.dp)
        )
        if (image.uploading) CircularProgressIndicator(Modifier.size(28.dp), color = NearbyColors.PureWhite)
        if (image.error != null) {
            IconButton(
                onClick = onRetry,
                colors = IconButtonDefaults.iconButtonColors(containerColor = NearbyColors.PureWhite)
            ) {
                Icon(Icons.Outlined.Refresh, contentDescription = "Tải ảnh lại", tint = NearbyColors.BrickRed)
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(48.dp)
                .clickable(onClick = onRemove),
            contentAlignment = Alignment.TopEnd
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Bỏ ảnh",
                tint = NearbyColors.PureWhite,
                modifier = Modifier
                    .padding(4.dp)
                    .size(20.dp)
                    .background(NearbyColors.CharcoalSlate, CircleShape)
            )
        }
    }
}

@Composable
internal fun ClosedNotice(notice: String?) {
    Surface(color = NearbyColors.SurfaceHigh) {
        Text(
            text = notice ?: "Cuộc trò chuyện này không nhận tin nhắn nữa.",
            color = NearbyColors.MutedSlate,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(16.dp)
        )
    }
}
