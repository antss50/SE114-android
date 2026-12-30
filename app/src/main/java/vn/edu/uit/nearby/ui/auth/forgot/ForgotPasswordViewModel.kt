package vn.edu.uit.nearby.ui.auth.forgot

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
import vn.edu.uit.nearby.domain.model.PasswordResetStartResult
import vn.edu.uit.nearby.domain.model.PhoneFormatter
import vn.edu.uit.nearby.domain.usecase.auth.ForgotPasswordUseCase
import vn.edu.uit.nearby.ui.auth.common.AuthErrorFormatter
import javax.inject.Inject

data class ForgotPasswordUiState(
    val identifier: String = "",
    val identifierError: String? = null,
    val bannerMessage: String? = null,
    val emailSentTo: String? = null,
    val isSubmitting: Boolean = false,
    val rateLimitRemainingSeconds: Long = 0L
) {
    val canSubmit: Boolean
        get() = !isSubmitting && rateLimitRemainingSeconds <= 0L && identifier.isNotBlank()
}

sealed interface ForgotPasswordNavEvent {
    data class ToOtpVerify(
        val phone: String,
        val challengeId: String,
        val resendAfterSeconds: Long
    ) : ForgotPasswordNavEvent
}

@HiltViewModel
class ForgotPasswordViewModel @Inject constructor(
    private val forgotPasswordUseCase: ForgotPasswordUseCase,
    private val savedStateHandle: SavedStateHandle,
    @DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ForgotPasswordUiState(
            identifier = savedStateHandle.get<String>(KEY_IDENTIFIER).orEmpty(),
            bannerMessage = savedStateHandle.get<String>(KEY_BANNER_MESSAGE)
        )
    )
    val uiState: StateFlow<ForgotPasswordUiState> = _uiState.asStateFlow()

    private val _navEvents = MutableSharedFlow<ForgotPasswordNavEvent>(extraBufferCapacity = 1)
    val navEvents: SharedFlow<ForgotPasswordNavEvent> = _navEvents.asSharedFlow()

    private var cooldownJob: Job? = null

    fun applyInitialArgs(prefillIdentifier: String?, bannerMessage: String?) {
        if (!prefillIdentifier.isNullOrBlank() && _uiState.value.identifier.isBlank()) {
            savedStateHandle[KEY_IDENTIFIER] = prefillIdentifier
            _uiState.update { it.copy(identifier = prefillIdentifier) }
        }
        if (!bannerMessage.isNullOrBlank()) {
            savedStateHandle[KEY_BANNER_MESSAGE] = bannerMessage
            _uiState.update { it.copy(bannerMessage = bannerMessage) }
        }
    }

    fun onIdentifierChange(value: String) {
        savedStateHandle[KEY_IDENTIFIER] = value
        _uiState.update {
            it.copy(
                identifier = value,
                identifierError = null,
                bannerMessage = null,
                emailSentTo = null
            )
        }
    }

    fun submit() {
        val current = _uiState.value
        if (current.isSubmitting || current.rateLimitRemainingSeconds > 0L) return
        if (current.identifier.isBlank()) {
            _uiState.update { it.copy(identifierError = "Vui lòng nhập số điện thoại hoặc email") }
            return
        }

        val formatted = PhoneFormatter.formatForDisplay(current.identifier)
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSubmitting = true,
                    identifierError = null,
                    bannerMessage = null,
                    emailSentTo = null
                )
            }

            when (val result = forgotPasswordUseCase(formatted)) {
                is AppResult.Success -> {
                    savedStateHandle[KEY_BANNER_MESSAGE] = null
                    when (val start = result.data) {
                        is PasswordResetStartResult.Sms -> {
                            _uiState.update { it.copy(isSubmitting = false) }
                            _navEvents.emit(
                                ForgotPasswordNavEvent.ToOtpVerify(
                                    phone = formatted,
                                    challengeId = start.challengeId,
                                    resendAfterSeconds = start.resendAfterSeconds
                                )
                            )
                        }
                        PasswordResetStartResult.Email -> {
                            _uiState.update {
                                it.copy(
                                    isSubmitting = false,
                                    emailSentTo = current.identifier.trim()
                                )
                            }
                        }
                    }
                }
                is AppResult.Error -> handleError(result.error)
            }
        }
    }

    private fun handleError(error: DomainError) {
        when (error) {
            DomainError.InvalidPhone -> {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        identifierError = "Số điện thoại hoặc email không hợp lệ"
                    )
                }
            }
            is DomainError.RateLimited -> {
                val seconds = (error.retryAfterSeconds ?: 60L).coerceAtLeast(1L)
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        bannerMessage = "Bạn đã yêu cầu quá nhiều lần. Vui lòng thử lại sau ${AuthErrorFormatter.formatCountdown(seconds)}."
                    )
                }
                startCooldown(seconds)
            }
            DomainError.SmsUnavailable -> {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        bannerMessage = "Không gửi được SMS, thử lại sau"
                    )
                }
            }
            is DomainError.Validation -> {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        identifierError = error.fieldErrors["identifier"],
                        bannerMessage = if (!error.fieldErrors.containsKey("identifier")) {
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

    private fun startCooldown(seconds: Long) {
        cooldownJob?.cancel()
        cooldownJob = viewModelScope.launch(defaultDispatcher) {
            var remaining = seconds
            while (remaining > 0L) {
                _uiState.update { it.copy(rateLimitRemainingSeconds = remaining) }
                delay(1_000L)
                remaining--
            }
            _uiState.update { it.copy(rateLimitRemainingSeconds = 0L) }
        }
    }

    companion object {
        const val KEY_IDENTIFIER = "forgot_identifier"
        const val KEY_BANNER_MESSAGE = "forgot_banner"
    }
}

