package vn.edu.uit.nearby.ui.notification

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.domain.model.NotificationPreferences
import vn.edu.uit.nearby.domain.repository.NotificationRepository
import vn.edu.uit.nearby.ui.auth.common.AuthErrorFormatter
import javax.inject.Inject

data class NotificationSettingsUiState(
    val loading: Boolean = true,
    val preferences: NotificationPreferences? = null,
    val saving: Boolean = false,
    val error: String? = null
)

/** A30: each change is saved at once, and undone on screen when the server refuses it. */
@HiltViewModel
class NotificationSettingsViewModel @Inject constructor(
    private val notifications: NotificationRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotificationSettingsUiState())
    val uiState: StateFlow<NotificationSettingsUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        _uiState.update { it.copy(loading = true, error = null) }
        viewModelScope.launch { reload(error = null) }
    }

    fun change(edit: (NotificationPreferences) -> NotificationPreferences) {
        val before = _uiState.value.preferences ?: return
        if (_uiState.value.saving) return
        val after = edit(before)
        if (after == before) return
        if (after.quietHoursStart == after.quietHoursEnd) {
            _uiState.update { it.copy(error = "Giờ bắt đầu và kết thúc phải khác nhau.") }
            return
        }
        _uiState.update { it.copy(preferences = after, saving = true, error = null) }
        viewModelScope.launch {
            when (val result = notifications.updatePreferences(after)) {
                is AppResult.Success -> _uiState.update { it.copy(preferences = result.data, saving = false) }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(
                            preferences = before,
                            saving = false,
                            error = AuthErrorFormatter.genericMessage(result.error)
                        )
                    }
                    if (result.error is DomainError.ConcurrentModification) {
                        reload(error = "Cài đặt vừa được đổi ở máy khác. Đã tải lại, hãy thử lại.")
                    }
                }
            }
        }
    }

    private suspend fun reload(error: String?) {
        when (val result = notifications.getPreferences()) {
            is AppResult.Success -> _uiState.update {
                it.copy(loading = false, preferences = result.data, error = error)
            }
            is AppResult.Error -> _uiState.update {
                it.copy(loading = false, error = AuthErrorFormatter.genericMessage(result.error))
            }
        }
    }
}
