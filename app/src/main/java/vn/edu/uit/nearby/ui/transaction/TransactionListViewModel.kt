package vn.edu.uit.nearby.ui.transaction

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.domain.model.TradeRole
import vn.edu.uit.nearby.domain.model.TransactionSummary
import vn.edu.uit.nearby.domain.repository.ListingRepository
import vn.edu.uit.nearby.domain.repository.TransactionRepository
import javax.inject.Inject

data class TransactionListUiState(
    val role: TradeRole = TradeRole.BUYER,
    val loading: Boolean = true,
    val items: List<TransactionSummary> = emptyList(),
    val counterpartNames: Map<String, String> = emptyMap(),
    val error: String? = null
)

/** A21: "Đang mua" / "Đang bán" tabs over GET /transactions?role=. */
@HiltViewModel
class TransactionListViewModel @Inject constructor(
    private val transactions: TransactionRepository,
    private val listings: ListingRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TransactionListUiState())
    val uiState: StateFlow<TransactionListUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun selectRole(role: TradeRole) {
        if (role == _uiState.value.role) return
        _uiState.update { it.copy(role = role, items = emptyList()) }
        load()
    }

    fun load() {
        val role = _uiState.value.role
        _uiState.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            when (val result = transactions.listTransactions(role)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(loading = false, items = result.data.items) }
                    resolveNames(result.data.items.map { it.counterpartId }.toSet())
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(loading = false, error = formatTransactionError(result.error))
                }
            }
        }
    }

    private suspend fun resolveNames(ids: Set<String>) {
        for (id in ids - _uiState.value.counterpartNames.keys) {
            val seller = listings.getPublicSeller(id)
            if (seller is AppResult.Success) {
                _uiState.update { it.copy(counterpartNames = it.counterpartNames + (id to seller.data.displayName)) }
            }
        }
    }
}
