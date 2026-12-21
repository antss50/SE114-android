package vn.edu.uit.nearby.ui.auth.splash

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
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import vn.edu.uit.nearby.data.repository.FakeAuthRepository
import vn.edu.uit.nearby.domain.model.SessionRestoreResult
import vn.edu.uit.nearby.domain.usecase.auth.RestoreSessionUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class SplashViewModelTest {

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

    @Test
    fun `navigates to Home when session restores`() = runTest(testDispatcher) {
        repo.restoreResult = SessionRestoreResult.Authenticated(FakeAuthRepository.defaultProfile())
        val viewModel = SplashViewModel(RestoreSessionUseCase(repo))

        viewModel.navEvents.test {
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(SplashNavEvent.ToHome, awaitItem())
        }
    }

    @Test
    fun `navigates to Login when unauthenticated`() = runTest(testDispatcher) {
        repo.restoreResult = SessionRestoreResult.Unauthenticated
        val viewModel = SplashViewModel(RestoreSessionUseCase(repo))

        viewModel.navEvents.test {
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(SplashNavEvent.ToLogin, awaitItem())
        }
    }

    @Test
    fun `navigates to Sanction when account is suspended or banned`() = runTest(testDispatcher) {
        repo.restoreResult = SessionRestoreResult.Sanctioned("Spam", "2026-12-20T00:00:00Z", false)
        val viewModel = SplashViewModel(RestoreSessionUseCase(repo))

        viewModel.navEvents.test {
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(
                SplashNavEvent.ToSanction("Spam", "2026-12-20T00:00:00Z", false),
                awaitItem()
            )
        }
    }

    @Test
    fun `shows network retry on NetworkError and retries cleanly`() = runTest(testDispatcher) {
        repo.restoreResult = SessionRestoreResult.NetworkError
        val viewModel = SplashViewModel(RestoreSessionUseCase(repo))

        testDispatcher.scheduler.advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isLoading)
        assertTrue(viewModel.uiState.value.showNetworkRetry)

        repo.restoreResult = SessionRestoreResult.Authenticated(FakeAuthRepository.defaultProfile())
        viewModel.navEvents.test {
            viewModel.restoreSession()
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(SplashNavEvent.ToHome, awaitItem())
        }
    }
}

