package vn.edu.uit.nearby.ui.listing.editor

import app.cash.turbine.test
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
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
import vn.edu.uit.nearby.core.common.IdempotencyKeyGenerator
import vn.edu.uit.nearby.data.repository.FakeAreaRepository
import vn.edu.uit.nearby.data.repository.FakeListingRepository
import vn.edu.uit.nearby.domain.model.Coordinates
import vn.edu.uit.nearby.domain.model.PostingEligibility
import vn.edu.uit.nearby.domain.repository.LocationRepository
import vn.edu.uit.nearby.domain.usecase.GetCurrentLocationUseCase
import vn.edu.uit.nearby.domain.usecase.area.GetMyAreasUseCase
import vn.edu.uit.nearby.domain.usecase.listing.CreateListingUseCase
import vn.edu.uit.nearby.domain.usecase.listing.GetCategoriesUseCase
import vn.edu.uit.nearby.domain.usecase.listing.GetPostingEligibilityUseCase
import vn.edu.uit.nearby.domain.usecase.listing.UpdateListingUseCase
import vn.edu.uit.nearby.domain.usecase.listing.UploadListingImageUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class ListingEditorViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var listingRepo: FakeListingRepository
    private lateinit var areaRepo: FakeAreaRepository

    private val fakeLocationRepo = object : LocationRepository {
        override suspend fun getCurrentLocation(): Coordinates = Coordinates(10.87, 106.8031)
        override fun observeLocationUpdates(intervalMs: Long): Flow<Coordinates> = emptyFlow()
    }

    private val keyGen = object : IdempotencyKeyGenerator {
        override fun generate(): String = "idem-listing-1"
    }

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        listingRepo = FakeListingRepository()
        areaRepo = FakeAreaRepository()
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel() = ListingEditorViewModel(
        getPostingEligibilityUseCase = GetPostingEligibilityUseCase(listingRepo),
        getCategoriesUseCase = GetCategoriesUseCase(listingRepo),
        getMyAreasUseCase = GetMyAreasUseCase(areaRepo),
        uploadListingImageUseCase = UploadListingImageUseCase(listingRepo),
        createListingUseCase = CreateListingUseCase(listingRepo),
        updateListingUseCase = UpdateListingUseCase(listingRepo),
        listingRepository = listingRepo,
        getCurrentLocationUseCase = GetCurrentLocationUseCase(fakeLocationRepo),
        idempotencyKeyGenerator = keyGen
    )

    @Test
    fun `shows trading gate failures when user is not eligible to post`() = runTest {
        listingRepo.eligibilityResult = AppResult.Success(
            PostingEligibility(false, listOf("NO_VALID_AREA"), 3, 3, 30, 30)
        )
        val vm = createViewModel()
        vm.initialize(null)
        advanceUntilIdle()

        assertEquals(listOf("NO_VALID_AREA"), vm.uiState.value.gateFailuresDialog)
    }

    @Test
    fun `uploads image and submits valid new listing`() = runTest {
        val vm = createViewModel()
        vm.initialize(null)
        advanceUntilIdle()

        vm.onAddImage("image/jpeg", byteArrayOf(1, 2, 3))
        advanceUntilIdle()
        assertEquals(listOf("img-1"), vm.uiState.value.readyImageIds)

        vm.onTitleChange("Xe đạp địa hình mới 95%")
        vm.onPriceChange("1200000")

        vm.navEvents.test {
            vm.submit()
            advanceUntilIdle()

            val event = awaitItem() as ListingEditorNavEvent.OpenListingDetail
            assertEquals("new-1", event.listingId)
        }
    }

    @Test
    fun `validates short title and missing images before calling API`() = runTest {
        val vm = createViewModel()
        vm.initialize(null)
        advanceUntilIdle()

        vm.onTitleChange("Abc")
        vm.submit()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.fieldErrors.containsKey("title"))
        assertTrue(vm.uiState.value.fieldErrors.containsKey("images"))
    }
}

