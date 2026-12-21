package vn.edu.uit.nearby.domain.usecase.auth

import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.domain.model.AuthTokens
import vn.edu.uit.nearby.domain.repository.AuthRepository
import javax.inject.Inject

class LoginUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(identifier: String, password: String): AppResult<AuthTokens> =
        authRepository.login(identifier = identifier, password = password)
}

