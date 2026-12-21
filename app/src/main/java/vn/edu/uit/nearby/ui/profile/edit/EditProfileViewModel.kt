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
import vn.edu.uit.nearby.domain.usecase.account.ChangeAvatarUseCase
import vn.edu.uit.nearby.domain.usecase.account.RemoveAvatarUseCase
import vn.edu.uit.nearby.domain.usecase.account.UpdateDisplayNameUseCase
import vn.edu.uit.nearby.domain.usecase.auth.FetchProfileUseCase
import vn.edu.uit.nearby.domain.usecase.auth.ObserveCachedProfileUseCase
import vn.edu.uit.nearby.ui.auth.common.AuthErrorFormatter
import javax.inject.Inject

data class EditProfileUiState(
    val profile: UserProfile? = null,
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
    private val removeAvatarUseCase: RemoveAvatarUseCase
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

