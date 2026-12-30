package vn.edu.uit.nearby.ui.auth.login

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.data.repository.FakeAuthRepository
import vn.edu.uit.nearby.domain.usecase.auth.FetchProfileUseCase
import vn.edu.uit.nearby.domain.usecase.auth.LoginUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repo: FakeAuthRepository

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repo = FakeAuthRepository()
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): LoginViewModel = LoginViewModel(
        loginUseCase = LoginUseCase(repo),
        fetchProfileUseCase = FetchProfileUseCase(repo),
        savedStateHandle = SavedStateHandle(),
        defaultDispatcher = testDispatcher
    )

    @Test
    fun `happy path login navigates to Home and clears password`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        viewModel.onIdentifierChange("0912345678")
        viewModel.onPasswordChange("Secret123")

        viewModel.navEvents.test {
            viewModel.submit()
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(LoginNavEvent.ToHome, awaitItem())
            assertEquals("", viewModel.uiState.value.password)
        }
    }

    @Test
    fun `INVALID_CREDENTIALS shows generic error banner`() = runTest(testDispatcher) {
        repo.loginResult = AppResult.Error(DomainError.InvalidCredentials)
        val viewModel = createViewModel()
        viewModel.onIdentifierChange("0912345678")
        viewModel.onPasswordChange("Wrong123")

        viewModel.submit()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Số điện thoại, email hoặc mật khẩu không đúng.", viewModel.uiState.value.bannerMessage)
        assertFalse(viewModel.uiState.value.isSubmitting)
    }

    @Test
    fun `INVALID_PHONE sets identifier field error`() = runTest(testDispatcher) {
        repo.loginResult = AppResult.Error(DomainError.InvalidPhone)
        val viewModel = createViewModel()
        viewModel.onIdentifierChange("bad")
        viewModel.onPasswordChange("Secret123")

        viewModel.submit()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Số điện thoại hoặc email không hợp lệ", viewModel.uiState.value.identifierError)
    }

    @Test
    fun `LOGIN_LOCKED disables submit and counts down`() = runTest(testDispatcher) {
        repo.loginResult = AppResult.Error(DomainError.LoginLocked(3L))
        val viewModel = createViewModel()
        viewModel.onIdentifierChange("0912345678")
        viewModel.onPasswordChange("Secret123")

        viewModel.submit()
        testDispatcher.scheduler.runCurrent()

        assertEquals(3L, viewModel.uiState.value.lockoutRemainingSeconds)
        assertFalse(viewModel.uiState.value.canSubmit)

        testDispatcher.scheduler.advanceTimeBy(3_000L)
        testDispatcher.scheduler.runCurrent()

        assertEquals(0L, viewModel.uiState.value.lockoutRemainingSeconds)
        assertTrue(viewModel.uiState.value.canSubmit)
    }

    @Test
    fun `ACCOUNT_SUSPENDED and ACCOUNT_BANNED navigate to Sanction`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        viewModel.onIdentifierChange("0912345678")
        viewModel.onPasswordChange("Secret123")

        repo.loginResult = AppResult.Error(DomainError.AccountSuspended("Spam", "2026-12-20T00:00:00Z"))
        viewModel.navEvents.test {
            viewModel.submit()
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(LoginNavEvent.ToSanction("Spam", "2026-12-20T00:00:00Z", false), awaitItem())

            repo.loginResult = AppResult.Error(DomainError.AccountBanned("Fraud"))
            viewModel.submit()
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(LoginNavEvent.ToSanction("Fraud", null, true), awaitItem())
        }
    }

    @Test
    fun `VALIDATION_FAILED maps field errors`() = runTest(testDispatcher) {
        repo.loginResult = AppResult.Error(
            DomainError.Validation(mapOf("identifier" to "Trống", "password" to "Ngắn"))
        )
        val viewModel = createViewModel()
        viewModel.onIdentifierChange("x")
        viewModel.onPasswordChange("y")

        viewModel.submit()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Trống", viewModel.uiState.value.identifierError)
        assertEquals("Ngắn", viewModel.uiState.value.passwordError)
        assertNull(viewModel.uiState.value.bannerMessage)

        val emptyVm = createViewModel()
        emptyVm.submit()
        assertNotNull(emptyVm.uiState.value.identifierError)
    }
}

