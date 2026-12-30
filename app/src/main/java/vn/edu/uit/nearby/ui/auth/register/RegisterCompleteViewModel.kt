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
import vn.edu.uit.nearby.domain.model.PasswordCheckResult
import vn.edu.uit.nearby.domain.model.PasswordValidator
import vn.edu.uit.nearby.domain.model.PolicyVersions
import vn.edu.uit.nearby.domain.usecase.auth.FetchProfileUseCase
import vn.edu.uit.nearby.domain.usecase.auth.RegisterUseCase
import vn.edu.uit.nearby.domain.usecase.auth.SendRegistrationOtpUseCase
import vn.edu.uit.nearby.ui.auth.common.AuthErrorFormatter
import javax.inject.Inject

data class RegisterCompleteUiState(
    val phone: String = "",
    val challengeId: String = "",
    val otp: String = "",
    val displayName: String = "",
    val password: String = "",
    val passwordCheck: PasswordCheckResult = PasswordValidator.check(""),
    val termsVersion: String = PolicyVersions.CURRENT_TERMS_VERSION,
    val privacyVersion: String = PolicyVersions.CURRENT_PRIVACY_VERSION,
    val pushMarketing: Boolean = false,
    val termsAccepted: Boolean = true,
    val privacyAccepted: Boolean = true,
    val showConsentCheckboxes: Boolean = false,
    val resendCountdownSeconds: Long = 0L,
    val rateLimitRemainingSeconds: Long = 0L,
    val otpError: String? = null,
    val displayNameError: String? = null,
    val passwordError: String? = null,
    val passwordViolations: List<String> = emptyList(),
    val consentError: String? = null,
    val bannerMessage: String? = null,
    val infoMessage: String? = null,
    val showPhoneAlreadyRegisteredDialog: Boolean = false,
    val isSubmitting: Boolean = false,
    val isResending: Boolean = false,
    val otpRestartSignal: Int = 0
) {
    val canResend: Boolean
        get() = !isResending && !isSubmitting && resendCountdownSeconds <= 0L && rateLimitRemainingSeconds <= 0L

    val canSubmit: Boolean
        get() = !isSubmitting &&
            rateLimitRemainingSeconds <= 0L &&
            otp.length == 6 &&
            displayName.trim().length >= 2 &&
            password.isNotEmpty() &&
            (!showConsentCheckboxes || (termsAccepted && privacyAccepted))
}

sealed interface RegisterCompleteNavEvent {
    data object ToLocationIntro : RegisterCompleteNavEvent
    data class BackToPhoneStep(val message: String) : RegisterCompleteNavEvent
    data class ToLogin(val phone: String) : RegisterCompleteNavEvent
    data class ToForgotPassword(val phone: String) : RegisterCompleteNavEvent
}

@HiltViewModel
class RegisterCompleteViewModel @Inject constructor(
    private val registerUseCase: RegisterUseCase,
    private val sendRegistrationOtpUseCase: SendRegistrationOtpUseCase,
    private val fetchProfileUseCase: FetchProfileUseCase,
    private val savedStateHandle: SavedStateHandle,
    @DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        RegisterCompleteUiState(
            phone = savedStateHandle.get<String>(KEY_PHONE).orEmpty(),
            challengeId = savedStateHandle.get<String>(KEY_CHALLENGE_ID).orEmpty(),
            displayName = savedStateHandle.get<String>(KEY_DISPLAY_NAME).orEmpty(),
            termsVersion = savedStateHandle.get<String>(KEY_TERMS_VERSION)
                ?: PolicyVersions.CURRENT_TERMS_VERSION,
            privacyVersion = savedStateHandle.get<String>(KEY_PRIVACY_VERSION)
                ?: PolicyVersions.CURRENT_PRIVACY_VERSION,
            pushMarketing = savedStateHandle.get<Boolean>(KEY_PUSH_MARKETING) ?: false
        )
    )
    val uiState: StateFlow<RegisterCompleteUiState> = _uiState.asStateFlow()

    private val _navEvents = MutableSharedFlow<RegisterCompleteNavEvent>(extraBufferCapacity = 1)
    val navEvents: SharedFlow<RegisterCompleteNavEvent> = _navEvents.asSharedFlow()

    private var resendTimerJob: Job? = null
    private var rateLimitTimerJob: Job? = null
    private var initializedArgs = false

    fun initialize(
        phone: String,
        challengeId: String,
        resendAfterSeconds: Long,
        termsVersion: String,
        privacyVersion: String,
        pushMarketing: Boolean
    ) {
        if (initializedArgs && _uiState.value.challengeId.isNotBlank()) return
        initializedArgs = true

        val effectiveChallengeId = savedStateHandle.get<String>(KEY_CHALLENGE_ID)
            ?.takeIf { it.isNotBlank() } ?: challengeId
        val effectivePhone = savedStateHandle.get<String>(KEY_PHONE)
            ?.takeIf { it.isNotBlank() } ?: phone

        savedStateHandle[KEY_PHONE] = effectivePhone
        savedStateHandle[KEY_CHALLENGE_ID] = effectiveChallengeId
        savedStateHandle[KEY_TERMS_VERSION] = termsVersion
        savedStateHandle[KEY_PRIVACY_VERSION] = privacyVersion
        savedStateHandle[KEY_PUSH_MARKETING] = pushMarketing

        _uiState.update {
            it.copy(
                phone = effectivePhone,
                challengeId = effectiveChallengeId,
                termsVersion = termsVersion,
                privacyVersion = privacyVersion,
                pushMarketing = pushMarketing
            )
        }
        startResendCountdown(resendAfterSeconds.coerceAtLeast(0L))
    }

    fun onOtpChange(value: String) {
        val digits = value.filter(Char::isDigit).take(6)
        _uiState.update {
            it.copy(otp = digits, otpError = null, bannerMessage = null)
        }
    }

    fun onDisplayNameChange(value: String) {
        savedStateHandle[KEY_DISPLAY_NAME] = value
        _uiState.update {
            it.copy(displayName = value, displayNameError = null, bannerMessage = null)
        }
    }

    fun onPasswordChange(value: String) {
        _uiState.update {
            it.copy(
                password = value,
                passwordCheck = PasswordValidator.check(value),
                passwordError = null,
                passwordViolations = emptyList(),
                bannerMessage = null
            )
        }
    }

    fun onTermsAcceptedChange(accepted: Boolean) {
        _uiState.update { it.copy(termsAccepted = accepted, consentError = null) }
    }

    fun onPrivacyAcceptedChange(accepted: Boolean) {
        _uiState.update { it.copy(privacyAccepted = accepted, consentError = null) }
    }

    fun dismissPhoneAlreadyRegisteredDialog() {
        _uiState.update { it.copy(showPhoneAlreadyRegisteredDialog = false) }
    }

    fun goToLogin() {
        val phone = _uiState.value.phone
        _uiState.update { it.copy(showPhoneAlreadyRegisteredDialog = false) }
        viewModelScope.launch {
            _navEvents.emit(RegisterCompleteNavEvent.ToLogin(phone))
        }
    }

    fun goToForgotPassword() {
        val phone = _uiState.value.phone
        _uiState.update { it.copy(showPhoneAlreadyRegisteredDialog = false) }
        viewModelScope.launch {
            _navEvents.emit(RegisterCompleteNavEvent.ToForgotPassword(phone))
        }
    }

    fun resendOtp() {
        val current = _uiState.value
        if (!current.canResend) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(isResending = true, bannerMessage = null, infoMessage = null)
            }
            when (val result = sendRegistrationOtpUseCase(current.phone)) {
                is AppResult.Success -> {
                    savedStateHandle[KEY_CHALLENGE_ID] = result.data.challengeId
                    _uiState.update {
                        it.copy(
                            challengeId = result.data.challengeId,
                            otp = "",
                            otpError = null,
                            isResending = false,
                            infoMessage = "Đã gửi mã xác thực mới tới ${current.phone}.",
                            otpRestartSignal = it.otpRestartSignal + 1
                        )
                    }
                    startResendCountdown(result.data.resendAfterSeconds.coerceAtLeast(1L))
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
                            startResendCountdown(seconds)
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
        if (current.isSubmitting || current.rateLimitRemainingSeconds > 0L) return

        val trimmedName = current.displayName.trim()
        val otpError = if (current.otp.length != 6) "Vui lòng nhập đủ 6 chữ số OTP" else null
        val nameError = if (trimmedName.length !in 2..30) {
            "Tên hiển thị cần từ 2 đến 30 ký tự"
        } else {
            null
        }
        val consentError = if (current.showConsentCheckboxes &&
            (!current.termsAccepted || !current.privacyAccepted)
        ) {
            "Bạn cần đồng ý Điều khoản và Chính sách để tiếp tục"
        } else {
            null
        }

        if (otpError != null || nameError != null || consentError != null) {
            _uiState.update {
                it.copy(
                    otpError = otpError,
                    displayNameError = nameError,
                    consentError = consentError
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSubmitting = true,
                    otpError = null,
                    displayNameError = null,
                    passwordError = null,
                    passwordViolations = emptyList(),
                    consentError = null,
                    bannerMessage = null
                )
            }

            val acceptedTerms = if (current.termsAccepted) current.termsVersion else null
            val acceptedPrivacy = if (current.privacyAccepted) current.privacyVersion else null

            val result = registerUseCase(
                phone = current.phone,
                challengeId = current.challengeId,
                otp = current.otp,
                password = current.password,
                displayName = trimmedName,
                termsVersion = acceptedTerms,
                privacyVersion = acceptedPrivacy,
                pushMarketing = current.pushMarketing
            )

            when (result) {
                is AppResult.Success -> {
                    fetchProfileUseCase()
                    _uiState.update { it.copy(isSubmitting = false, password = "", otp = "") }
                    _navEvents.emit(RegisterCompleteNavEvent.ToLocationIntro)
                }
                is AppResult.Error -> handleError(result.error)
            }
        }
    }

    private suspend fun handleError(error: DomainError) {
        when (error) {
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
                    RegisterCompleteNavEvent.BackToPhoneStep(
                        AuthErrorFormatter.genericMessage(error)
                    )
                )
            }
            is DomainError.WeakPassword -> {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        passwordError = "Mật khẩu chưa đạt yêu cầu",
                        passwordViolations = error.violations
                    )
                }
            }
            DomainError.ConsentRequired -> {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        showConsentCheckboxes = true,
                        termsAccepted = false,
                        privacyAccepted = false,
                        consentError = "Bạn cần đồng ý Điều khoản sử dụng và Chính sách bảo mật."
                    )
                }
            }
            DomainError.PolicyVersionStale -> {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        termsVersion = PolicyVersions.CURRENT_TERMS_VERSION,
                        privacyVersion = PolicyVersions.CURRENT_PRIVACY_VERSION,
                        showConsentCheckboxes = true,
                        termsAccepted = false,
                        privacyAccepted = false,
                        bannerMessage = "Điều khoản và chính sách đã được cập nhật lên phiên bản mới nhất. Vui lòng đồng ý lại."
                    )
                }
            }
            DomainError.PhoneAlreadyRegistered -> {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        showPhoneAlreadyRegisteredDialog = true
                    )
                }
            }
            is DomainError.RateLimited -> {
                val seconds = (error.retryAfterSeconds ?: 60L).coerceAtLeast(1L)
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        bannerMessage = "Bạn thao tác quá nhanh. Vui lòng thử lại sau ${AuthErrorFormatter.formatCountdown(seconds)}."
                    )
                }
                startRateLimitCountdown(seconds)
            }
            is DomainError.Validation -> {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        otpError = error.fieldErrors["otp"],
                        displayNameError = error.fieldErrors["displayName"],
                        passwordError = error.fieldErrors["password"],
                        bannerMessage = if (error.fieldErrors.keys.none { k ->
                                k == "otp" || k == "displayName" || k == "password"
                            }
                        ) {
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

    private fun startResendCountdown(seconds: Long) {
        resendTimerJob?.cancel()
        if (seconds <= 0L) {
            _uiState.update { it.copy(resendCountdownSeconds = 0L) }
            return
        }
        resendTimerJob = viewModelScope.launch(defaultDispatcher) {
            var remaining = seconds
            while (remaining > 0L) {
                _uiState.update { it.copy(resendCountdownSeconds = remaining) }
                delay(1_000L)
                remaining--
            }
            _uiState.update { it.copy(resendCountdownSeconds = 0L) }
        }
    }

    private fun startRateLimitCountdown(seconds: Long) {
        rateLimitTimerJob?.cancel()
        rateLimitTimerJob = viewModelScope.launch(defaultDispatcher) {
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
        const val KEY_PHONE = "reg_complete_phone"
        const val KEY_CHALLENGE_ID = "reg_complete_challenge_id"
        const val KEY_DISPLAY_NAME = "reg_complete_display_name"
        const val KEY_TERMS_VERSION = "reg_complete_terms_version"
        const val KEY_PRIVACY_VERSION = "reg_complete_privacy_version"
        const val KEY_PUSH_MARKETING = "reg_complete_push_marketing"
    }
}

