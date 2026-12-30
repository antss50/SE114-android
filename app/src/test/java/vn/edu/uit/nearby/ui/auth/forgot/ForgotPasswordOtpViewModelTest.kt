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
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.data.repository.FakeAuthRepository
import vn.edu.uit.nearby.domain.model.PasswordResetStartResult
import vn.edu.uit.nearby.domain.model.PasswordResetToken
import vn.edu.uit.nearby.domain.usecase.auth.ForgotPasswordUseCase
import vn.edu.uit.nearby.domain.usecase.auth.VerifyResetOtpUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class ForgotPasswordOtpViewModelTest {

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

    private fun createViewModel() = ForgotPasswordOtpViewModel(
        verifyResetOtpUseCase = VerifyResetOtpUseCase(repo),
        forgotPasswordUseCase = ForgotPasswordUseCase(repo),
        savedStateHandle = SavedStateHandle(),
        defaultDispatcher = testDispatcher
    ).apply {
        initialize("0912 345 678", "ch-1", 2L)
    }

    @Test
    fun `valid OTP navigates to ResetPassword with resetToken`() = runTest(testDispatcher) {
        repo.verifyResetOtpResult = AppResult.Success(PasswordResetToken("rt-99", "2026-12-10T00:00:00Z"))
        val viewModel = createViewModel()
        viewModel.onOtpChange("123456")

        viewModel.navEvents.test {
            viewModel.submit()
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(ForgotPasswordOtpNavEvent.ToResetPassword("rt-99"), awaitItem())
        }
    }

    @Test
    fun `handles OTP_INVALID and OTP_ATTEMPTS_EXCEEDED`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        viewModel.onOtpChange("111111")

        repo.verifyResetOtpResult = AppResult.Error(DomainError.OtpInvalid(2))
        viewModel.submit()
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals("Mã sai, còn 2 lần", viewModel.uiState.value.otpError)

        repo.verifyResetOtpResult = AppResult.Error(DomainError.OtpAttemptsExceeded)
        viewModel.navEvents.test {
            viewModel.submit()
            testDispatcher.scheduler.advanceUntilIdle()
            assertTrue(awaitItem() is ForgotPasswordOtpNavEvent.BackToForgotStep)
        }
    }

    @Test
    fun `resend replaces challengeId after countdown`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        testDispatcher.scheduler.advanceTimeBy(2_000L)
        testDispatcher.scheduler.runCurrent()

        repo.forgotResult = AppResult.Success(PasswordResetStartResult.Sms("ch-new", 300L, 4L))
        viewModel.resendOtp()
        testDispatcher.scheduler.runCurrent()

        assertEquals("ch-new", viewModel.uiState.value.challengeId)
        assertEquals(4L, viewModel.uiState.value.resendCountdownSeconds)
    }

    @Test
    fun `handles resend errors and validation on verify`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        testDispatcher.scheduler.advanceTimeBy(2_000L)
        testDispatcher.scheduler.runCurrent()

        repo.forgotResult = AppResult.Error(DomainError.SmsUnavailable)
        viewModel.resendOtp()
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals("Không gửi được SMS, thử lại sau", viewModel.uiState.value.bannerMessage)

        repo.forgotResult = AppResult.Error(DomainError.RateLimited(3L))
        viewModel.resendOtp()
        testDispatcher.scheduler.runCurrent()
        assertEquals(3L, viewModel.uiState.value.resendCountdownSeconds)

        viewModel.onOtpChange("123456")
        repo.verifyResetOtpResult = AppResult.Error(DomainError.Validation(mapOf("otp" to "OTP lỗi")))
        viewModel.submit()
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals("OTP lỗi", viewModel.uiState.value.otpError)
    }
}

