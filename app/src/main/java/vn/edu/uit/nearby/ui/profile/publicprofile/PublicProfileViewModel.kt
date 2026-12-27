package vn.edu.uit.nearby.ui.profile.publicprofile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.domain.model.ListingCard
import vn.edu.uit.nearby.domain.model.PublicReview
import vn.edu.uit.nearby.domain.model.PublicSeller
import vn.edu.uit.nearby.domain.repository.ListingRepository
import vn.edu.uit.nearby.domain.usecase.account.BlockUserUseCase
import vn.edu.uit.nearby.domain.usecase.account.GetUserReviewsUseCase
import vn.edu.uit.nearby.domain.usecase.auth.ObserveCachedProfileUseCase
import vn.edu.uit.nearby.ui.auth.common.AuthErrorFormatter
import javax.inject.Inject

data class PublicProfileUiState(
    val userId: String = "",
    val seller: PublicSeller? = null,
    val isOwnProfile: Boolean = false,
    val isLoadingProfile: Boolean = true,
    val listings: List<ListingCard> = emptyList(),
    val nextCursor: String? = null,
    val hasMoreListings: Boolean = false,
    val isLoadingListings: Boolean = false,
    val reviews: List<PublicReview> = emptyList(),
    val nextReviewsCursor: String? = null,
    val isLoadingReviews: Boolean = false,
    val reviewsFailed: Boolean = false,
    val showBlockConfirm: Boolean = false,
    val isBlocking: Boolean = false,
    val isBlocked: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null
)

@HiltViewModel
class PublicProfileViewModel @Inject constructor(
    private val observeCachedProfileUseCase: ObserveCachedProfileUseCase,
    private val listingRepository: ListingRepository,
    private val blockUserUseCase: BlockUserUseCase,
    private val getUserReviewsUseCase: GetUserReviewsUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(PublicProfileUiState())
    val uiState: StateFlow<PublicProfileUiState> = _uiState.asStateFlow()

    private var loadedUserId: String? = null

    fun load(userId: String, forceReload: Boolean = false) {
        if (!forceReload && loadedUserId == userId && _uiState.value.seller != null) return
        loadedUserId = userId
        val ownId = observeCachedProfileUseCase().value?.id
        _uiState.update {
            it.copy(
                userId = userId,
                isOwnProfile = !ownId.isNullOrBlank() && ownId == userId,
                isLoadingProfile = true,
                errorMessage = null
            )
        }

        viewModelScope.launch {
            when (val profileResult = listingRepository.getPublicSeller(userId)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            seller = profileResult.data,
                            isLoadingProfile = false,
                            errorMessage = null
                        )
                    }
                    if (!profileResult.data.deleted) {
                        launch { loadReviews(userId = userId, cursor = null) }
                        loadListings(userId = userId, cursor = null)
                    }
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoadingProfile = false,
                            errorMessage = AuthErrorFormatter.genericMessage(profileResult.error)
                        )
                    }
                }
            }
        }
    }

    fun loadMoreListings() {
        val state = _uiState.value
        val cursor = state.nextCursor ?: return
        if (state.isLoadingListings || !state.hasMoreListings) return
        viewModelScope.launch {
            loadListings(userId = state.userId, cursor = cursor)
        }
    }

    /** Loads the next page, or tries again after a failed load. */
    fun loadMoreReviews() {
        val state = _uiState.value
        if (state.isLoadingReviews || (state.nextReviewsCursor == null && !state.reviewsFailed)) return
        viewModelScope.launch {
            loadReviews(userId = state.userId, cursor = state.nextReviewsCursor)
        }
    }

    fun requestBlockConfirm() {
        _uiState.update { it.copy(showBlockConfirm = true) }
    }

    fun dismissBlockConfirm() {
        _uiState.update { it.copy(showBlockConfirm = false) }
    }

    fun confirmBlock() {
        val state = _uiState.value
        if (state.isBlocking || state.userId.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBlocking = true, showBlockConfirm = false, errorMessage = null) }
            when (val result = blockUserUseCase(state.userId)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isBlocking = false,
                            isBlocked = true,
                            listings = emptyList(),
                            nextCursor = null,
                            hasMoreListings = false,
                            infoMessage = "Đã chặn người dùng này. Tin đăng và hội thoại của họ sẽ được ẩn."
                        )
                    }
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isBlocking = false,
                            errorMessage = AuthErrorFormatter.genericMessage(result.error)
                        )
                    }
                }
            }
        }
    }

    private suspend fun loadReviews(userId: String, cursor: String?) {
        _uiState.update { it.copy(isLoadingReviews = true, reviewsFailed = false) }
        when (val result = getUserReviewsUseCase(userId, cursor)) {
            is AppResult.Success -> _uiState.update { state ->
                val previous = if (cursor == null) emptyList() else state.reviews
                state.copy(
                    reviews = (previous + result.data.items).distinctBy(PublicReview::id),
                    nextReviewsCursor = result.data.nextCursor,
                    isLoadingReviews = false
                )
            }
            is AppResult.Error -> _uiState.update { it.copy(isLoadingReviews = false, reviewsFailed = true) }
        }
    }

    private suspend fun loadListings(userId: String, cursor: String?) {
        _uiState.update { it.copy(isLoadingListings = true) }
        when (val result = listingRepository.getUserListings(userId = userId, cursor = cursor)) {
            is AppResult.Success -> {
                _uiState.update { state ->
                    val merged = if (cursor == null) {
                        result.data.items
                    } else {
                        (state.listings + result.data.items).distinctBy(ListingCard::id)
                    }
                    state.copy(
                        listings = merged,
                        nextCursor = result.data.nextCursor,
                        hasMoreListings = result.data.hasMore,
                        isLoadingListings = false
                    )
                }
            }
            is AppResult.Error -> {
                _uiState.update { it.copy(isLoadingListings = false) }
            }
        }
    }
}

