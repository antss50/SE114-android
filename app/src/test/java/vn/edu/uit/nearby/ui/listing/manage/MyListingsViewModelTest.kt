package vn.edu.uit.nearby.ui.listing.manage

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
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.IdempotencyKeyGenerator
import vn.edu.uit.nearby.data.repository.FakeListingRepository
import vn.edu.uit.nearby.domain.model.MyListingItem
import vn.edu.uit.nearby.domain.model.MyListingsPage
import vn.edu.uit.nearby.domain.usecase.listing.BumpListingUseCase
import vn.edu.uit.nearby.domain.usecase.listing.DeleteListingUseCase
import vn.edu.uit.nearby.domain.usecase.listing.GetMyListingsUseCase
import vn.edu.uit.nearby.domain.usecase.listing.HideListingUseCase
import vn.edu.uit.nearby.domain.usecase.listing.MarkSoldOutsideUseCase
import vn.edu.uit.nearby.domain.usecase.listing.UnhideListingUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class MyListingsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var listingRepo: FakeListingRepository

    private val sampleItem = MyListingItem(
        id = "l1",
        status = "ACTIVE",
        title = "Áo khoác nam",
        priceVnd = 150_000L,
        free = false,
        coverThumbnailUrl = null,
        views = 10,
        chats = 2,
        favorites = 3,
        openOffers = 1,
        hiddenReason = null,
        createdAt = "2026-12-20T00:00:00Z",
        version = 1
    )

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        listingRepo = FakeListingRepository().apply {
            myListingsResult = AppResult.Success(
                MyListingsPage(
                    countsByStatus = mapOf("ACTIVE" to 1, "HIDDEN" to 0),
                    items = listOf(sampleItem),
                    nextCursor = null,
                    hasMore = false
                )
            )
        }
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loads my listings and bumps active listing`() = runTest {
        val vm = MyListingsViewModel(
            getMyListingsUseCase = GetMyListingsUseCase(listingRepo),
            hideListingUseCase = HideListingUseCase(listingRepo),
            unhideListingUseCase = UnhideListingUseCase(listingRepo),
            bumpListingUseCase = BumpListingUseCase(listingRepo),
            markSoldOutsideUseCase = MarkSoldOutsideUseCase(listingRepo),
            deleteListingUseCase = DeleteListingUseCase(listingRepo),
            idempotencyKeyGenerator = object : IdempotencyKeyGenerator {
                override fun generate(): String = "k-1"
            }
        )
        advanceUntilIdle()

        assertEquals(1, vm.uiState.value.items.size)
        vm.bump(sampleItem)
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isBannerError)
    }
}

