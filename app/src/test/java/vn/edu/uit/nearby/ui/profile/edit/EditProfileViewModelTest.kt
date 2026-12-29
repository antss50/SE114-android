package vn.edu.uit.nearby.ui.profile.edit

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
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.data.repository.FakeAuthRepository
import vn.edu.uit.nearby.data.repository.FakePaymentRepository
import vn.edu.uit.nearby.data.repository.FakeUserAccountRepository
import vn.edu.uit.nearby.domain.usecase.account.ChangeAvatarUseCase
import vn.edu.uit.nearby.domain.usecase.account.RemoveAvatarUseCase
import vn.edu.uit.nearby.domain.usecase.account.ResendEmailVerificationUseCase
import vn.edu.uit.nearby.domain.usecase.account.UpdateDisplayNameUseCase
import vn.edu.uit.nearby.domain.usecase.account.UpdateEmailUseCase
import vn.edu.uit.nearby.domain.usecase.auth.FetchProfileUseCase
import vn.edu.uit.nearby.domain.usecase.auth.ObserveCachedProfileUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class EditProfileViewModelTest {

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

    private fun createViewModel() = EditProfileViewModel(
        observeCachedProfileUseCase = ObserveCachedProfileUseCase(authRepo),
        fetchProfileUseCase = FetchProfileUseCase(authRepo),
        updateDisplayNameUseCase = UpdateDisplayNameUseCase(accountRepo),
        changeAvatarUseCase = ChangeAvatarUseCase(accountRepo),
        removeAvatarUseCase = RemoveAvatarUseCase(accountRepo),
        updateEmailUseCase = UpdateEmailUseCase(accountRepo),
        resendEmailVerificationUseCase = ResendEmailVerificationUseCase(accountRepo),
        payments = FakePaymentRepository()
    )

    @Test
    fun `locks display name when displayNameChangeAllowedAt is present`() = runTest {
        authRepo.fetchProfileResult = AppResult.Success(
            FakeAuthRepository.defaultProfile().copy(
                displayNameChangeAllowedAt = "2027-01-15T00:00:00Z"
            )
        )
        val vm = createViewModel()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.isNameLocked)
        assertNotNull(vm.uiState.value.nameLockedUntilText)
    }

    @Test
    fun `handles NAME_CHANGE_TOO_SOON error by locking field`() = runTest {
        accountRepo.updateDisplayNameResult = AppResult.Error(
            DomainError.NameChangeTooSoon("2027-01-20T00:00:00Z")
        )
        val vm = createViewModel()
        advanceUntilIdle()

        vm.onDisplayNameChange("Tên Mới")
        vm.saveDisplayName()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.isNameLocked)
        assertNotNull(vm.uiState.value.displayNameError)
    }

    @Test
    fun `rejects unsupported image format before calling API`() = runTest {
        val vm = createViewModel()
        advanceUntilIdle()

        vm.onAvatarSelected("image/gif", byteArrayOf(1, 2, 3))
        advanceUntilIdle()

        assertTrue(vm.uiState.value.isBannerError)
        assertEquals("Chỉ nhận JPEG, PNG, WebP tối đa 5 MB.", vm.uiState.value.bannerMessage)
    }

    @Test
    fun `uploads valid avatar and updates profile`() = runTest {
        val vm = createViewModel()
        advanceUntilIdle()

        vm.onAvatarSelected("image/jpeg", byteArrayOf(1, 2, 3, 4))
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isBannerError)
        assertEquals("https://cdn.nearby/avatar.jpg", vm.uiState.value.profile?.avatarUrl)
    }

    @Test
    fun `saving a new email closes the editor and waits for verification`() = runTest {
        val vm = createViewModel()
        advanceUntilIdle()

        vm.toggleEditor(EditableInfo.EMAIL)
        assertEquals("an@example.com", vm.uiState.value.emailInput)
        vm.onEmailChange(" moi@example.com ")
        vm.saveEmail()
        advanceUntilIdle()

        assertNull(vm.uiState.value.editing)
        assertEquals("moi@example.com", vm.uiState.value.profile?.email)
        assertEquals(false, vm.uiState.value.profile?.emailVerified)
        assertFalse(vm.uiState.value.isBannerError)
    }

    @Test
    fun `email problems stay on the field and keep the editor open`() = runTest {
        accountRepo.updateEmailResult = AppResult.Error(DomainError.EmailUnavailable)
        val vm = createViewModel()
        advanceUntilIdle()
        vm.toggleEditor(EditableInfo.EMAIL)

        for (typed in listOf("", "khong-hop-le", "an@example.com", "taken@example.com")) {
            vm.onEmailChange(typed)
            assertNull(vm.uiState.value.emailError)
            vm.saveEmail()
            advanceUntilIdle()
            assertNotNull(vm.uiState.value.emailError, typed)
        }
        assertEquals(EditableInfo.EMAIL, vm.uiState.value.editing)
        assertEquals("an@example.com", vm.uiState.value.profile?.email)
    }

    @Test
    fun `closing an editor drops what was typed`() = runTest {
        val vm = createViewModel()
        advanceUntilIdle()

        vm.toggleEditor(EditableInfo.NAME)
        vm.onDisplayNameChange("Tên khác")
        vm.toggleEditor(EditableInfo.NAME)

        assertNull(vm.uiState.value.editing)
        assertEquals("An Nguyễn", vm.uiState.value.displayName)
    }
}
