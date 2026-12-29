package vn.edu.uit.nearby.ui.payment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.domain.model.PaymentDetail
import vn.edu.uit.nearby.domain.model.PaymentMethod
import vn.edu.uit.nearby.domain.model.PaymentOptions
import vn.edu.uit.nearby.domain.model.PaymentStatus
import vn.edu.uit.nearby.domain.model.TradeRole
import vn.edu.uit.nearby.domain.model.TransactionStatus
import vn.edu.uit.nearby.domain.model.TransactionSummary
import vn.edu.uit.nearby.domain.repository.PaymentRepository
import vn.edu.uit.nearby.domain.repository.TransactionRepository
import javax.inject.Inject

private const val POLL_MILLIS = 8_000L

data class PaymentUiState(
    val loading: Boolean = true,
    val trade: TransactionSummary? = null,
    val options: PaymentOptions? = null,
    /** The payment in progress, if any. */
    val payment: PaymentDetail? = null,
    val busy: Boolean = false,
    val loadError: String? = null,
    val message: String? = null
) {
    val isBuyer: Boolean get() = trade?.role == TradeRole.BUYER

    val settled: Boolean get() = options?.paymentStatus == PaymentStatus.CONFIRMED_BY_SELLER

    /** The code the buyer scans and the seller confirms. */
    val openQr: PaymentDetail? get() = payment?.takeIf { it.summary.status == PaymentStatus.QR_ISSUED }

    /**
     * The server would accept a second payment after the seller confirmed the first one, so the app
     * stops offering a choice there.
     */
    val canChoose: Boolean
        get() = isBuyer && trade?.status == TransactionStatus.ACCEPTED && options?.methodLocked == false && !settled
}

/** A23: how the buyer pays, the VietQR code, and the seller's "money received". */
@HiltViewModel
class PaymentViewModel @Inject constructor(
    private val payments: PaymentRepository,
    private val transactions: TransactionRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PaymentUiState())
    val uiState: StateFlow<PaymentUiState> = _uiState.asStateFlow()

    private var transactionId: String? = null

    fun start(id: String) {
        if (transactionId == id) return
        transactionId = id
        viewModelScope.launch {
            refresh()
            // Each side sees what the other one did without reloading.
            while (isActive) {
                delay(POLL_MILLIS)
                if (!_uiState.value.busy) refresh()
            }
        }
    }

    fun reload() {
        viewModelScope.launch { refresh() }
    }

    fun consumeMessage() = _uiState.update { it.copy(message = null) }

    private suspend fun refresh(afterCommand: Boolean = false) {
        val id = transactionId ?: return
        val trade = when (val result = transactions.getTransaction(id)) {
            is AppResult.Success -> result.data.summary
            is AppResult.Error -> return loadFailed(formatPaymentError(result.error))
        }
        val options = when (val result = payments.options(id)) {
            is AppResult.Success -> result.data
            is AppResult.Error -> return loadFailed(formatPaymentError(result.error))
        }
        val payment = options.livePaymentId?.let { paymentId ->
            when (val result = payments.payment(paymentId)) {
                is AppResult.Success -> result.data
                is AppResult.Error -> return loadFailed(formatPaymentError(result.error))
            }
        }
        _uiState.update {
            // A command started while this was loading, so these answers may be older than its result.
            if (it.busy && !afterCommand) {
                it
            } else {
                it.copy(loading = false, loadError = null, trade = trade, options = options, payment = payment)
            }
        }
    }

    /** Once something is on screen, a failed refresh leaves it there and the next poll tries again. */
    private fun loadFailed(message: String) = _uiState.update {
        if (it.options == null) it.copy(loading = false, loadError = message) else it
    }

    fun payWithCash() {
        if (_uiState.value.options?.chosenMethod == PaymentMethod.CASH) return
        command("Đã chọn trả tiền mặt khi gặp.") { id, options ->
            payments.chooseMethod(id, PaymentMethod.CASH, options.transactionVersion)
        }
    }

    /** Chooses VietQR when needed and creates the code. */
    fun payWithQr() {
        if (_uiState.value.openQr != null) return
        command(success = null) { id, options ->
            val chosen = if (options.chosenMethod == PaymentMethod.BANK_TRANSFER_QR) {
                AppResult.Success(options)
            } else {
                payments.chooseMethod(id, PaymentMethod.BANK_TRANSFER_QR, options.transactionVersion)
            }
            if (chosen is AppResult.Error) chosen else payments.issueVietQr(id)
        }
    }

    fun confirmReceived() {
        val payment = _uiState.value.openQr ?: return
        command("Đã xác nhận nhận tiền.") { _, _ -> payments.confirmReceived(payment.summary.id) }
    }

    private fun command(success: String?, call: suspend (String, PaymentOptions) -> AppResult<*>) {
        val id = transactionId ?: return
        val options = _uiState.value.options ?: return
        if (_uiState.value.busy) return
        _uiState.update { it.copy(busy = true) }
        viewModelScope.launch {
            val result = call(id, options)
            refresh(afterCommand = true)
            _uiState.update {
                it.copy(
                    busy = false,
                    message = when (result) {
                        is AppResult.Success -> success
                        is AppResult.Error -> formatPaymentError(result.error)
                    }
                )
            }
        }
    }
}
