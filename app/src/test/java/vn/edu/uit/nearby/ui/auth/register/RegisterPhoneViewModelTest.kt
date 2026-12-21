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
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.data.repository.FakeAuthRepository
import vn.edu.uit.nearby.domain.model.OtpChallenge
import vn.edu.uit.nearby.domain.usecase.auth.SendRegistrationOtpUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class RegisterPhoneViewModelTest {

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

    private fun createViewModel(): RegisterPhoneViewModel = RegisterPhoneViewModel(
        sendRegistrationOtpUseCase = SendRegistrationOtpUseCase(repo),
        savedStateHandle = SavedStateHandle(),
        defaultDispatcher = testDispatcher
    )

    @Test
    fun `submitting valid phone and consents navigates to OTP step`() = runTest(testDispatcher) {
        repo.sendOtpResult = AppResult.Success(OtpChallenge("ch-42", 300L, 60L))
        val viewModel = createViewModel()
        viewModel.onPhoneChange("+84912345678")
        viewModel.onTermsAcceptedChange(true)
        viewModel.onPrivacyAcceptedChange(true)
        viewModel.onPushMarketingChange(true)

        viewModel.navEvents.test {
            viewModel.submit()
            testDispatcher.scheduler.advanceUntilIdle()
            val event = awaitItem() as RegisterPhoneNavEvent.ToOtpStep
            assertEquals("0912 345 678", event.phone)
            assertEquals("ch-42", event.challengeId)
            assertEquals(60L, event.resendAfterSeconds)
            assertTrue(event.pushMarketing)
        }
    }

    @Test
    fun `requires terms and privacy before calling API`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        viewModel.onPhoneChange("0912345678")
        viewModel.submit()

        assertNotNull(viewModel.uiState.value.consentError)
        assertFalse(viewModel.uiState.value.isSubmitting)
    }

    @Test
    fun `handles INVALID_PHONE, OTP_RATE_LIMITED, and SMS_UNAVAILABLE`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        viewModel.onPhoneChange("0123")
        viewModel.onTermsAcceptedChange(true)
        viewModel.onPrivacyAcceptedChange(true)

        repo.sendOtpResult = AppResult.Error(DomainError.InvalidPhone)
        viewModel.submit()
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.phoneError)

        repo.sendOtpResult = AppResult.Error(DomainError.SmsUnavailable)
        viewModel.submit()
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals("Không gửi được SMS, thử lại sau", viewModel.uiState.value.bannerMessage)

        repo.sendOtpResult = AppResult.Error(DomainError.RateLimited(4L))
        viewModel.submit()
        testDispatcher.scheduler.runCurrent()
        assertEquals(4L, viewModel.uiState.value.rateLimitRemainingSeconds)
        testDispatcher.scheduler.advanceTimeBy(4_000L)
        testDispatcher.scheduler.runCurrent()
        assertEquals(0L, viewModel.uiState.value.rateLimitRemainingSeconds)
    }
}

