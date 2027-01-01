package vn.edu.uit.nearby.ui.payment

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.edu.uit.nearby.core.designsystem.BannerTone
import vn.edu.uit.nearby.core.designsystem.NearbyBanner
import vn.edu.uit.nearby.core.designsystem.NearbyCard
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.core.designsystem.NearbyOutlinedButton
import vn.edu.uit.nearby.core.designsystem.NearbyPrimaryButton
import vn.edu.uit.nearby.core.designsystem.NearbyTheme
import vn.edu.uit.nearby.domain.model.PaymentDetail
import vn.edu.uit.nearby.domain.model.PaymentMethod
import vn.edu.uit.nearby.domain.model.PaymentOption
import vn.edu.uit.nearby.domain.model.PaymentOptions
import vn.edu.uit.nearby.domain.model.PaymentRole
import vn.edu.uit.nearby.domain.model.PaymentStatus
import vn.edu.uit.nearby.domain.model.PaymentSummary
import vn.edu.uit.nearby.domain.model.TradeRole
import vn.edu.uit.nearby.domain.model.TransactionStatus
import vn.edu.uit.nearby.domain.model.TransactionSummary
import vn.edu.uit.nearby.ui.listing.components.ListingPill
import vn.edu.uit.nearby.ui.moderation.ModerationScaffold
import vn.edu.uit.nearby.ui.transaction.CardActions
import vn.edu.uit.nearby.ui.transaction.ConfirmActionDialog
import vn.edu.uit.nearby.ui.transaction.SectionTitle
import vn.edu.uit.nearby.ui.transaction.TradeCard
import vn.edu.uit.nearby.ui.transaction.formatVnd

/** The payment line of the transaction screen. */
@Composable
internal fun TradePaymentCard(trade: TransactionSummary, onOpen: () -> Unit) {
    TradeCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) { SectionTitle("Thanh toán") }
            if (trade.paymentStatus != PaymentStatus.NONE) StatusPill(trade.paymentStatus)
        }
        Text(paymentMethodLabel(trade.paymentMethod))
        val buyerPays = trade.role == TradeRole.BUYER && trade.status == TransactionStatus.ACCEPTED &&
            trade.paymentStatus != PaymentStatus.CONFIRMED_BY_SELLER
        CardActions {
            NearbyOutlinedButton(if (buyerPays) "Chọn cách trả tiền" else "Xem thanh toán", onClick = onOpen, compact = true)
        }
    }
}

@Composable
internal fun StatusPill(status: String) {
    val label = paymentStatusLabel(status)
    ListingPill(label = label.text, background = label.background, contentColor = label.content)
}

@Composable
fun PaymentRoute(
    transactionId: String,
    onBack: () -> Unit,
    onOpenPayoutAccount: () -> Unit,
    viewModel: PaymentViewModel = hiltViewModel()
) {
    LaunchedEffect(transactionId) { viewModel.start(transactionId) }
    // The seller may come back from adding a payout account.
    LifecycleResumeEffect(viewModel) {
        viewModel.reload()
        onPauseOrDispose {}
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    PaymentScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::reload,
        onMessageShown = viewModel::consumeMessage,
        onPayWithCash = viewModel::payWithCash,
        onPayWithQr = viewModel::payWithQr,
        onConfirmReceived = viewModel::confirmReceived,
        onOpenPayoutAccount = onOpenPayoutAccount
    )
}

@Composable
internal fun PaymentScreen(
    state: PaymentUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onMessageShown: () -> Unit,
    onPayWithCash: () -> Unit,
    onPayWithQr: () -> Unit,
    onConfirmReceived: () -> Unit,
    onOpenPayoutAccount: () -> Unit
) {
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            onMessageShown()
        }
    }
    ModerationScaffold(title = "Thanh toán", onBack = onBack, snackbar = snackbar) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            val trade = state.trade
            val options = state.options
            if (state.loading) {
                CircularProgressIndicator(
                    color = NearbyColors.DeepPine,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
            state.loadError?.let {
                NearbyBanner(message = it, tone = BannerTone.ERROR)
                TextButton(onClick = onRetry) { Text("Thử lại") }
            }
            if (trade == null || options == null) return@Column
            NearbyCard {
                Text(trade.listingTitle ?: "Tin đã xóa", fontWeight = FontWeight.SemiBold)
                Text(
                    text = formatVnd(options.price),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = NearbyColors.DeepPine
                )
                Text(paymentMethodLabel(options.chosenMethod), color = NearbyColors.MutedSlate)
            }
            if (state.settled) {
                NearbyBanner(message = "Người bán đã xác nhận nhận được tiền.", tone = BannerTone.SUCCESS)
            }
            if (options.methodLocked) {
                NearbyBanner(
                    message = "Giao dịch này đang dùng thanh toán an toàn. Bản ứng dụng này chưa hỗ trợ cách trả đó.",
                    tone = BannerTone.WARNING
                )
            }
            if (state.canChoose) MethodCard(state, options, onPayWithCash, onPayWithQr)
            if (state.isBuyer) {
                state.openQr?.let { BuyerQrCard(it) }
            } else {
                SellerCard(state, options, onConfirmReceived, onOpenPayoutAccount)
            }
        }
    }
}

@Composable
private fun MethodCard(
    state: PaymentUiState,
    options: PaymentOptions,
    onPayWithCash: () -> Unit,
    onPayWithQr: () -> Unit
) {
    var askToDropQr by rememberSaveable { mutableStateOf(false) }
    val qr = options.option(PaymentMethod.BANK_TRANSFER_QR)
    val qrChosen = options.chosenMethod == PaymentMethod.BANK_TRANSFER_QR
    NearbyCard {
        SectionTitle("Bạn muốn trả bằng cách nào?")
        Column(Modifier.selectableGroup()) {
            MethodRow(
                title = paymentMethodLabel(PaymentMethod.CASH),
                detail = "Trả trực tiếp cho người bán khi nhận hàng.",
                selected = options.chosenMethod == PaymentMethod.CASH,
                enabled = !state.busy,
                onClick = { if (state.openQr != null) askToDropQr = true else onPayWithCash() }
            )
            MethodRow(
                title = paymentMethodLabel(PaymentMethod.BANK_TRANSFER_QR),
                detail = if (qr?.enabled == true) {
                    "Quét mã bằng ứng dụng ngân hàng, tiền vào thẳng tài khoản người bán."
                } else {
                    disabledReasonText(qr?.disabledReason)
                },
                selected = qrChosen,
                enabled = !state.busy && qr?.enabled == true,
                onClick = onPayWithQr
            )
        }
        if (qrChosen && state.openQr == null && qr?.enabled == true) {
            NearbyPrimaryButton(text = "Tạo mã QR", onClick = onPayWithQr, loading = state.busy)
        }
    }
    if (askToDropQr) {
        ConfirmActionDialog(
            title = "Đổi sang tiền mặt?",
            text = "Mã QR hiện tại sẽ bị hủy. Nếu bạn đã chuyển khoản thì đừng đổi, hãy chờ người bán xác nhận.",
            confirmLabel = "Đổi sang tiền mặt",
            onDismiss = { askToDropQr = false },
            onConfirm = onPayWithCash
        )
    }
}

@Composable
private fun MethodRow(title: String, detail: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        RadioButton(selected = selected, onClick = null, enabled = enabled)
        Column {
            Text(title, color = if (enabled) NearbyColors.CharcoalSlate else NearbyColors.OutlineSlate)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = NearbyColors.MutedSlate)
        }
    }
}

@Composable
private fun BuyerQrCard(payment: PaymentDetail) {
    val payload = payment.qrPayload ?: return
    val image = remember(payload) { qrBitmap(payload).asImageBitmap() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    NearbyCard {
        SectionTitle("Quét mã để chuyển khoản")
        Image(
            bitmap = image,
            contentDescription = "Mã VietQR để chuyển ${formatVnd(payment.summary.amount)}",
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .widthIn(max = 300.dp)
                .fillMaxWidth()
                .aspectRatio(1f)
        )
        TransferLines(payment)
        Text(
            text = "Số tiền và nội dung đã có sẵn trong mã. Hãy kiểm tra tên người nhận trước khi chuyển, và giữ nguyên nội dung.",
            style = MaterialTheme.typography.bodySmall,
            color = NearbyColors.MutedSlate
        )
        if (canSaveQr) {
            NearbyOutlinedButton(
                text = "Lưu mã vào thư viện ảnh",
                onClick = {
                    scope.launch {
                        val saved = withContext(Dispatchers.IO) {
                            canSaveQr && saveQrToGallery(context, payload, payment.transferMemo ?: "VietQR")
                        }
                        val text = if (saved) "Đã lưu. Mở ứng dụng ngân hàng và chọn ảnh này." else "Chưa lưu được ảnh."
                        Toast.makeText(context, text, Toast.LENGTH_LONG).show()
                    }
                }
            )
        } else {
            Text("Dùng ứng dụng ngân hàng trên chính máy này? Hãy chụp màn hình mã.", color = NearbyColors.MutedSlate)
        }
        Text("Sau khi chuyển, chờ người bán bấm \"Đã nhận tiền\".")
    }
}

@Composable
private fun TransferLines(payment: PaymentDetail) {
    ReceiptLine("Số tiền", formatVnd(payment.summary.amount))
    payment.sellerBankName?.let { ReceiptLine("Ngân hàng", it) }
    payment.sellerMaskedAccount?.let { ReceiptLine("Tài khoản", it) }
    payment.transferMemo?.let { ReceiptLine("Nội dung", it) }
}

@Composable
private fun SellerCard(
    state: PaymentUiState,
    options: PaymentOptions,
    onConfirmReceived: () -> Unit,
    onOpenPayoutAccount: () -> Unit
) {
    var askToConfirm by rememberSaveable { mutableStateOf(false) }
    val payment = state.openQr
    when {
        payment != null -> NearbyCard {
            SectionTitle("Người mua đang chuyển khoản")
            TransferLines(payment)
            Text(
                text = "Mở ứng dụng ngân hàng để kiểm tra tiền đã vào tài khoản. Đừng dựa vào ảnh chụp màn hình của người mua.",
                color = NearbyColors.MutedSlate,
                modifier = Modifier.padding(vertical = 8.dp)
            )
            NearbyPrimaryButton(text = "Đã nhận tiền", onClick = { askToConfirm = true }, loading = state.busy)
        }
        options.option(PaymentMethod.BANK_TRANSFER_QR)?.disabledReason == NO_PAYOUT_ACCOUNT -> NearbyCard {
            SectionTitle("Nhận tiền qua VietQR")
            Text("Thêm tài khoản ngân hàng để người mua có thể trả bằng mã QR.")
            NearbyOutlinedButton(text = "Thêm tài khoản nhận tiền", onClick = onOpenPayoutAccount)
        }
        !state.settled && !options.methodLocked -> Text(
            text = "Người mua chọn cách trả tiền. Khi họ tạo mã QR, bạn xác nhận đã nhận tiền ở đây.",
            color = NearbyColors.MutedSlate
        )
    }
    if (askToConfirm && payment != null) {
        ConfirmActionDialog(
            title = "Tiền đã vào tài khoản?",
            text = "Bạn xác nhận đã nhận ${formatVnd(payment.summary.amount)}. Bạn không thể hoàn tác.",
            confirmLabel = "Đã nhận tiền",
            onDismiss = { askToConfirm = false },
            onConfirm = onConfirmReceived
        )
    }
}

@Composable
internal fun ReceiptLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(label, color = NearbyColors.MutedSlate, modifier = Modifier.weight(0.4f))
        Text(value, fontWeight = FontWeight.Medium, modifier = Modifier.weight(0.6f))
    }
}

@Preview(showBackground = true, heightDp = 1100)
@Composable
private fun PaymentScreenPreview() {
    NearbyTheme {
        PaymentScreen(
            state = PaymentUiState(
                loading = false,
                trade = TransactionSummary(
                    "t", "l", "Xe đạp", null, TradeRole.BUYER, "u", TransactionStatus.ACCEPTED, 500_000, null, ""
                ),
                options = PaymentOptions(
                    transactionVersion = 1,
                    chosenMethod = PaymentMethod.BANK_TRANSFER_QR,
                    price = 500_000,
                    methodLocked = false,
                    livePaymentId = "p",
                    paymentStatus = PaymentStatus.QR_ISSUED,
                    options = listOf(PaymentOption(PaymentMethod.BANK_TRANSFER_QR, true, null))
                ),
                payment = PaymentDetail(
                    summary = PaymentSummary(
                        "p", "t", PaymentRole.PAYER, PaymentMethod.BANK_TRANSFER_QR, PaymentStatus.QR_ISSUED,
                        500_000, 0, 500_000, "Lan", ""
                    ),
                    code = "ABCDEFGH23",
                    transferMemo = "HL-ABCDEFGH23",
                    qrPayload = "00020101021238540010A000000727",
                    confirmedAt = null,
                    sellerBankName = "Vietcombank",
                    sellerMaskedAccount = "•••• 6789"
                )
            ),
            onBack = {},
            onRetry = {},
            onMessageShown = {},
            onPayWithCash = {},
            onPayWithQr = {},
            onConfirmReceived = {},
            onOpenPayoutAccount = {}
        )
    }
}
