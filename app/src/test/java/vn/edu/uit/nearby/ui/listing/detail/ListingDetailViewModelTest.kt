package vn.edu.uit.nearby.ui.listing.detail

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
import vn.edu.uit.nearby.data.repository.FakeListingRepository

@OptIn(ExperimentalCoroutinesApi::class)
class ListingDetailViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var listingRepo: FakeListingRepository

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        listingRepo = FakeListingRepository()
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loads listing detail with seller and category name`() = runTest(testDispatcher) {
        val viewModel = ListingDetailViewModel(listingRepo)

        viewModel.load(listingId = "l1", latitude = 10.87, longitude = 106.80)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is ListingDetailUiState.Loaded)
        val loaded = state as ListingDetailUiState.Loaded
        assertEquals("l1", loaded.listing.id)
        assertEquals("Minh Trần", loaded.seller?.displayName)
        assertEquals("Xe cộ", loaded.categoryName)
        assertEquals(Triple("l1", 10.87, 106.80), listingRepo.lastDetailRequest)
    }

    @Test
    fun `emits failed state on error and recovers on retry`() = runTest(testDispatcher) {
        listingRepo.detailResult = AppResult.Error(DomainError.NotFound("LISTING_NOT_FOUND", null))
        val viewModel = ListingDetailViewModel(listingRepo)

        viewModel.load(listingId = "missing")
        advanceUntilIdle()

        val failed = viewModel.uiState.value
        assertTrue(failed is ListingDetailUiState.Failed)
        assertEquals("Tin này không còn hiển thị.", (failed as ListingDetailUiState.Failed).message)

        listingRepo.detailResult = AppResult.Success(FakeListingRepository.defaultDetail("missing"))
        viewModel.retry()
        advanceUntilIdle()

        val recovered = viewModel.uiState.value
        assertTrue(recovered is ListingDetailUiState.Loaded)
        assertEquals("missing", (recovered as ListingDetailUiState.Loaded).listing.id)
    }
}

