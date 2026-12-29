package vn.edu.uit.nearby.ui.moderation

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import vn.edu.uit.nearby.core.designsystem.NearbyCard
import vn.edu.uit.nearby.core.designsystem.NearbyOutlinedButton
import vn.edu.uit.nearby.core.designsystem.NearbyPrimaryButton
import vn.edu.uit.nearby.domain.model.SellerRefund
import vn.edu.uit.nearby.domain.model.SellerRefundMethod
import vn.edu.uit.nearby.ui.payment.qrBitmap
import vn.edu.uit.nearby.ui.transaction.formatTime
import vn.edu.uit.nearby.ui.transaction.formatVnd

@Composable
internal fun SellerRefundCard(refund: SellerRefund, content: @Composable () -> Unit) {
    NearbyCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Người bán hoàn tiền", style = MaterialTheme.typography.titleMedium)
            Text(formatVnd(refund.amount) + " · " + refundStatusLabel(refund.status))
            if (refund.status in setOf("WAITING_ACCOUNT", "REQUESTED", "SENT")) {
                refund.deadlineAt?.let { Text("Hạn xử lý " + formatTime(it)) }
            }
            Text(refund.note, style = MaterialTheme.typography.bodyMedium)
            content()
        }
    }
}

private fun refundStatusLabel(status: String) = when (status) {
    "WAITING_ACCOUNT" -> "Chờ tài khoản người mua"
    "REQUESTED" -> "Chờ người bán trả"
    "SENT" -> "Người bán báo đã trả"
    "ESCALATED" -> "Nearby đang xử lý"
    "COMPLETED" -> "Đã hoàn tiền"
    "CLOSED" -> "Yêu cầu đã đóng"
    else -> "Đang theo dõi"
}

@Composable
internal fun SellerRefundActions(
    refund: SellerRefund,
    state: DisputeDetailUiState,
    viewModel: DisputeDetailViewModel,
    onOpenPayoutAccount: () -> Unit
) {
    if (refund.needsReceivingAccount) {
        Text("Người bán sẽ thấy số tài khoản này trong mã VietQR dùng để hoàn tiền.")
        NearbyOutlinedButton(text = "Thêm tài khoản để nhận tiền hoàn", onClick = onOpenPayoutAccount)
    }
    if (refund.proofUrls.isNotEmpty()) RefundProof(refund.proofUrls)
    if (refund.canSend) {
        var method by remember(refund.status) { mutableStateOf(SellerRefundMethod.CASH) }
        if (refund.canShowQr) {
            NearbyOutlinedButton(
                text = "Xem mã VietQR hoàn tiền",
                onClick = viewModel::revealRefundQr,
                enabled = !state.busy
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = method == SellerRefundMethod.CASH, onClick = { method = SellerRefundMethod.CASH })
                Text("Tiền mặt")
                RadioButton(
                    selected = method == SellerRefundMethod.BANK_TRANSFER_QR,
                    onClick = { method = SellerRefundMethod.BANK_TRANSFER_QR }
                )
                Text("VietQR")
            }
        } else {
            Text("Bạn có thể hoàn tiền mặt và gửi ảnh chứng từ.")
        }
        EvidencePhotoPicker(
            drafts = state.refundPhotos,
            max = viewModel.refundPhotos.max,
            onAdd = viewModel.refundPhotos::add,
            onRetry = viewModel.refundPhotos::retry,
            onRemove = viewModel.refundPhotos::remove,
            required = true
        )
        NearbyPrimaryButton(
            text = "Tôi đã hoàn tiền",
            onClick = { viewModel.sendRefund(method) },
            enabled = !state.busy && state.refundPhotos.isNotEmpty() && state.refundPhotos.all { it.imageId != null }
        )
    }
    if (refund.canRespond) RefundResponse(state.busy, viewModel::confirmRefund, viewModel::contestRefund)
    state.refundQr?.takeIf { refund.canShowQr }?.let { qr ->
        val image = remember(qr.payload) { qrBitmap(qr.payload).asImageBitmap() }
        AlertDialog(
            onDismissRequest = viewModel::hideRefundQr,
            title = { Text("VietQR hoàn tiền") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(image, contentDescription = "Mã VietQR hoàn tiền", modifier = Modifier.size(250.dp))
                    Text(qr.memo)
                }
            },
            confirmButton = { TextButton(onClick = viewModel::hideRefundQr) { Text("Đóng") } }
        )
    }
}

@Composable
private fun RefundProof(urls: List<String>) {
    var selected by remember(urls) { mutableStateOf<String?>(null) }
    Text("Ảnh chứng từ", style = MaterialTheme.typography.labelLarge)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        urls.forEach { url ->
            AsyncImage(
                model = url,
                contentDescription = "Xem ảnh chứng từ",
                modifier = Modifier.size(80.dp).clickable { selected = url },
                contentScale = ContentScale.Crop
            )
        }
    }
    selected?.let { url ->
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text("Ảnh chứng từ") },
            text = {
                AsyncImage(
                    model = url,
                    contentDescription = "Ảnh chứng từ hoàn tiền",
                    modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                    contentScale = ContentScale.Fit
                )
            },
            confirmButton = { TextButton(onClick = { selected = null }) { Text("Đóng") } }
        )
    }
}

@Composable
private fun RefundResponse(busy: Boolean, confirm: () -> Unit, contest: (String) -> Unit) {
    var responding by remember { mutableStateOf<Boolean?>(null) }
    var note by remember { mutableStateOf("") }
    NearbyPrimaryButton(text = "Đã nhận tiền", onClick = { responding = true }, enabled = !busy)
    NearbyOutlinedButton(text = "Chưa nhận được", onClick = { responding = false }, enabled = !busy)
    responding?.let { received ->
        AlertDialog(
            onDismissRequest = { responding = null },
            title = { Text(if (received) "Xác nhận đã nhận tiền?" else "Báo chưa nhận được tiền") },
            text = {
                if (received) {
                    Text("Kiểm tra số tiền bạn thực nhận trước khi xác nhận.")
                } else {
                    LongTextField(value = note, onValueChange = { note = it }, label = "Lý do", max = 500)
                }
            },
            confirmButton = {
                TextButton(
                    enabled = received || note.isNotBlank(),
                    onClick = {
                        if (received) confirm() else contest(note)
                        responding = null
                    }
                ) { Text(if (received) "Xác nhận" else "Gửi cho Nearby") }
            },
            dismissButton = { TextButton(onClick = { responding = null }) { Text("Hủy") } }
        )
    }
}
