package vn.edu.uit.nearby.domain.usecase.auth

import vn.edu.uit.nearby.domain.model.SessionRestoreResult
import vn.edu.uit.nearby.domain.repository.AuthRepository
import javax.inject.Inject

class RestoreSessionUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(): SessionRestoreResult = authRepository.restoreSession()
}

