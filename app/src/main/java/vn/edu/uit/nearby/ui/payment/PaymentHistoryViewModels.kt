package vn.edu.uit.nearby.ui.payment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.domain.model.PaymentDetail
import vn.edu.uit.nearby.domain.model.PaymentRole
import vn.edu.uit.nearby.domain.model.PaymentSummary
import vn.edu.uit.nearby.domain.repository.PaymentRepository
import vn.edu.uit.nearby.ui.moderation.Pager
import javax.inject.Inject

/** A25: one list per filter, so switching never mixes their pages. */
@HiltViewModel
class PaymentHistoryViewModel @Inject constructor(private val payments: PaymentRepository) : ViewModel() {

    private val pagers: Map<PaymentRole?, Pager<PaymentSummary>> = (listOf(null) + PaymentRole.entries)
        .associateWith { role -> Pager(viewModelScope) { cursor -> payments.history(role, cursor) } }

    private val _role = MutableStateFlow<PaymentRole?>(null)

    /** Null shows both what was paid and what was received. */
    val role: StateFlow<PaymentRole?> = _role.asStateFlow()

    fun pager(role: PaymentRole?): Pager<PaymentSummary> = pagers.getValue(role)

    fun select(role: PaymentRole?) {
        _role.value = role
        refresh()
    }

    fun refresh() = pager(_role.value).refresh()
}

data class PaymentReceiptUiState(
    val loading: Boolean = true,
    val payment: PaymentDetail? = null,
    val error: String? = null
)

@HiltViewModel
class PaymentReceiptViewModel @Inject constructor(private val payments: PaymentRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(PaymentReceiptUiState())
    val uiState: StateFlow<PaymentReceiptUiState> = _uiState.asStateFlow()

    fun load(id: String) {
        _uiState.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            _uiState.value = when (val result = payments.payment(id)) {
                is AppResult.Success -> PaymentReceiptUiState(loading = false, payment = result.data)
                is AppResult.Error -> PaymentReceiptUiState(loading = false, error = formatPaymentError(result.error))
            }
        }
    }
}
