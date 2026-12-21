package vn.edu.uit.nearby.domain.usecase.auth

import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.domain.model.RegistrationResult
import vn.edu.uit.nearby.domain.repository.AuthRepository
import javax.inject.Inject

class RegisterUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(
        phone: String,
        challengeId: String,
        otp: String,
        password: String,
        displayName: String,
        termsVersion: String?,
        privacyVersion: String?,
        pushMarketing: Boolean?
    ): AppResult<RegistrationResult> = authRepository.register(
        phone = phone,
        challengeId = challengeId,
        otp = otp,
        password = password,
        displayName = displayName,
        termsVersion = termsVersion,
        privacyVersion = privacyVersion,
        pushMarketing = pushMarketing
    )
}

