package vn.edu.uit.nearby.ui.auth.forgot

import androidx.lifecycle.SavedStateHandle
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
import vn.edu.uit.nearby.domain.model.PasswordCheckResult
import vn.edu.uit.nearby.domain.model.PasswordValidator
import vn.edu.uit.nearby.domain.usecase.auth.ResetPasswordUseCase
import vn.edu.uit.nearby.ui.auth.common.AuthErrorFormatter
import javax.inject.Inject

data class ResetPasswordUiState(
    val resetToken: String = "",
    val newPassword: String = "",
    val confirmPassword: String = "",
    val passwordCheck: PasswordCheckResult = PasswordValidator.check(""),
    val newPasswordError: String? = null,
    val confirmPasswordError: String? = null,
    val passwordViolations: List<String> = emptyList(),
    val bannerMessage: String? = null,
    val isSubmitting: Boolean = false
) {
    val canSubmit: Boolean
        get() = !isSubmitting &&
            resetToken.isNotBlank() &&
            newPassword.isNotEmpty() &&
            confirmPassword.isNotEmpty()
}

sealed interface ResetPasswordNavEvent {
    data class ToLoginSuccess(val message: String) : ResetPasswordNavEvent
    data class BackToForgotStep(val message: String) : ResetPasswordNavEvent
}

@HiltViewModel
class ResetPasswordViewModel @Inject constructor(
    private val resetPasswordUseCase: ResetPasswordUseCase,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ResetPasswordUiState(
            resetToken = savedStateHandle.get<String>(KEY_RESET_TOKEN).orEmpty()
        )
    )
    val uiState: StateFlow<ResetPasswordUiState> = _uiState.asStateFlow()

    private val _navEvents = MutableSharedFlow<ResetPasswordNavEvent>(extraBufferCapacity = 1)
    val navEvents: SharedFlow<ResetPasswordNavEvent> = _navEvents.asSharedFlow()

    fun initialize(resetToken: String) {
        val current = _uiState.value.resetToken
        val effective = current.ifBlank { resetToken }
        if (effective.isNotBlank()) {
            savedStateHandle[KEY_RESET_TOKEN] = effective
            _uiState.update { it.copy(resetToken = effective) }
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

    fun onConfirmPasswordChange(value: String) {
        _uiState.update {
            it.copy(
                confirmPassword = value,
                confirmPasswordError = null,
                bannerMessage = null
            )
        }
    }

    fun submit() {
        val current = _uiState.value
        if (current.isSubmitting) return

        if (current.resetToken.isBlank()) {
            viewModelScope.launch {
                _navEvents.emit(
                    ResetPasswordNavEvent.BackToForgotStep(
                        "Liên kết đặt lại mật khẩu không hợp lệ hoặc đã hết hạn."
                    )
                )
            }
            return
        }

        if (current.newPassword != current.confirmPassword) {
            _uiState.update {
                it.copy(confirmPasswordError = "Mật khẩu xác nhận không khớp")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSubmitting = true,
                    newPasswordError = null,
                    confirmPasswordError = null,
                    passwordViolations = emptyList(),
                    bannerMessage = null
                )
            }

            when (val result = resetPasswordUseCase(current.resetToken, current.newPassword)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            newPassword = "",
                            confirmPassword = ""
                        )
                    }
                    _navEvents.emit(
                        ResetPasswordNavEvent.ToLoginSuccess(
                            "Đặt lại mật khẩu thành công. Vui lòng đăng nhập lại."
                        )
                    )
                }
                is AppResult.Error -> {
                    when (val error = result.error) {
                        is DomainError.WeakPassword -> {
                            _uiState.update {
                                it.copy(
                                    isSubmitting = false,
                                    newPasswordError = "Mật khẩu chưa đạt yêu cầu",
                                    passwordViolations = error.violations
                                )
                            }
                        }
                        DomainError.ResetTokenInvalid -> {
                            _uiState.update { it.copy(isSubmitting = false) }
                            _navEvents.emit(
                                ResetPasswordNavEvent.BackToForgotStep(
                                    AuthErrorFormatter.genericMessage(error)
                                )
                            )
                        }
                        is DomainError.Validation -> {
                            _uiState.update {
                                it.copy(
                                    isSubmitting = false,
                                    newPasswordError = error.fieldErrors["newPassword"],
                                    bannerMessage = if (!error.fieldErrors.containsKey("newPassword")) {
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
            }
        }
    }

    companion object {
        const val KEY_RESET_TOKEN = "reset_token"
    }
}

