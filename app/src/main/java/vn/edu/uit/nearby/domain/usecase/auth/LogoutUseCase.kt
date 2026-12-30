package vn.edu.uit.nearby.domain.usecase.auth

import vn.edu.uit.nearby.domain.repository.AuthRepository
import javax.inject.Inject

class LogoutUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke() = authRepository.logout()
}

