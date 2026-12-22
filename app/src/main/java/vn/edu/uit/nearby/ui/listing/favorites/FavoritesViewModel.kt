package vn.edu.uit.nearby.ui.listing.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.domain.model.FavoriteListingItem
import vn.edu.uit.nearby.domain.usecase.listing.GetFavoritesUseCase
import vn.edu.uit.nearby.domain.usecase.listing.ToggleFavoriteListingUseCase
import vn.edu.uit.nearby.ui.auth.common.AuthErrorFormatter
import javax.inject.Inject

data class FavoritesUiState(
    val items: List<FavoriteListingItem> = emptyList(),
    val nextCursor: String? = null,
    val hasMore: Boolean = false,
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val removingIds: Set<String> = emptySet(),
    val errorMessage: String? = null
)

@HiltViewModel
class FavoritesViewModel @Inject constructor(
    private val getFavoritesUseCase: GetFavoritesUseCase,
    private val toggleFavoriteListingUseCase: ToggleFavoriteListingUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(FavoritesUiState())
    val uiState: StateFlow<FavoritesUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = getFavoritesUseCase(cursor = null)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            items = result.data.items,
                            nextCursor = result.data.nextCursor,
                            hasMore = result.data.hasMore,
                            isLoading = false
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

    fun loadMore() {
        val state = _uiState.value
        val cursor = state.nextCursor ?: return
        if (state.isLoading || state.isLoadingMore || !state.hasMore) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            when (val result = getFavoritesUseCase(cursor = cursor)) {
                is AppResult.Success -> {
                    _uiState.update { current ->
                        current.copy(
                            items = (current.items + result.data.items).distinctBy(FavoriteListingItem::listingId),
                            nextCursor = result.data.nextCursor,
                            hasMore = result.data.hasMore,
                            isLoadingMore = false
                        )
                    }
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoadingMore = false,
                            errorMessage = AuthErrorFormatter.genericMessage(result.error)
                        )
                    }
                }
            }
        }
    }

    fun removeFavorite(listingId: String) {
        if (listingId in _uiState.value.removingIds) return
        viewModelScope.launch {
            _uiState.update { it.copy(removingIds = it.removingIds + listingId, errorMessage = null) }
            when (val result = toggleFavoriteListingUseCase(listingId, currentlySaved = true)) {
                is AppResult.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            items = state.items.filterNot { it.listingId == listingId },
                            removingIds = state.removingIds - listingId
                        )
                    }
                }
                is AppResult.Error -> {
                    _uiState.update { state ->
                        state.copy(
                            removingIds = state.removingIds - listingId,
                            errorMessage = AuthErrorFormatter.genericMessage(result.error)
                        )
                    }
                }
            }
        }
    }
}

