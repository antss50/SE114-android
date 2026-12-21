package vn.edu.uit.nearby.domain.usecase.auth

import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.domain.model.PasswordResetStartResult
import vn.edu.uit.nearby.domain.repository.AuthRepository
import javax.inject.Inject

class ForgotPasswordUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(identifier: String): AppResult<PasswordResetStartResult> =
        authRepository.forgotPassword(identifier)
}

