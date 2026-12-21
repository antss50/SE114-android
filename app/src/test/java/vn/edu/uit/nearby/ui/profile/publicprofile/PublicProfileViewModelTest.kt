package vn.edu.uit.nearby.ui.profile.publicprofile

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import vn.edu.uit.nearby.data.repository.FakeAuthRepository
import vn.edu.uit.nearby.data.repository.FakeListingRepository
import vn.edu.uit.nearby.data.repository.FakeUserAccountRepository
import vn.edu.uit.nearby.domain.usecase.account.BlockUserUseCase
import vn.edu.uit.nearby.domain.usecase.auth.ObserveCachedProfileUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class PublicProfileViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var authRepo: FakeAuthRepository
    private lateinit var listingRepo: FakeListingRepository
    private lateinit var accountRepo: FakeUserAccountRepository

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        authRepo = FakeAuthRepository()
        listingRepo = FakeListingRepository()
        accountRepo = FakeUserAccountRepository()
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loads public seller and listings, and hides listings after blocking`() = runTest {
        val vm = PublicProfileViewModel(
            observeCachedProfileUseCase = ObserveCachedProfileUseCase(authRepo),
            listingRepository = listingRepo,
            blockUserUseCase = BlockUserUseCase(accountRepo)
        )

        vm.load("seller-42")
        advanceUntilIdle()

        assertEquals("Minh Trần", vm.uiState.value.seller?.displayName)
        assertEquals(1, vm.uiState.value.listings.size)

        vm.confirmBlock()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.isBlocked)
        assertTrue(vm.uiState.value.listings.isEmpty())
        assertEquals(listOf("seller-42"), accountRepo.blockedIds)
    }
}

