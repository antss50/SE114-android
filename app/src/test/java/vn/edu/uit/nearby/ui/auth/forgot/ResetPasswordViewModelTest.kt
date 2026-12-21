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
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.data.repository.FakeAuthRepository
import vn.edu.uit.nearby.domain.usecase.auth.ResetPasswordUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class ResetPasswordViewModelTest {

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

    private fun createViewModel(token: String = "rt-valid") = ResetPasswordViewModel(
        resetPasswordUseCase = ResetPasswordUseCase(repo),
        savedStateHandle = SavedStateHandle()
    ).apply {
        initialize(token)
    }

    @Test
    fun `happy path reset navigates to Login with success message`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        viewModel.onNewPasswordChange("NewSecret123")
        viewModel.onConfirmPasswordChange("NewSecret123")

        viewModel.navEvents.test {
            viewModel.submit()
            testDispatcher.scheduler.advanceUntilIdle()
            val event = awaitItem()
            assertTrue(event is ResetPasswordNavEvent.ToLoginSuccess)
            assertEquals("rt-valid" to "NewSecret123", repo.lastResetCall)
        }
    }

    @Test
    fun `WEAK_PASSWORD keeps resetToken valid and shows violations`() = runTest(testDispatcher) {
        repo.resetPasswordResult = AppResult.Error(DomainError.WeakPassword(listOf("Quá yếu")))
        val viewModel = createViewModel("rt-keep")
        viewModel.onNewPasswordChange("weak")
        viewModel.onConfirmPasswordChange("weak")

        viewModel.submit()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("rt-keep", viewModel.uiState.value.resetToken)
        assertEquals(listOf("Quá yếu"), viewModel.uiState.value.passwordViolations)
    }

    @Test
    fun `RESET_TOKEN_INVALID returns to ForgotPassword step`() = runTest(testDispatcher) {
        repo.resetPasswordResult = AppResult.Error(DomainError.ResetTokenInvalid)
        val viewModel = createViewModel()
        viewModel.onNewPasswordChange("NewSecret123")
        viewModel.onConfirmPasswordChange("NewSecret123")

        viewModel.navEvents.test {
            viewModel.submit()
            testDispatcher.scheduler.advanceUntilIdle()
            assertTrue(awaitItem() is ResetPasswordNavEvent.BackToForgotStep)
        }
    }

    @Test
    fun `mismatched confirm password sets local error`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        viewModel.onNewPasswordChange("NewSecret123")
        viewModel.onConfirmPasswordChange("Different123")

        viewModel.submit()

        assertNotNull(viewModel.uiState.value.confirmPasswordError)
    }

    @Test
    fun `blank token redirects to forgot step and validation maps field error`() =
        runTest(testDispatcher) {
            val blankVm = createViewModel(token = "")
            blankVm.onNewPasswordChange("NewSecret123")
            blankVm.onConfirmPasswordChange("NewSecret123")
            blankVm.navEvents.test {
                blankVm.submit()
                testDispatcher.scheduler.advanceUntilIdle()
                assertTrue(awaitItem() is ResetPasswordNavEvent.BackToForgotStep)
            }

            val vm = createViewModel("rt-1")
            vm.onNewPasswordChange("NewSecret123")
            vm.onConfirmPasswordChange("NewSecret123")
            repo.resetPasswordResult = AppResult.Error(
                DomainError.Validation(mapOf("newPassword" to "Mật khẩu không hợp lệ"))
            )
            vm.submit()
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals("Mật khẩu không hợp lệ", vm.uiState.value.newPasswordError)
        }
}

