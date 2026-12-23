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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import vn.edu.uit.nearby.core.designsystem.BannerTone
import vn.edu.uit.nearby.core.designsystem.NearbyBanner
import vn.edu.uit.nearby.core.designsystem.NearbyCard
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.core.designsystem.NearbyOutlinedButton
import vn.edu.uit.nearby.core.designsystem.NearbyPrimaryButton
import vn.edu.uit.nearby.core.designsystem.NearbyTextField
import vn.edu.uit.nearby.domain.model.Appointment
import vn.edu.uit.nearby.domain.model.CheckInState
import vn.edu.uit.nearby.domain.model.ReviewInput
import vn.edu.uit.nearby.domain.model.ReviewSummary
import vn.edu.uit.nearby.domain.model.ReviewTag
import vn.edu.uit.nearby.domain.model.TradeRole
import vn.edu.uit.nearby.domain.model.TransactionAction
import vn.edu.uit.nearby.domain.model.TransactionDetail
import vn.edu.uit.nearby.domain.model.TransactionStatus
import vn.edu.uit.nearby.ui.listing.components.ListingPill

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
    viewModel: TransactionDetailViewModel = hiltViewModel()
) {
    LaunchedEffect(transactionId) { viewModel.start(transactionId) }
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
        onMessageShown = viewModel::consumeMessage,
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
        onCheckIn = { withLocation(viewModel::checkIn) },
        onOpenAppSettings = {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
            )
        },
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
    onMessageShown: () -> Unit,
    onAccept: () -> Unit,
    onReject: () -> Unit,
    onWithdraw: () -> Unit,
    onCancel: (String) -> Unit,
    onConfirmHandover: () -> Unit,
    onConfirmReceipt: () -> Unit,
    onProposeMeeting: (Long, String, String, Boolean) -> Unit,
    onConfirmMeeting: () -> Unit,
    onDeclineMeeting: () -> Unit,
    onCheckIn: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onSubmitReview: (ReviewInput) -> Unit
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
                when (detail.summary.status) {
                    TransactionStatus.OFFERED -> OfferCard(detail, state.busy, onAccept, onReject, onWithdraw)
                    TransactionStatus.ACCEPTED -> {
                        MeetingCard(detail, state, onProposeMeeting, onConfirmMeeting, onDeclineMeeting)
                        val appointment = detail.currentAppointment
                        if (appointment?.status == "CONFIRMED") {
                            CheckInCard(state.checkIn, onCheckIn, onOpenAppSettings)
                        }
                        CompletionCard(detail, state.busy, onConfirmHandover, onConfirmReceipt, onCancel)
                    }
                    TransactionStatus.COMPLETED -> ReviewCard(state, partnerTags, onSubmitReview)
                    else -> NearbyBanner(
                        message = "Giao dịch đã kết thúc: ${transactionStatusLabel(detail.summary.status).text}.",
                        tone = BannerTone.INFO
                    )
                }
                if (detail.onHold) {
                    NearbyBanner(message = "Giao dịch đang có khiếu nại nên tạm dừng.", tone = BannerTone.WARNING)
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = NearbyColors.CharcoalSlate)
}

@Composable
private fun SummaryCard(detail: TransactionDetail, counterpartName: String?, onOpenListing: (String) -> Unit) {
    val summary = detail.summary
    val status = transactionStatusLabel(summary.status)
    NearbyCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = summary.listingTitle ?: "Tin đã xóa",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            ListingPill(label = status.text, background = status.background, contentColor = status.content)
        }
        Text("Giá đề nghị: ${formatVnd(summary.price)} (giá đăng ${formatVnd(detail.listPrice)})", color = NearbyColors.DeepPine)
        Text(
            text = (if (summary.role == TradeRole.BUYER) "Bạn mua của " else "Bạn bán cho ") + (counterpartName ?: "…"),
            color = NearbyColors.MutedSlate
        )
        detail.note?.let { Text("Lời nhắn: $it", color = NearbyColors.MutedSlate) }
        TextButton(onClick = { onOpenListing(summary.listingId) }) { Text("Xem tin đăng") }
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
    NearbyCard {
        SectionTitle("Đề nghị mua")
        detail.summary.expiresAt?.let { Text("Đề nghị hết hạn lúc ${formatTime(it)}", color = NearbyColors.MutedSlate) }
        if (TransactionAction.ACCEPT in detail.actions) {
            Text("Người mua muốn mua với giá ${formatVnd(detail.summary.price)}. Chấp nhận thì tin được giữ cho họ.")
            NearbyPrimaryButton(text = "Chấp nhận", onClick = onAccept, loading = busy, enabled = !busy)
            NearbyOutlinedButton(text = "Từ chối", onClick = onReject, enabled = !busy, borderColor = NearbyColors.BrickRed, contentColor = NearbyColors.BrickRed)
        } else {
            Text("Đang chờ người bán trả lời.")
        }
        if (TransactionAction.WITHDRAW in detail.actions) {
            NearbyOutlinedButton(text = "Rút đề nghị", onClick = onWithdraw, enabled = !busy)
        }
    }
}

@Composable
private fun MeetingCard(
    detail: TransactionDetail,
    state: TransactionDetailUiState,
    onProposeMeeting: (Long, String, String, Boolean) -> Unit,
    onConfirmMeeting: () -> Unit,
    onDeclineMeeting: () -> Unit
) {
    var showDialog by rememberSaveable { mutableStateOf(false) }
    val appointment = detail.currentAppointment
    NearbyCard {
        SectionTitle("Lịch hẹn gặp")
        if (appointment == null) {
            Text("Chưa có lịch hẹn. Hai bên chốt giờ và nơi gặp để giao hàng.", color = NearbyColors.MutedSlate)
        } else {
            AppointmentInfo(appointment)
            val proposedByPartner = appointment.proposedBy == detail.summary.counterpartId
            if (appointment.status == "PROPOSED") {
                if (proposedByPartner) {
                    NearbyPrimaryButton(text = "Đồng ý lịch hẹn", onClick = onConfirmMeeting, loading = state.busy, enabled = !state.busy)
                    NearbyOutlinedButton(text = "Từ chối lịch hẹn", onClick = onDeclineMeeting, enabled = !state.busy)
                } else {
                    Text("Đang chờ bên kia đồng ý.", color = NearbyColors.MutedSlate)
                }
            }
        }
        if (TransactionAction.PROPOSE_APPOINTMENT in detail.actions) {
            NearbyOutlinedButton(
                text = if (appointment == null) "Đề xuất lịch hẹn" else "Đổi lịch hẹn",
                onClick = { showDialog = true },
                enabled = !state.busy
            )
        }
    }
    if (showDialog) {
        MeetingDialog(
            hasListingPoint = state.listingPoint != null,
            onDismiss = { showDialog = false },
            onSubmit = { minutes, place, note, useMyLocation ->
                showDialog = false
                onProposeMeeting(minutes, place, note, useMyLocation)
            }
        )
    }
}

@Composable
private fun AppointmentInfo(appointment: Appointment) {
    Text(appointment.placeName, fontWeight = FontWeight.SemiBold)
    Text("Lúc ${formatTime(appointment.meetAt)} · ${appointmentStatusLabel(appointment.status)}")
    appointment.place?.let {
        Text(
            "Tọa độ điểm hẹn: %.5f, %.5f (chỉ hai bên thấy)".format(it.latitude, it.longitude),
            style = MaterialTheme.typography.bodySmall,
            color = NearbyColors.MutedSlate
        )
    }
    appointment.note?.let { Text("Ghi chú: $it", color = NearbyColors.MutedSlate) }
}

private val MEETING_OFFSETS = listOf(10L to "10 phút nữa", 30L to "30 phút nữa", 60L to "1 giờ nữa", 180L to "3 giờ nữa", 1440L to "Giờ này ngày mai")

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MeetingDialog(
    hasListingPoint: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (Long, String, String, Boolean) -> Unit
) {
    var minutes by rememberSaveable { mutableLongStateOf(30L) }
    var place by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var useMyLocation by rememberSaveable { mutableStateOf(!hasListingPoint) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Đề xuất lịch hẹn") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Thời gian", fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MEETING_OFFSETS.forEach { (value, label) ->
                        FilterChip(selected = minutes == value, onClick = { minutes = value }, label = { Text(label) })
                    }
                }
                NearbyTextField(value = place, onValueChange = { place = it.take(100) }, label = "Địa điểm", placeholder = "VD: Cổng trường UIT")
                NearbyTextField(value = note, onValueChange = { note = it.take(200) }, label = "Ghi chú (không bắt buộc)")
                Text("Tọa độ điểm hẹn dùng để check-in", fontWeight = FontWeight.SemiBold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = useMyLocation, onClick = { useMyLocation = true })
                    Text("Vị trí hiện tại của tôi")
                }
                if (hasListingPoint) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = !useMyLocation, onClick = { useMyLocation = false })
                        Text("Vị trí của tin đăng")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSubmit(minutes, place, note, useMyLocation) }, enabled = place.isNotBlank()) {
                Text("Gửi lịch hẹn")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Hủy") } }
    )
}

@Composable
private fun CheckInCard(checkIn: CheckInUi, onCheckIn: () -> Unit, onOpenAppSettings: () -> Unit) {
    NearbyCard {
        SectionTitle("Check-in tại điểm hẹn")
        Text(
            "Khi tới nơi, bấm \"Tôi đã đến\". Nearby lấy vị trí mới của máy và so với điểm hẹn (trong 100 m, " +
                "từ 30 phút trước tới 30 phút sau giờ hẹn). Check-in không chứng minh đã trao hàng.",
            style = MaterialTheme.typography.bodySmall,
            color = NearbyColors.MutedSlate
        )
        Text(
            text = checkIn.myCheckInAt?.let { "Bạn: đã check-in lúc ${formatTime(it)}" } ?: "Bạn: chưa check-in",
            fontWeight = FontWeight.SemiBold
        )
        checkIn.state?.let {
            val tone = when (it) {
                CheckInState.BOTH_NEAR_MEETING -> BannerTone.SUCCESS
                CheckInState.OUTSIDE_RANGE, CheckInState.NO_MEETING_POINT -> BannerTone.WARNING
                else -> BannerTone.INFO
            }
            NearbyBanner(message = checkInStateText(it), tone = tone)
        }
        checkIn.error?.let { NearbyBanner(message = it, tone = BannerTone.ERROR) }
        NearbyPrimaryButton(
            text = when {
                checkIn.running -> "Đang lấy vị trí…"
                checkIn.error != null || checkIn.myCheckInAt != null -> "Thử lại / check-in lại"
                else -> "Tôi đã đến"
            },
            onClick = onCheckIn,
            loading = checkIn.running,
            enabled = !checkIn.running
        )
        if (checkIn.gpsProblem) {
            TextButton(onClick = onOpenAppSettings) { Text("Mở cài đặt quyền vị trí") }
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

@Composable
private fun CompletionCard(
    detail: TransactionDetail,
    busy: Boolean,
    onConfirmHandover: () -> Unit,
    onConfirmReceipt: () -> Unit,
    onCancel: (String) -> Unit
) {
    var showCancel by rememberSaveable { mutableStateOf(false) }
    NearbyCard {
        SectionTitle("Hoàn tất giao dịch")
        Text("Người bán: " + (detail.sellerConfirmedAt?.let { "đã giao lúc ${formatTime(it)}" } ?: "chưa xác nhận giao"))
        Text("Người mua: " + (detail.buyerConfirmedAt?.let { "đã nhận lúc ${formatTime(it)}" } ?: "chưa xác nhận nhận"))
        detail.autoCompleteAt?.let {
            Text("Nếu bên kia không xác nhận, hệ thống tự hoàn tất lúc ${formatTime(it)}.", color = NearbyColors.MutedSlate)
        }
        if (TransactionAction.CONFIRM_HANDOVER in detail.actions) {
            NearbyPrimaryButton(text = "Tôi đã giao hàng", onClick = onConfirmHandover, loading = busy, enabled = !busy)
        }
        if (TransactionAction.CONFIRM_RECEIPT in detail.actions) {
            NearbyPrimaryButton(text = "Tôi đã nhận hàng", onClick = onConfirmReceipt, loading = busy, enabled = !busy)
        }
        if (TransactionAction.CANCEL in detail.actions) {
            TextButton(onClick = { showCancel = true }, enabled = !busy) {
                Text("Hủy giao dịch", color = NearbyColors.BrickRed)
            }
        }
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReviewCard(state: TransactionDetailUiState, partnerTags: List<ReviewTag>, onSubmitReview: (ReviewInput) -> Unit) {
    val context = state.review.context
    NearbyCard {
        SectionTitle("Đánh giá")
        NearbyBanner(message = "Giao dịch đã hoàn tất, tin chuyển sang đã bán.", tone = BannerTone.SUCCESS)
        when {
            context == null -> CircularProgressIndicator(color = NearbyColors.DeepPine, modifier = Modifier.size(24.dp))
            context.canReview -> ReviewForm(
                partnerName = context.partnerName,
                daysLeft = context.daysLeft,
                tags = partnerTags,
                submitting = state.review.submitting,
                onSubmit = onSubmitReview
            )
            else -> context.myReview?.let {
                ReviewView(
                    title = "Đánh giá của bạn" + if (it.status == "PUBLISHED") "" else " (hiện khi bên kia cũng đánh giá)",
                    review = it
                )
            } ?: Text("Đã hết hạn đánh giá.", color = NearbyColors.MutedSlate)
        }
        context?.partnerReview?.let { ReviewView(title = "${context.partnerName ?: "Bên kia"} đánh giá bạn", review = it) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReviewForm(
    partnerName: String?,
    daysLeft: Int,
    tags: List<ReviewTag>,
    submitting: Boolean,
    onSubmit: (ReviewInput) -> Unit
) {
    var stars by rememberSaveable { mutableIntStateOf(5) }
    var wouldTradeAgain by rememberSaveable { mutableStateOf(true) }
    var comment by rememberSaveable { mutableStateOf("") }
    var selected by rememberSaveable { mutableStateOf(listOf<String>()) }
    val fitting = tags.filter { tagFitsStars(it.positive, stars) }
    Text("Đánh giá ${partnerName ?: "bên kia"} (còn $daysLeft ngày). Mỗi bên chỉ đánh giá một lần.")
    Row {
        (1..5).forEach { value ->
            IconButton(onClick = {
                stars = value
                val allowed = tags.filter { tagFitsStars(it.positive, value) }.map { it.code }.toSet()
                selected = selected.filter { it in allowed }
            }) {
                Icon(
                    imageVector = if (value <= stars) Icons.Filled.Star else Icons.Outlined.StarOutline,
                    contentDescription = "$value sao",
                    tint = NearbyColors.WarmAmber
                )
            }
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        fitting.forEach { tag ->
            FilterChip(
                selected = tag.code in selected,
                onClick = { selected = if (tag.code in selected) selected - tag.code else selected + tag.code },
                label = { Text(tag.label) }
            )
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Sẽ giao dịch lại", modifier = Modifier.weight(1f))
        Switch(checked = wouldTradeAgain, onCheckedChange = { wouldTradeAgain = it })
    }
    NearbyTextField(value = comment, onValueChange = { comment = it.take(500) }, label = "Nhận xét (không bắt buộc)")
    NearbyPrimaryButton(
        text = "Gửi đánh giá",
        loading = submitting,
        enabled = !submitting,
        onClick = { onSubmit(ReviewInput(stars, selected, wouldTradeAgain, comment)) }
    )
}

@Composable
private fun ReviewView(title: String, review: ReviewSummary) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, fontWeight = FontWeight.SemiBold)
        Text("★".repeat(review.stars) + "☆".repeat(5 - review.stars), color = NearbyColors.WarmAmber)
        if (review.tags.isNotEmpty()) Text(review.tags.joinToString { it.label }, color = NearbyColors.MutedSlate)
        review.comment?.let { Text("\"$it\"") }
    }
}
