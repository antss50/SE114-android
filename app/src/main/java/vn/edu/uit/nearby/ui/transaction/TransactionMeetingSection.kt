package vn.edu.uit.nearby.ui.transaction

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import vn.edu.uit.nearby.core.designsystem.BannerTone
import vn.edu.uit.nearby.core.designsystem.NearbyBanner
import vn.edu.uit.nearby.core.designsystem.NearbyCard
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.core.designsystem.NearbyOutlinedButton
import vn.edu.uit.nearby.core.designsystem.NearbyPrimaryButton
import vn.edu.uit.nearby.core.designsystem.NearbyTextField
import vn.edu.uit.nearby.domain.model.Appointment
import vn.edu.uit.nearby.domain.model.AppointmentStatus
import vn.edu.uit.nearby.domain.model.CheckInState
import vn.edu.uit.nearby.domain.model.TransactionAction
import vn.edu.uit.nearby.domain.model.TransactionDetail

@Composable
internal fun MeetingCard(
    detail: TransactionDetail,
    state: TransactionDetailUiState,
    onProposeMeeting: (Long, String, String, Boolean) -> Unit,
    onConfirmMeeting: () -> Unit,
    onDeclineMeeting: () -> Unit,
    onCancelMeeting: () -> Unit,
    onReportNoShow: () -> Unit,
    onContestNoShow: (appointmentId: String) -> Unit
) {
    var showDialog by rememberSaveable { mutableStateOf(false) }
    var showCancel by rememberSaveable { mutableStateOf(false) }
    var showNoShow by rememberSaveable { mutableStateOf(false) }
    val noShow = detail.noShowAppointment
    val appointment = detail.currentAppointment
    NearbyCard {
        SectionTitle("Lịch hẹn gặp")
        if (noShow != null) {
            NoShowInfo(noShow, partnerId = detail.summary.counterpartId, onContest = { onContestNoShow(noShow.id) })
        } else if (appointment == null) {
            Text("Chưa có lịch hẹn. Hai bên chốt giờ và nơi gặp để giao hàng.", color = NearbyColors.MutedSlate)
        } else {
            AppointmentInfo(appointment)
            val proposedByPartner = appointment.proposedBy == detail.summary.counterpartId
            if (appointment.status == "PROPOSED") {
                if (proposedByPartner) {
                    NearbyPrimaryButton(text = "Đồng ý lịch hẹn", onClick = onConfirmMeeting, loading = state.busy, enabled = !state.busy, compact = true)
                    NearbyOutlinedButton(text = "Từ chối lịch hẹn", onClick = onDeclineMeeting, enabled = !state.busy, compact = true)
                } else {
                    Text("Đang chờ bên kia đồng ý.", color = NearbyColors.MutedSlate)
                }
            }
        }
        if (TransactionAction.PROPOSE_APPOINTMENT in detail.actions) {
            NearbyOutlinedButton(
                text = if (appointment == null) "Đề xuất lịch hẹn" else "Đổi lịch hẹn",
                onClick = { showDialog = true },
                enabled = !state.busy,
                compact = true
            )
        }
        if (state.canReportNoShow) {
            NearbyOutlinedButton(
                text = "Báo bên kia vắng mặt",
                onClick = { showNoShow = true },
                enabled = !state.busy,
                borderColor = NearbyColors.BrickRed,
                contentColor = NearbyColors.BrickRed,
                compact = true
            )
        }
        if (appointment != null && !detail.onHold) {
            TextButton(onClick = { showCancel = true }, enabled = !state.busy) {
                Text("Hủy lịch hẹn", color = NearbyColors.BrickRed)
            }
        }
    }
    if (showCancel) {
        ConfirmActionDialog(
            title = "Hủy lịch hẹn?",
            text = "Chỉ hủy buổi hẹn này. Giao dịch vẫn giữ nguyên và hai bên có thể hẹn lại.",
            confirmLabel = "Hủy lịch hẹn",
            onDismiss = { showCancel = false },
            onConfirm = onCancelMeeting
        )
    }
    if (showNoShow) {
        ConfirmActionDialog(
            title = "Bên kia không đến?",
            text = "Bên kia có 48 giờ để khiếu nại. Nếu không khiếu nại, họ bị trừ điểm uy tín.",
            confirmLabel = "Báo vắng mặt",
            onDismiss = { showNoShow = false },
            onConfirm = onReportNoShow
        )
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

/** For a no-show report the meeting card no longer shows. */
@Composable
internal fun NoShowCard(appointment: Appointment, partnerId: String, onContest: () -> Unit) {
    NearbyCard {
        SectionTitle("Báo vắng mặt")
        NoShowInfo(appointment, partnerId, onContest)
    }
}

@Composable
private fun NoShowInfo(appointment: Appointment, partnerId: String, onContest: () -> Unit) {
    AppointmentInfo(appointment)
    val reportedAgainstMe = appointment.status == AppointmentStatus.NO_SHOW_REPORTED &&
        appointment.noShowReportedBy == partnerId
    val message = when {
        appointment.status == AppointmentStatus.NO_SHOW_CONFIRMED -> "Báo vắng mặt đã được xác nhận."
        appointment.status == AppointmentStatus.DISPUTED -> "Báo vắng mặt đang được khiếu nại, chờ quản trị viên xử lý."
        reportedAgainstMe ->
            "Bên kia báo bạn vắng mặt. Bạn có thể phản đối đến ${formatTime(appointment.contestDeadlineAt)}."
        else -> "Bạn đã báo bên kia vắng mặt. Họ có thể khiếu nại tới ${formatTime(appointment.contestDeadlineAt)}."
    }
    NearbyBanner(message = message, tone = BannerTone.WARNING)
    if (reportedAgainstMe) NearbyOutlinedButton(text = "Tôi không vắng mặt", onClick = onContest, compact = true)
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
internal fun CheckInCard(checkIn: CheckInUi, onCheckIn: () -> Unit, onOpenAppSettings: () -> Unit) {
    NearbyCard {
        SectionTitle("Check-in tại điểm hẹn")
        Text(
            "Khi tới nơi, bấm \"Tôi đã đến\". Nearby lấy vị trí mới của máy và so với điểm hẹn (trong 100 m, " +
                "từ 30 phút trước tới 30 phút sau giờ hẹn). Check-in không chứng minh đã trao hàng.",
            style = MaterialTheme.typography.bodySmall,
            color = NearbyColors.MutedSlate
        )
        Text(
            text = when {
                checkIn.myCheckInAt != null -> "Bạn: đã check-in lúc ${formatTime(checkIn.myCheckInAt)}"
                checkIn.checkedIn -> "Bạn: đã check-in"
                else -> "Bạn: chưa check-in"
            },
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
                checkIn.error != null || checkIn.checkedIn -> "Thử lại / check-in lại"
                else -> "Tôi đã đến"
            },
            onClick = onCheckIn,
            loading = checkIn.running,
            enabled = !checkIn.running,
            compact = true
        )
        if (checkIn.gpsProblem) {
            TextButton(onClick = onOpenAppSettings) { Text("Mở cài đặt quyền vị trí") }
        }
    }
}
