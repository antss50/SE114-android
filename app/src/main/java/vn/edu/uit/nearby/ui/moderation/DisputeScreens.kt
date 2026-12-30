package vn.edu.uit.nearby.ui.moderation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import vn.edu.uit.nearby.core.common.TimeFormatter
import vn.edu.uit.nearby.core.designsystem.BannerTone
import vn.edu.uit.nearby.core.designsystem.NearbyBanner
import vn.edu.uit.nearby.core.designsystem.NearbyCard
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.core.designsystem.NearbyOutlinedButton
import vn.edu.uit.nearby.core.designsystem.NearbyPrimaryButton
import vn.edu.uit.nearby.core.designsystem.NearbyTheme
import vn.edu.uit.nearby.domain.model.Dispute
import vn.edu.uit.nearby.domain.model.DisputeEvidence
import vn.edu.uit.nearby.domain.model.DisputeStatus
import vn.edu.uit.nearby.domain.model.DisputeType
import vn.edu.uit.nearby.domain.model.SellerRefund
import vn.edu.uit.nearby.domain.model.ModerationLimits
import vn.edu.uit.nearby.ui.transaction.ConfirmActionDialog

@Composable
fun DisputeFormRoute(
    type: DisputeType,
    targetId: String,
    onBack: () -> Unit,
    onOpened: (disputeId: String) -> Unit,
    viewModel: DisputeFormViewModel = hiltViewModel()
) {
    LaunchedEffect(type, targetId) { viewModel.start(type, targetId) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.openedId) { state.openedId?.let(onOpened) }
    DisputeFormScreen(
        state = state,
        onBack = onBack,
        onSelect = viewModel::select,
        onDescribe = viewModel::describe,
        onAddPhoto = viewModel.photos::add,
        onRetryPhoto = viewModel.photos::retry,
        onRemovePhoto = viewModel.photos::remove,
        onSend = viewModel::send
    )
}

@Composable
internal fun DisputeFormScreen(
    state: DisputeFormUiState,
    onBack: () -> Unit,
    onSelect: (DisputeReason) -> Unit,
    onDescribe: (String) -> Unit,
    onAddPhoto: (String, String?, ByteArray?) -> Unit,
    onRetryPhoto: (String) -> Unit,
    onRemovePhoto: (String) -> Unit,
    onSend: () -> Unit
) {
    ModerationScaffold(title = disputeTypeLabel(state.type.name), onBack = onBack) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (state.type == DisputeType.TRANSACTION) {
                NearbyBanner(
                    message = "Giao dịch chưa hoàn tất sẽ tạm dừng cho tới khi khiếu nại được xử lý hoặc bạn rút lại.",
                    tone = BannerTone.INFO
                )
            }
            state.error?.let { NearbyBanner(message = it, tone = BannerTone.ERROR) }
            Text("Vấn đề là gì?", style = MaterialTheme.typography.titleMedium)
            ReasonPicker(disputeReasons(state.type), state.selected, label = { it.label }, onSelect = onSelect)
            LongTextField(
                value = state.description,
                onValueChange = onDescribe,
                label = "Mô tả sự việc",
                max = ModerationLimits.DISPUTE_DESCRIPTION
            )
            EvidencePhotoPicker(
                drafts = state.photos,
                max = ModerationLimits.DISPUTE_PHOTOS,
                onAdd = onAddPhoto,
                onRetry = onRetryPhoto,
                onRemove = onRemovePhoto
            )
            NearbyPrimaryButton(
                text = "Gửi khiếu nại",
                onClick = onSend,
                enabled = state.canSend,
                loading = state.sending
            )
        }
    }
}

@Composable
fun DisputeListRoute(
    onBack: () -> Unit,
    onOpenDispute: (String) -> Unit,
    viewModel: DisputeListViewModel = hiltViewModel()
) {
    val state by viewModel.pager.uiState.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.pager.refresh()
        onPauseOrDispose {}
    }
    PagedListScreen(
        title = "Khiếu nại của tôi",
        emptyText = "Chưa có khiếu nại nào do bạn gửi hoặc liên quan đến bạn.",
        state = state,
        itemKey = Dispute::id,
        onBack = onBack,
        onRefresh = viewModel.pager::refresh,
        onLoadMore = viewModel.pager::loadMore
    ) { dispute ->
        NearbyCard {
            Text(disputeTypeLabel(dispute.type), fontWeight = FontWeight.SemiBold)
            Text(disputeStatusLabel(dispute.status), color = NearbyColors.DeepPine)
            Text(
                text = disputeReasonLabel(dispute.reasonCode) + " • " + TimeFormatter.formatDateTime(dispute.createdAt),
                style = MaterialTheme.typography.bodySmall,
                color = NearbyColors.MutedSlate
            )
            TextButton(onClick = { onOpenDispute(dispute.id) }) { Text("Xem chi tiết") }
        }
    }
}

@Composable
fun DisputeDetailRoute(
    disputeId: String,
    onBack: () -> Unit,
    onOpenTransaction: (String) -> Unit,
    onOpenPayoutAccount: () -> Unit,
    viewModel: DisputeDetailViewModel = hiltViewModel()
) {
    LifecycleResumeEffect(disputeId) {
        viewModel.load(disputeId)
        onPauseOrDispose { viewModel.hideRefundQr() }
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    DisputeDetailScreen(
        state = state,
        onBack = onBack,
        onRetry = { viewModel.load(disputeId) },
        onMessageShown = viewModel::consumeMessage,
        onDescribe = viewModel::describe,
        onAddPhoto = viewModel.photos::add,
        onRetryPhoto = viewModel.photos::retry,
        onRemovePhoto = viewModel.photos::remove,
        onAddEvidence = viewModel::addEvidence,
        onWithdraw = viewModel::withdraw,
        onOpenTransaction = onOpenTransaction,
        refundActions = { refund ->
            SellerRefundActions(refund, state, viewModel, onOpenPayoutAccount)
        }
    )
}

@Composable
fun DisputeDetailScreen(
    state: DisputeDetailUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onMessageShown: () -> Unit,
    onDescribe: (String) -> Unit,
    onAddPhoto: (String, String?, ByteArray?) -> Unit,
    onRetryPhoto: (String) -> Unit,
    onRemovePhoto: (String) -> Unit,
    onAddEvidence: () -> Unit,
    onWithdraw: () -> Unit,
    onOpenTransaction: (String) -> Unit,
    refundActions: @Composable (SellerRefund) -> Unit = {}
) {
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            onMessageShown()
        }
    }
    ModerationScaffold(title = "Chi tiết khiếu nại", onBack = onBack, snackbar = snackbar) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            val dispute = state.dispute
            if (dispute == null) {
                if (state.loadError != null) {
                    NearbyBanner(message = state.loadError, tone = BannerTone.ERROR)
                    TextButton(onClick = onRetry) { Text("Thử lại") }
                } else {
                    CircularProgressIndicator(color = NearbyColors.LeafGreen)
                }
                return@Column
            }
            DisputeSummary(dispute, onOpenTransaction)
            dispute.sellerRefund?.let { refund ->
                SellerRefundCard(refund) { refundActions(refund) }
            }
            if (dispute.myEvidence.isNotEmpty()) EvidenceCard(dispute.myEvidence)
            if (dispute.acceptsEvidence) {
                NearbyCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Bổ sung bằng chứng", style = MaterialTheme.typography.titleMedium)
                        LongTextField(
                            value = state.evidenceText,
                            onValueChange = onDescribe,
                            label = "Nội dung",
                            max = ModerationLimits.DISPUTE_DESCRIPTION
                        )
                        EvidencePhotoPicker(
                            drafts = state.photos,
                            max = ModerationLimits.DISPUTE_PHOTOS,
                            onAdd = onAddPhoto,
                            onRetry = onRetryPhoto,
                            onRemove = onRemovePhoto
                        )
                        NearbyPrimaryButton(
                            text = "Gửi bằng chứng",
                            onClick = onAddEvidence,
                            enabled = state.canAddEvidence,
                            loading = state.busy
                        )
                    }
                }
            }
            if (state.canWithdraw) WithdrawButton(dispute, enabled = !state.busy, onWithdraw = onWithdraw)
        }
    }
}

@Composable
private fun DisputeSummary(dispute: Dispute, onOpenTransaction: (String) -> Unit) {
    NearbyCard {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(disputeTypeLabel(dispute.type), style = MaterialTheme.typography.titleMedium)
            Text(disputeStatusLabel(dispute.status), color = NearbyColors.DeepPine, fontWeight = FontWeight.SemiBold)
            Text("Lý do: " + disputeReasonLabel(dispute.reasonCode))
            Text(dispute.description)
            Text(
                text = "Mở lúc " + TimeFormatter.formatDateTime(dispute.createdAt) +
                    dispute.endedAt?.let { ", kết thúc lúc " + TimeFormatter.formatDateTime(it) }.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = NearbyColors.MutedSlate
            )
            dispute.resolutionActions.mapNotNull(::disputeActionLabel).takeIf { it.isNotEmpty() }?.let {
                Text("Kết quả: " + it.joinToString(", "))
            }
            dispute.resolutionNote?.let { Text("Ghi chú của Nearby: $it") }
            dispute.transactionId?.let { id ->
                TextButton(onClick = { onOpenTransaction(id) }) { Text("Xem giao dịch") }
            }
        }
    }
}

@Composable
private fun EvidenceCard(evidence: List<DisputeEvidence>) {
    NearbyCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Bằng chứng bạn đã gửi", style = MaterialTheme.typography.titleMedium)
            evidence.forEach { item ->
                item.text?.let { Text(it) }
                item.imageUrl?.let { url ->
                    AsyncImage(
                        model = url,
                        contentDescription = "Ảnh bằng chứng",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(160.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }
                Text(
                    TimeFormatter.formatDateTime(item.createdAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = NearbyColors.MutedSlate
                )
            }
        }
    }
}

@Composable
private fun WithdrawButton(dispute: Dispute, enabled: Boolean, onWithdraw: () -> Unit) {
    var confirming by rememberSaveable { mutableStateOf(false) }
    NearbyOutlinedButton(
        text = "Rút khiếu nại",
        onClick = { confirming = true },
        enabled = enabled,
        borderColor = NearbyColors.BrickRed,
        contentColor = NearbyColors.BrickRed
    )
    if (confirming) {
        ConfirmActionDialog(
            title = "Rút khiếu nại?",
            text = if (dispute.type == DisputeType.NO_SHOW.name) {
                "Rút lại nghĩa là bạn xác nhận đã vắng mặt và có thể bị trừ điểm uy tín."
            } else {
                "Khiếu nại sẽ đóng lại. Giao dịch đang tạm dừng sẽ tiếp tục."
            },
            confirmLabel = "Rút khiếu nại",
            onDismiss = { confirming = false },
            onConfirm = onWithdraw
        )
    }
}

@Preview(heightDp = 900)
@Composable
private fun DisputeDetailPreview() {
    NearbyTheme {
        DisputeDetailScreen(
            state = DisputeDetailUiState(
                loading = false,
                canWithdraw = true,
                dispute = Dispute(
                    id = "d1",
                    type = "TRANSACTION",
                    transactionId = "t1",
                    raisedBy = "u1",
                    reasonCode = "DEFECTIVE",
                    description = "Máy không lên nguồn.",
                    status = DisputeStatus.OPEN,
                    resolutionActions = emptyList(),
                    resolutionNote = null,
                    createdAt = "2026-12-27T03:00:00Z",
                    endedAt = null,
                    myEvidence = emptyList()
                )
            ),
            onBack = {},
            onRetry = {},
            onMessageShown = {},
            onDescribe = {},
            onAddPhoto = { _, _, _ -> },
            onRetryPhoto = {},
            onRemovePhoto = {},
            onAddEvidence = {},
            onWithdraw = {},
            onOpenTransaction = {}
        )
    }
}
