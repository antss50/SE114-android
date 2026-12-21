package vn.edu.uit.nearby.domain.usecase.auth

import kotlinx.coroutines.flow.StateFlow
import vn.edu.uit.nearby.domain.model.UserProfile
import vn.edu.uit.nearby.domain.repository.AuthRepository
import javax.inject.Inject

class ObserveCachedProfileUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    operator fun invoke(): StateFlow<UserProfile?> = authRepository.observeCachedProfile()
}

