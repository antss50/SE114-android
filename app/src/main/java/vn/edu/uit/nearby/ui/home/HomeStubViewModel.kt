package vn.edu.uit.nearby.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.storage.TokenStorage
import vn.edu.uit.nearby.domain.model.Coordinates
import vn.edu.uit.nearby.domain.model.ListingCard
import vn.edu.uit.nearby.domain.model.ListingCategory
import vn.edu.uit.nearby.domain.model.UserProfile
import vn.edu.uit.nearby.domain.repository.ListingRepository
import vn.edu.uit.nearby.domain.usecase.GetCurrentLocationUseCase
import vn.edu.uit.nearby.domain.usecase.auth.FetchProfileUseCase
import vn.edu.uit.nearby.domain.usecase.auth.ObserveCachedProfileUseCase
import vn.edu.uit.nearby.ui.listing.components.formatListingError
import javax.inject.Inject

data class FeedQuery(
    val text: String = "",
    val categoryId: Int? = null,
    val nearest: Boolean = false,
    val radiusKm: Int = 2
)

data class HomeStubUiState(
    val profile: UserProfile? = null,
    val isGuest: Boolean = false,
    val query: FeedQuery = FeedQuery(),
    val categories: List<ListingCategory> = emptyList(),
    val items: List<ListingCard> = emptyList(),
    val nextCursor: String? = null,
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null,
    val usingActiveArea: Boolean = false,
    val resolvedLatitude: Double? = null,
    val resolvedLongitude: Double? = null
)

@HiltViewModel
class HomeStubViewModel @Inject constructor(
    observeCachedProfileUseCase: ObserveCachedProfileUseCase,
    private val fetchProfileUseCase: FetchProfileUseCase,
    private val listingRepository: ListingRepository,
    private val getCurrentLocationUseCase: GetCurrentLocationUseCase,
    private val tokenStorage: TokenStorage
) : ViewModel() {

    private val isGuestSession: Boolean = tokenStorage.currentAccessToken().isNullOrBlank()
    private val cachedProfileFlow = observeCachedProfileUseCase()

    private val _uiState = MutableStateFlow(
        HomeStubUiState(
            profile = if (isGuestSession) null else cachedProfileFlow.value,
            isGuest = isGuestSession
        )
    )
    val uiState: StateFlow<HomeStubUiState> = _uiState.asStateFlow()

    private var feedRequest: Job? = null
    private var cachedGpsLocation: Coordinates? = null
    private var gpsResolved: Boolean = false

    init {
        if (!isGuestSession) {
            viewModelScope.launch {
                cachedProfileFlow.collect { profile ->
                    _uiState.update { it.copy(profile = profile) }
                }
            }
        }

        viewModelScope.launch {
            if (!isGuestSession && cachedProfileFlow.value == null) {
                fetchProfileUseCase()
            }
            loadFeed(filters = _uiState.value.query, cursor = null, delayMillis = 0L)
        }
    }

    fun updateQuery(next: FeedQuery) {
        val current = _uiState.value.query
        if (current == next) return
        val typed = current.text != next.text
        _uiState.update { it.copy(query = next) }
        refresh(delayMillis = if (typed) SEARCH_DEBOUNCE_MS else 0L)
    }

    fun refresh(delayMillis: Long = 0L) {
        feedRequest?.cancel()
        _uiState.update {
            it.copy(
                items = emptyList(),
                nextCursor = null,
                isLoading = true,
                isLoadingMore = false,
                errorMessage = null
            )
        }
        loadFeed(filters = _uiState.value.query, cursor = null, delayMillis = delayMillis)
    }

    fun loadMore() {
        val state = _uiState.value
        val cursor = state.nextCursor ?: return
        if (state.isLoading || state.isLoadingMore) return
        loadFeed(filters = state.query, cursor = cursor, delayMillis = 0L)
    }

    private fun loadFeed(filters: FeedQuery, cursor: String?, delayMillis: Long) {
        val isPaging = cursor != null
        _uiState.update {
            it.copy(
                isLoading = !isPaging,
                isLoadingMore = isPaging,
                errorMessage = null
            )
        }

        feedRequest = viewModelScope.launch {
            if (delayMillis > 0L) {
                delay(delayMillis)
            }

            val coords = resolveRequestCoordinates()
            val usingActiveArea = coords == null
            val keyword = filters.text.trim().ifEmpty { null }

            val result = if (keyword == null && filters.categoryId == null && !filters.nearest) {
                listingRepository.getFeed(
                    latitude = coords?.latitude,
                    longitude = coords?.longitude,
                    rangeLevel = if (filters.radiusKm <= 2) "NEAR" else "MEDIUM",
                    cursor = cursor
                )
            } else {
                listingRepository.searchListings(
                    latitude = coords?.latitude,
                    longitude = coords?.longitude,
                    query = keyword,
                    categoryId = filters.categoryId,
                    sort = if (filters.nearest) "NEAREST" else "NEWEST",
                    radiusKm = filters.radiusKm,
                    cursor = cursor
                )
            }

            when (result) {
                is AppResult.Success -> {
                    val page = result.data
                    _uiState.update { state ->
                        val mergedItems = if (isPaging) {
                            (state.items + page.items).distinctBy(ListingCard::id)
                        } else {
                            page.items.distinctBy(ListingCard::id)
                        }
                        state.copy(
                            items = mergedItems,
                            nextCursor = page.nextCursor.takeIf { page.hasMore },
                            isLoading = false,
                            isLoadingMore = false,
                            errorMessage = null,
                            usingActiveArea = usingActiveArea,
                            resolvedLatitude = coords?.latitude,
                            resolvedLongitude = coords?.longitude
                        )
                    }
                    if (_uiState.value.categories.isEmpty()) {
                        loadCategories()
                    }
                }
                is AppResult.Error -> {
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            isLoadingMore = false,
                            errorMessage = formatListingError(result.error),
                            usingActiveArea = usingActiveArea,
                            resolvedLatitude = coords?.latitude,
                            resolvedLongitude = coords?.longitude
                        )
                    }
                }
            }
        }
    }

    private suspend fun loadCategories() {
        when (val result = listingRepository.getCategories()) {
            is AppResult.Success -> {
                _uiState.update { it.copy(categories = result.data) }
            }
            is AppResult.Error -> Unit
        }
    }

    /**
     * Option A:
     * - Authenticated user with an active area -> return null so backend uses active area.
     * - Otherwise (guest or no active area) -> try GPS via GetCurrentLocationUseCase, fallback to UIT coordinates.
     */
    private suspend fun resolveRequestCoordinates(): Coordinates? {
        val currentProfile = _uiState.value.profile
        val hasActiveArea = !isGuestSession && currentProfile?.areas?.any { it.active } == true
        if (hasActiveArea) {
            return null
        }

        if (!gpsResolved) {
            cachedGpsLocation = runCatching { getCurrentLocationUseCase() }.getOrNull()
            gpsResolved = true
        }
        return cachedGpsLocation ?: Coordinates(DEFAULT_LATITUDE, DEFAULT_LONGITUDE)
    }

    companion object {
        const val DEFAULT_LATITUDE = 10.8700
        const val DEFAULT_LONGITUDE = 106.8000
        private const val SEARCH_DEBOUNCE_MS = 300L
    }
}
