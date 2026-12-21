package vn.edu.uit.nearby.ui.listing

import app.cash.turbine.test
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import vn.edu.uit.nearby.core.realtime.StompClientManager
import vn.edu.uit.nearby.core.realtime.StompConnectionState
import vn.edu.uit.nearby.domain.model.Coordinates
import vn.edu.uit.nearby.domain.usecase.GetCurrentLocationUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class MapViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val getCurrentLocationUseCase: GetCurrentLocationUseCase = mockk()
    private val stompClientManager: StompClientManager = mockk()
    private val stompStateFlow = MutableStateFlow(StompConnectionState.DISCONNECTED)

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { stompClientManager.connectionState } returns stompStateFlow
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `fetchCurrentLocation updates currentLocation on success`() = runTest(testDispatcher) {
        val expected = Coordinates(latitude = 10.8700, longitude = 106.8030, accuracyMeters = 5f)
        coEvery { getCurrentLocationUseCase() } returns expected

        val viewModel = MapViewModel(getCurrentLocationUseCase, stompClientManager)

        viewModel.uiState.test {
            val initial = awaitItem()
            assertNull(initial.currentLocation)

            viewModel.fetchCurrentLocation()
            testDispatcher.scheduler.advanceUntilIdle()

            val loading = awaitItem()
            assertEquals(true, loading.isLoadingLocation)

            val loaded = awaitItem()
            assertEquals(false, loaded.isLoadingLocation)
            assertEquals(expected, loaded.currentLocation)
        }
    }

    @Test
    fun `selectRendezvousPoint updates selectedRendezvous`() = runTest(testDispatcher) {
        val viewModel = MapViewModel(getCurrentLocationUseCase, stompClientManager)

        viewModel.selectRendezvousPoint(10.8712, 106.8045)

        val selected = viewModel.uiState.value.selectedRendezvous
        assertEquals(10.8712, selected?.latitude)
        assertEquals(106.8045, selected?.longitude)
    }
}

