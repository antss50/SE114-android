package vn.edu.uit.nearby.ui.profile.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.domain.model.BlockedUser
import vn.edu.uit.nearby.domain.usecase.account.GetBlockedUsersUseCase
import vn.edu.uit.nearby.domain.usecase.account.UnblockUserUseCase
import vn.edu.uit.nearby.ui.auth.common.AuthErrorFormatter
import javax.inject.Inject

data class BlockedUsersUiState(
    val items: List<BlockedUser> = emptyList(),
    val nextCursor: String? = null,
    val hasMore: Boolean = false,
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val unblockingUserIds: Set<String> = emptySet(),
    val errorMessage: String? = null
)

@HiltViewModel
class BlockedUsersViewModel @Inject constructor(
    private val getBlockedUsersUseCase: GetBlockedUsersUseCase,
    private val unblockUserUseCase: UnblockUserUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(BlockedUsersUiState())
    val uiState: StateFlow<BlockedUsersUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = getBlockedUsersUseCase(cursor = null)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            items = result.data.items,
                            nextCursor = result.data.nextCursor,
                            hasMore = result.data.hasMore,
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

    fun loadMore() {
        val state = _uiState.value
        val cursor = state.nextCursor ?: return
        if (state.isLoading || state.isLoadingMore || !state.hasMore) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true, errorMessage = null) }
            when (val result = getBlockedUsersUseCase(cursor = cursor)) {
                is AppResult.Success -> {
                    _uiState.update { current ->
                        current.copy(
                            items = (current.items + result.data.items).distinctBy(BlockedUser::userId),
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

    fun unblock(userId: String) {
        if (userId in _uiState.value.unblockingUserIds) return
        viewModelScope.launch {
            _uiState.update { it.copy(unblockingUserIds = it.unblockingUserIds + userId, errorMessage = null) }
            when (val result = unblockUserUseCase(userId)) {
                is AppResult.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            items = state.items.filterNot { it.userId == userId },
                            unblockingUserIds = state.unblockingUserIds - userId
                        )
                    }
                }
                is AppResult.Error -> {
                    _uiState.update { state ->
                        state.copy(
                            unblockingUserIds = state.unblockingUserIds - userId,
                            errorMessage = AuthErrorFormatter.genericMessage(result.error)
                        )
                    }
                }
            }
        }
    }
}

