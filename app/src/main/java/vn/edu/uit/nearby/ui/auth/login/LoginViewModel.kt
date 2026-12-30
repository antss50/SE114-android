package vn.edu.uit.nearby.ui.auth.login

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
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
import vn.edu.uit.nearby.di.DefaultDispatcher
import vn.edu.uit.nearby.domain.usecase.auth.FetchProfileUseCase
import vn.edu.uit.nearby.domain.usecase.auth.LoginUseCase
import vn.edu.uit.nearby.ui.auth.common.AuthErrorFormatter
import javax.inject.Inject

data class LoginUiState(
    val identifier: String = "",
    val password: String = "",
    val identifierError: String? = null,
    val passwordError: String? = null,
    val bannerMessage: String? = null,
    val infoBannerMessage: String? = null,
    val isSubmitting: Boolean = false,
    val lockoutRemainingSeconds: Long = 0L
) {
    val canSubmit: Boolean
        get() = !isSubmitting &&
            lockoutRemainingSeconds <= 0L &&
            identifier.isNotBlank() &&
            password.isNotBlank()
}

sealed interface LoginNavEvent {
    data object ToHome : LoginNavEvent
    data class ToSanction(
        val reason: String?,
        val suspendedUntil: String?,
        val isBanned: Boolean
    ) : LoginNavEvent
}

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val loginUseCase: LoginUseCase,
    private val fetchProfileUseCase: FetchProfileUseCase,
    private val savedStateHandle: SavedStateHandle,
    @DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        LoginUiState(
            identifier = savedStateHandle.get<String>(KEY_IDENTIFIER).orEmpty(),
            infoBannerMessage = savedStateHandle.get<String>(KEY_INITIAL_MESSAGE)
        )
    )
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    private val _navEvents = MutableSharedFlow<LoginNavEvent>(extraBufferCapacity = 1)
    val navEvents: SharedFlow<LoginNavEvent> = _navEvents.asSharedFlow()

    private var lockoutJob: Job? = null

    fun onIdentifierChange(value: String) {
        savedStateHandle[KEY_IDENTIFIER] = value
        _uiState.update {
            it.copy(
                identifier = value,
                identifierError = null,
                bannerMessage = null
            )
        }
    }

    fun onPasswordChange(value: String) {
        _uiState.update {
            it.copy(
                password = value,
                passwordError = null,
                bannerMessage = null
            )
        }
    }

    fun applyInitialArgs(prefillIdentifier: String?, infoMessage: String?) {
        if (!prefillIdentifier.isNullOrBlank() && _uiState.value.identifier.isBlank()) {
            savedStateHandle[KEY_IDENTIFIER] = prefillIdentifier
            _uiState.update { it.copy(identifier = prefillIdentifier) }
        }
        if (!infoMessage.isNullOrBlank()) {
            savedStateHandle[KEY_INITIAL_MESSAGE] = infoMessage
            _uiState.update { it.copy(infoBannerMessage = infoMessage) }
        }
    }

    fun submit() {
        val current = _uiState.value
        if (current.isSubmitting || current.lockoutRemainingSeconds > 0L) return

        val identifierError = if (current.identifier.isBlank()) {
            "Vui lòng nhập số điện thoại hoặc email"
        } else {
            null
        }
        val passwordError = if (current.password.isBlank()) {
            "Vui lòng nhập mật khẩu"
        } else {
            null
        }
        if (identifierError != null || passwordError != null) {
            _uiState.update {
                it.copy(
                    identifierError = identifierError,
                    passwordError = passwordError
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSubmitting = true,
                    identifierError = null,
                    passwordError = null,
                    bannerMessage = null
                )
            }

            when (val result = loginUseCase(current.identifier.trim(), current.password)) {
                is AppResult.Success -> {
                    fetchProfileUseCase()
                    _uiState.update { it.copy(isSubmitting = false, password = "") }
                    _navEvents.emit(LoginNavEvent.ToHome)
                }
                is AppResult.Error -> handleLoginError(result.error)
            }
        }
    }

    private suspend fun handleLoginError(error: DomainError) {
        when (error) {
            DomainError.InvalidCredentials -> {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        bannerMessage = "Số điện thoại, email hoặc mật khẩu không đúng."
                    )
                }
            }
            DomainError.InvalidPhone -> {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        identifierError = "Số điện thoại hoặc email không hợp lệ"
                    )
                }
            }
            is DomainError.LoginLocked -> {
                val seconds = (error.retryAfterSeconds ?: 60L).coerceAtLeast(1L)
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        bannerMessage = "Đăng nhập tạm bị khoá. Vui lòng thử lại sau ${AuthErrorFormatter.formatCountdown(seconds)}."
                    )
                }
                startLockoutCountdown(seconds)
            }
            is DomainError.RateLimited -> {
                val seconds = (error.retryAfterSeconds ?: 60L).coerceAtLeast(1L)
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        bannerMessage = "Bạn thao tác quá nhanh. Vui lòng thử lại sau ${AuthErrorFormatter.formatCountdown(seconds)}."
                    )
                }
                startLockoutCountdown(seconds)
            }
            is DomainError.AccountSuspended -> {
                _uiState.update { it.copy(isSubmitting = false) }
                _navEvents.emit(
                    LoginNavEvent.ToSanction(
                        reason = error.reason,
                        suspendedUntil = error.suspendedUntil,
                        isBanned = false
                    )
                )
            }
            is DomainError.AccountBanned -> {
                _uiState.update { it.copy(isSubmitting = false) }
                _navEvents.emit(
                    LoginNavEvent.ToSanction(
                        reason = error.reason,
                        suspendedUntil = null,
                        isBanned = true
                    )
                )
            }
            is DomainError.Validation -> {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        identifierError = error.fieldErrors["identifier"],
                        passwordError = error.fieldErrors["password"],
                        bannerMessage = if (error.fieldErrors.keys.none { k -> k == "identifier" || k == "password" }) {
                            AuthErrorFormatter.genericMessage(error)
                        } else {
                            null
                        }
                    )
                }
            }
            else -> {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        bannerMessage = AuthErrorFormatter.genericMessage(error)
                    )
                }
            }
        }
    }

    private fun startLockoutCountdown(seconds: Long) {
        lockoutJob?.cancel()
        lockoutJob = viewModelScope.launch(defaultDispatcher) {
            var remaining = seconds
            while (remaining > 0L) {
                _uiState.update { it.copy(lockoutRemainingSeconds = remaining) }
                delay(1_000L)
                remaining--
            }
            _uiState.update { it.copy(lockoutRemainingSeconds = 0L) }
        }
    }

    companion object {
        const val KEY_IDENTIFIER = "login_identifier"
        const val KEY_INITIAL_MESSAGE = "login_initial_message"
    }
}

