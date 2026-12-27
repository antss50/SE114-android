package vn.edu.uit.nearby.ui.profile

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
import vn.edu.uit.nearby.data.repository.FakeListingRepository
import vn.edu.uit.nearby.domain.model.MyListingsPage
import vn.edu.uit.nearby.domain.usecase.auth.FetchProfileUseCase
import vn.edu.uit.nearby.domain.usecase.auth.LogoutUseCase
import vn.edu.uit.nearby.domain.usecase.auth.ObserveCachedProfileUseCase
import vn.edu.uit.nearby.domain.usecase.listing.GetMyListingsUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileStubViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repo: FakeAuthRepository
    private lateinit var listingRepo: FakeListingRepository

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repo = FakeAuthRepository()
        listingRepo = FakeListingRepository()
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel() = ProfileStubViewModel(
        observeCachedProfileUseCase = ObserveCachedProfileUseCase(repo),
        fetchProfileUseCase = FetchProfileUseCase(repo),
        logoutUseCase = LogoutUseCase(repo),
        getMyListingsUseCase = GetMyListingsUseCase(listingRepo)
    )

    private fun listingCounts(vararg counts: Pair<String, Int>) =
        AppResult.Success(MyListingsPage(mapOf(*counts), emptyList(), null, false))

    @Test
    fun `loads profile on init`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals("An Nguyễn", viewModel.uiState.value.profile?.displayName)
    }

    @Test
    fun `shows error banner when profile fetch fails`() = runTest(testDispatcher) {
        repo.fetchProfileResult = AppResult.Error(DomainError.Network)
        val viewModel = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `counts my listings by tab and refreshes them`() = runTest(testDispatcher) {
        listingRepo.myListingsResult = listingCounts("ACTIVE" to 1, "RESERVED" to 1, "SOLD" to 3, "DELETED" to 5)
        val viewModel = createViewModel()
        assertEquals("Đang tải tin đăng…", cardText(viewModel).first)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(5, viewModel.uiState.value.myListings?.total)
        assertEquals("2 tin đang bán" to "3 đã bán", cardText(viewModel))

        listingRepo.myListingsResult = listingCounts("ACTIVE" to 0)
        viewModel.refreshProfile()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(0, viewModel.uiState.value.myListings?.total)
        assertEquals("Chưa có tin đăng nào", cardText(viewModel).first)
    }

    @Test
    fun `failed listing load does not claim there are no listings`() = runTest(testDispatcher) {
        listingRepo.myListingsResult = AppResult.Error(DomainError.Network)
        val viewModel = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Chưa tải được tin đăng", cardText(viewModel).first)
        assertEquals("An Nguyễn", viewModel.uiState.value.profile?.displayName)
    }

    private fun cardText(viewModel: ProfileStubViewModel) =
        viewModel.uiState.value.let { myListingsText(it.myListings, it.myListingsFailed) }

    @Test
    fun `logout dialog confirm invokes LogoutUseCase and navigates to Login`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.requestLogoutConfirmation()
        assertTrue(viewModel.uiState.value.showLogoutDialog)

        viewModel.navEvents.test {
            viewModel.confirmLogout()
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(ProfileStubNavEvent.ToLogin, awaitItem())
            assertEquals(1, repo.logoutCalledCount)
            assertFalse(viewModel.uiState.value.showLogoutDialog)
        }
    }
}

