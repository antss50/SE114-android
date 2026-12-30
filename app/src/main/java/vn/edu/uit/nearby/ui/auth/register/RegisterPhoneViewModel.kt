package vn.edu.uit.nearby.ui.auth.register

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
import vn.edu.uit.nearby.domain.model.PhoneFormatter
import vn.edu.uit.nearby.domain.model.PolicyVersions
import vn.edu.uit.nearby.domain.usecase.auth.SendRegistrationOtpUseCase
import vn.edu.uit.nearby.ui.auth.common.AuthErrorFormatter
import javax.inject.Inject

data class RegisterPhoneUiState(
    val phone: String = "",
    val termsAccepted: Boolean = false,
    val privacyAccepted: Boolean = false,
    val pushMarketing: Boolean = false,
    val termsVersion: String = PolicyVersions.CURRENT_TERMS_VERSION,
    val privacyVersion: String = PolicyVersions.CURRENT_PRIVACY_VERSION,
    val phoneError: String? = null,
    val consentError: String? = null,
    val bannerMessage: String? = null,
    val isSubmitting: Boolean = false,
    val rateLimitRemainingSeconds: Long = 0L
) {
    val canSubmit: Boolean
        get() = !isSubmitting &&
            rateLimitRemainingSeconds <= 0L &&
            phone.isNotBlank() &&
            termsAccepted &&
            privacyAccepted
}

sealed interface RegisterPhoneNavEvent {
    data class ToOtpStep(
        val phone: String,
        val challengeId: String,
        val expiresInSeconds: Long,
        val resendAfterSeconds: Long,
        val termsVersion: String,
        val privacyVersion: String,
        val pushMarketing: Boolean
    ) : RegisterPhoneNavEvent
}

@HiltViewModel
class RegisterPhoneViewModel @Inject constructor(
    private val sendRegistrationOtpUseCase: SendRegistrationOtpUseCase,
    private val savedStateHandle: SavedStateHandle,
    @DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        RegisterPhoneUiState(
            phone = savedStateHandle.get<String>(KEY_PHONE).orEmpty(),
            termsAccepted = savedStateHandle.get<Boolean>(KEY_TERMS_ACCEPTED) ?: false,
            privacyAccepted = savedStateHandle.get<Boolean>(KEY_PRIVACY_ACCEPTED) ?: false,
            pushMarketing = savedStateHandle.get<Boolean>(KEY_PUSH_MARKETING) ?: false,
            bannerMessage = savedStateHandle.get<String>(KEY_BANNER_MESSAGE)
        )
    )
    val uiState: StateFlow<RegisterPhoneUiState> = _uiState.asStateFlow()

    private val _navEvents = MutableSharedFlow<RegisterPhoneNavEvent>(extraBufferCapacity = 1)
    val navEvents: SharedFlow<RegisterPhoneNavEvent> = _navEvents.asSharedFlow()

    private var cooldownJob: Job? = null

    fun applyInitialBanner(message: String?) {
        if (!message.isNullOrBlank()) {
            savedStateHandle[KEY_BANNER_MESSAGE] = message
            _uiState.update { it.copy(bannerMessage = message) }
        }
    }

    fun onPhoneChange(raw: String) {
        val formatted = PhoneFormatter.formatAsUserTypes(raw)
        savedStateHandle[KEY_PHONE] = formatted
        _uiState.update {
            it.copy(
                phone = formatted,
                phoneError = null,
                bannerMessage = null
            )
        }
    }

    fun onTermsAcceptedChange(accepted: Boolean) {
        savedStateHandle[KEY_TERMS_ACCEPTED] = accepted
        _uiState.update { it.copy(termsAccepted = accepted, consentError = null) }
    }

    fun onPrivacyAcceptedChange(accepted: Boolean) {
        savedStateHandle[KEY_PRIVACY_ACCEPTED] = accepted
        _uiState.update { it.copy(privacyAccepted = accepted, consentError = null) }
    }

    fun onPushMarketingChange(enabled: Boolean) {
        savedStateHandle[KEY_PUSH_MARKETING] = enabled
        _uiState.update { it.copy(pushMarketing = enabled) }
    }

    fun submit() {
        val current = _uiState.value
        if (current.isSubmitting || current.rateLimitRemainingSeconds > 0L) return

        val phoneError = if (current.phone.isBlank()) "Vui lòng nhập số điện thoại" else null
        val consentError = if (!current.termsAccepted || !current.privacyAccepted) {
            "Bạn cần đồng ý Điều khoản sử dụng và Chính sách bảo mật"
        } else {
            null
        }
        if (phoneError != null || consentError != null) {
            _uiState.update {
                it.copy(phoneError = phoneError, consentError = consentError)
            }
            return
        }

        val displayPhone = PhoneFormatter.formatForDisplay(current.phone)
        savedStateHandle[KEY_PHONE] = displayPhone

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    phone = displayPhone,
                    isSubmitting = true,
                    phoneError = null,
                    consentError = null,
                    bannerMessage = null
                )
            }

            when (val result = sendRegistrationOtpUseCase(displayPhone)) {
                is AppResult.Success -> {
                    savedStateHandle[KEY_BANNER_MESSAGE] = null
                    _uiState.update { it.copy(isSubmitting = false) }
                    _navEvents.emit(
                        RegisterPhoneNavEvent.ToOtpStep(
                            phone = displayPhone,
                            challengeId = result.data.challengeId,
                            expiresInSeconds = result.data.expiresInSeconds,
                            resendAfterSeconds = result.data.resendAfterSeconds,
                            termsVersion = current.termsVersion,
                            privacyVersion = current.privacyVersion,
                            pushMarketing = current.pushMarketing
                        )
                    )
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
                        phoneError = "Số điện thoại di động Việt Nam không hợp lệ"
                    )
                }
            }
            is DomainError.RateLimited -> {
                val seconds = (error.retryAfterSeconds ?: 60L).coerceAtLeast(1L)
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        bannerMessage = "Bạn đã gửi quá nhiều yêu cầu mã OTP. Vui lòng thử lại sau ${AuthErrorFormatter.formatCountdown(seconds)}."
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
                        phoneError = error.fieldErrors["phone"],
                        bannerMessage = if (!error.fieldErrors.containsKey("phone")) {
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
        const val KEY_PHONE = "reg_phone"
        const val KEY_TERMS_ACCEPTED = "reg_terms_accepted"
        const val KEY_PRIVACY_ACCEPTED = "reg_privacy_accepted"
        const val KEY_PUSH_MARKETING = "reg_push_marketing"
        const val KEY_BANNER_MESSAGE = "reg_banner_message"
    }
}

