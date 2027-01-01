package vn.edu.uit.nearby.ui.transaction

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import vn.edu.uit.nearby.core.designsystem.BannerTone
import vn.edu.uit.nearby.core.designsystem.NearbyBanner
import vn.edu.uit.nearby.core.designsystem.NearbyCard
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.core.designsystem.NearbyOutlinedButton
import vn.edu.uit.nearby.core.designsystem.NearbyPrimaryButton
import vn.edu.uit.nearby.core.designsystem.NearbyTextButton
import vn.edu.uit.nearby.domain.model.ReviewInput
import vn.edu.uit.nearby.ui.moderation.SellerRefundCard
import vn.edu.uit.nearby.domain.model.ReviewTag
import vn.edu.uit.nearby.domain.model.TradeRole
import vn.edu.uit.nearby.domain.model.TransactionAction
import vn.edu.uit.nearby.domain.model.TransactionDetail
import vn.edu.uit.nearby.domain.model.TransactionStatus
import vn.edu.uit.nearby.ui.listing.components.ListingPill
import vn.edu.uit.nearby.ui.payment.TradePaymentCard
import vn.edu.uit.nearby.ui.payment.showsPayment

private val LOCATION_PERMISSIONS = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION
)

private fun Context.hasFineLocation(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED

@Composable
fun TransactionDetailRoute(
    transactionId: String,
    onBack: () -> Unit,
    onOpenListing: (String) -> Unit,
    onReportProblem: () -> Unit,
    onContestNoShow: (appointmentId: String) -> Unit,
    onOpenDisputes: () -> Unit,
    onOpenRefund: (String) -> Unit,
    onOpenPayment: () -> Unit,
    viewModel: TransactionDetailViewModel = hiltViewModel()
) {
    LaunchedEffect(transactionId) { viewModel.start(transactionId) }
    // Paying changes the version that the next command has to send.
    LifecycleResumeEffect(viewModel) {
        viewModel.reload()
        onPauseOrDispose {}
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // What to do once the location permission answer comes back.
    var afterPermission by remember { mutableStateOf<(() -> Unit)?>(null) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        val action = afterPermission
        afterPermission = null
        if (granted[Manifest.permission.ACCESS_FINE_LOCATION] == true) {
            action?.invoke()
        } else {
            viewModel.locationPermissionDenied()
        }
    }
    fun withLocation(action: () -> Unit) {
        if (context.hasFineLocation()) {
            action()
        } else {
            afterPermission = action
            permissionLauncher.launch(LOCATION_PERMISSIONS)
        }
    }

    TransactionDetailScreen(
        state = state,
        partnerTags = viewModel.tagsForPartner(),
        onBack = onBack,
        onRefresh = { viewModel.reload() },
        onOpenListing = onOpenListing,
        onReportProblem = onReportProblem,
        onContestNoShow = onContestNoShow,
        onOpenDisputes = onOpenDisputes,
        onOpenRefund = onOpenRefund,
        onOpenPayment = onOpenPayment,
        onMessageShown = viewModel::consumeMessage,
        onMarkSold = viewModel::markSold,
        onDenySale = viewModel::denySale,
        onAccept = viewModel::accept,
        onReject = viewModel::reject,
        onWithdraw = viewModel::withdraw,
        onCancel = viewModel::cancel,
        onConfirmHandover = viewModel::confirmHandover,
        onConfirmReceipt = viewModel::confirmReceipt,
        onProposeMeeting = { minutes, place, note, useMyLocation ->
            if (useMyLocation) {
                withLocation { viewModel.proposeMeeting(minutes, place, note, true) }
            } else {
                viewModel.proposeMeeting(minutes, place, note, false)
            }
        },
        onConfirmMeeting = viewModel::confirmMeeting,
        onDeclineMeeting = viewModel::declineMeeting,
        onCancelMeeting = viewModel::cancelMeeting,
        onReportNoShow = viewModel::reportNoShow,
        onCheckIn = { withLocation(viewModel::checkIn) },
        onOpenAppSettings = {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
            )
        },
        onStartEditingReview = viewModel::startEditingReview,
        onStopEditingReview = viewModel::stopEditingReview,
        onSubmitReview = viewModel::submitReview
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailScreen(
    state: TransactionDetailUiState,
    partnerTags: List<ReviewTag>,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onOpenListing: (String) -> Unit,
    onReportProblem: () -> Unit,
    onContestNoShow: (appointmentId: String) -> Unit,
    onOpenDisputes: () -> Unit,
    onOpenPayment: () -> Unit,
    onMessageShown: () -> Unit,
    onAccept: () -> Unit,
    onReject: () -> Unit,
    onWithdraw: () -> Unit,
    onCancel: (String) -> Unit,
    onConfirmHandover: () -> Unit,
    onConfirmReceipt: () -> Unit,
    onMarkSold: () -> Unit,
    onDenySale: () -> Unit,
    onProposeMeeting: (Long, String, String, Boolean) -> Unit,
    onConfirmMeeting: () -> Unit,
    onDeclineMeeting: () -> Unit,
    onCancelMeeting: () -> Unit,
    onReportNoShow: () -> Unit,
    onCheckIn: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onStartEditingReview: () -> Unit,
    onStopEditingReview: () -> Unit,
    onSubmitReview: (ReviewInput) -> Unit,
    onOpenRefund: (String) -> Unit = {}
) {
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            onMessageShown()
        }
    }
    Scaffold(
        containerColor = NearbyColors.CanvasMint,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = NearbyColors.CanvasMint),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                title = { Text("Chi tiết giao dịch", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Tải lại")
                    }
                }
            )
        }
    ) { padding ->
        val detail = state.detail
        when {
            detail == null && state.loading -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator(color = NearbyColors.DeepPine) }

            detail == null -> NearbyBanner(
                message = state.loadError ?: "Không tải được giao dịch.",
                tone = BannerTone.ERROR,
                modifier = Modifier
                    .padding(padding)
                    .padding(16.dp)
            )

            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SummaryCard(detail, state.counterpartName, onOpenListing)
                if (showsPayment(detail.summary)) TradePaymentCard(detail.summary, onOpenPayment)
                detail.contestableNoShow
                    ?.takeIf { detail.summary.status != TransactionStatus.ACCEPTED || it != detail.noShowAppointment }
                    ?.let { NoShowCard(it, detail.summary.counterpartId, onContest = { onContestNoShow(it.id) }) }
                when (detail.summary.status) {
                    TransactionStatus.OFFERED -> OfferCard(detail, state.busy, onAccept, onReject, onWithdraw)
                    TransactionStatus.ACCEPTED -> {
                        MeetingCard(
                            detail = detail,
                            state = state,
                            onProposeMeeting = onProposeMeeting,
                            onConfirmMeeting = onConfirmMeeting,
                            onDeclineMeeting = onDeclineMeeting,
                            onCancelMeeting = onCancelMeeting,
                            onReportNoShow = onReportNoShow,
                            onContestNoShow = onContestNoShow
                        )
                        val appointment = detail.currentAppointment
                        if (appointment?.status == "CONFIRMED") {
                            CheckInCard(state.checkIn, detail.currentAppointment, onCheckIn, onOpenAppSettings)
                        }
                        CompletionCard(
                            detail = detail,
                            busy = state.busy,
                            onConfirmHandover = onConfirmHandover,
                            onConfirmReceipt = onConfirmReceipt,
                            onMarkSold = onMarkSold,
                            onDenySale = onDenySale,
                            onCancel = onCancel
                        )
                    }
                    TransactionStatus.COMPLETED -> ReviewCard(
                        state = state,
                        partnerTags = partnerTags,
                        onStartEditing = onStartEditingReview,
                        onStopEditing = onStopEditingReview,
                        onSubmitReview = onSubmitReview
                    )
                    else -> NearbyBanner(
                        message = "Giao dịch đã kết thúc: ${transactionStatusLabel(detail.summary.status).text}.",
                        tone = BannerTone.INFO
                    )
                }
                state.sellerRefund?.let { refund ->
                    SellerRefundCard(refund) {
                        NearbyOutlinedButton("Xem yêu cầu hoàn tiền", onClick = { onOpenRefund(refund.disputeId) }, compact = true)
                    }
                }
                if (detail.onHold) {
                    NearbyBanner(message = "Giao dịch đang có khiếu nại nên tạm dừng.", tone = BannerTone.WARNING)
                    NearbyOutlinedButton(text = "Xem khiếu nại", onClick = onOpenDisputes, compact = true)
                }
                if (TransactionAction.REPORT_PROBLEM in detail.actions) {
                    NearbyTextButton("Báo cáo vấn đề", onClick = onReportProblem, contentColor = NearbyColors.BrickRed)
                }
            }
        }
    }
}

@Composable
internal fun ConfirmActionDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            TextButton(onClick = { onDismiss(); onConfirm() }) { Text(confirmLabel, color = NearbyColors.BrickRed) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Không") } }
    )
}

@Composable
internal fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = NearbyColors.CharcoalSlate)
}

/** Card of the transaction screens: keeps its lines apart and its body text at one size. */
@Composable
internal fun TradeCard(content: @Composable ColumnScope.() -> Unit) {
    NearbyCard {
        ProvideTextStyle(MaterialTheme.typography.bodyMedium) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                content = content
            )
        }
    }
}

/** Buttons at the bottom of a [TradeCard], side by side when they fit. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CardActions(content: @Composable () -> Unit) {
    FlowRow(
        modifier = Modifier.padding(top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) { content() }
}

@Composable
private fun SummaryCard(detail: TransactionDetail, counterpartName: String?, onOpenListing: (String) -> Unit) {
    val summary = detail.summary
    val status = transactionStatusLabel(summary.status)
    TradeCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = summary.listingTitle ?: "Tin đã xóa",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            ListingPill(label = status.text, background = status.background, contentColor = status.content)
        }
        Text(
            text = formatVnd(summary.price),
            style = MaterialTheme.typography.titleMedium,
            color = NearbyColors.DeepPine
        )
        if (detail.listPrice != summary.price) {
            Text("Giá đăng ${formatVnd(detail.listPrice)}", color = NearbyColors.MutedSlate)
        }
        Text(
            text = (if (summary.role == TradeRole.BUYER) "Người bán: " else "Người mua: ") + (counterpartName ?: "…"),
            color = NearbyColors.MutedSlate
        )
        detail.note?.let { Text("“$it”", color = NearbyColors.MutedSlate) }
        CardActions {
            NearbyOutlinedButton(text = "Xem tin đăng", onClick = { onOpenListing(summary.listingId) }, compact = true)
        }
    }
}

@Composable
private fun OfferCard(
    detail: TransactionDetail,
    busy: Boolean,
    onAccept: () -> Unit,
    onReject: () -> Unit,
    onWithdraw: () -> Unit
) {
    TradeCard {
        SectionTitle("Đề nghị mua")
        detail.summary.expiresAt?.let { Text("Hết hạn lúc ${formatTime(it)}", color = NearbyColors.MutedSlate) }
        if (TransactionAction.ACCEPT in detail.actions) {
            Text("Chấp nhận thì tin được giữ cho người mua này.")
            CardActions {
                NearbyPrimaryButton(text = "Chấp nhận", onClick = onAccept, loading = busy, enabled = !busy, compact = true)
                NearbyOutlinedButton(text = "Từ chối", onClick = onReject, enabled = !busy, borderColor = NearbyColors.BrickRed, contentColor = NearbyColors.BrickRed, compact = true)
            }
        } else {
            Text("Đang chờ người bán trả lời.")
        }
        if (TransactionAction.WITHDRAW in detail.actions) {
            CardActions {
                NearbyOutlinedButton(text = "Rút đề nghị", onClick = onWithdraw, enabled = !busy, compact = true)
            }
        }
    }
}

private val CANCEL_REASONS = listOf(
    "CHANGED_MIND" to "Đổi ý",
    "ITEM_UNAVAILABLE" to "Món đồ không còn",
    "PRICE_DISAGREEMENT" to "Không thống nhất giá",
    "COUNTERPART_NO_SHOW" to "Bên kia không đến",
    "OTHER" to "Lý do khác"
)

private val COMPLETION_ACTIONS = setOf(
    TransactionAction.CONFIRM_HANDOVER,
    TransactionAction.CONFIRM_RECEIPT,
    TransactionAction.MARK_SOLD,
    TransactionAction.DENY_SALE,
    TransactionAction.CANCEL
)

@Composable
private fun CompletionCard(
    detail: TransactionDetail,
    busy: Boolean,
    onConfirmHandover: () -> Unit,
    onConfirmReceipt: () -> Unit,
    onMarkSold: () -> Unit,
    onDenySale: () -> Unit,
    onCancel: (String) -> Unit
) {
    var showCancel by rememberSaveable { mutableStateOf(false) }
    var showMarkSold by rememberSaveable { mutableStateOf(false) }
    var showDenySale by rememberSaveable { mutableStateOf(false) }
    TradeCard {
        SectionTitle("Hoàn tất giao dịch")
        Text("Người bán: " + (detail.sellerConfirmedAt?.let { "đã giao lúc ${formatTime(it)}" } ?: "chưa giao"))
        Text("Người mua: " + (detail.buyerConfirmedAt?.let { "đã nhận lúc ${formatTime(it)}" } ?: "chưa nhận"))
        detail.saleMarkedAt?.let { Text("Đánh dấu đã bán lúc ${formatTime(it)}", color = NearbyColors.MutedSlate) }
        detail.autoCompleteAt?.let {
            Text("Tự hoàn tất lúc ${formatTime(it)} nếu bên kia không xác nhận.", color = NearbyColors.MutedSlate)
        }
        if (detail.actions.any { it in COMPLETION_ACTIONS }) {
            CardActions {
                if (TransactionAction.CONFIRM_HANDOVER in detail.actions) {
                    NearbyPrimaryButton(text = "Tôi đã giao hàng", onClick = onConfirmHandover, loading = busy, enabled = !busy, compact = true)
                }
                if (TransactionAction.CONFIRM_RECEIPT in detail.actions) {
                    NearbyPrimaryButton(text = "Tôi đã nhận hàng", onClick = onConfirmReceipt, loading = busy, enabled = !busy, compact = true)
                }
                if (TransactionAction.MARK_SOLD in detail.actions) {
                    NearbyOutlinedButton(text = "Đánh dấu đã bán", onClick = { showMarkSold = true }, enabled = !busy, compact = true)
                }
                if (TransactionAction.DENY_SALE in detail.actions) {
                    NearbyOutlinedButton(
                        text = "Tôi không mua món này",
                        onClick = { showDenySale = true },
                        enabled = !busy,
                        borderColor = NearbyColors.BrickRed,
                        contentColor = NearbyColors.BrickRed,
                        compact = true
                    )
                }
                if (TransactionAction.CANCEL in detail.actions) {
                    NearbyTextButton("Hủy giao dịch", onClick = { showCancel = true }, enabled = !busy, contentColor = NearbyColors.BrickRed)
                }
            }
        }
    }
    if (showMarkSold) {
        ConfirmActionDialog(
            title = "Đánh dấu đã bán?",
            text = "Tin chuyển sang đã bán cho người mua này và được tính là bạn đã giao hàng. " +
                "Người mua có 72 giờ để từ chối nếu không đúng.",
            confirmLabel = "Đã bán",
            onDismiss = { showMarkSold = false },
            onConfirm = onMarkSold
        )
    }
    if (showDenySale) {
        ConfirmActionDialog(
            title = "Bạn không mua món này?",
            text = "Giao dịch sẽ bị hủy và tin mở bán lại. Bạn không thể hoàn tác.",
            confirmLabel = "Từ chối giao dịch",
            onDismiss = { showDenySale = false },
            onConfirm = onDenySale
        )
    }
    if (showCancel) {
        var reason by rememberSaveable { mutableStateOf(CANCEL_REASONS.first().first) }
        AlertDialog(
            onDismissRequest = { showCancel = false },
            title = { Text("Hủy giao dịch?") },
            text = {
                Column {
                    Text("Tin sẽ mở bán lại. Hủy sát giờ hẹn có thể ảnh hưởng uy tín.")
                    CANCEL_REASONS.forEach { (code, label) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = reason == code, onClick = { reason = code })
                            Text(label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCancel = false; onCancel(reason) }) { Text("Hủy giao dịch", color = NearbyColors.BrickRed) }
            },
            dismissButton = { TextButton(onClick = { showCancel = false }) { Text("Không") } }
        )
    }
}
