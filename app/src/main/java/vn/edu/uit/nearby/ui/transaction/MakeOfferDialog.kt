package vn.edu.uit.nearby.ui.transaction

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.core.designsystem.NearbyTextField
import vn.edu.uit.nearby.domain.model.ListingDetail
import vn.edu.uit.nearby.domain.repository.TransactionRepository
import javax.inject.Inject

data class MakeOfferUiState(
    val sending: Boolean = false,
    val error: String? = null,
    /** Id of the created transaction, or of the open one the buyer already has. */
    val openTransactionId: String? = null
)

@HiltViewModel
class MakeOfferViewModel @Inject constructor(
    private val transactions: TransactionRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MakeOfferUiState())
    val uiState: StateFlow<MakeOfferUiState> = _uiState.asStateFlow()

    fun send(listingId: String, price: Long, note: String) {
        if (_uiState.value.sending) return
        _uiState.value = MakeOfferUiState(sending = true)
        viewModelScope.launch {
            _uiState.value = when (val result = transactions.makeOffer(listingId, price, note)) {
                is AppResult.Success -> MakeOfferUiState(openTransactionId = result.data.summary.id)
                is AppResult.Error -> {
                    val existing = (result.error as? DomainError.OfferAlreadyOpen)?.transactionId
                    if (existing != null) {
                        MakeOfferUiState(openTransactionId = existing)
                    } else {
                        MakeOfferUiState(error = formatTransactionError(result.error))
                    }
                }
            }
        }
    }

    fun reset() {
        _uiState.value = MakeOfferUiState()
    }
}

/**
 * Buyer's offer (A20). The price is editable only when the seller accepts offers; otherwise the
 * offer is at the list price, as the backend requires.
 */
@Composable
fun MakeOfferDialog(
    listing: ListingDetail,
    onDismiss: () -> Unit,
    onOfferOpen: (String) -> Unit,
    viewModel: MakeOfferViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val negotiable = listing.acceptOffers && !listing.free && listing.priceVnd > 0
    var priceText by rememberSaveable { mutableStateOf(listing.priceVnd.toString()) }
    var note by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(state.openTransactionId) {
        state.openTransactionId?.let {
            viewModel.reset()
            onOfferOpen(it)
        }
    }

    val price = if (negotiable) priceText.filter(Char::isDigit).toLongOrNull() else listing.priceVnd
    AlertDialog(
        onDismissRequest = { if (!state.sending) onDismiss() },
        title = { Text(if (negotiable) "Trả giá / đề nghị mua" else "Đề nghị mua") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${listing.title} · giá đăng ${formatVnd(listing.priceVnd)}")
                if (negotiable) {
                    NearbyTextField(
                        value = priceText,
                        onValueChange = { priceText = it.filter(Char::isDigit).take(12) },
                        label = "Giá bạn đề nghị (₫)",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        supportingText = price?.let { formatVnd(it) }
                    )
                } else {
                    Text(
                        if (listing.free || listing.priceVnd <= 0) "Món đồ được tặng miễn phí." else "Người bán không nhận trả giá, bạn mua với giá đăng.",
                        color = NearbyColors.MutedSlate
                    )
                }
                NearbyTextField(
                    value = note,
                    onValueChange = { note = it.take(300) },
                    label = "Lời nhắn cho người bán (không bắt buộc)",
                    placeholder = "VD: Chiều nay mình lấy được"
                )
                Text(
                    "Người bán có thời hạn để trả lời (thường 48 giờ). Khi được chấp nhận, tin sẽ giữ cho bạn.",
                    color = NearbyColors.MutedSlate
                )
                state.error?.let { Text(it, color = NearbyColors.BrickRed) }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { price?.let { viewModel.send(listing.id, it, note) } },
                enabled = !state.sending && price != null
            ) {
                if (state.sending) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text("Gửi đề nghị")
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !state.sending) { Text("Hủy") } }
    )
}
