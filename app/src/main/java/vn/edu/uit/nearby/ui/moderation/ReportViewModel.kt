package vn.edu.uit.nearby.ui.moderation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.domain.model.ModerationLimits
import vn.edu.uit.nearby.domain.model.MyReport
import vn.edu.uit.nearby.domain.model.ReportInput
import vn.edu.uit.nearby.domain.model.ReportReason
import vn.edu.uit.nearby.domain.model.ReportTarget
import vn.edu.uit.nearby.domain.repository.ModerationRepository
import vn.edu.uit.nearby.ui.photo.ImageDraft
import javax.inject.Inject

data class ReportUiState(
    val target: ReportTarget = ReportTarget.LISTING,
    val loading: Boolean = true,
    val reasons: List<ReportReason> = emptyList(),
    val selected: ReportReason? = null,
    val description: String = "",
    val photos: List<ImageDraft> = emptyList(),
    val sending: Boolean = false,
    val sent: Boolean = false,
    val error: String? = null
) {
    val canSend: Boolean get() = selected != null && !sending && photos.all { it.imageId != null }
}

/** A34: report a listing, a user, a chat message or a review. */
@HiltViewModel
class ReportViewModel @Inject constructor(private val moderation: ModerationRepository) : ViewModel() {

    val photos = EvidencePhotos(moderation, viewModelScope, ModerationLimits.REPORT_PHOTOS)

    private val _uiState = MutableStateFlow(ReportUiState())
    val uiState: StateFlow<ReportUiState> = _uiState.asStateFlow()

    private var targetId: String? = null

    init {
        viewModelScope.launch { photos.drafts.collect { drafts -> _uiState.update { it.copy(photos = drafts) } } }
    }

    fun start(target: ReportTarget, id: String) {
        if (targetId == id) return
        targetId = id
        _uiState.update { it.copy(target = target) }
        loadReasons()
    }

    fun loadReasons() {
        _uiState.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            val result = moderation.reportReasons(_uiState.value.target)
            _uiState.update {
                when (result) {
                    is AppResult.Success -> it.copy(loading = false, reasons = result.data)
                    is AppResult.Error -> it.copy(loading = false, error = formatModerationError(result.error))
                }
            }
        }
    }

    fun select(reason: ReportReason) = _uiState.update { it.copy(selected = reason) }

    fun describe(text: String) = _uiState.update { it.copy(description = text) }

    fun send() {
        val state = _uiState.value
        val id = targetId ?: return
        val reason = state.selected ?: return
        if (!state.canSend) return
        _uiState.update { it.copy(sending = true, error = null) }
        viewModelScope.launch {
            val input = ReportInput(
                target = state.target,
                targetId = id,
                reasonId = reason.id,
                description = state.description.trim().ifEmpty { null },
                photoIds = photos.readyIds
            )
            val result = moderation.report(input)
            _uiState.update {
                when (result) {
                    is AppResult.Success -> it.copy(sending = false, sent = true)
                    is AppResult.Error -> it.copy(sending = false, error = formatModerationError(result.error))
                }
            }
        }
    }
}

/** The caller's own reports, status only (FM1 step 4). */
@HiltViewModel
class MyReportsViewModel @Inject constructor(moderation: ModerationRepository) : ViewModel() {
    val pager = Pager<MyReport>(viewModelScope, moderation::myReports)
}
