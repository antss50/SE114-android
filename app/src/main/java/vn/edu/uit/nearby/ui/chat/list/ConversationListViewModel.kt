package vn.edu.uit.nearby.ui.chat.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.domain.model.ChatEvent
import vn.edu.uit.nearby.domain.model.Conversation
import vn.edu.uit.nearby.domain.repository.ChatRealtime
import vn.edu.uit.nearby.domain.repository.ChatRepository
import vn.edu.uit.nearby.ui.chat.formatChatError
import javax.inject.Inject

data class ConversationListUiState(
    val loading: Boolean = true,
    val items: List<Conversation> = emptyList(),
    val nextCursor: String? = null,
    val loadingMore: Boolean = false,
    val error: String? = null
)

/** A17: conversations by latest activity. */
@OptIn(FlowPreview::class)
@HiltViewModel
class ConversationListViewModel @Inject constructor(
    private val chat: ChatRepository,
    realtime: ChatRealtime
) : ViewModel() {

    private val _uiState = MutableStateFlow(ConversationListUiState())
    val uiState: StateFlow<ConversationListUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            realtime.events
                .filter { it is ChatEvent.MessageReceived || it is ChatEvent.Reconnected }
                .debounce(RELOAD_DEBOUNCE_MS)
                .collect { refresh() }
        }
    }

    /** Loads the newest conversations again and keeps the older pages already on screen. */
    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(loading = it.items.isEmpty(), error = null) }
            when (val result = chat.getConversations()) {
                is AppResult.Success -> _uiState.update { state ->
                    val fresh = result.data.items
                    val freshIds = fresh.map { it.id }.toSet()
                    val older = if (result.data.nextCursor == null) {
                        emptyList()
                    } else {
                        state.items.filterNot { it.id in freshIds }
                    }
                    state.copy(
                        loading = false,
                        items = fresh + older,
                        nextCursor = if (older.isEmpty()) result.data.nextCursor else state.nextCursor
                    )
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(loading = false, error = formatChatError(result.error))
                }
            }
        }
    }

    fun loadMore() {
        val cursor = _uiState.value.nextCursor ?: return
        if (_uiState.value.loadingMore) return
        _uiState.update { it.copy(loadingMore = true) }
        viewModelScope.launch {
            val result = chat.getConversations(cursor)
            _uiState.update { state ->
                when (result) {
                    is AppResult.Success -> state.copy(
                        loadingMore = false,
                        items = (state.items + result.data.items).distinctBy { it.id },
                        nextCursor = result.data.nextCursor
                    )
                    is AppResult.Error -> state.copy(loadingMore = false, error = formatChatError(result.error))
                }
            }
        }
    }

    private companion object {
        const val RELOAD_DEBOUNCE_MS = 400L
    }
}
