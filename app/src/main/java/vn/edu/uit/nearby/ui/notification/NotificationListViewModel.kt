package vn.edu.uit.nearby.ui.notification

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.domain.model.AppNotification
import vn.edu.uit.nearby.domain.repository.NotificationRepository
import vn.edu.uit.nearby.ui.auth.common.AuthErrorFormatter
import javax.inject.Inject

data class NotificationListUiState(
    val loading: Boolean = true,
    val items: List<AppNotification> = emptyList(),
    val nextCursor: String? = null,
    val loadingMore: Boolean = false,
    val error: String? = null
) {
    val hasUnread: Boolean get() = items.any { !it.read }
}

/** A29: everything the server told this user, newest first. */
@HiltViewModel
class NotificationListViewModel @Inject constructor(
    private val notifications: NotificationRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotificationListUiState())
    val uiState: StateFlow<NotificationListUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            var previous = notifications.badges.value.notifications
            notifications.badges.map { it.notifications }.distinctUntilChanged().drop(1).collect { unread ->
                if (unread > previous) refresh()
                previous = unread
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(loading = it.items.isEmpty(), error = null) }
            when (val result = notifications.getNotifications()) {
                is AppResult.Success -> _uiState.update {
                    it.copy(loading = false, items = result.data.items, nextCursor = result.data.nextCursor)
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(loading = false, error = AuthErrorFormatter.genericMessage(result.error))
                }
            }
        }
    }

    fun loadMore() {
        val cursor = _uiState.value.nextCursor ?: return
        if (_uiState.value.loadingMore) return
        _uiState.update { it.copy(loadingMore = true) }
        viewModelScope.launch {
            val result = notifications.getNotifications(cursor)
            _uiState.update { state ->
                when (result) {
                    is AppResult.Success -> state.copy(
                        loadingMore = false,
                        items = (state.items + result.data.items).distinctBy { it.id },
                        nextCursor = result.data.nextCursor
                    )
                    is AppResult.Error -> state.copy(
                        loadingMore = false,
                        error = AuthErrorFormatter.genericMessage(result.error)
                    )
                }
            }
        }
    }

    fun markRead(id: String) {
        if (_uiState.value.items.none { it.id == id && !it.read }) return
        viewModelScope.launch {
            if (notifications.markRead(id) is AppResult.Success) {
                _uiState.update { state ->
                    state.copy(items = state.items.map { if (it.id == id) it.copy(read = true) else it })
                }
                notifications.refreshBadges()
            }
        }
    }

    fun markAllRead() {
        viewModelScope.launch {
            when (val result = notifications.markAllRead()) {
                is AppResult.Success -> {
                    _uiState.update { state -> state.copy(items = state.items.map { it.copy(read = true) }) }
                    notifications.refreshBadges()
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(error = AuthErrorFormatter.genericMessage(result.error))
                }
            }
        }
    }
}
