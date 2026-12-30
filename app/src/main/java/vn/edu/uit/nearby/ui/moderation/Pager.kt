package vn.edu.uit.nearby.ui.moderation

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.domain.model.Page

data class PagedUiState<T>(
    val loading: Boolean = true,
    val items: List<T> = emptyList(),
    val nextCursor: String? = null,
    val error: String? = null
)

/** Loads a cursor-paged list: [refresh] starts over, [loadMore] appends the next page. */
class Pager<T>(
    private val scope: CoroutineScope,
    private val load: suspend (cursor: String?) -> AppResult<Page<T>>
) {
    private val _uiState = MutableStateFlow(PagedUiState<T>())
    val uiState: StateFlow<PagedUiState<T>> = _uiState.asStateFlow()
    private var job: Job? = null

    fun refresh() = fetch(cursor = null)

    fun loadMore() {
        val cursor = _uiState.value.nextCursor ?: return
        if (!_uiState.value.loading) fetch(cursor)
    }

    private fun fetch(cursor: String?) {
        job?.cancel()
        _uiState.update { it.copy(loading = true, error = null) }
        job = scope.launch {
            val result = load(cursor)
            _uiState.update { state ->
                when (result) {
                    is AppResult.Success -> PagedUiState(
                        loading = false,
                        items = if (cursor == null) result.data.items else state.items + result.data.items,
                        nextCursor = result.data.nextCursor
                    )
                    is AppResult.Error -> state.copy(loading = false, error = formatModerationError(result.error))
                }
            }
        }
    }
}
