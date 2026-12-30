package vn.edu.uit.nearby.domain.usecase.auth

import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.domain.repository.AuthRepository
import javax.inject.Inject

class ResetPasswordUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(resetToken: String, newPassword: String): AppResult<Unit> =
        authRepository.resetPassword(resetToken = resetToken, newPassword = newPassword)
}

