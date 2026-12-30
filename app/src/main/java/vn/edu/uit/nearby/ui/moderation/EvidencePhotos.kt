package vn.edu.uit.nearby.ui.moderation

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.core.designsystem.NearbyOutlinedButton
import vn.edu.uit.nearby.domain.repository.ModerationRepository
import vn.edu.uit.nearby.ui.photo.ImageDraft
import vn.edu.uit.nearby.ui.photo.ImageDraftTile
import vn.edu.uit.nearby.ui.photo.readPickedImage
import java.util.UUID

/** The evidence photos of one form. Each is uploaded as soon as it is picked. */
class EvidencePhotos(
    private val moderation: ModerationRepository,
    private val scope: CoroutineScope,
    val max: Int
) {
    private val _drafts = MutableStateFlow<List<ImageDraft>>(emptyList())
    val drafts: StateFlow<List<ImageDraft>> = _drafts.asStateFlow()

    private val files = mutableMapOf<String, Pair<String, ByteArray>>()

    val readyIds: List<String> get() = _drafts.value.mapNotNull { it.imageId }

    /** A photo that is uploading or failed must be finished or removed first, so none is lost silently. */
    val allReady: Boolean get() = _drafts.value.all { it.imageId != null }

    /** [bytes] is null when the file could not be read. */
    fun add(previewUri: String, contentType: String?, bytes: ByteArray?) {
        if (_drafts.value.size >= max) return
        val draft = ImageDraft(
            localId = UUID.randomUUID().toString(),
            previewUri = previewUri,
            error = if (bytes == null) "Không đọc được ảnh này. Hãy bỏ ảnh và chọn ảnh khác." else null
        )
        _drafts.update { it + draft }
        if (bytes != null) {
            files[draft.localId] = contentType.orEmpty() to bytes
            upload(draft.localId)
        }
    }

    fun retry(localId: String) = upload(localId)

    fun remove(localId: String) {
        files.remove(localId)
        _drafts.update { list -> list.filterNot { it.localId == localId } }
    }

    fun clear() {
        files.clear()
        _drafts.value = emptyList()
    }

    private fun upload(localId: String) {
        val (contentType, bytes) = files[localId] ?: return
        change(localId) { it.copy(error = null) }
        scope.launch {
            when (val result = moderation.uploadPhoto(contentType, bytes)) {
                is AppResult.Success -> change(localId) { it.copy(imageId = result.data) }
                is AppResult.Error -> change(localId) { it.copy(error = formatModerationError(result.error)) }
            }
        }
    }

    private fun change(localId: String, edit: (ImageDraft) -> ImageDraft) =
        _drafts.update { list -> list.map { if (it.localId == localId) edit(it) else it } }
}

@Composable
internal fun EvidencePhotoPicker(
    drafts: List<ImageDraft>,
    max: Int,
    onAdd: (previewUri: String, contentType: String?, bytes: ByteArray?) -> Unit,
    onRetry: (String) -> Unit,
    onRemove: (String) -> Unit,
    required: Boolean = false
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(max)
    ) { uris ->
        scope.launch {
            uris.forEach { uri ->
                val image = readPickedImage(context, uri)
                onAdd(uri.toString(), image.contentType, image.bytes)
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val label = if (required) "Ảnh chứng từ (bắt buộc, 1–$max ảnh)" else "Ảnh bằng chứng (không bắt buộc, tối đa $max ảnh)"
        Text(label, style = MaterialTheme.typography.labelLarge)
        if (drafts.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(drafts, key = { it.localId }) { draft ->
                    ImageDraftTile(
                        image = draft,
                        onRetry = { onRetry(draft.localId) },
                        onRemove = { onRemove(draft.localId) }
                    )
                }
            }
            drafts.firstNotNullOfOrNull { it.error }?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = NearbyColors.BrickRed)
            }
        }
        NearbyOutlinedButton(
            text = "Thêm ảnh",
            enabled = drafts.size < max,
            onClick = {
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
        )
    }
}
