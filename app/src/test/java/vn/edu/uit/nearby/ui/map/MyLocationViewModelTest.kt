package vn.edu.uit.nearby.ui.map

import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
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
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import vn.edu.uit.nearby.domain.model.Coordinates
import vn.edu.uit.nearby.domain.usecase.GetCurrentLocationUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class MyLocationViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val getCurrentLocation = mockk<GetCurrentLocationUseCase>()

    @BeforeEach
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterEach
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `every fix is counted even at the same spot`() = runTest(dispatcher) {
        val here = Coordinates(10.87, 106.80)
        coEvery { getCurrentLocation() } returns here
        val viewModel = MyLocationViewModel(getCurrentLocation)

        repeat(2) {
            viewModel.locate()
            advanceUntilIdle()
        }

        assertEquals(here, viewModel.uiState.value.location)
        assertEquals(2, viewModel.uiState.value.fixes)
        assertNull(viewModel.uiState.value.message)
    }

    @Test
    fun `gives up with a message when the phone never answers`() = runTest(dispatcher) {
        coEvery { getCurrentLocation() } coAnswers { awaitCancellation() }
        val viewModel = MyLocationViewModel(getCurrentLocation)

        viewModel.locate()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLocating)
        assertNotNull(viewModel.uiState.value.message)
    }

    @Test
    fun `a location error is a message and not a crash`() = runTest(dispatcher) {
        coEvery { getCurrentLocation() } throws SecurityException("no permission")
        val viewModel = MyLocationViewModel(getCurrentLocation)

        viewModel.locate()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLocating)
        assertNotNull(viewModel.uiState.value.message)
    }
}
