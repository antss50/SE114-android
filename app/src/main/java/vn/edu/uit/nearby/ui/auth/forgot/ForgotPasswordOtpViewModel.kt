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
import vn.edu.uit.nearby.domain.usecase.auth.ForgotPasswordUseCase
import vn.edu.uit.nearby.domain.usecase.auth.VerifyResetOtpUseCase
import vn.edu.uit.nearby.ui.auth.common.AuthErrorFormatter
import javax.inject.Inject

data class ForgotPasswordOtpUiState(
    val phone: String = "",
    val challengeId: String = "",
    val otp: String = "",
    val otpError: String? = null,
    val bannerMessage: String? = null,
    val infoMessage: String = "Nếu số này đã đăng ký, bạn sẽ nhận được mã",
    val resendCountdownSeconds: Long = 0L,
    val isSubmitting: Boolean = false,
    val isResending: Boolean = false,
    val otpRestartSignal: Int = 0
) {
    val canResend: Boolean
        get() = !isResending && !isSubmitting && resendCountdownSeconds <= 0L

    val canSubmit: Boolean
        get() = !isSubmitting && otp.length == 6
}

sealed interface ForgotPasswordOtpNavEvent {
    data class ToResetPassword(val resetToken: String) : ForgotPasswordOtpNavEvent
    data class BackToForgotStep(val message: String) : ForgotPasswordOtpNavEvent
}

@HiltViewModel
class ForgotPasswordOtpViewModel @Inject constructor(
    private val verifyResetOtpUseCase: VerifyResetOtpUseCase,
    private val forgotPasswordUseCase: ForgotPasswordUseCase,
    private val savedStateHandle: SavedStateHandle,
    @DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ForgotPasswordOtpUiState(
            phone = savedStateHandle.get<String>(KEY_PHONE).orEmpty(),
            challengeId = savedStateHandle.get<String>(KEY_CHALLENGE_ID).orEmpty()
        )
    )
    val uiState: StateFlow<ForgotPasswordOtpUiState> = _uiState.asStateFlow()

    private val _navEvents = MutableSharedFlow<ForgotPasswordOtpNavEvent>(extraBufferCapacity = 1)
    val navEvents: SharedFlow<ForgotPasswordOtpNavEvent> = _navEvents.asSharedFlow()

    private var timerJob: Job? = null
    private var initialized = false

    fun initialize(phone: String, challengeId: String, resendAfterSeconds: Long) {
        if (initialized && _uiState.value.challengeId.isNotBlank()) return
        initialized = true

        val effectivePhone = savedStateHandle.get<String>(KEY_PHONE)
            ?.takeIf { it.isNotBlank() } ?: phone
        val effectiveChallengeId = savedStateHandle.get<String>(KEY_CHALLENGE_ID)
            ?.takeIf { it.isNotBlank() } ?: challengeId

        savedStateHandle[KEY_PHONE] = effectivePhone
        savedStateHandle[KEY_CHALLENGE_ID] = effectiveChallengeId

        _uiState.update {
            it.copy(phone = effectivePhone, challengeId = effectiveChallengeId)
        }
        startCountdown(resendAfterSeconds.coerceAtLeast(0L))
    }

    fun onOtpChange(value: String) {
        val digits = value.filter(Char::isDigit).take(6)
        _uiState.update { it.copy(otp = digits, otpError = null, bannerMessage = null) }
    }

    fun resendOtp() {
        val current = _uiState.value
        if (!current.canResend) return

        viewModelScope.launch {
            _uiState.update { it.copy(isResending = true, bannerMessage = null) }
            when (val result = forgotPasswordUseCase(current.phone)) {
                is AppResult.Success -> {
                    val start = result.data as? PasswordResetStartResult.Sms
                    val newChallengeId = start?.challengeId ?: current.challengeId
                    val resendSeconds = start?.resendAfterSeconds ?: 60L
                    savedStateHandle[KEY_CHALLENGE_ID] = newChallengeId
                    _uiState.update {
                        it.copy(
                            challengeId = newChallengeId,
                            otp = "",
                            otpError = null,
                            isResending = false,
                            infoMessage = "Đã gửi lại mã xác thực tới ${current.phone}.",
                            otpRestartSignal = it.otpRestartSignal + 1
                        )
                    }
                    startCountdown(resendSeconds.coerceAtLeast(1L))
                }
                is AppResult.Error -> {
                    when (val error = result.error) {
                        is DomainError.RateLimited -> {
                            val seconds = (error.retryAfterSeconds ?: 60L).coerceAtLeast(1L)
                            _uiState.update {
                                it.copy(
                                    isResending = false,
                                    bannerMessage = "Vui lòng đợi ${AuthErrorFormatter.formatCountdown(seconds)} trước khi gửi lại."
                                )
                            }
                            startCountdown(seconds)
                        }
                        DomainError.SmsUnavailable -> {
                            _uiState.update {
                                it.copy(
                                    isResending = false,
                                    bannerMessage = "Không gửi được SMS, thử lại sau"
                                )
                            }
                        }
                        else -> {
                            _uiState.update {
                                it.copy(
                                    isResending = false,
                                    bannerMessage = AuthErrorFormatter.genericMessage(error)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    fun submit() {
        val current = _uiState.value
        if (!current.canSubmit) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(isSubmitting = true, otpError = null, bannerMessage = null)
            }
            when (
                val result = verifyResetOtpUseCase(
                    challengeId = current.challengeId,
                    phone = current.phone,
                    otp = current.otp
                )
            ) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false, otp = "") }
                    _navEvents.emit(ForgotPasswordOtpNavEvent.ToResetPassword(result.data.resetToken))
                }
                is AppResult.Error -> {
                    when (val error = result.error) {
                        is DomainError.OtpInvalid -> {
                            _uiState.update {
                                it.copy(
                                    isSubmitting = false,
                                    otpError = "Mã sai, còn ${error.remainingAttempts} lần"
                                )
                            }
                        }
                        DomainError.OtpExpired, DomainError.OtpAttemptsExceeded -> {
                            _uiState.update { it.copy(isSubmitting = false) }
                            _navEvents.emit(
                                ForgotPasswordOtpNavEvent.BackToForgotStep(
                                    AuthErrorFormatter.genericMessage(error)
                                )
                            )
                        }
                        is DomainError.Validation -> {
                            _uiState.update {
                                it.copy(
                                    isSubmitting = false,
                                    otpError = error.fieldErrors["otp"]
                                        ?: AuthErrorFormatter.genericMessage(error)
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
            }
        }
    }

    private fun startCountdown(seconds: Long) {
        timerJob?.cancel()
        if (seconds <= 0L) {
            _uiState.update { it.copy(resendCountdownSeconds = 0L) }
            return
        }
        timerJob = viewModelScope.launch(defaultDispatcher) {
            var remaining = seconds
            while (remaining > 0L) {
                _uiState.update { it.copy(resendCountdownSeconds = remaining) }
                delay(1_000L)
                remaining--
            }
            _uiState.update { it.copy(resendCountdownSeconds = 0L) }
        }
    }

    companion object {
        const val KEY_PHONE = "forgot_otp_phone"
        const val KEY_CHALLENGE_ID = "forgot_otp_challenge_id"
    }
}

