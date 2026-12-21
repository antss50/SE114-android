package vn.edu.uit.nearby.ui.profile.settings

import app.cash.turbine.test
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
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
import vn.edu.uit.nearby.data.repository.FakeUserAccountRepository
import vn.edu.uit.nearby.domain.usecase.account.ChangePasswordUseCase
import vn.edu.uit.nearby.domain.usecase.account.DeleteAccountUseCase
import vn.edu.uit.nearby.domain.usecase.account.GetConsentsUseCase
import vn.edu.uit.nearby.domain.usecase.account.GetLocationConsentUseCase
import vn.edu.uit.nearby.domain.usecase.account.GrantLocationConsentUseCase
import vn.edu.uit.nearby.domain.usecase.account.ResendEmailVerificationUseCase
import vn.edu.uit.nearby.domain.usecase.account.SetPushMarketingConsentUseCase
import vn.edu.uit.nearby.domain.usecase.account.UpdateEmailUseCase
import vn.edu.uit.nearby.domain.usecase.account.VerifyEmailUseCase
import vn.edu.uit.nearby.domain.usecase.account.WithdrawLocationConsentUseCase
import vn.edu.uit.nearby.domain.usecase.auth.FetchProfileUseCase
import vn.edu.uit.nearby.domain.usecase.auth.ObserveCachedProfileUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var authRepo: FakeAuthRepository
    private lateinit var accountRepo: FakeUserAccountRepository

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        authRepo = FakeAuthRepository()
        accountRepo = FakeUserAccountRepository()
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel() = SettingsViewModel(
        observeCachedProfileUseCase = ObserveCachedProfileUseCase(authRepo),
        fetchProfileUseCase = FetchProfileUseCase(authRepo),
        changePasswordUseCase = ChangePasswordUseCase(accountRepo),
        updateEmailUseCase = UpdateEmailUseCase(accountRepo),
        resendEmailVerificationUseCase = ResendEmailVerificationUseCase(accountRepo),
        verifyEmailUseCase = VerifyEmailUseCase(accountRepo),
        getConsentsUseCase = GetConsentsUseCase(accountRepo),
        getLocationConsentUseCase = GetLocationConsentUseCase(accountRepo),
        grantLocationConsentUseCase = GrantLocationConsentUseCase(accountRepo),
        withdrawLocationConsentUseCase = WithdrawLocationConsentUseCase(accountRepo),
        setPushMarketingConsentUseCase = SetPushMarketingConsentUseCase(accountRepo),
        deleteAccountUseCase = DeleteAccountUseCase(accountRepo)
    )

    @Test
    fun `change password maps CURRENT_PASSWORD_INVALID to current field error`() = runTest {
        accountRepo.changePasswordResult = AppResult.Error(DomainError.CurrentPasswordInvalid)
        val vm = createViewModel()
        advanceUntilIdle()

        vm.onCurrentPasswordChange("OldPass123")
        vm.onNewPasswordChange("NewPass456")
        vm.submitChangePassword()
        advanceUntilIdle()

        assertEquals("Mật khẩu hiện tại không đúng.", vm.uiState.value.currentPasswordError)
    }

    @Test
    fun `verify email token shows resend CTA on INVALID_VERIFICATION_TOKEN`() = runTest {
        accountRepo.verifyEmailResult = AppResult.Error(DomainError.InvalidVerificationToken)
        val vm = createViewModel()
        advanceUntilIdle()

        vm.verifyEmailTokenIfNeeded("expired-token")
        advanceUntilIdle()

        assertTrue(vm.uiState.value.showResendFromInvalidToken)
        assertTrue(vm.uiState.value.isBannerError)
    }

    @Test
    fun `delete account shows blockers on ACCOUNT_DELETION_BLOCKED`() = runTest {
        accountRepo.deleteAccountResult = AppResult.Error(
            DomainError.AccountDeletionBlocked(listOf("OPEN_OFFERS", "PAYMENT_HELD"))
        )
        val vm = createViewModel()
        advanceUntilIdle()

        vm.openDeleteAccountDialog()
        vm.onDeletePasswordChange("Secret123")
        vm.confirmDeleteAccount()
        advanceUntilIdle()

        assertEquals(listOf("OPEN_OFFERS", "PAYMENT_HELD"), vm.uiState.value.deletionBlockers)
        assertTrue(vm.uiState.value.showDeleteDialog)
    }

    @Test
    fun `delete account emits navigation to login with deleteAfter message on 202`() = runTest {
        val vm = createViewModel()
        advanceUntilIdle()

        vm.navEvents.test {
            vm.openDeleteAccountDialog()
            vm.onDeletePasswordChange("Secret123")
            vm.confirmDeleteAccount()
            advanceUntilIdle()

            val event = awaitItem() as SettingsNavEvent.AccountDeletedToLogin
            assertTrue(event.message.contains("Tài khoản sẽ bị xoá vào"))
            assertFalse(vm.uiState.value.showDeleteDialog)
        }
    }

    @Test
    fun `update email shows error on EMAIL_UNAVAILABLE`() = runTest {
        accountRepo.updateEmailResult = AppResult.Error(DomainError.EmailUnavailable)
        val vm = createViewModel()
        advanceUntilIdle()

        vm.onEmailInputChange("taken@example.com")
        vm.submitUpdateEmail()
        advanceUntilIdle()

        assertNotNull(vm.uiState.value.emailError)
    }
}

