package vn.edu.uit.nearby.ui.auth.register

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
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.data.repository.FakeAuthRepository
import vn.edu.uit.nearby.domain.model.OtpChallenge
import vn.edu.uit.nearby.domain.usecase.auth.FetchProfileUseCase
import vn.edu.uit.nearby.domain.usecase.auth.RegisterUseCase
import vn.edu.uit.nearby.domain.usecase.auth.SendRegistrationOtpUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class RegisterCompleteViewModelTest {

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

    private fun createViewModel(): RegisterCompleteViewModel = RegisterCompleteViewModel(
        registerUseCase = RegisterUseCase(repo),
        sendRegistrationOtpUseCase = SendRegistrationOtpUseCase(repo),
        fetchProfileUseCase = FetchProfileUseCase(repo),
        savedStateHandle = SavedStateHandle(),
        defaultDispatcher = testDispatcher
    ).apply {
        initialize(
            phone = "0912 345 678",
            challengeId = "ch-1",
            resendAfterSeconds = 2L,
            termsVersion = "1.0",
            privacyVersion = "1.0",
            pushMarketing = false
        )
    }

    @Test
    fun `happy path register navigates to LocationIntro`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        viewModel.onOtpChange("123456")
        viewModel.onDisplayNameChange("An Nguyễn")
        viewModel.onPasswordChange("Secret123")

        viewModel.navEvents.test {
            viewModel.submit()
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(RegisterCompleteNavEvent.ToLocationIntro, awaitItem())
            assertEquals("ch-1", repo.lastRegisterCall?.challengeId)
        }
    }

    @Test
    fun `resend countdown blocks until zero and replaces challengeId`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        testDispatcher.scheduler.runCurrent()

        assertEquals(2L, viewModel.uiState.value.resendCountdownSeconds)
        assertFalse(viewModel.uiState.value.canResend)

        testDispatcher.scheduler.advanceTimeBy(2_000L)
        testDispatcher.scheduler.runCurrent()
        assertTrue(viewModel.uiState.value.canResend)

        repo.sendOtpResult = AppResult.Success(OtpChallenge("ch-2", 300L, 5L))
        viewModel.resendOtp()
        testDispatcher.scheduler.runCurrent()

        assertEquals("ch-2", viewModel.uiState.value.challengeId)
        assertEquals(5L, viewModel.uiState.value.resendCountdownSeconds)
    }

    @Test
    fun `handles OTP_INVALID, WEAK_PASSWORD, CONSENT_REQUIRED, POLICY_VERSION_STALE, PHONE_ALREADY_REGISTERED`() =
        runTest(testDispatcher) {
            val viewModel = createViewModel()
            viewModel.onOtpChange("123456")
            viewModel.onDisplayNameChange("An")
            viewModel.onPasswordChange("weak")

            repo.registerResult = AppResult.Error(DomainError.OtpInvalid(4))
            viewModel.submit()
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals("Mã sai, còn 4 lần", viewModel.uiState.value.otpError)

            repo.registerResult = AppResult.Error(DomainError.WeakPassword(listOf("Thiếu số")))
            viewModel.submit()
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(listOf("Thiếu số"), viewModel.uiState.value.passwordViolations)

            repo.registerResult = AppResult.Error(DomainError.ConsentRequired)
            viewModel.submit()
            testDispatcher.scheduler.advanceUntilIdle()
            assertTrue(viewModel.uiState.value.showConsentCheckboxes)

            viewModel.onTermsAcceptedChange(true)
            viewModel.onPrivacyAcceptedChange(true)
            repo.registerResult = AppResult.Error(DomainError.PolicyVersionStale)
            viewModel.submit()
            testDispatcher.scheduler.advanceUntilIdle()
            assertFalse(viewModel.uiState.value.termsAccepted)

            viewModel.onTermsAcceptedChange(true)
            viewModel.onPrivacyAcceptedChange(true)
            repo.registerResult = AppResult.Error(DomainError.PhoneAlreadyRegistered)
            viewModel.submit()
            testDispatcher.scheduler.advanceUntilIdle()
            assertTrue(viewModel.uiState.value.showPhoneAlreadyRegisteredDialog)
        }

    @Test
    fun `OTP_EXPIRED navigates back to phone step`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        viewModel.onOtpChange("123456")
        viewModel.onDisplayNameChange("An")
        viewModel.onPasswordChange("Secret123")
        repo.registerResult = AppResult.Error(DomainError.OtpExpired)

        viewModel.navEvents.test {
            viewModel.submit()
            testDispatcher.scheduler.advanceUntilIdle()
            val event = awaitItem()
            assertTrue(event is RegisterCompleteNavEvent.BackToPhoneStep)
        }
    }

    @Test
    fun `handles PHONE_ALREADY_REGISTERED actions, resend errors, rate limit, and validation`() =
        runTest(testDispatcher) {
            val viewModel = createViewModel()
            testDispatcher.scheduler.advanceTimeBy(2_000L)
            testDispatcher.scheduler.runCurrent()

            repo.sendOtpResult = AppResult.Error(DomainError.SmsUnavailable)
            viewModel.resendOtp()
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals("Không gửi được SMS, thử lại sau", viewModel.uiState.value.bannerMessage)

            repo.sendOtpResult = AppResult.Error(DomainError.RateLimited(3L))
            viewModel.resendOtp()
            testDispatcher.scheduler.runCurrent()
            assertEquals(3L, viewModel.uiState.value.resendCountdownSeconds)
            testDispatcher.scheduler.advanceTimeBy(3_000L)
            testDispatcher.scheduler.runCurrent()

            viewModel.onOtpChange("123456")
            viewModel.onDisplayNameChange("An")
            viewModel.onPasswordChange("Secret123")

            repo.registerResult = AppResult.Error(
                DomainError.Validation(mapOf("otp" to "Sai định dạng", "displayName" to "Tên xấu"))
            )
            viewModel.submit()
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals("Sai định dạng", viewModel.uiState.value.otpError)
            assertEquals("Tên xấu", viewModel.uiState.value.displayNameError)

            repo.registerResult = AppResult.Error(DomainError.RateLimited(2L))
            viewModel.submit()
            testDispatcher.scheduler.runCurrent()
            assertEquals(2L, viewModel.uiState.value.rateLimitRemainingSeconds)
            testDispatcher.scheduler.advanceTimeBy(2_000L)
            testDispatcher.scheduler.runCurrent()

            viewModel.navEvents.test {
                viewModel.goToLogin()
                assertEquals(RegisterCompleteNavEvent.ToLogin("0912 345 678"), awaitItem())
                viewModel.goToForgotPassword()
                assertEquals(RegisterCompleteNavEvent.ToForgotPassword("0912 345 678"), awaitItem())
            }
            viewModel.dismissPhoneAlreadyRegisteredDialog()
            assertFalse(viewModel.uiState.value.showPhoneAlreadyRegisteredDialog)
        }
}

