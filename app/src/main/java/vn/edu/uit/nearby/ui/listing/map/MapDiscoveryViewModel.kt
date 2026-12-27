package vn.edu.uit.nearby.ui.listing.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.domain.model.Coordinates
import vn.edu.uit.nearby.domain.model.DEFAULT_BROWSE_COORDINATES
import vn.edu.uit.nearby.domain.model.ListingCategory
import vn.edu.uit.nearby.domain.model.MapListingCluster
import vn.edu.uit.nearby.domain.model.MapListingPoint
import vn.edu.uit.nearby.domain.usecase.GetCurrentLocationUseCase
import vn.edu.uit.nearby.domain.usecase.ObserveBrowseLocationUseCase
import vn.edu.uit.nearby.domain.usecase.listing.GetCategoriesUseCase
import vn.edu.uit.nearby.domain.usecase.listing.GetMapListingsUseCase
import vn.edu.uit.nearby.ui.auth.common.AuthErrorFormatter
import javax.inject.Inject

data class MapDiscoveryUiState(
    val center: Coordinates = DEFAULT_BROWSE_COORDINATES,
    val zoom: Int = 14,
    val categories: List<ListingCategory> = emptyList(),
    val selectedCategoryId: Int? = null,
    val freeOnly: Boolean = false,
    val points: List<MapListingPoint> = emptyList(),
    val clusters: List<MapListingCluster> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)

@HiltViewModel
class MapDiscoveryViewModel @Inject constructor(
    private val getMapListingsUseCase: GetMapListingsUseCase,
    private val getCategoriesUseCase: GetCategoriesUseCase,
    private val getCurrentLocationUseCase: GetCurrentLocationUseCase,
    private val observeBrowseLocationUseCase: ObserveBrowseLocationUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(MapDiscoveryUiState())
    val uiState: StateFlow<MapDiscoveryUiState> = _uiState.asStateFlow()

    private var fetchJob: Job? = null
    private var lastBounds: ViewportBounds? = null

    data class ViewportBounds(
        val south: Double,
        val west: Double,
        val north: Double,
        val east: Double,
        val zoom: Int
    )

    init {
        viewModelScope.launch {
            val categories = (getCategoriesUseCase() as? AppResult.Success)?.data.orEmpty()
            val center = observeBrowseLocationUseCase().first()
                ?: runCatching { getCurrentLocationUseCase() }.getOrNull()
                ?: _uiState.value.center
            _uiState.update { it.copy(categories = categories, center = center) }
            val defaultBounds = ViewportBounds(
                south = center.latitude - 0.03,
                west = center.longitude - 0.03,
                north = center.latitude + 0.03,
                east = center.longitude + 0.03,
                zoom = 14
            )
            onViewportChanged(defaultBounds, debounceMs = 0L)
        }
    }

    fun onViewportChanged(bounds: ViewportBounds, debounceMs: Long = 300L) {
        if (bounds.south >= bounds.north || bounds.west >= bounds.east) return
        lastBounds = bounds
        fetchJob?.cancel()
        fetchJob = viewModelScope.launch {
            if (debounceMs > 0L) delay(debounceMs)
            fetchListings(bounds)
        }
    }

    fun selectCategory(categoryId: Int?) {
        _uiState.update { it.copy(selectedCategoryId = categoryId) }
        lastBounds?.let { onViewportChanged(it, debounceMs = 0L) }
    }

    fun toggleFreeOnly() {
        _uiState.update { it.copy(freeOnly = !it.freeOnly) }
        lastBounds?.let { onViewportChanged(it, debounceMs = 0L) }
    }

    private suspend fun fetchListings(bounds: ViewportBounds) {
        val state = _uiState.value
        _uiState.update { it.copy(isLoading = true, zoom = bounds.zoom, errorMessage = null) }
        when (
            val result = getMapListingsUseCase(
                south = bounds.south,
                west = bounds.west,
                north = bounds.north,
                east = bounds.east,
                zoom = bounds.zoom.coerceIn(0, 22),
                categoryId = state.selectedCategoryId,
                freeOnly = state.freeOnly.takeIf { it }
            )
        ) {
            is AppResult.Success -> {
                _uiState.update {
                    it.copy(
                        points = result.data.points,
                        clusters = result.data.clusters,
                        isLoading = false,
                        errorMessage = null
                    )
                }
            }
            is AppResult.Error -> {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = AuthErrorFormatter.genericMessage(result.error)
                    )
                }
            }
        }
    }
}

