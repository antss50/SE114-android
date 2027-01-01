package vn.edu.uit.nearby.ui.transaction

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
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
import org.maplibre.android.geometry.LatLng
import vn.edu.uit.nearby.core.designsystem.BannerTone
import vn.edu.uit.nearby.core.designsystem.NearbyBanner
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.core.designsystem.NearbyOutlinedButton
import vn.edu.uit.nearby.core.designsystem.NearbyPrimaryButton
import vn.edu.uit.nearby.core.designsystem.NearbyTextButton
import vn.edu.uit.nearby.core.designsystem.NearbyTextField
import vn.edu.uit.nearby.domain.model.Appointment
import vn.edu.uit.nearby.domain.model.AppointmentStatus
import vn.edu.uit.nearby.domain.model.CheckInState
import vn.edu.uit.nearby.domain.model.Coordinates
import vn.edu.uit.nearby.domain.model.TransactionAction
import vn.edu.uit.nearby.domain.model.TransactionDetail
import vn.edu.uit.nearby.ui.listing.components.formatDistanceMeters
import vn.edu.uit.nearby.ui.map.PlaceMap
import vn.edu.uit.nearby.ui.map.PlaceMapDialog
import vn.edu.uit.nearby.ui.map.PlaceMapPreview
import kotlin.math.roundToLong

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
    val answerable = noShow == null && appointment?.status == "PROPOSED" &&
        appointment.proposedBy == detail.summary.counterpartId
    val canPropose = TransactionAction.PROPOSE_APPOINTMENT in detail.actions
    val canCancel = appointment != null && !detail.onHold
    TradeCard {
        SectionTitle("Lịch hẹn gặp")
        if (noShow != null) {
            NoShowInfo(noShow, partnerId = detail.summary.counterpartId, onContest = { onContestNoShow(noShow.id) })
        } else if (appointment == null) {
            Text("Chưa có lịch hẹn.", color = NearbyColors.MutedSlate)
        } else {
            AppointmentInfo(appointment)
            if (appointment.status == "PROPOSED" && !answerable) {
                Text("Đang chờ bên kia đồng ý.", color = NearbyColors.MutedSlate)
            }
        }
        if (answerable || canPropose || state.canReportNoShow || canCancel) {
            CardActions {
                if (answerable) {
                    NearbyPrimaryButton(text = "Đồng ý", onClick = onConfirmMeeting, loading = state.busy, enabled = !state.busy, compact = true)
                    NearbyOutlinedButton(text = "Từ chối", onClick = onDeclineMeeting, enabled = !state.busy, compact = true)
                }
                if (canPropose) {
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
                if (canCancel) {
                    NearbyTextButton("Hủy lịch hẹn", onClick = { showCancel = true }, enabled = !state.busy, contentColor = NearbyColors.BrickRed)
                }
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
    TradeCard {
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
    if (reportedAgainstMe) {
        CardActions { NearbyOutlinedButton(text = "Tôi không vắng mặt", onClick = onContest, compact = true) }
    }
}

@Composable
private fun AppointmentInfo(appointment: Appointment) {
    Text(appointment.placeName, fontWeight = FontWeight.SemiBold)
    Text("${formatTime(appointment.meetAt)} · ${appointmentStatusLabel(appointment.status)}")
    appointment.note?.let { Text("Ghi chú: $it", color = NearbyColors.MutedSlate) }
    val place = appointment.place ?: return
    var showMap by rememberSaveable { mutableStateOf(false) }
    NearbyTextButton("Xem điểm hẹn trên bản đồ", onClick = { showMap = true })
    if (showMap) {
        PlaceMapDialog(
            title = "Điểm hẹn",
            placeName = appointment.placeName,
            place = Coordinates(place.latitude, place.longitude),
            onDismiss = { showMap = false }
        )
    }
}

/** How close to the meeting point the backend counts a check-in as being there. */
private const val CHECK_IN_RANGE_METERS = 100.0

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
internal fun CheckInCard(checkIn: CheckInUi, appointment: Appointment?, onCheckIn: () -> Unit, onOpenAppSettings: () -> Unit) {
    TradeCard {
        SectionTitle("Check-in tại điểm hẹn")
        Text(
            "Trong vòng 100 m, sớm hoặc muộn tối đa 30 phút.",
            color = NearbyColors.MutedSlate
        )
        checkIn.myCheckInAt?.let { Text("Bạn đã check-in lúc ${formatTime(it)}", fontWeight = FontWeight.SemiBold) }
        checkIn.state?.let {
            val tone = when (it) {
                CheckInState.BOTH_NEAR_MEETING -> BannerTone.SUCCESS
                CheckInState.OUTSIDE_RANGE, CheckInState.NO_MEETING_POINT -> BannerTone.WARNING
                else -> BannerTone.INFO
            }
            NearbyBanner(message = checkInStateText(it), tone = tone)
        }
        checkIn.error?.let { NearbyBanner(message = it, tone = BannerTone.ERROR) }
        checkIn.myLocation?.let { CheckInMap(it, appointment) }
        CardActions {
            when {
                checkIn.running -> NearbyPrimaryButton(text = "Đang lấy vị trí…", onClick = onCheckIn, loading = true, compact = true)
                checkIn.error != null -> NearbyPrimaryButton(text = "Thử lại", onClick = onCheckIn, compact = true)
                checkIn.checkedIn -> NearbyOutlinedButton(text = "Check-in lại", onClick = onCheckIn, compact = true)
                else -> NearbyPrimaryButton(text = "Tôi đã đến", onClick = onCheckIn, compact = true)
            }
            if (checkIn.gpsProblem) NearbyTextButton("Mở cài đặt vị trí", onClick = onOpenAppSettings)
        }
    }
}

/** Where I checked in against the meeting point and the range that counts as being there. */
@Composable
private fun CheckInMap(myLocation: Coordinates, appointment: Appointment?) {
    val place = appointment?.place?.let { Coordinates(it.latitude, it.longitude) }
    var showMap by rememberSaveable { mutableStateOf(false) }
    if (place != null) {
        val meters = LatLng(place.latitude, place.longitude)
            .distanceTo(LatLng(myLocation.latitude, myLocation.longitude))
        Text("Nơi bạn check-in cách điểm hẹn khoảng ${formatDistanceMeters(meters.roundToLong())}.")
    }
    PlaceMapPreview(onOpen = { showMap = true }) {
        PlaceMap(place = place, rangeMeters = CHECK_IN_RANGE_METERS, myLocation = myLocation, interactive = false)
    }
    if (showMap) {
        PlaceMapDialog(
            title = "Vị trí check-in",
            placeName = appointment?.placeName.orEmpty(),
            place = place,
            rangeMeters = CHECK_IN_RANGE_METERS,
            checkedInAt = myLocation,
            onDismiss = { showMap = false }
        )
    }
}
