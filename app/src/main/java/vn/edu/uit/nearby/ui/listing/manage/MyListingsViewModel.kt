package vn.edu.uit.nearby.ui.listing.manage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.core.common.IdempotencyKeyGenerator
import vn.edu.uit.nearby.core.common.TimeFormatter
import vn.edu.uit.nearby.domain.model.MyListingItem
import vn.edu.uit.nearby.domain.usecase.listing.BumpListingUseCase
import vn.edu.uit.nearby.domain.usecase.listing.DeleteListingUseCase
import vn.edu.uit.nearby.domain.usecase.listing.GetMyListingsUseCase
import vn.edu.uit.nearby.domain.usecase.listing.HideListingUseCase
import vn.edu.uit.nearby.domain.usecase.listing.MarkSoldOutsideUseCase
import vn.edu.uit.nearby.domain.usecase.listing.UnhideListingUseCase
import vn.edu.uit.nearby.ui.auth.common.AuthErrorFormatter
import javax.inject.Inject

enum class MyListingsTab(val labelVi: String, val statuses: List<String>) {
    SELLING("Đang bán", listOf("ACTIVE", "RESERVED")),
    HIDDEN("Đã ẩn", listOf("HIDDEN")),
    SOLD("Đã bán", listOf("SOLD")),
    REMOVED("Bị gỡ", listOf("REMOVED"))
}

data class MyListingsUiState(
    val selectedTab: MyListingsTab = MyListingsTab.SELLING,
    val countsByStatus: Map<String, Int> = emptyMap(),
    val items: List<MyListingItem> = emptyList(),
    val nextCursor: String? = null,
    val hasMore: Boolean = false,
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val isMutating: Boolean = false,
    val deletingItem: MyListingItem? = null,
    val soldOutsideItem: MyListingItem? = null,
    val bannerMessage: String? = null,
    val isBannerError: Boolean = false
)

@HiltViewModel
class MyListingsViewModel @Inject constructor(
    private val getMyListingsUseCase: GetMyListingsUseCase,
    private val hideListingUseCase: HideListingUseCase,
    private val unhideListingUseCase: UnhideListingUseCase,
    private val bumpListingUseCase: BumpListingUseCase,
    private val markSoldOutsideUseCase: MarkSoldOutsideUseCase,
    private val deleteListingUseCase: DeleteListingUseCase,
    private val idempotencyKeyGenerator: IdempotencyKeyGenerator
) : ViewModel() {

    private val _uiState = MutableStateFlow(MyListingsUiState())
    val uiState: StateFlow<MyListingsUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun selectTab(tab: MyListingsTab) {
        if (_uiState.value.selectedTab == tab) return
        _uiState.update { it.copy(selectedTab = tab, items = emptyList(), nextCursor = null) }
        refresh()
    }

    fun refresh() {
        val tab = _uiState.value.selectedTab
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, bannerMessage = null) }
            when (val result = getMyListingsUseCase(statuses = tab.statuses, cursor = null)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            countsByStatus = result.data.countsByStatus,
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
                            bannerMessage = AuthErrorFormatter.genericMessage(result.error),
                            isBannerError = true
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
            when (val result = getMyListingsUseCase(statuses = state.selectedTab.statuses, cursor = cursor)) {
                is AppResult.Success -> {
                    _uiState.update { current ->
                        current.copy(
                            countsByStatus = result.data.countsByStatus,
                            items = (current.items + result.data.items).distinctBy(MyListingItem::id),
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
                            bannerMessage = AuthErrorFormatter.genericMessage(result.error),
                            isBannerError = true
                        )
                    }
                }
            }
        }
    }

    fun hide(item: MyListingItem) = runMutation(
        action = { hideListingUseCase(item.id, item.version) },
        successMessage = "Đã ẩn tin \"${item.title}\"."
    )

    fun unhide(item: MyListingItem) = runMutation(
        action = { unhideListingUseCase(item.id, item.version) },
        successMessage = "Đã hiển thị lại tin \"${item.title}\"."
    )

    fun bump(item: MyListingItem) {
        if (_uiState.value.isMutating) return
        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true, bannerMessage = null) }
            when (val result = bumpListingUseCase(item.id)) {
                is AppResult.Success -> {
                    val nextAt = result.data.nextBumpAllowedAt?.let(TimeFormatter::formatDateTime)
                    val msg = if (nextAt != null) {
                        "Tin đã lên đầu bảng tin! Lần đẩy tiếp theo sau $nextAt."
                    } else {
                        "Tin đã lên đầu bảng tin!"
                    }
                    _uiState.update { it.copy(isMutating = false, bannerMessage = msg, isBannerError = false) }
                    refresh()
                }
                is AppResult.Error -> {
                    val msg = when (val err = result.error) {
                        is DomainError.BumpTooSoon -> {
                            val next = err.nextAllowedAt?.let(TimeFormatter::formatDateTime)
                            if (next != null) "Chưa thể đẩy tin. Thử lại sau $next." else "Chưa đến thời gian đẩy tin tiếp theo (mỗi 48 giờ)."
                        }
                        else -> AuthErrorFormatter.genericMessage(err)
                    }
                    _uiState.update { it.copy(isMutating = false, bannerMessage = msg, isBannerError = true) }
                }
            }
        }
    }

    fun requestSoldOutside(item: MyListingItem) {
        _uiState.update { it.copy(soldOutsideItem = item) }
    }

    fun dismissSoldOutside() {
        _uiState.update { it.copy(soldOutsideItem = null) }
    }

    fun confirmSoldOutside() {
        val target = _uiState.value.soldOutsideItem ?: return
        _uiState.update { it.copy(soldOutsideItem = null) }
        runMutation(
            action = { markSoldOutsideUseCase(target.id, idempotencyKeyGenerator.generate(), target.version) },
            successMessage = "Đã đánh dấu \"${target.title}\" là đã bán ngoài ứng dụng."
        )
    }

    fun requestDelete(item: MyListingItem) {
        _uiState.update { it.copy(deletingItem = item) }
    }

    fun dismissDelete() {
        _uiState.update { it.copy(deletingItem = null) }
    }

    fun confirmDelete() {
        val target = _uiState.value.deletingItem ?: return
        _uiState.update { it.copy(deletingItem = null) }
        runMutation(
            action = { deleteListingUseCase(target.id) },
            successMessage = "Đã xoá tin \"${target.title}\"."
        )
    }

    private fun <T> runMutation(
        action: suspend () -> AppResult<T>,
        successMessage: String
    ) {
        if (_uiState.value.isMutating) return
        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true, bannerMessage = null) }
            when (val result = action()) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isMutating = false,
                            bannerMessage = successMessage,
                            isBannerError = false
                        )
                    }
                    refresh()
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isMutating = false,
                            bannerMessage = AuthErrorFormatter.genericMessage(result.error),
                            isBannerError = true
                        )
                    }
                }
            }
        }
    }
}

