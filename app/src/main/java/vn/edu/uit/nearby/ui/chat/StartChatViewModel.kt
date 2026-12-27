package vn.edu.uit.nearby.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.core.storage.TokenStorage
import vn.edu.uit.nearby.domain.repository.ChatRepository
import javax.inject.Inject

sealed interface StartChatUiState {
    data object Idle : StartChatUiState
    data object Opening : StartChatUiState
    data object NeedsLogin : StartChatUiState
    data class Opened(val conversationId: String) : StartChatUiState
    data class GateFailed(val reasons: List<String>) : StartChatUiState
    data class Failed(val message: String) : StartChatUiState
}

/** The "Nhắn tin" button of a listing (FC1). */
@HiltViewModel
class StartChatViewModel @Inject constructor(
    private val chat: ChatRepository,
    private val tokenStorage: TokenStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow<StartChatUiState>(StartChatUiState.Idle)
    val uiState: StateFlow<StartChatUiState> = _uiState.asStateFlow()

    fun open(listingId: String) {
        if (_uiState.value == StartChatUiState.Opening) return
        if (tokenStorage.currentAccessToken().isNullOrBlank()) {
            _uiState.value = StartChatUiState.NeedsLogin
            return
        }
        _uiState.value = StartChatUiState.Opening
        viewModelScope.launch {
            _uiState.value = when (val result = chat.openConversation(listingId)) {
                is AppResult.Success -> StartChatUiState.Opened(result.data.id)
                is AppResult.Error -> when (val error = result.error) {
                    is DomainError.TradingGateFailed -> StartChatUiState.GateFailed(error.reasons)
                    else -> StartChatUiState.Failed(formatChatError(error))
                }
            }
        }
    }

    fun reset() {
        _uiState.value = StartChatUiState.Idle
    }
}
