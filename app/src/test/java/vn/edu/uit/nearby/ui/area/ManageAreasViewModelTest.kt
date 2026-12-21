package vn.edu.uit.nearby.ui.area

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
import vn.edu.uit.nearby.data.repository.FakeAreaRepository
import vn.edu.uit.nearby.domain.model.AreaRangeLevel
import vn.edu.uit.nearby.domain.usecase.area.DeleteAreaUseCase
import vn.edu.uit.nearby.domain.usecase.area.GetMyAreasUseCase
import vn.edu.uit.nearby.domain.usecase.area.RenameAreaUseCase
import vn.edu.uit.nearby.domain.usecase.area.SetActiveAreaUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class ManageAreasViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var areaRepo: FakeAreaRepository

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        areaRepo = FakeAreaRepository()
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel() = ManageAreasViewModel(
        getMyAreasUseCase = GetMyAreasUseCase(areaRepo),
        renameAreaUseCase = RenameAreaUseCase(areaRepo),
        setActiveAreaUseCase = SetActiveAreaUseCase(areaRepo),
        deleteAreaUseCase = DeleteAreaUseCase(areaRepo)
    )

    @Test
    fun `loads areas and updates active area range`() = runTest {
        val vm = createViewModel()
        advanceUntilIdle()

        assertEquals(1, vm.uiState.value.areas.size)
        vm.selectActiveAreaAndRange(vm.uiState.value.areas.first(), AreaRangeLevel.FAR)
        advanceUntilIdle()

        assertEquals(AreaRangeLevel.FAR, vm.uiState.value.areas.first().rangeLevel)
    }

    @Test
    fun `shows open transaction error when deleting area with open transactions`() = runTest {
        areaRepo.deleteResult = AppResult.Error(
            DomainError.AreaHasOpenTransactions(listOf("listing-1", "listing-2"))
        )
        val vm = createViewModel()
        advanceUntilIdle()

        vm.requestDeleteArea(vm.uiState.value.areas.first())
        vm.confirmDeleteArea()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.isBannerError)
        assertEquals(listOf("listing-1", "listing-2"), vm.uiState.value.openTransactionListingIds)
    }
}

