package vn.edu.uit.nearby.ui.profile.edit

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
import vn.edu.uit.nearby.core.common.TimeFormatter
import vn.edu.uit.nearby.core.network.PresignedUploader
import vn.edu.uit.nearby.domain.model.UserProfile
import vn.edu.uit.nearby.domain.repository.PaymentRepository
import vn.edu.uit.nearby.domain.usecase.account.ChangeAvatarUseCase
import vn.edu.uit.nearby.domain.usecase.account.RemoveAvatarUseCase
import vn.edu.uit.nearby.domain.usecase.account.ResendEmailVerificationUseCase
import vn.edu.uit.nearby.domain.usecase.account.UpdateDisplayNameUseCase
import vn.edu.uit.nearby.domain.usecase.account.UpdateEmailUseCase
import vn.edu.uit.nearby.domain.usecase.auth.FetchProfileUseCase
import vn.edu.uit.nearby.domain.usecase.auth.ObserveCachedProfileUseCase
import vn.edu.uit.nearby.ui.auth.common.AuthErrorFormatter
import vn.edu.uit.nearby.ui.profile.PayoutInfo
import javax.inject.Inject

private val EMAIL_SHAPE = Regex("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")

/** The detail whose editor is open; one at a time. */
enum class EditableInfo { NAME, EMAIL }

data class EditProfileUiState(
    val profile: UserProfile? = null,
    val payout: PayoutInfo = PayoutInfo.Loading,
    val editing: EditableInfo? = null,
    val emailInput: String = "",
    val emailError: String? = null,
    val isSavingEmail: Boolean = false,
    val isResendingVerification: Boolean = false,
    val displayName: String = "",
    val displayNameError: String? = null,
    val isNameLocked: Boolean = false,
    val nameLockedUntilText: String? = null,
    val isSavingName: Boolean = false,
    val isUploadingAvatar: Boolean = false,
    val isRemovingAvatar: Boolean = false,
    val bannerMessage: String? = null,
    val isBannerError: Boolean = false
)

@HiltViewModel
class EditProfileViewModel @Inject constructor(
    observeCachedProfileUseCase: ObserveCachedProfileUseCase,
    private val fetchProfileUseCase: FetchProfileUseCase,
    private val updateDisplayNameUseCase: UpdateDisplayNameUseCase,
    private val changeAvatarUseCase: ChangeAvatarUseCase,
    private val removeAvatarUseCase: RemoveAvatarUseCase,
    private val updateEmailUseCase: UpdateEmailUseCase,
    private val resendEmailVerificationUseCase: ResendEmailVerificationUseCase,
    private val payments: PaymentRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditProfileUiState())
    val uiState: StateFlow<EditProfileUiState> = _uiState.asStateFlow()

    init {
        val initial = observeCachedProfileUseCase().value
        if (initial != null) {
            applyProfile(initial, overwriteInput = true)
        }
        viewModelScope.launch {
            observeCachedProfileUseCase().collect { cached ->
                if (cached != null) {
                    applyProfile(cached, overwriteInput = _uiState.value.profile == null)
                }
            }
        }
        viewModelScope.launch {
            fetchProfileUseCase()
        }
    }

    /** Called whenever the screen comes back, e.g. after the bank account was saved. */
    fun refreshPayoutAccount() {
        viewModelScope.launch {
            val result = payments.payoutAccount()
            _uiState.update { it.copy(payout = PayoutInfo.from(result, it.payout)) }
        }
    }

    /** Opens the editor with the saved value, or closes it and drops what was typed. */
    fun toggleEditor(info: EditableInfo) = _uiState.update {
        if (it.isSavingName || it.isSavingEmail) return@update it
        it.copy(
            editing = info.takeIf { _ -> it.editing != info },
            displayName = it.profile?.displayName.orEmpty(),
            displayNameError = null,
            emailInput = it.profile?.email.orEmpty(),
            emailError = null,
            bannerMessage = null
        )
    }

    fun onEmailChange(value: String) = _uiState.update {
        it.copy(emailInput = value, emailError = null, bannerMessage = null)
    }

    fun saveEmail() {
        val state = _uiState.value
        if (state.isSavingEmail) return
        val email = state.emailInput.trim()
        val problem = when {
            !EMAIL_SHAPE.matches(email) -> "Vui lòng nhập địa chỉ email hợp lệ."
            email.equals(state.profile?.email, ignoreCase = true) -> "Đây là email hiện tại của bạn."
            else -> null
        }
        if (problem != null) {
            _uiState.update { it.copy(emailError = problem) }
            return
        }
        _uiState.update { it.copy(isSavingEmail = true, emailError = null, bannerMessage = null) }
        viewModelScope.launch {
            when (val result = updateEmailUseCase(email)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        // The cached profile may not have been reloaded, so show the new address now.
                        profile = it.profile?.copy(email = email, emailVerified = false),
                        isSavingEmail = false,
                        editing = null,
                        bannerMessage = "Đã gửi email xác minh tới $email. Mở liên kết trong thư để hoàn tất.",
                        isBannerError = false
                    )
                }
                is AppResult.Error -> _uiState.update {
                    val error = result.error
                    val fieldError = when (error) {
                        DomainError.EmailUnavailable -> "Không dùng được email này."
                        is DomainError.Validation -> error.fieldErrors["email"] ?: "Địa chỉ email không hợp lệ."
                        else -> null
                    }
                    it.copy(
                        isSavingEmail = false,
                        emailError = fieldError,
                        bannerMessage = if (fieldError == null) AuthErrorFormatter.genericMessage(error) else null,
                        isBannerError = fieldError == null
                    )
                }
            }
        }
    }

    fun resendVerificationEmail() {
        if (_uiState.value.isResendingVerification) return
        _uiState.update { it.copy(isResendingVerification = true, bannerMessage = null) }
        viewModelScope.launch {
            val result = resendEmailVerificationUseCase()
            _uiState.update {
                it.copy(
                    isResendingVerification = false,
                    bannerMessage = when (result) {
                        is AppResult.Success -> "Đã gửi lại email xác minh. Vui lòng kiểm tra hộp thư."
                        is AppResult.Error -> AuthErrorFormatter.genericMessage(result.error)
                    },
                    isBannerError = result is AppResult.Error
                )
            }
        }
    }

    fun onDisplayNameChange(value: String) {
        if (_uiState.value.isNameLocked) return
        _uiState.update {
            it.copy(
                displayName = value.take(30),
                displayNameError = null,
                bannerMessage = null
            )
        }
    }

    fun saveDisplayName() {
        val state = _uiState.value
        if (state.isSavingName || state.isNameLocked) return
        val trimmed = state.displayName.trim()
        if (trimmed.length !in 2..30) {
            _uiState.update {
                it.copy(displayNameError = "Tên hiển thị phải từ 2 đến 30 ký tự.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSavingName = true,
                    displayNameError = null,
                    bannerMessage = null
                )
            }
            when (val result = updateDisplayNameUseCase(trimmed)) {
                is AppResult.Success -> {
                    applyProfile(result.data, overwriteInput = true)
                    _uiState.update {
                        it.copy(
                            isSavingName = false,
                            editing = null,
                            bannerMessage = "Đã cập nhật tên hiển thị.",
                            isBannerError = false
                        )
                    }
                }
                is AppResult.Error -> {
                    when (val error = result.error) {
                        is DomainError.NameChangeTooSoon -> {
                            val date = error.nextAllowedAt?.let(TimeFormatter::formatDate)
                            val msg = if (date != null) {
                                "Có thể đổi tên sau $date."
                            } else {
                                "Bạn chỉ có thể đổi tên mỗi 30 ngày một lần."
                            }
                            _uiState.update {
                                it.copy(
                                    isSavingName = false,
                                    isNameLocked = true,
                                    nameLockedUntilText = date,
                                    displayNameError = msg
                                )
                            }
                        }
                        is DomainError.Validation -> {
                            _uiState.update {
                                it.copy(
                                    isSavingName = false,
                                    displayNameError = error.fieldErrors["displayName"]
                                        ?: error.fieldErrors.values.firstOrNull()
                                        ?: "Tên hiển thị không hợp lệ."
                                )
                            }
                        }
                        else -> {
                            _uiState.update {
                                it.copy(
                                    isSavingName = false,
                                    bannerMessage = AuthErrorFormatter.genericMessage(error),
                                    isBannerError = true
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    fun onAvatarSelected(mimeType: String?, bytes: ByteArray?) {
        if (_uiState.value.isUploadingAvatar) return
        if (bytes == null || bytes.isEmpty()) {
            _uiState.update {
                it.copy(
                    bannerMessage = "Không đọc được tệp ảnh đã chọn.",
                    isBannerError = true
                )
            }
            return
        }

        val normalized = PresignedUploader.normalizeContentType(mimeType)
        if (!PresignedUploader.isAllowedImage(normalized, bytes.size.toLong())) {
            _uiState.update {
                it.copy(
                    bannerMessage = "Chỉ nhận JPEG, PNG, WebP tối đa 5 MB.",
                    isBannerError = true
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isUploadingAvatar = true, bannerMessage = null) }
            when (val result = changeAvatarUseCase(normalized, bytes)) {
                is AppResult.Success -> {
                    applyProfile(result.data, overwriteInput = false)
                    _uiState.update {
                        it.copy(
                            isUploadingAvatar = false,
                            bannerMessage = "Đã cập nhật ảnh đại diện.",
                            isBannerError = false
                        )
                    }
                }
                is AppResult.Error -> {
                    val message = when (result.error) {
                        DomainError.InvalidImage -> "Chỉ nhận JPEG, PNG, WebP tối đa 5 MB."
                        DomainError.AvatarNotUploaded,
                        DomainError.InvalidAvatarKey -> "Tải ảnh lên chưa hoàn tất. Vui lòng chọn lại ảnh."
                        else -> AuthErrorFormatter.genericMessage(result.error)
                    }
                    _uiState.update {
                        it.copy(
                            isUploadingAvatar = false,
                            bannerMessage = message,
                            isBannerError = true
                        )
                    }
                }
            }
        }
    }

    fun removeAvatar() {
        if (_uiState.value.isRemovingAvatar) return
        viewModelScope.launch {
            _uiState.update { it.copy(isRemovingAvatar = true, bannerMessage = null) }
            when (val result = removeAvatarUseCase()) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isRemovingAvatar = false,
                            profile = it.profile?.copy(avatarUrl = null),
                            bannerMessage = "Đã xoá ảnh đại diện.",
                            isBannerError = false
                        )
                    }
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isRemovingAvatar = false,
                            bannerMessage = AuthErrorFormatter.genericMessage(result.error),
                            isBannerError = true
                        )
                    }
                }
            }
        }
    }

    private fun applyProfile(profile: UserProfile, overwriteInput: Boolean) {
        val allowedAt = profile.displayNameChangeAllowedAt
        val lockedUntil = allowedAt?.takeIf { it.isNotBlank() }?.let(TimeFormatter::formatDate)
        _uiState.update { current ->
            current.copy(
                profile = profile,
                displayName = if (overwriteInput) profile.displayName else current.displayName,
                isNameLocked = lockedUntil != null,
                nameLockedUntilText = lockedUntil
            )
        }
    }
}

