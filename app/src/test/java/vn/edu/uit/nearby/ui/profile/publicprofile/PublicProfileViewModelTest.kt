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
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.data.repository.FakeAuthRepository
import vn.edu.uit.nearby.data.repository.FakeListingRepository
import vn.edu.uit.nearby.data.repository.FakeReputationRepository
import vn.edu.uit.nearby.data.repository.FakeReputationRepository.Companion.review
import vn.edu.uit.nearby.data.repository.FakeUserAccountRepository
import vn.edu.uit.nearby.domain.model.PublicReviewPage
import vn.edu.uit.nearby.domain.usecase.account.BlockUserUseCase
import vn.edu.uit.nearby.domain.usecase.account.GetUserReviewsUseCase
import vn.edu.uit.nearby.domain.usecase.auth.ObserveCachedProfileUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class PublicProfileViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var authRepo: FakeAuthRepository
    private lateinit var listingRepo: FakeListingRepository
    private lateinit var accountRepo: FakeUserAccountRepository
    private val reputationRepo = FakeReputationRepository()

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

    private fun createViewModel() = PublicProfileViewModel(
        observeCachedProfileUseCase = ObserveCachedProfileUseCase(authRepo),
        listingRepository = listingRepo,
        blockUserUseCase = BlockUserUseCase(accountRepo),
        getUserReviewsUseCase = GetUserReviewsUseCase(reputationRepo)
    )

    @Test
    fun `pages through reviews and retries a failed page without losing the first`() = runTest {
        val second = AppResult.Success(PublicReviewPage(listOf(review("r2")), null))
        val first = AppResult.Success(PublicReviewPage(listOf(review("r1")), "c2"))
        reputationRepo.reviewsByCursor = mapOf(null to first, "c2" to AppResult.Error(DomainError.Network))
        val vm = createViewModel()
        vm.load("seller-42")
        advanceUntilIdle()

        vm.loadMoreReviews()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.reviewsFailed)
        assertEquals(listOf("r1"), vm.uiState.value.reviews.map { it.id })

        reputationRepo.reviewsByCursor = mapOf(null to first, "c2" to second)
        vm.loadMoreReviews()
        advanceUntilIdle()
        assertEquals(listOf("r1", "r2"), vm.uiState.value.reviews.map { it.id })
        assertEquals(null, vm.uiState.value.nextReviewsCursor)
    }

    @Test
    fun `failed reviews do not hide the profile and can be retried`() = runTest {
        reputationRepo.reviewsByCursor = mapOf(null to AppResult.Error(DomainError.Network))
        val vm = createViewModel()
        vm.load("seller-42")
        advanceUntilIdle()
        assertTrue(vm.uiState.value.reviewsFailed)
        assertEquals("Minh Trần", vm.uiState.value.seller?.displayName)

        reputationRepo.reviewsByCursor = mapOf(null to AppResult.Success(PublicReviewPage(listOf(review("r1")), null)))
        vm.loadMoreReviews()
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.reviews.size)
    }

    @Test
    fun `loads public seller and listings, and hides listings after blocking`() = runTest {
        val vm = createViewModel()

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

