package vn.edu.uit.nearby.ui.auth.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import vn.edu.uit.nearby.domain.model.SessionRestoreResult
import vn.edu.uit.nearby.domain.usecase.auth.RestoreSessionUseCase
import javax.inject.Inject

data class SplashUiState(
    val isLoading: Boolean = true,
    val showNetworkRetry: Boolean = false
)

sealed interface SplashNavEvent {
    data object ToHome : SplashNavEvent
    data object ToLogin : SplashNavEvent
    data class ToSanction(
        val reason: String?,
        val suspendedUntil: String?,
        val isBanned: Boolean
    ) : SplashNavEvent
}

@HiltViewModel
class SplashViewModel @Inject constructor(
    private val restoreSessionUseCase: RestoreSessionUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(SplashUiState())
    val uiState: StateFlow<SplashUiState> = _uiState.asStateFlow()

    private val _navEvents = MutableSharedFlow<SplashNavEvent>(extraBufferCapacity = 1)
    val navEvents: SharedFlow<SplashNavEvent> = _navEvents.asSharedFlow()

    init {
        restoreSession()
    }

    fun restoreSession() {
        viewModelScope.launch {
            _uiState.value = SplashUiState(isLoading = true, showNetworkRetry = false)
            when (val result = restoreSessionUseCase()) {
                is SessionRestoreResult.Authenticated -> {
                    _navEvents.emit(SplashNavEvent.ToHome)
                }
                SessionRestoreResult.Unauthenticated -> {
                    _navEvents.emit(SplashNavEvent.ToLogin)
                }
                is SessionRestoreResult.Sanctioned -> {
                    _navEvents.emit(
                        SplashNavEvent.ToSanction(
                            reason = result.reason,
                            suspendedUntil = result.suspendedUntil,
                            isBanned = result.isBanned
                        )
                    )
                }
                SessionRestoreResult.NetworkError -> {
                    _uiState.value = SplashUiState(isLoading = false, showNetworkRetry = true)
                }
            }
        }
    }
}

