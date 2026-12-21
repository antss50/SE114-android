package vn.edu.uit.nearby.ui.auth.forgot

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
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.data.repository.FakeAuthRepository
import vn.edu.uit.nearby.domain.model.PasswordResetStartResult
import vn.edu.uit.nearby.domain.usecase.auth.ForgotPasswordUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class ForgotPasswordViewModelTest {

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

    private fun createViewModel() = ForgotPasswordViewModel(
        forgotPasswordUseCase = ForgotPasswordUseCase(repo),
        savedStateHandle = SavedStateHandle(),
        defaultDispatcher = testDispatcher
    )

    @Test
    fun `SMS channel navigates to OTP verification`() = runTest(testDispatcher) {
        repo.forgotResult = AppResult.Success(PasswordResetStartResult.Sms("ch-r1", 300L, 60L))
        val viewModel = createViewModel()
        viewModel.onIdentifierChange("0912345678")

        viewModel.navEvents.test {
            viewModel.submit()
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(
                ForgotPasswordNavEvent.ToOtpVerify("0912 345 678", "ch-r1", 60L),
                awaitItem()
            )
        }
    }

    @Test
    fun `EMAIL channel displays check inbox state`() = runTest(testDispatcher) {
        repo.forgotResult = AppResult.Success(PasswordResetStartResult.Email)
        val viewModel = createViewModel()
        viewModel.onIdentifierChange("an@example.com")

        viewModel.submit()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("an@example.com", viewModel.uiState.value.emailSentTo)
    }

    @Test
    fun `handles INVALID_PHONE, SMS_UNAVAILABLE, and OTP_RATE_LIMITED`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        viewModel.onIdentifierChange("bad")

        repo.forgotResult = AppResult.Error(DomainError.InvalidPhone)
        viewModel.submit()
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.identifierError)

        repo.forgotResult = AppResult.Error(DomainError.SmsUnavailable)
        viewModel.submit()
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals("Không gửi được SMS, thử lại sau", viewModel.uiState.value.bannerMessage)

        repo.forgotResult = AppResult.Error(DomainError.RateLimited(5L))
        viewModel.submit()
        testDispatcher.scheduler.runCurrent()
        assertEquals(5L, viewModel.uiState.value.rateLimitRemainingSeconds)
        testDispatcher.scheduler.advanceTimeBy(5_000L)
        testDispatcher.scheduler.runCurrent()
        assertEquals(0L, viewModel.uiState.value.rateLimitRemainingSeconds)
    }

    @Test
    fun `applyInitialArgs, blank submit, and VALIDATION_FAILED update state cleanly`() =
        runTest(testDispatcher) {
            val viewModel = createViewModel()
            viewModel.submit()
            assertNotNull(viewModel.uiState.value.identifierError)

            viewModel.applyInitialArgs("0912 345 678", "Phiên hết hạn")
            assertEquals("0912 345 678", viewModel.uiState.value.identifier)
            assertEquals("Phiên hết hạn", viewModel.uiState.value.bannerMessage)

            repo.forgotResult = AppResult.Error(DomainError.Validation(mapOf("identifier" to "Không hợp lệ")))
            viewModel.submit()
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals("Không hợp lệ", viewModel.uiState.value.identifierError)
        }
}

