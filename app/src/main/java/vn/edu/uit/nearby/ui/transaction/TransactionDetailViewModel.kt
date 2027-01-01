package vn.edu.uit.nearby.ui.transaction

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.core.location.LocationTracker
import vn.edu.uit.nearby.core.storage.CheckInLocationMemory
import vn.edu.uit.nearby.core.storage.CheckInReceiptStorage
import vn.edu.uit.nearby.domain.model.CheckInFix
import vn.edu.uit.nearby.domain.model.CheckInState
import vn.edu.uit.nearby.domain.model.Coordinates
import vn.edu.uit.nearby.domain.model.MeetingPoint
import vn.edu.uit.nearby.domain.model.ReviewContext
import vn.edu.uit.nearby.domain.model.ReviewInput
import vn.edu.uit.nearby.domain.model.ReviewTag
import vn.edu.uit.nearby.domain.model.SellerRefund
import vn.edu.uit.nearby.domain.model.TradeRole
import vn.edu.uit.nearby.domain.model.TransactionDetail
import vn.edu.uit.nearby.domain.model.TransactionStatus
import vn.edu.uit.nearby.domain.repository.ListingRepository
import vn.edu.uit.nearby.domain.repository.ModerationRepository
import vn.edu.uit.nearby.domain.repository.TransactionRepository
import java.time.Instant
import java.time.temporal.ChronoUnit
import javax.inject.Inject

private const val POLL_MILLIS = 8_000L

data class CheckInUi(
    val running: Boolean = false,
    val myCheckInAt: String? = null,
    /** Where I checked in, as long as the app has stayed open since. */
    val myLocation: Coordinates? = null,
    val state: CheckInState? = null,
    val error: String? = null,
    val gpsProblem: Boolean = false
) {
    /** Both of these results need a check-in from each side, so they count even without a saved receipt. */
    val checkedIn: Boolean
        get() = myCheckInAt != null || state == CheckInState.BOTH_NEAR_MEETING || state == CheckInState.OUTSIDE_RANGE
}

data class ReviewUi(
    val context: ReviewContext? = null,
    val tags: List<ReviewTag> = emptyList(),
    val submitting: Boolean = false,
    val editing: Boolean = false
)

data class TransactionDetailUiState(
    val loading: Boolean = true,
    val detail: TransactionDetail? = null,
    val counterpartName: String? = null,
    val listingPoint: MeetingPoint? = null,
    val busy: Boolean = false,
    val loadError: String? = null,
    val message: String? = null,
    val checkIn: CheckInUi = CheckInUi(),
    /** The meeting is confirmed and the grace period after it has passed. */
    val canReportNoShow: Boolean = false,
    val review: ReviewUi = ReviewUi(),
    val sellerRefund: SellerRefund? = null
)

/** A22 transaction detail: offer answer, meeting, GPS check-in, completion and review. */
@HiltViewModel
class TransactionDetailViewModel @Inject constructor(
    private val transactions: TransactionRepository,
    private val listings: ListingRepository,
    private val locationTracker: LocationTracker,
    private val checkInReceipts: CheckInReceiptStorage,
    private val checkInLocations: CheckInLocationMemory,
    private val moderation: ModerationRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TransactionDetailUiState())
    val uiState: StateFlow<TransactionDetailUiState> = _uiState.asStateFlow()

    private var transactionId: String? = null
    private var pollJob: Job? = null

    fun start(id: String) {
        if (transactionId == id) return
        transactionId = id
        viewModelScope.launch {
            refresh(initial = true)
            loadSideData()
        }
        // Both phones see the other side's changes without pulling to refresh.
        pollJob?.cancel()
        pollJob = viewModelScope.launch {
            while (isActive) {
                delay(POLL_MILLIS)
                if (!_uiState.value.busy && !_uiState.value.checkIn.running) refresh(announce = true)
            }
        }
    }

    fun consumeMessage() = _uiState.update { it.copy(message = null) }

    fun reload() = viewModelScope.launch { refresh(announce = true) }

    /** [announce] tells what the other phone changed; off after the user's own action, which has its own message. */
    private suspend fun refresh(initial: Boolean = false, announce: Boolean = false) {
        val id = transactionId ?: return
        if (initial) _uiState.update { it.copy(loading = true, loadError = null) }
        when (val result = transactions.getTransaction(id)) {
            is AppResult.Success -> {
                val old = _uiState.value.detail
                val new = result.data
                val changeNotice = if (announce) changeNotice(old, new) else null
                _uiState.update {
                    it.copy(
                        loading = false,
                        detail = new,
                        sellerRefund = it.sellerRefund.takeIf { old?.summary?.id == new.summary.id },
                        message = changeNotice ?: it.message,
                        canReportNoShow = canReportNoShow(new, Instant.now()),
                        checkIn = if (old?.currentAppointment?.id != new.currentAppointment?.id) {
                            CheckInUi()
                        } else {
                            it.checkIn
                        }
                    )
                }
                refreshCheckInState(new)
                if (new.summary.status == TransactionStatus.COMPLETED) loadReview()
                if (new.summary.status in setOf(TransactionStatus.COMPLETED, TransactionStatus.CANCELLED)) {
                    val refund = moderation.sellerRefundForTrade(id)
                    if (refund is AppResult.Success) _uiState.update {
                        if (it.detail?.summary?.id == id) it.copy(sellerRefund = refund.data) else it
                    }
                }
            }
            is AppResult.Error -> _uiState.update {
                if (initial) it.copy(loading = false, loadError = formatTransactionError(result.error)) else it
            }
        }
    }

    /** A notice when the other phone changed something since the last refresh (W08-B). */
    private fun changeNotice(old: TransactionDetail?, new: TransactionDetail): String? {
        if (old == null) return null
        val oldAppointment = old.currentAppointment
        val newAppointment = new.currentAppointment
        return when {
            old.summary.status != new.summary.status ->
                "Giao dịch chuyển sang: ${transactionStatusLabel(new.summary.status).text}"
            newAppointment != null && oldAppointment?.id != newAppointment.id ->
                "Có lịch hẹn mới: ${newAppointment.placeName}, ${formatTime(newAppointment.meetAt)}"
            newAppointment != null && oldAppointment?.status != newAppointment.status ->
                "Lịch hẹn: ${appointmentStatusLabel(newAppointment.status)}"
            old.noShowAppointment == null && new.noShowAppointment != null -> "Có báo vắng mặt cho lịch hẹn"
            oldAppointment != null && newAppointment == null -> "Lịch hẹn đã bị hủy hoặc từ chối"
            else -> null
        }
    }

    private suspend fun loadSideData() {
        val detail = _uiState.value.detail ?: return
        val partner = listings.getPublicSeller(detail.summary.counterpartId)
        if (partner is AppResult.Success) _uiState.update { it.copy(counterpartName = partner.data.displayName) }
        val listing = listings.getListingDetail(detail.summary.listingId, null, null)
        if (listing is AppResult.Success) {
            val point = (listing.data.pin ?: listing.data.publicPoint)?.let { MeetingPoint(it.latitude, it.longitude) }
            _uiState.update { it.copy(listingPoint = point) }
        }
    }

    private suspend fun refreshCheckInState(detail: TransactionDetail) {
        val appointment = detail.currentAppointment ?: return
        if (appointment.status != "CONFIRMED" || detail.summary.status != TransactionStatus.ACCEPTED) return
        if (_uiState.value.checkIn.myCheckInAt == null) {
            val savedAt = checkInReceipts.find(appointment.id, detail.summary.role)
            val savedLocation = checkInLocations.find(appointment.id, detail.summary.role)
            updateCheckIn(appointment.id) {
                it.copy(myCheckInAt = it.myCheckInAt ?: savedAt, myLocation = it.myLocation ?: savedLocation)
            }
        }
        val progress = transactions.checkInStatus(appointment.id)
        if (progress is AppResult.Success) {
            val receipt = progress.data.myRecordedAt
            updateCheckIn(appointment.id) {
                it.copy(state = progress.data.state, myCheckInAt = receipt ?: it.myCheckInAt)
            }
            if (receipt != null) checkInReceipts.save(appointment.id, detail.summary.role, receipt)
        }
    }

    /** Skips the update when another meeting replaced [appointmentId] in the meantime. */
    private fun updateCheckIn(appointmentId: String, change: (CheckInUi) -> CheckInUi) = _uiState.update {
        if (it.detail?.currentAppointment?.id == appointmentId) it.copy(checkIn = change(it.checkIn)) else it
    }

    private suspend fun loadReview() {
        val id = transactionId ?: return
        val context = transactions.reviewContext(id)
        if (context is AppResult.Success) {
            _uiState.update { it.copy(review = it.review.copy(context = context.data)) }
        }
        if (_uiState.value.review.tags.isEmpty()) {
            val tags = transactions.reviewTags()
            if (tags is AppResult.Success) _uiState.update { it.copy(review = it.review.copy(tags = tags.data)) }
        }
    }

    // --- Offer answer and completion (W07-B, W11-B) -----------------------------------

    fun accept() = act("Đã chấp nhận đề nghị. Tin chuyển sang đã giữ chỗ.") { d -> transactions.accept(d.summary.id, d.version) }

    fun reject() = act("Đã từ chối đề nghị.") { d -> transactions.reject(d.summary.id, d.version) }

    fun withdraw() = act("Đã rút đề nghị.") { d -> transactions.withdraw(d.summary.id, d.version) }

    fun confirmHandover() = act("Đã xác nhận giao hàng.") { d -> transactions.confirmHandover(d.summary.id, d.version) }

    fun confirmReceipt() = act("Đã xác nhận nhận hàng.") { d -> transactions.confirmReceipt(d.summary.id, d.version) }

    fun markSold() = act("Đã đánh dấu bán. Người mua có 72 giờ để từ chối nếu không đúng.") { d ->
        transactions.markSold(d.summary.listingId, d.summary.counterpartId)
    }

    fun denySale() = act("Đã từ chối. Giao dịch bị hủy và tin mở bán lại.") { d ->
        transactions.denySale(d.summary.id, d.version)
    }

    fun cancel(reasonCode: String) = act("Đã hủy giao dịch.") { d -> transactions.cancel(d.summary.id, d.version, reasonCode) }

    private fun act(success: String, call: suspend (TransactionDetail) -> AppResult<TransactionDetail>) {
        val detail = _uiState.value.detail ?: return
        if (_uiState.value.busy) return
        _uiState.update { it.copy(busy = true) }
        viewModelScope.launch {
            when (val result = call(detail)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(busy = false, detail = result.data, message = success) }
                    if (result.data.summary.status == TransactionStatus.COMPLETED) loadReview()
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(busy = false, message = formatTransactionError(result.error)) }
                    if (result.error is DomainError.ConcurrentModification || result.error is DomainError.Conflict) {
                        refresh()
                    }
                }
            }
        }
    }

    // --- Meeting (W08-B) ---------------------------------------------------------------

    /**
     * Proposes a meeting [minutesFromNow] ahead. [useMyLocation] takes the meeting point from a
     * fresh GPS fix (permission is checked by the screen); otherwise the listing point is used.
     */
    fun proposeMeeting(minutesFromNow: Long, placeName: String, note: String, useMyLocation: Boolean) {
        val detail = _uiState.value.detail ?: return
        if (placeName.isBlank()) {
            _uiState.update { it.copy(message = "Nhập tên địa điểm hẹn.") }
            return
        }
        _uiState.update { it.copy(busy = true) }
        viewModelScope.launch {
            val myPoint = if (useMyLocation) currentFix()?.let { MeetingPoint(it.latitude, it.longitude) } else null
            if (useMyLocation && myPoint == null) {
                _uiState.update {
                    it.copy(busy = false, message = "Chưa lấy được vị trí của bạn nên chưa gửi lịch hẹn. Hãy bật GPS và thử lại.")
                }
                return@launch
            }
            val point = myPoint ?: _uiState.value.listingPoint
            val meetAt = Instant.now().plus(minutesFromNow, ChronoUnit.MINUTES).truncatedTo(ChronoUnit.MINUTES)
            when (val result = transactions.proposeAppointment(detail.summary.id, meetAt.toString(), placeName, point, note)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(busy = false, message = "Đã gửi lịch hẹn. Chờ bên kia xác nhận.") }
                    refresh()
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(busy = false, message = formatTransactionError(result.error))
                }
            }
        }
    }

    fun confirmMeeting() = updateMeeting("Đã chốt lịch hẹn.", transactions::confirmAppointment)

    fun declineMeeting() = updateMeeting("Đã từ chối lịch hẹn.", transactions::declineAppointment)

    fun cancelMeeting() = updateMeeting("Đã hủy lịch hẹn. Giao dịch vẫn giữ nguyên.", transactions::cancelAppointment)

    fun reportNoShow() = updateMeeting("Đã báo vắng mặt. Bên kia có 48 giờ để khiếu nại.", transactions::reportNoShow)

    private fun updateMeeting(success: String, call: suspend (String) -> AppResult<Unit>) {
        val appointment = _uiState.value.detail?.currentAppointment ?: return
        if (_uiState.value.busy) return
        _uiState.update { it.copy(busy = true) }
        viewModelScope.launch {
            val result = call(appointment.id)
            _uiState.update {
                it.copy(
                    busy = false,
                    message = when (result) {
                        is AppResult.Success -> success
                        is AppResult.Error -> formatTransactionError(result.error)
                    }
                )
            }
            refresh()
        }
    }

    // --- GPS check-in (W09-B, W10-B) ---------------------------------------------------

    fun locationPermissionDenied() = _uiState.update {
        it.copy(
            checkIn = it.checkIn.copy(
                running = false,
                gpsProblem = true,
                error = "Nearby cần quyền vị trí chính xác để check-in. Hãy cấp quyền rồi bấm thử lại."
            )
        )
    }

    /** Takes a fresh fix and sends it; call only after the location permission is granted. */
    fun checkIn() {
        val detail = _uiState.value.detail ?: return
        val appointment = detail.currentAppointment ?: return
        if (_uiState.value.checkIn.running) return
        _uiState.update { it.copy(checkIn = it.checkIn.copy(running = true, error = null, gpsProblem = false)) }
        viewModelScope.launch {
            val fix = currentFix()
            val problem = checkInFixProblem(fix?.accuracyMeters)
            if (problem != null) {
                failCheckIn(problem, gps = true)
            } else if (fix != null) {
                sendCheckIn(appointment.id, detail.summary.role, fix)
            }
        }
    }

    private suspend fun sendCheckIn(appointmentId: String, role: TradeRole, fix: CheckInFix) {
        when (val result = transactions.checkIn(appointmentId, fix)) {
            is AppResult.Success -> {
                checkInReceipts.save(appointmentId, role, result.data)
                val location = Coordinates(fix.latitude, fix.longitude)
                checkInLocations.save(appointmentId, role, location)
                _uiState.update {
                    it.copy(checkIn = it.checkIn.copy(running = false, myCheckInAt = result.data, myLocation = location))
                }
                _uiState.value.detail?.let { refreshCheckInState(it) }
            }
            is AppResult.Error -> failCheckIn(
                formatTransactionError(result.error),
                gps = result.error is DomainError.CheckInFixStale
            )
        }
    }

    private fun failCheckIn(message: String, gps: Boolean) = _uiState.update {
        it.copy(checkIn = it.checkIn.copy(running = false, error = message, gpsProblem = gps))
    }

    private suspend fun currentFix(): CheckInFix? = try {
        locationTracker.getFreshGpsFix()
            ?.let { CheckInFix(it.latitude, it.longitude, it.accuracyMeters, it.fixTimeIso) }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    // --- Review (W11-B) ----------------------------------------------------------------

    fun startEditingReview() = _uiState.update { it.copy(review = it.review.copy(editing = true)) }

    fun stopEditingReview() = _uiState.update { it.copy(review = it.review.copy(editing = false)) }

    /** Sends a new review, or saves the edited one while it is still pending. */
    fun submitReview(input: ReviewInput) {
        val id = transactionId ?: return
        if (_uiState.value.review.submitting) return
        if (input.stars !in 1..5) {
            _uiState.update { it.copy(message = "Chọn số sao từ 1 đến 5.") }
            return
        }
        val edited = _uiState.value.review.takeIf { it.editing }?.context?.myReview
        _uiState.update { it.copy(review = it.review.copy(submitting = true)) }
        viewModelScope.launch {
            val result = if (edited == null) {
                transactions.submitReview(id, input)
            } else {
                transactions.editReview(edited.id, edited.version, input)
            }
            _uiState.update {
                it.copy(
                    review = it.review.copy(
                        submitting = false,
                        editing = it.review.editing && result is AppResult.Error && !result.error.makesReviewStale()
                    ),
                    message = when (result) {
                        is AppResult.Success ->
                            if (edited == null) "Đã gửi đánh giá. $REVIEW_PUBLICATION_RULE" else "Đã cập nhật đánh giá."
                        is AppResult.Error -> formatReviewError(result.error)
                    }
                )
            }
            loadReview()
        }
    }

    private fun DomainError.makesReviewStale(): Boolean = this is DomainError.ConcurrentModification ||
        this is DomainError.Conflict || this is DomainError.NotFound

    /** Tags that fit the partner: seller-only tags apply when the partner sold the item. */
    fun tagsForPartner(): List<ReviewTag> {
        val myRole = _uiState.value.detail?.summary?.role ?: return emptyList()
        val partnerRole = if (myRole == TradeRole.BUYER) "SELLER" else "BUYER"
        return _uiState.value.review.tags.filter { it.appliesTo == "BOTH" || it.appliesTo == partnerRole }
    }
}
