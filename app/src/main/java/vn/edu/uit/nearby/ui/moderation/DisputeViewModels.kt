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
import vn.edu.uit.nearby.domain.model.Dispute
import vn.edu.uit.nearby.domain.model.DisputeInput
import vn.edu.uit.nearby.domain.model.DisputeType
import vn.edu.uit.nearby.domain.model.ModerationLimits
import vn.edu.uit.nearby.domain.repository.ModerationRepository
import vn.edu.uit.nearby.domain.usecase.auth.ObserveCachedProfileUseCase
import vn.edu.uit.nearby.ui.photo.ImageDraft
import javax.inject.Inject

internal data class DisputeFormUiState(
    val type: DisputeType = DisputeType.TRANSACTION,
    val selected: DisputeReason? = null,
    val description: String = "",
    val photos: List<ImageDraft> = emptyList(),
    val sending: Boolean = false,
    val openedId: String? = null,
    val error: String? = null
) {
    val canSend: Boolean
        get() = selected != null && description.isNotBlank() && !sending && photos.all { it.imageId != null }
}

/** A35: open a dispute about a trade, a review about me, or a no-show reported against me. */
@HiltViewModel
class DisputeFormViewModel @Inject constructor(private val moderation: ModerationRepository) : ViewModel() {

    val photos = EvidencePhotos(moderation, viewModelScope, ModerationLimits.DISPUTE_PHOTOS)

    private val _uiState = MutableStateFlow(DisputeFormUiState())
    internal val uiState: StateFlow<DisputeFormUiState> = _uiState.asStateFlow()

    private var targetId: String? = null

    init {
        viewModelScope.launch { photos.drafts.collect { drafts -> _uiState.update { it.copy(photos = drafts) } } }
    }

    fun start(type: DisputeType, id: String) {
        targetId = id
        _uiState.update { it.copy(type = type) }
    }

    internal fun select(reason: DisputeReason) = _uiState.update { it.copy(selected = reason) }

    fun describe(text: String) = _uiState.update { it.copy(description = text) }

    fun send() {
        val state = _uiState.value
        val id = targetId ?: return
        val reason = state.selected ?: return
        if (!state.canSend) return
        _uiState.update { it.copy(sending = true, error = null) }
        viewModelScope.launch {
            val input = DisputeInput(state.type, id, reason.code, state.description.trim(), photos.readyIds)
            val result = moderation.openDispute(input)
            _uiState.update {
                when (result) {
                    is AppResult.Success -> it.copy(sending = false, openedId = result.data.id)
                    is AppResult.Error -> it.copy(sending = false, error = formatModerationError(result.error))
                }
            }
        }
    }
}

@HiltViewModel
class DisputeListViewModel @Inject constructor(moderation: ModerationRepository) : ViewModel() {
    val pager = Pager<Dispute>(viewModelScope, moderation::disputes)
}

data class DisputeDetailUiState(
    val loading: Boolean = true,
    val dispute: Dispute? = null,
    val canWithdraw: Boolean = false,
    val evidenceText: String = "",
    val photos: List<ImageDraft> = emptyList(),
    val busy: Boolean = false,
    val loadError: String? = null,
    val message: String? = null
) {
    val canAddEvidence: Boolean
        get() = !busy && photos.all { it.imageId != null } && (evidenceText.isNotBlank() || photos.isNotEmpty())
}

/** The state of one dispute as a party sees it, adding evidence and withdrawing. */
@HiltViewModel
class DisputeDetailViewModel @Inject constructor(
    private val moderation: ModerationRepository,
    private val observeProfile: ObserveCachedProfileUseCase
) : ViewModel() {

    val photos = EvidencePhotos(moderation, viewModelScope, ModerationLimits.DISPUTE_PHOTOS)

    private val _uiState = MutableStateFlow(DisputeDetailUiState())
    val uiState: StateFlow<DisputeDetailUiState> = _uiState.asStateFlow()

    private var disputeId: String? = null

    init {
        viewModelScope.launch { photos.drafts.collect { drafts -> _uiState.update { it.copy(photos = drafts) } } }
        viewModelScope.launch { observeProfile().collect { _uiState.value.dispute?.let(::show) } }
    }

    fun load(id: String) {
        disputeId = id
        _uiState.update { it.copy(loading = true, loadError = null) }
        viewModelScope.launch { reload() }
    }

    fun describe(text: String) = _uiState.update { it.copy(evidenceText = text) }

    fun addEvidence() {
        val state = _uiState.value
        val id = disputeId ?: return
        if (!state.canAddEvidence) return
        _uiState.update { it.copy(busy = true) }
        viewModelScope.launch {
            val result = moderation.addEvidence(id, state.evidenceText.trim().ifEmpty { null }, photos.readyIds)
            if (result is AppResult.Success) {
                photos.clear()
                _uiState.update { it.copy(evidenceText = "") }
            }
            finish(result, "Đã thêm bằng chứng.")
        }
    }

    fun withdraw() {
        val id = disputeId ?: return
        if (_uiState.value.busy) return
        _uiState.update { it.copy(busy = true) }
        viewModelScope.launch { finish(moderation.withdrawDispute(id), "Đã rút khiếu nại.") }
    }

    fun consumeMessage() = _uiState.update { it.copy(message = null) }

    private suspend fun finish(result: AppResult<*>, done: String) {
        val message = if (result is AppResult.Error) formatModerationError(result.error) else done
        reload()
        _uiState.update { it.copy(busy = false, message = message) }
    }

    private suspend fun reload() {
        val id = disputeId ?: return
        when (val result = moderation.dispute(id)) {
            is AppResult.Success -> show(result.data)
            is AppResult.Error -> _uiState.update {
                it.copy(loading = false, loadError = formatModerationError(result.error))
            }
        }
    }

    private fun show(dispute: Dispute) = _uiState.update {
        it.copy(
            loading = false,
            loadError = null,
            dispute = dispute,
            canWithdraw = dispute.canWithdraw(observeProfile().value?.id)
        )
    }
}
