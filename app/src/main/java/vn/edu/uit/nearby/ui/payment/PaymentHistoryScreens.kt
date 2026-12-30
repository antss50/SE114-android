package vn.edu.uit.nearby.ui.payment

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import vn.edu.uit.nearby.core.common.TimeFormatter
import vn.edu.uit.nearby.core.designsystem.BannerTone
import vn.edu.uit.nearby.core.designsystem.NearbyBanner
import vn.edu.uit.nearby.core.designsystem.NearbyCard
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.core.designsystem.NearbyOutlinedButton
import vn.edu.uit.nearby.domain.model.PaymentDetail
import vn.edu.uit.nearby.domain.model.PaymentRole
import vn.edu.uit.nearby.domain.model.PaymentSummary
import vn.edu.uit.nearby.ui.moderation.ModerationScaffold
import vn.edu.uit.nearby.ui.moderation.PagedListScreen
import vn.edu.uit.nearby.ui.transaction.formatTime
import vn.edu.uit.nearby.ui.transaction.formatVnd

private val FILTERS = listOf(null to "Tất cả", PaymentRole.PAYER to "Đã trả", PaymentRole.PAYEE to "Đã nhận")

@Composable
private fun HistoryPaymentStatus(payment: PaymentSummary) {
    if (payment.sellerRefundedAt != null) {
        Text("Người bán đã hoàn tiền", style = MaterialTheme.typography.labelMedium)
    } else {
        StatusPill(payment.status)
    }
}

@Composable
fun PaymentHistoryRoute(
    onBack: () -> Unit,
    onOpenPayment: (String) -> Unit,
    viewModel: PaymentHistoryViewModel = hiltViewModel()
) {
    val role by viewModel.role.collectAsStateWithLifecycle()
    val pager = viewModel.pager(role)
    val state by pager.uiState.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose {}
    }
    PagedListScreen(
        title = "Lịch sử thanh toán",
        emptyText = "Chưa có thanh toán. Tiền mặt trả khi gặp không được ghi ở đây.",
        state = state,
        itemKey = PaymentSummary::id,
        onBack = onBack,
        onRefresh = pager::refresh,
        onLoadMore = pager::loadMore,
        header = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FILTERS.forEach { (value, label) ->
                    FilterChip(selected = value == role, onClick = { viewModel.select(value) }, label = { Text(label) })
                }
            }
        }
    ) { payment ->
        NearbyCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(partyLine(payment), fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text(formatVnd(paidOrReceived(payment)), fontWeight = FontWeight.Bold, color = NearbyColors.DeepPine)
            }
            HistoryPaymentStatus(payment)
            Text(
                text = paymentMethodLabel(payment.method) + " • " + TimeFormatter.formatDateTime(payment.createdAt),
                style = MaterialTheme.typography.bodySmall,
                color = NearbyColors.MutedSlate
            )
            TextButton(onClick = { onOpenPayment(payment.id) }) { Text("Xem biên nhận") }
        }
    }
}

private fun partyLine(payment: PaymentSummary): String =
    (if (payment.role == PaymentRole.PAYER) "Trả cho " else "Nhận từ ") + payment.counterpartName

/** The buyer pays the fee on top; the seller gets the price. */
internal fun paidOrReceived(payment: PaymentSummary): Long =
    if (payment.role == PaymentRole.PAYER) payment.total else payment.amount

@Composable
fun PaymentReceiptRoute(
    paymentId: String,
    onBack: () -> Unit,
    onOpenTransaction: (String) -> Unit,
    viewModel: PaymentReceiptViewModel = hiltViewModel()
) {
    LaunchedEffect(paymentId) { viewModel.load(paymentId) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ModerationScaffold(title = "Biên nhận", onBack = onBack) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (state.loading) {
                CircularProgressIndicator(
                    color = NearbyColors.DeepPine,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
            state.error?.let {
                NearbyBanner(message = it, tone = BannerTone.ERROR)
                TextButton(onClick = { viewModel.load(paymentId) }) { Text("Thử lại") }
            }
            state.payment?.let { payment ->
                Receipt(payment)
                NearbyOutlinedButton(
                    text = "Xem giao dịch",
                    onClick = { onOpenTransaction(payment.summary.transactionId) }
                )
            }
        }
    }
}

@Composable
private fun Receipt(payment: PaymentDetail) {
    val summary = payment.summary
    NearbyCard {
        Text(
            text = formatVnd(paidOrReceived(summary)),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = NearbyColors.DeepPine
        )
        HistoryPaymentStatus(summary)
        ReceiptLine(if (summary.role == PaymentRole.PAYER) "Người nhận" else "Người trả", summary.counterpartName)
        ReceiptLine("Cách trả", paymentMethodLabel(summary.method))
        if (summary.role == PaymentRole.PAYER && summary.fee > 0) ReceiptLine("Trong đó phí", formatVnd(summary.fee))
        payment.sellerBankName?.let { ReceiptLine("Ngân hàng", it) }
        payment.sellerMaskedAccount?.let { ReceiptLine("Tài khoản nhận", it) }
        payment.transferMemo?.let { ReceiptLine("Nội dung", it) }
        ReceiptLine("Tạo lúc", formatTime(summary.createdAt))
        payment.confirmedAt?.let { ReceiptLine("Người bán xác nhận", formatTime(it)) }
        payment.code?.let { ReceiptLine("Mã thanh toán", it) }
    }
}
