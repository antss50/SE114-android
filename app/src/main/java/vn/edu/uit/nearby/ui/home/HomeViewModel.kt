package vn.edu.uit.nearby.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.storage.TokenStorage
import vn.edu.uit.nearby.domain.model.Coordinates
import vn.edu.uit.nearby.domain.model.DEFAULT_BROWSE_COORDINATES
import vn.edu.uit.nearby.domain.model.ListingCard
import vn.edu.uit.nearby.domain.model.ListingCategory
import vn.edu.uit.nearby.domain.model.ListingCondition
import vn.edu.uit.nearby.domain.model.SearchSortOption
import vn.edu.uit.nearby.domain.model.UserProfile
import vn.edu.uit.nearby.domain.repository.ListingRepository
import vn.edu.uit.nearby.domain.usecase.GetCurrentLocationUseCase
import vn.edu.uit.nearby.domain.usecase.ObserveBrowseLocationUseCase
import vn.edu.uit.nearby.domain.usecase.auth.FetchProfileUseCase
import vn.edu.uit.nearby.domain.usecase.auth.ObserveCachedProfileUseCase
import vn.edu.uit.nearby.ui.listing.components.formatListingError
import javax.inject.Inject

data class FeedQuery(
    val text: String = "",
    val categoryId: Int? = null,
    val nearest: Boolean = false,
    val sort: SearchSortOption = SearchSortOption.NEWEST,
    val radiusKm: Int = 2,
    val minPrice: Long? = null,
    val maxPrice: Long? = null,
    val conditions: Set<ListingCondition> = emptySet(),
    val freeOnly: Boolean = false,
    val includeSold: Boolean = false
) {
    val activeFilterCount: Int
        get() {
            var count = 0
            if (minPrice != null || maxPrice != null) count++
            if (conditions.isNotEmpty()) count++
            if (freeOnly) count++
            if (includeSold) count++
            if (sort != SearchSortOption.NEWEST || nearest) count++
            if (radiusKm != 2) count++
            return count
        }

    val requiresSearchEndpoint: Boolean
        get() = text.isNotBlank() ||
            categoryId != null ||
            nearest ||
            sort != SearchSortOption.NEWEST ||
            minPrice != null ||
            maxPrice != null ||
            conditions.isNotEmpty() ||
            freeOnly ||
            includeSold ||
            radiusKm > 4
}

/** Where the feed is centred, in order of priority. */
enum class FeedLocationSource { ACTIVE_AREA, CHOSEN, GPS, DEFAULT }

data class HomeUiState(
    val profile: UserProfile? = null,
    val isGuest: Boolean = false,
    val query: FeedQuery = FeedQuery(),
    val categories: List<ListingCategory> = emptyList(),
    val items: List<ListingCard> = emptyList(),
    val nextCursor: String? = null,
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null,
    val locationSource: FeedLocationSource? = null,
    val resolvedLatitude: Double? = null,
    val resolvedLongitude: Double? = null,
    val radiusMeters: Int? = null,
    val radiusAdjusted: Boolean = false,
    val suggestWiderRadius: Boolean = false
) {
    val usingActiveArea: Boolean get() = locationSource == FeedLocationSource.ACTIVE_AREA
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    observeCachedProfileUseCase: ObserveCachedProfileUseCase,
    private val fetchProfileUseCase: FetchProfileUseCase,
    private val listingRepository: ListingRepository,
    private val getCurrentLocationUseCase: GetCurrentLocationUseCase,
    private val observeBrowseLocationUseCase: ObserveBrowseLocationUseCase,
    private val tokenStorage: TokenStorage
) : ViewModel() {

    private val isGuestSession: Boolean = tokenStorage.currentAccessToken().isNullOrBlank()
    private val cachedProfileFlow = observeCachedProfileUseCase()

    private val _uiState = MutableStateFlow(
        HomeUiState(
            profile = if (isGuestSession) null else cachedProfileFlow.value,
            isGuest = isGuestSession
        )
    )
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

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

        viewModelScope.launch {
            // The first value is the one the initial load above already uses.
            observeBrowseLocationUseCase().drop(1).collect {
                gpsResolved = false
                refresh()
            }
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

            val (source, coords) = resolveFeedLocation()
            val keyword = filters.text.trim().ifEmpty { null }

            val result = if (!filters.requiresSearchEndpoint) {
                listingRepository.getFeed(
                    latitude = coords?.latitude,
                    longitude = coords?.longitude,
                    rangeLevel = if (filters.radiusKm <= 2) "NEAR" else "MEDIUM",
                    cursor = cursor
                )
            } else {
                val effectiveSort = if (filters.nearest) {
                    SearchSortOption.NEAREST.apiValue
                } else {
                    filters.sort.apiValue
                }
                listingRepository.searchListings(
                    latitude = coords?.latitude,
                    longitude = coords?.longitude,
                    query = keyword,
                    categoryId = filters.categoryId,
                    minPrice = filters.minPrice,
                    maxPrice = filters.maxPrice,
                    conditions = filters.conditions.map(ListingCondition::apiValue).ifEmpty { null },
                    freeOnly = filters.freeOnly.takeIf { it },
                    includeSold = filters.includeSold.takeIf { it },
                    sort = effectiveSort,
                    radiusKm = filters.radiusKm.coerceIn(1, 20),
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
                            locationSource = source,
                            resolvedLatitude = coords?.latitude,
                            resolvedLongitude = coords?.longitude,
                            radiusMeters = page.radiusMeters,
                            radiusAdjusted = page.radiusAdjusted,
                            suggestWiderRadius = page.suggestWiderRadius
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
                            locationSource = source,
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
     * With an active area the coordinates are null and the backend uses that area. Otherwise the area
     * picked on the map wins over GPS, because the user chose it on purpose; UIT is the last resort.
     */
    private suspend fun resolveFeedLocation(): Pair<FeedLocationSource, Coordinates?> {
        val currentProfile = _uiState.value.profile
        val hasActiveArea = !isGuestSession && currentProfile?.areas?.any { it.active } == true
        if (hasActiveArea) return FeedLocationSource.ACTIVE_AREA to null
        observeBrowseLocationUseCase().first()?.let { return FeedLocationSource.CHOSEN to it }

        if (!gpsResolved) {
            cachedGpsLocation = runCatching { getCurrentLocationUseCase() }.getOrNull()
            gpsResolved = true
        }
        return cachedGpsLocation?.let { FeedLocationSource.GPS to it }
            ?: (FeedLocationSource.DEFAULT to DEFAULT_BROWSE_COORDINATES)
    }

    companion object {
        private const val SEARCH_DEBOUNCE_MS = 300L
    }
}
