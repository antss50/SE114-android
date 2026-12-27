package vn.edu.uit.nearby.ui.photo

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import vn.edu.uit.nearby.core.designsystem.NearbyColors

/** An image picked but not sent yet. It can be sent once [imageId] is known. */
data class ImageDraft(
    val localId: String,
    val previewUri: String,
    val imageId: String? = null,
    val error: String? = null
) {
    val uploading: Boolean get() = imageId == null && error == null
}

@Composable
internal fun ImageDraftTile(image: ImageDraft, onRetry: () -> Unit, onRemove: () -> Unit) {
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
