package vn.edu.uit.nearby.domain.usecase.auth

import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.domain.model.PasswordResetToken
import vn.edu.uit.nearby.domain.repository.AuthRepository
import javax.inject.Inject

class VerifyResetOtpUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(
        challengeId: String,
        phone: String,
        otp: String
    ): AppResult<PasswordResetToken> = authRepository.verifyResetOtp(
        challengeId = challengeId,
        phone = phone,
        otp = otp
    )
}

