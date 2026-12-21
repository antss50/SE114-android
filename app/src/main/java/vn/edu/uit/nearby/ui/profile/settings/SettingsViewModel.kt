package vn.edu.uit.nearby.ui.profile.settings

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
import vn.edu.uit.nearby.core.common.TimeFormatter
import vn.edu.uit.nearby.domain.model.PasswordCheckResult
import vn.edu.uit.nearby.domain.model.PasswordValidator
import vn.edu.uit.nearby.domain.model.UserConsentItem
import vn.edu.uit.nearby.domain.model.UserProfile
import vn.edu.uit.nearby.domain.usecase.account.ChangePasswordUseCase
import vn.edu.uit.nearby.domain.usecase.account.DeleteAccountUseCase
import vn.edu.uit.nearby.domain.usecase.account.GetConsentsUseCase
import vn.edu.uit.nearby.domain.usecase.account.GetLocationConsentUseCase
import vn.edu.uit.nearby.domain.usecase.account.GrantLocationConsentUseCase
import vn.edu.uit.nearby.domain.usecase.account.ResendEmailVerificationUseCase
import vn.edu.uit.nearby.domain.usecase.account.SetPushMarketingConsentUseCase
import vn.edu.uit.nearby.domain.usecase.account.UpdateEmailUseCase
import vn.edu.uit.nearby.domain.usecase.account.VerifyEmailUseCase
import vn.edu.uit.nearby.domain.usecase.account.WithdrawLocationConsentUseCase
import vn.edu.uit.nearby.domain.usecase.auth.FetchProfileUseCase
import vn.edu.uit.nearby.domain.usecase.auth.ObserveCachedProfileUseCase
import vn.edu.uit.nearby.ui.auth.common.AuthErrorFormatter
import javax.inject.Inject

data class SettingsUiState(
    val profile: UserProfile? = null,
    val consents: List<UserConsentItem> = emptyList(),
    val locationConsentGranted: Boolean = false,
    val locationTermsVersion: String = "1.0",
    val pushMarketingGranted: Boolean = false,
    val isLoadingConsents: Boolean = false,
    val isUpdatingConsent: Boolean = false,
    // Change password
    val currentPassword: String = "",
    val newPassword: String = "",
    val passwordCheck: PasswordCheckResult = PasswordValidator.check(""),
    val currentPasswordError: String? = null,
    val newPasswordError: String? = null,
    val passwordViolations: List<String> = emptyList(),
    val isChangingPassword: Boolean = false,
    // Email
    val emailInput: String = "",
    val emailError: String? = null,
    val isSavingEmail: Boolean = false,
    val isResendingVerification: Boolean = false,
    val isVerifyingEmailToken: Boolean = false,
    val showResendFromInvalidToken: Boolean = false,
    // Delete account
    val showDeleteDialog: Boolean = false,
    val deletePassword: String = "",
    val deletePasswordError: String? = null,
    val deletionBlockers: List<String> = emptyList(),
    val isDeletingAccount: Boolean = false,
    // Feedback
    val bannerMessage: String? = null,
    val isBannerError: Boolean = false
)

sealed interface SettingsNavEvent {
    data class AccountDeletedToLogin(val message: String) : SettingsNavEvent
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    observeCachedProfileUseCase: ObserveCachedProfileUseCase,
    private val fetchProfileUseCase: FetchProfileUseCase,
    private val changePasswordUseCase: ChangePasswordUseCase,
    private val updateEmailUseCase: UpdateEmailUseCase,
    private val resendEmailVerificationUseCase: ResendEmailVerificationUseCase,
    private val verifyEmailUseCase: VerifyEmailUseCase,
    private val getConsentsUseCase: GetConsentsUseCase,
    private val getLocationConsentUseCase: GetLocationConsentUseCase,
    private val grantLocationConsentUseCase: GrantLocationConsentUseCase,
    private val withdrawLocationConsentUseCase: WithdrawLocationConsentUseCase,
    private val setPushMarketingConsentUseCase: SetPushMarketingConsentUseCase,
    private val deleteAccountUseCase: DeleteAccountUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SettingsUiState(
            profile = observeCachedProfileUseCase().value,
            emailInput = observeCachedProfileUseCase().value?.email.orEmpty()
        )
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val _navEvents = MutableSharedFlow<SettingsNavEvent>(extraBufferCapacity = 1)
    val navEvents: SharedFlow<SettingsNavEvent> = _navEvents.asSharedFlow()

    private var lastVerifiedToken: String? = null

    init {
        viewModelScope.launch {
            observeCachedProfileUseCase().collect { cached ->
                _uiState.update { state ->
                    state.copy(
                        profile = cached,
                        emailInput = if (state.emailInput.isBlank()) cached?.email.orEmpty() else state.emailInput
                    )
                }
            }
        }
        refreshAll()
    }

    fun refreshAll() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingConsents = true) }
            fetchProfileUseCase()
            loadConsentsInternal()
            _uiState.update { it.copy(isLoadingConsents = false) }
        }
    }

    fun verifyEmailTokenIfNeeded(token: String?) {
        val clean = token?.trim().orEmpty()
        if (clean.isEmpty() || clean == lastVerifiedToken) return
        lastVerifiedToken = clean
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isVerifyingEmailToken = true,
                    showResendFromInvalidToken = false,
                    bannerMessage = null
                )
            }
            when (val result = verifyEmailUseCase(clean)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isVerifyingEmailToken = false,
                            bannerMessage = "Email của bạn đã được xác minh thành công.",
                            isBannerError = false
                        )
                    }
                }
                is AppResult.Error -> {
                    val isInvalidToken = result.error is DomainError.InvalidVerificationToken
                    _uiState.update {
                        it.copy(
                            isVerifyingEmailToken = false,
                            showResendFromInvalidToken = isInvalidToken,
                            bannerMessage = AuthErrorFormatter.genericMessage(result.error),
                            isBannerError = true
                        )
                    }
                }
            }
        }
    }

    fun onCurrentPasswordChange(value: String) {
        _uiState.update {
            it.copy(currentPassword = value, currentPasswordError = null, bannerMessage = null)
        }
    }

    fun onNewPasswordChange(value: String) {
        _uiState.update {
            it.copy(
                newPassword = value,
                passwordCheck = PasswordValidator.check(value),
                newPasswordError = null,
                passwordViolations = emptyList(),
                bannerMessage = null
            )
        }
    }

    fun submitChangePassword() {
        val state = _uiState.value
        if (state.isChangingPassword) return
        if (state.currentPassword.isBlank()) {
            _uiState.update { it.copy(currentPasswordError = "Vui lòng nhập mật khẩu hiện tại.") }
            return
        }
        if (!state.passwordCheck.isValid) {
            _uiState.update {
                it.copy(newPasswordError = "Mật khẩu mới cần tối thiểu 8 ký tự, gồm cả chữ và số.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isChangingPassword = true,
                    currentPasswordError = null,
                    newPasswordError = null,
                    passwordViolations = emptyList(),
                    bannerMessage = null
                )
            }
            when (val result = changePasswordUseCase(state.currentPassword, state.newPassword)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isChangingPassword = false,
                            currentPassword = "",
                            newPassword = "",
                            passwordCheck = PasswordValidator.check(""),
                            bannerMessage = "Đã đổi mật khẩu. Các thiết bị khác đã được đăng xuất.",
                            isBannerError = false
                        )
                    }
                }
                is AppResult.Error -> {
                    when (val error = result.error) {
                        DomainError.CurrentPasswordInvalid -> _uiState.update {
                            it.copy(
                                isChangingPassword = false,
                                currentPasswordError = "Mật khẩu hiện tại không đúng."
                            )
                        }
                        DomainError.PasswordReused -> _uiState.update {
                            it.copy(
                                isChangingPassword = false,
                                newPasswordError = "Mật khẩu mới phải khác mật khẩu hiện tại."
                            )
                        }
                        is DomainError.WeakPassword -> _uiState.update {
                            it.copy(
                                isChangingPassword = false,
                                newPasswordError = "Mật khẩu chưa đạt yêu cầu bảo mật.",
                                passwordViolations = error.violations
                            )
                        }
                        is DomainError.Validation -> _uiState.update {
                            it.copy(
                                isChangingPassword = false,
                                currentPasswordError = error.fieldErrors["currentPassword"],
                                newPasswordError = error.fieldErrors["newPassword"]
                                    ?: error.fieldErrors.values.firstOrNull()
                            )
                        }
                        else -> _uiState.update {
                            it.copy(
                                isChangingPassword = false,
                                bannerMessage = AuthErrorFormatter.genericMessage(error),
                                isBannerError = true
                            )
                        }
                    }
                }
            }
        }
    }

    fun onEmailInputChange(value: String) {
        _uiState.update { it.copy(emailInput = value, emailError = null, bannerMessage = null) }
    }

    fun submitUpdateEmail() {
        val state = _uiState.value
        if (state.isSavingEmail) return
        val trimmed = state.emailInput.trim()
        if (trimmed.isBlank() || !trimmed.contains("@")) {
            _uiState.update { it.copy(emailError = "Vui lòng nhập địa chỉ email hợp lệ.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSavingEmail = true, emailError = null, bannerMessage = null) }
            when (val result = updateEmailUseCase(trimmed)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSavingEmail = false,
                            bannerMessage = "Đã gửi email xác minh tới $trimmed.",
                            isBannerError = false
                        )
                    }
                }
                is AppResult.Error -> {
                    when (val error = result.error) {
                        DomainError.EmailUnavailable -> _uiState.update {
                            it.copy(
                                isSavingEmail = false,
                                emailError = "Không dùng được email này."
                            )
                        }
                        is DomainError.Validation -> _uiState.update {
                            it.copy(
                                isSavingEmail = false,
                                emailError = error.fieldErrors["email"]
                                    ?: error.fieldErrors.values.firstOrNull()
                            )
                        }
                        else -> _uiState.update {
                            it.copy(
                                isSavingEmail = false,
                                bannerMessage = AuthErrorFormatter.genericMessage(error),
                                isBannerError = true
                            )
                        }
                    }
                }
            }
        }
    }

    fun resendVerificationEmail() {
        if (_uiState.value.isResendingVerification) return
        viewModelScope.launch {
            _uiState.update { it.copy(isResendingVerification = true, bannerMessage = null) }
            when (val result = resendEmailVerificationUseCase()) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isResendingVerification = false,
                            showResendFromInvalidToken = false,
                            bannerMessage = "Đã yêu cầu gửi lại email xác minh. Vui lòng kiểm tra hộp thư.",
                            isBannerError = false
                        )
                    }
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isResendingVerification = false,
                            bannerMessage = AuthErrorFormatter.genericMessage(result.error),
                            isBannerError = true
                        )
                    }
                }
            }
        }
    }

    fun toggleLocationConsent(enabled: Boolean) {
        if (_uiState.value.isUpdatingConsent) return
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingConsent = true, bannerMessage = null) }
            val result = if (enabled) {
                grantLocationConsentUseCase(_uiState.value.locationTermsVersion)
            } else {
                withdrawLocationConsentUseCase()
            }
            when (result) {
                is AppResult.Success -> {
                    loadConsentsInternal()
                    _uiState.update {
                        it.copy(
                            isUpdatingConsent = false,
                            bannerMessage = if (enabled) {
                                "Đã bật đồng ý sử dụng vị trí chính xác."
                            } else {
                                "Đã rút lại đồng ý vị trí. Các tính năng giao dịch sẽ tạm bị hạn chế."
                            },
                            isBannerError = false
                        )
                    }
                }
                is AppResult.Error -> {
                    if (result.error is DomainError.OutdatedTermsVersion) {
                        loadConsentsInternal()
                    }
                    _uiState.update {
                        it.copy(
                            isUpdatingConsent = false,
                            bannerMessage = AuthErrorFormatter.genericMessage(result.error),
                            isBannerError = true
                        )
                    }
                }
            }
        }
    }

    fun togglePushMarketing(enabled: Boolean) {
        if (_uiState.value.isUpdatingConsent) return
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingConsent = true, bannerMessage = null) }
            when (val result = setPushMarketingConsentUseCase(enabled)) {
                is AppResult.Success -> {
                    loadConsentsInternal()
                    _uiState.update { it.copy(isUpdatingConsent = false) }
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isUpdatingConsent = false,
                            bannerMessage = AuthErrorFormatter.genericMessage(result.error),
                            isBannerError = true
                        )
                    }
                }
            }
        }
    }

    fun openDeleteAccountDialog() {
        _uiState.update {
            it.copy(
                showDeleteDialog = true,
                deletePassword = "",
                deletePasswordError = null,
                deletionBlockers = emptyList()
            )
        }
    }

    fun dismissDeleteAccountDialog() {
        _uiState.update { it.copy(showDeleteDialog = false) }
    }

    fun onDeletePasswordChange(value: String) {
        _uiState.update { it.copy(deletePassword = value, deletePasswordError = null) }
    }

    fun confirmDeleteAccount() {
        val state = _uiState.value
        if (state.isDeletingAccount) return
        if (state.deletePassword.isBlank()) {
            _uiState.update { it.copy(deletePasswordError = "Vui lòng nhập mật khẩu để xác nhận.") }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isDeletingAccount = true,
                    deletePasswordError = null,
                    deletionBlockers = emptyList()
                )
            }
            when (val result = deleteAccountUseCase(state.deletePassword)) {
                is AppResult.Success -> {
                    val formattedDate = TimeFormatter.formatDateTime(result.data.deleteAfter)
                    _uiState.update { it.copy(isDeletingAccount = false, showDeleteDialog = false) }
                    _navEvents.emit(
                        SettingsNavEvent.AccountDeletedToLogin(
                            "Tài khoản sẽ bị xoá vào $formattedDate. Đăng nhập lại trước thời điểm này để huỷ."
                        )
                    )
                }
                is AppResult.Error -> {
                    when (val error = result.error) {
                        DomainError.CurrentPasswordInvalid -> _uiState.update {
                            it.copy(
                                isDeletingAccount = false,
                                deletePasswordError = "Mật khẩu không đúng."
                            )
                        }
                        is DomainError.AccountDeletionBlocked -> _uiState.update {
                            it.copy(
                                isDeletingAccount = false,
                                deletionBlockers = error.blockers
                            )
                        }
                        else -> _uiState.update {
                            it.copy(
                                isDeletingAccount = false,
                                deletePasswordError = AuthErrorFormatter.genericMessage(error)
                            )
                        }
                    }
                }
            }
        }
    }

    private suspend fun loadConsentsInternal() {
        val consentsResult = getConsentsUseCase()
        val locationResult = getLocationConsentUseCase()
        _uiState.update { state ->
            val consentsList = (consentsResult as? AppResult.Success)?.data ?: state.consents
            val locationConsent = (locationResult as? AppResult.Success)?.data
            val marketingGranted = consentsList
                .firstOrNull { it.purpose == "PUSH_MARKETING" }
                ?.granted
                ?: state.pushMarketingGranted
            state.copy(
                consents = consentsList,
                locationConsentGranted = locationConsent?.granted ?: state.locationConsentGranted,
                locationTermsVersion = locationConsent?.currentTermsVersion ?: state.locationTermsVersion,
                pushMarketingGranted = marketingGranted
            )
        }
    }
}

