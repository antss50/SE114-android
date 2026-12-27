package vn.edu.uit.nearby.ui.home

import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.storage.TokenStorage
import vn.edu.uit.nearby.data.repository.FakeAuthRepository
import vn.edu.uit.nearby.data.repository.FakeBrowseLocationRepository
import vn.edu.uit.nearby.data.repository.FakeListingRepository
import vn.edu.uit.nearby.domain.model.Coordinates
import vn.edu.uit.nearby.domain.model.DEFAULT_BROWSE_COORDINATES
import vn.edu.uit.nearby.domain.model.ListingPage
import vn.edu.uit.nearby.domain.model.UserArea
import vn.edu.uit.nearby.domain.repository.LocationRepository
import vn.edu.uit.nearby.domain.usecase.GetCurrentLocationUseCase
import vn.edu.uit.nearby.domain.usecase.ObserveBrowseLocationUseCase
import vn.edu.uit.nearby.domain.usecase.auth.FetchProfileUseCase
import vn.edu.uit.nearby.domain.usecase.auth.ObserveCachedProfileUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var authRepo: FakeAuthRepository
    private lateinit var listingRepo: FakeListingRepository
    private lateinit var locationRepo: LocationRepository
    private lateinit var tokenStorage: TokenStorage
    private val browseLocationRepo = FakeBrowseLocationRepository()

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        authRepo = FakeAuthRepository()
        listingRepo = FakeListingRepository()
        locationRepo = mockk()
        tokenStorage = mockk(relaxed = true)
        coEvery { locationRepo.getCurrentLocation() } returns null
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(accessToken: String? = "access-token"): HomeViewModel {
        every { tokenStorage.accessToken } returns MutableStateFlow(accessToken)
        every { tokenStorage.currentAccessToken() } returns accessToken
        return HomeViewModel(
            observeCachedProfileUseCase = ObserveCachedProfileUseCase(authRepo),
            fetchProfileUseCase = FetchProfileUseCase(authRepo),
            listingRepository = listingRepo,
            getCurrentLocationUseCase = GetCurrentLocationUseCase(locationRepo),
            observeBrowseLocationUseCase = ObserveBrowseLocationUseCase(browseLocationRepo),
            tokenStorage = tokenStorage
        )
    }

    @Test
    fun `authenticated user with active area loads feed without lat lon`() = runTest(testDispatcher) {
        authRepo.fetchProfileResult = AppResult.Success(
            FakeAuthRepository.defaultProfile().copy(
                areas = listOf(
                    UserArea(
                        id = "area-1",
                        label = "Nhà",
                        localityName = "Linh Trung",
                        status = "VERIFIED",
                        active = true,
                        expiresAt = null
                    )
                )
            )
        )

        val viewModel = createViewModel(accessToken = "valid-token")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isGuest)
        assertEquals("An Nguyễn", state.profile?.displayName)
        assertTrue(state.usingActiveArea)
        assertNull(state.resolvedLatitude)
        assertNull(state.resolvedLongitude)
        assertEquals(1, state.items.size)
        assertEquals(2, state.categories.size)
        assertEquals(1, listingRepo.feedCalls.size)
        assertNull(listingRepo.feedCalls.first().latitude)
        assertNull(listingRepo.feedCalls.first().longitude)
    }

    @Test
    fun `guest mode uses GPS when available and skips profile fetch`() = runTest(testDispatcher) {
        coEvery { locationRepo.getCurrentLocation() } returns Coordinates(10.77, 106.69)

        val viewModel = createViewModel(accessToken = null)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isGuest)
        assertNull(state.profile)
        assertFalse(state.usingActiveArea)
        assertEquals(10.77, state.resolvedLatitude)
        assertEquals(106.69, state.resolvedLongitude)
        assertEquals(10.77, listingRepo.feedCalls.first().latitude)
        assertEquals(106.69, listingRepo.feedCalls.first().longitude)
    }

    @Test
    fun `guest mode falls back to default coordinates when GPS is unavailable`() = runTest(testDispatcher) {
        coEvery { locationRepo.getCurrentLocation() } returns null

        val viewModel = createViewModel(accessToken = null)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(DEFAULT_BROWSE_COORDINATES.latitude, state.resolvedLatitude)
        assertEquals(DEFAULT_BROWSE_COORDINATES.longitude, state.resolvedLongitude)
        assertEquals(FeedLocationSource.DEFAULT, state.locationSource)
    }

    @Test
    fun `the area picked on the map wins over GPS and reloads the feed`() = runTest(testDispatcher) {
        coEvery { locationRepo.getCurrentLocation() } returns Coordinates(10.77, 106.69)
        val viewModel = createViewModel(accessToken = null)
        advanceUntilIdle()
        assertEquals(FeedLocationSource.GPS, viewModel.uiState.value.locationSource)
        assertEquals(1, listingRepo.feedCalls.size)

        browseLocationRepo.choose(Coordinates(16.06, 108.22))
        advanceUntilIdle()

        assertEquals(FeedLocationSource.CHOSEN, viewModel.uiState.value.locationSource)
        assertEquals(16.06, listingRepo.feedCalls.last().latitude)
        assertEquals(2, listingRepo.feedCalls.size)

        browseLocationRepo.clear()
        advanceUntilIdle()

        assertEquals(10.77, listingRepo.feedCalls.last().latitude)
    }

    @Test
    fun `a saved area is used by the first load`() = runTest(testDispatcher) {
        browseLocationRepo.choose(Coordinates(16.06, 108.22))

        createViewModel(accessToken = null)
        advanceUntilIdle()

        assertEquals(listOf<Double?>(16.06), listingRepo.feedCalls.map { it.latitude })
    }

    @Test
    fun `search query debounces and calls search endpoint`() = runTest(testDispatcher) {
        val viewModel = createViewModel(accessToken = null)
        advanceUntilIdle()

        viewModel.updateQuery(FeedQuery(text = "cà phê", categoryId = 1, nearest = true, radiusKm = 4))
        advanceTimeBy(350L)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, listingRepo.searchCalls.size)
        val call = listingRepo.searchCalls.first()
        assertEquals("cà phê", call.query)
        assertEquals(1, call.categoryId)
        assertEquals("NEAREST", call.sort)
        assertEquals(4, call.radiusKm)
        assertEquals("s1", state.items.first().id)
    }

    @Test
    fun `loadMore appends unique items using nextCursor`() = runTest(testDispatcher) {
        listingRepo.nextFeedResult = AppResult.Success(
            ListingPage(
                items = listOf(
                    FakeListingRepository.defaultCard("l1"),
                    FakeListingRepository.defaultCard("l2", "Bàn làm việc")
                ),
                nextCursor = null,
                hasMore = false
            )
        )

        val viewModel = createViewModel(accessToken = null)
        advanceUntilIdle()
        assertEquals("cursor-2", viewModel.uiState.value.nextCursor)

        viewModel.loadMore()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(listOf("l1", "l2"), state.items.map { it.id })
        assertNull(state.nextCursor)
    }
}
