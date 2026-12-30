package vn.edu.uit.nearby.ui.auth.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.domain.usecase.account.GetLocationConsentUseCase
import vn.edu.uit.nearby.domain.usecase.account.GrantLocationConsentUseCase
import vn.edu.uit.nearby.ui.auth.common.AuthErrorFormatter
import javax.inject.Inject

data class LocationIntroUiState(
    val isLoading: Boolean = true,
    val isSubmitting: Boolean = false,
    val granted: Boolean = false,
    val currentTermsVersion: String = "1.0",
    val errorMessage: String? = null
)

sealed interface LocationIntroEvent {
    data object RequestLocationPermission : LocationIntroEvent
    data object NavigateHome : LocationIntroEvent
}

@HiltViewModel
class LocationIntroViewModel @Inject constructor(
    private val getLocationConsentUseCase: GetLocationConsentUseCase,
    private val grantLocationConsentUseCase: GrantLocationConsentUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(LocationIntroUiState())
    val uiState: StateFlow<LocationIntroUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<LocationIntroEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<LocationIntroEvent> = _events.asSharedFlow()

    init {
        loadConsent()
    }

    fun loadConsent() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = getLocationConsentUseCase()) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            granted = result.data.granted,
                            currentTermsVersion = result.data.currentTermsVersion,
                            errorMessage = null
                        )
                    }
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = AuthErrorFormatter.genericMessage(result.error)
                        )
                    }
                }
            }
        }
    }

    fun acceptConsent() {
        val state = _uiState.value
        if (state.isSubmitting) return
        if (state.granted) {
            _events.tryEmit(LocationIntroEvent.RequestLocationPermission)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            when (val result = grantLocationConsentUseCase(state.currentTermsVersion)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            granted = result.data.granted,
                            currentTermsVersion = result.data.currentTermsVersion
                        )
                    }
                    _events.emit(LocationIntroEvent.RequestLocationPermission)
                }
                is AppResult.Error -> {
                    if (result.error is DomainError.OutdatedTermsVersion) {
                        _uiState.update {
                            it.copy(
                                isSubmitting = false,
                                errorMessage = "Điều khoản sử dụng vị trí đã cập nhật. Vui lòng xem và đồng ý lại."
                            )
                        }
                        loadConsent()
                    } else {
                        _uiState.update {
                            it.copy(
                                isSubmitting = false,
                                errorMessage = AuthErrorFormatter.genericMessage(result.error)
                            )
                        }
                    }
                }
            }
        }
    }

    fun onPermissionResult() {
        _events.tryEmit(LocationIntroEvent.NavigateHome)
    }
}

