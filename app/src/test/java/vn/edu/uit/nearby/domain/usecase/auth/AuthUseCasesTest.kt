package vn.edu.uit.nearby.domain.usecase.auth

import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.data.repository.FakeAuthRepository
import vn.edu.uit.nearby.domain.model.SessionRestoreResult

class AuthUseCasesTest {

    private val repo = FakeAuthRepository()

    @Test
    fun `every auth use case delegates to AuthRepository`() = runTest {
        val profile = FakeAuthRepository.defaultProfile()
        repo.restoreResult = SessionRestoreResult.Authenticated(profile)

        assertEquals(SessionRestoreResult.Authenticated(profile), RestoreSessionUseCase(repo)())
        assertEquals(repo.sendOtpResult, SendRegistrationOtpUseCase(repo)("0912345678"))
        assertEquals(
            repo.registerResult,
            RegisterUseCase(repo)(
                "0912345678", "ch-1", "123456", "Secret123", "An", "1.0", "1.0", false
            )
        )
        assertEquals(repo.loginResult, LoginUseCase(repo)("0912345678", "Secret123"))
        assertEquals(repo.refreshResult, RefreshSessionUseCase(repo)())
        assertEquals(repo.forgotResult, ForgotPasswordUseCase(repo)("0912345678"))
        assertEquals(repo.verifyResetOtpResult, VerifyResetOtpUseCase(repo)("ch-1", "0912345678", "123456"))
        assertEquals(AppResult.Success(Unit), ResetPasswordUseCase(repo)("rt-1", "NewSecret123"))
        assertEquals(AppResult.Success(profile), FetchProfileUseCase(repo)())
        assertEquals(profile, ObserveCachedProfileUseCase(repo)().value)

        LogoutUseCase(repo)()
        assertEquals(1, repo.logoutCalledCount)
    }
}

