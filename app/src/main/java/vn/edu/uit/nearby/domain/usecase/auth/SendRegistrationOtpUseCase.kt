package vn.edu.uit.nearby.domain.usecase.auth

import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.domain.model.OtpChallenge
import vn.edu.uit.nearby.domain.repository.AuthRepository
import javax.inject.Inject

class SendRegistrationOtpUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(phone: String): AppResult<OtpChallenge> =
        authRepository.sendRegistrationOtp(phone)
}

