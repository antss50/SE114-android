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
import vn.edu.uit.nearby.domain.model.Sanction
import vn.edu.uit.nearby.domain.repository.ModerationRepository
import javax.inject.Inject

data class SanctionUiState(
    val loading: Boolean = false,
    val items: List<Sanction> = emptyList(),
    val sending: Boolean = false,
    val error: String? = null,
    val message: String? = null
)

/** A36, for both a locked-out user (the refused sign-in) and a signed-in one (their history). */
@HiltViewModel
class SanctionViewModel @Inject constructor(private val moderation: ModerationRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(SanctionUiState())
    val uiState: StateFlow<SanctionUiState> = _uiState.asStateFlow()

    fun loadMine() = load { moderation.mySanctions() }

    fun loadRefusedSignIn() {
        val id = moderation.refusedSignInSanctionId() ?: return
        load {
            when (val result = moderation.sanction(id)) {
                is AppResult.Success -> AppResult.Success(listOf(result.data))
                is AppResult.Error -> result
            }
        }
    }

    fun appeal(sanctionId: String, statement: String) {
        if (_uiState.value.sending || statement.isBlank()) return
        _uiState.update { it.copy(sending = true, error = null) }
        viewModelScope.launch {
            val result = moderation.appeal(sanctionId, statement.trim())
            _uiState.update { state ->
                when (result) {
                    is AppResult.Success -> state.copy(
                        sending = false,
                        items = state.items.map {
                            if (it.id == sanctionId) it.copy(appealStatus = "SUBMITTED") else it
                        },
                        message = "Đã gửi kháng nghị. Nearby sẽ xem xét và báo kết quả."
                    )
                    is AppResult.Error -> state.copy(sending = false, error = formatModerationError(result.error))
                }
            }
        }
    }

    private fun load(request: suspend () -> AppResult<List<Sanction>>) {
        _uiState.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            val result = request()
            _uiState.update {
                when (result) {
                    is AppResult.Success -> it.copy(loading = false, items = result.data)
                    is AppResult.Error -> it.copy(loading = false, error = formatModerationError(result.error))
                }
            }
        }
    }
}
