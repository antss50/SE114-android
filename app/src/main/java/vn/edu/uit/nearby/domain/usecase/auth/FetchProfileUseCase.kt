package vn.edu.uit.nearby.domain.usecase.auth

import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.domain.model.UserProfile
import vn.edu.uit.nearby.domain.repository.AuthRepository
import javax.inject.Inject

class FetchProfileUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(): AppResult<UserProfile> = authRepository.fetchCurrentProfile()
}

