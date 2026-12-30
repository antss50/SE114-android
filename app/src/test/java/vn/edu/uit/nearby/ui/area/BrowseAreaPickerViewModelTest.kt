package vn.edu.uit.nearby.ui.area

import app.cash.turbine.test
import io.mockk.coEvery
import io.mockk.mockk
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
import vn.edu.uit.nearby.data.repository.FakeBrowseLocationRepository
import vn.edu.uit.nearby.domain.model.Coordinates
import vn.edu.uit.nearby.domain.model.DEFAULT_BROWSE_COORDINATES
import vn.edu.uit.nearby.domain.repository.LocationRepository
import vn.edu.uit.nearby.domain.usecase.ChooseBrowseLocationUseCase
import vn.edu.uit.nearby.domain.usecase.ClearBrowseLocationUseCase
import vn.edu.uit.nearby.domain.usecase.GetCurrentLocationUseCase
import vn.edu.uit.nearby.domain.usecase.ObserveBrowseLocationUseCase
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class BrowseAreaPickerViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val daNang = Coordinates(16.06, 108.22)
    private val locationRepo = mockk<LocationRepository>()

    @BeforeEach
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterEach
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(repo: FakeBrowseLocationRepository) = BrowseAreaPickerViewModel(
        ObserveBrowseLocationUseCase(repo),
        ChooseBrowseLocationUseCase(repo),
        ClearBrowseLocationUseCase(repo),
        GetCurrentLocationUseCase(locationRepo)
    )

    @Test
    fun `starts at the default place and saves the middle of the map`() = runTest(dispatcher) {
        val repo = FakeBrowseLocationRepository()
        val viewModel = viewModel(repo)
        advanceUntilIdle()
        assertEquals(DEFAULT_BROWSE_COORDINATES, viewModel.uiState.value.cameraTarget)
        assertFalse(viewModel.uiState.value.hasSavedChoice)

        viewModel.saved.test {
            viewModel.onMapCentreChanged(daNang.latitude, daNang.longitude)
            viewModel.confirm()
            awaitItem()
        }

        assertEquals(daNang, repo.chosenLocation.value)
    }

    @Test
    fun `starts at the saved choice and can forget it`() = runTest(dispatcher) {
        val repo = FakeBrowseLocationRepository(daNang)
        val viewModel = viewModel(repo)
        advanceUntilIdle()
        assertEquals(daNang, viewModel.uiState.value.cameraTarget)
        assertTrue(viewModel.uiState.value.hasSavedChoice)

        viewModel.useDeviceLocation()
        advanceUntilIdle()

        assertNull(repo.chosenLocation.value)
    }

    @Test
    fun `moving to the same GPS place twice moves the map twice`() = runTest(dispatcher) {
        coEvery { locationRepo.getCurrentLocation() } returns daNang
        val viewModel = viewModel(FakeBrowseLocationRepository())
        advanceUntilIdle()

        repeat(2) {
            viewModel.moveToCurrentLocation()
            advanceUntilIdle()
        }

        assertEquals(2, viewModel.uiState.value.cameraMoves)
        assertEquals(daNang, viewModel.uiState.value.selected)
    }

    @Test
    fun `without GPS or permission the map can still be used`() = runTest(dispatcher) {
        coEvery { locationRepo.getCurrentLocation() } throws SecurityException()
        val viewModel = viewModel(FakeBrowseLocationRepository())
        advanceUntilIdle()

        viewModel.moveToCurrentLocation()
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.message)
        assertFalse(viewModel.uiState.value.isLocating)
        assertEquals(DEFAULT_BROWSE_COORDINATES, viewModel.uiState.value.selected)
    }

    @Test
    fun `a failed save is reported and can be retried`() = runTest(dispatcher) {
        val repo = FakeBrowseLocationRepository().apply { failure = IOException() }
        val viewModel = viewModel(repo)
        advanceUntilIdle()

        viewModel.confirm()
        advanceUntilIdle()

        assertEquals("Chưa lưu được khu vực. Hãy thử lại.", viewModel.uiState.value.message)
        assertFalse(viewModel.uiState.value.isSaving)
    }
}
