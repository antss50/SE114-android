package vn.edu.uit.nearby.ui.transaction

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.core.location.LocationTracker
import vn.edu.uit.nearby.domain.model.CheckInFix
import vn.edu.uit.nearby.domain.model.CheckInState
import vn.edu.uit.nearby.domain.model.MeetingPoint
import vn.edu.uit.nearby.domain.model.ReviewContext
import vn.edu.uit.nearby.domain.model.ReviewInput
import vn.edu.uit.nearby.domain.model.ReviewTag
import vn.edu.uit.nearby.domain.model.TradeRole
import vn.edu.uit.nearby.domain.model.TransactionDetail
import vn.edu.uit.nearby.domain.model.TransactionStatus
import vn.edu.uit.nearby.domain.repository.ListingRepository
import vn.edu.uit.nearby.domain.repository.TransactionRepository
import java.time.Instant
import java.time.temporal.ChronoUnit
import javax.inject.Inject

private const val POLL_MILLIS = 8_000L

data class CheckInUi(
    val running: Boolean = false,
    val myCheckInAt: String? = null,
    val state: CheckInState? = null,
    val error: String? = null,
    val gpsProblem: Boolean = false
)

data class ReviewUi(
    val context: ReviewContext? = null,
    val tags: List<ReviewTag> = emptyList(),
    val submitting: Boolean = false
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
    val review: ReviewUi = ReviewUi()
)

/** A22 transaction detail: offer answer, meeting, GPS check-in, completion and review. */
@HiltViewModel
class TransactionDetailViewModel @Inject constructor(
    private val transactions: TransactionRepository,
    private val listings: ListingRepository,
    private val locationTracker: LocationTracker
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
                if (!_uiState.value.busy && !_uiState.value.checkIn.running) refresh(initial = false)
            }
        }
    }

    fun consumeMessage() = _uiState.update { it.copy(message = null) }

    fun reload() = viewModelScope.launch { refresh(initial = false) }

    private suspend fun refresh(initial: Boolean) {
        val id = transactionId ?: return
        if (initial) _uiState.update { it.copy(loading = true, loadError = null) }
        when (val result = transactions.getTransaction(id)) {
            is AppResult.Success -> {
                val old = _uiState.value.detail
                val new = result.data
                val changeNotice = changeNotice(old, new)
                _uiState.update {
                    it.copy(
                        loading = false,
                        detail = new,
                        message = changeNotice ?: it.message,
                        checkIn = if (old?.currentAppointment?.id != new.currentAppointment?.id) {
                            CheckInUi()
                        } else {
                            it.checkIn
                        }
                    )
                }
                refreshCheckInState(new)
                if (new.summary.status == TransactionStatus.COMPLETED) loadReview()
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
        val state = transactions.checkInStatus(appointment.id)
        if (state is AppResult.Success) {
            _uiState.update { it.copy(checkIn = it.checkIn.copy(state = state.data)) }
        }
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
                        refresh(initial = false)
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
            val point = if (useMyLocation) {
                currentFix()?.let { MeetingPoint(it.latitude, it.longitude) }
            } else {
                _uiState.value.listingPoint
            }
            val meetAt = Instant.now().plus(minutesFromNow, ChronoUnit.MINUTES).truncatedTo(ChronoUnit.MINUTES)
            when (val result = transactions.proposeAppointment(detail.summary.id, meetAt.toString(), placeName, point, note)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(busy = false, message = "Đã gửi lịch hẹn. Chờ bên kia xác nhận.") }
                    refresh(initial = false)
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(busy = false, message = formatTransactionError(result.error))
                }
            }
        }
    }

    fun confirmMeeting() = answerMeeting(confirm = true)

    fun declineMeeting() = answerMeeting(confirm = false)

    private fun answerMeeting(confirm: Boolean) {
        val appointment = _uiState.value.detail?.currentAppointment ?: return
        _uiState.update { it.copy(busy = true) }
        viewModelScope.launch {
            val result = if (confirm) {
                transactions.confirmAppointment(appointment.id)
            } else {
                transactions.declineAppointment(appointment.id)
            }
            _uiState.update {
                it.copy(
                    busy = false,
                    message = when (result) {
                        is AppResult.Success -> if (confirm) "Đã chốt lịch hẹn." else "Đã từ chối lịch hẹn."
                        is AppResult.Error -> formatTransactionError(result.error)
                    }
                )
            }
            refresh(initial = false)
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
        val appointment = _uiState.value.detail?.currentAppointment ?: return
        if (_uiState.value.checkIn.running) return
        _uiState.update { it.copy(checkIn = it.checkIn.copy(running = true, error = null, gpsProblem = false)) }
        viewModelScope.launch {
            val fix = currentFix()
            val problem = checkInFixProblem(fix?.accuracyMeters)
            when {
                fix == null || problem != null -> failCheckIn(problem!!, gps = true)
                else -> when (val result = transactions.checkIn(appointment.id, fix)) {
                    is AppResult.Success -> {
                        _uiState.update {
                            it.copy(checkIn = it.checkIn.copy(running = false, myCheckInAt = result.data))
                        }
                        _uiState.value.detail?.let { refreshCheckInState(it) }
                    }
                    is AppResult.Error -> failCheckIn(
                        formatTransactionError(result.error),
                        gps = result.error is DomainError.CheckInFixStale
                    )
                }
            }
        }
    }

    private fun failCheckIn(message: String, gps: Boolean) = _uiState.update {
        it.copy(checkIn = it.checkIn.copy(running = false, error = message, gpsProblem = gps))
    }

    private suspend fun currentFix(): CheckInFix? = runCatching { locationTracker.getFreshGpsFix() }
        .getOrNull()
        ?.let { CheckInFix(it.latitude, it.longitude, it.accuracyMeters, it.fixTimeIso) }

    // --- Review (W11-B) ----------------------------------------------------------------

    fun submitReview(input: ReviewInput) {
        val id = transactionId ?: return
        if (input.stars !in 1..5) {
            _uiState.update { it.copy(message = "Chọn số sao từ 1 đến 5.") }
            return
        }
        _uiState.update { it.copy(review = it.review.copy(submitting = true)) }
        viewModelScope.launch {
            val result = transactions.submitReview(id, input)
            _uiState.update {
                it.copy(
                    review = it.review.copy(submitting = false),
                    message = when (result) {
                        is AppResult.Success -> "Đã gửi đánh giá. Đánh giá hiện khi cả hai bên đã gửi."
                        is AppResult.Error -> formatTransactionError(result.error)
                    }
                )
            }
            loadReview()
        }
    }

    /** Tags that fit the partner: seller-only tags apply when the partner sold the item. */
    fun tagsForPartner(): List<ReviewTag> {
        val myRole = _uiState.value.detail?.summary?.role ?: return emptyList()
        val partnerRole = if (myRole == TradeRole.BUYER) "SELLER" else "BUYER"
        return _uiState.value.review.tags.filter { it.appliesTo == "BOTH" || it.appliesTo == partnerRole }
    }
}
