package vn.edu.uit.nearby.ui.listing.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.domain.model.ListingDetail
import vn.edu.uit.nearby.domain.model.PublicSeller
import vn.edu.uit.nearby.domain.repository.ListingRepository
import vn.edu.uit.nearby.ui.listing.components.formatListingError
import javax.inject.Inject

sealed interface ListingDetailUiState {
    data object Loading : ListingDetailUiState
    data class Failed(val message: String) : ListingDetailUiState
    data class Loaded(
        val listing: ListingDetail,
        val seller: PublicSeller? = null,
        val categoryName: String? = null,
        val isTogglingFavorite: Boolean = false
    ) : ListingDetailUiState
}

@HiltViewModel
class ListingDetailViewModel @Inject constructor(
    private val listingRepository: ListingRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<ListingDetailUiState>(ListingDetailUiState.Loading)
    val uiState: StateFlow<ListingDetailUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var lastListingId: String? = null
    private var lastLatitude: Double? = null
    private var lastLongitude: Double? = null

    fun load(
        listingId: String,
        latitude: Double? = null,
        longitude: Double? = null,
        forceReload: Boolean = false
    ) {
        if (!forceReload && lastListingId == listingId && _uiState.value is ListingDetailUiState.Loaded) {
            return
        }
        lastListingId = listingId
        lastLatitude = latitude
        lastLongitude = longitude

        loadJob?.cancel()
        _uiState.value = ListingDetailUiState.Loading
        loadJob = viewModelScope.launch {
            when (val detailResult = listingRepository.getListingDetail(listingId, latitude, longitude)) {
                is AppResult.Error -> {
                    _uiState.value = ListingDetailUiState.Failed(formatListingError(detailResult.error))
                }
                is AppResult.Success -> {
                    val listing = detailResult.data
                    _uiState.value = ListingDetailUiState.Loaded(listing = listing)

                    val seller = when (val sellerResult = listingRepository.getPublicSeller(listing.seller.id)) {
                        is AppResult.Success -> sellerResult.data
                        is AppResult.Error -> null
                    }
                    val categoryName = when (val categoriesResult = listingRepository.getCategories()) {
                        is AppResult.Success -> categoriesResult.data
                            .firstOrNull { it.id == listing.categoryId }
                            ?.name
                        is AppResult.Error -> null
                    }
                    _uiState.value = ListingDetailUiState.Loaded(
                        listing = listing,
                        seller = seller,
                        categoryName = categoryName
                    )
                }
            }
        }
    }

    fun retry() {
        val id = lastListingId ?: return
        load(id, lastLatitude, lastLongitude, forceReload = true)
    }

    fun toggleFavorite() {
        val current = _uiState.value as? ListingDetailUiState.Loaded ?: return
        if (current.isTogglingFavorite) return
        val wasSaved = current.listing.savedByViewer
        val listingId = current.listing.id
        _uiState.value = current.copy(isTogglingFavorite = true)

        viewModelScope.launch {
            val result = if (wasSaved) {
                listingRepository.removeFavorite(listingId)
            } else {
                listingRepository.addFavorite(listingId)
            }
            val latest = _uiState.value as? ListingDetailUiState.Loaded ?: return@launch
            when (result) {
                is AppResult.Success -> {
                    val delta = if (wasSaved) -1 else 1
                    _uiState.value = latest.copy(
                        listing = latest.listing.copy(
                            savedByViewer = !wasSaved,
                            favorites = (latest.listing.favorites + delta).coerceAtLeast(0)
                        ),
                        isTogglingFavorite = false
                    )
                }
                is AppResult.Error -> {
                    _uiState.value = latest.copy(isTogglingFavorite = false)
                }
            }
        }
    }
}

