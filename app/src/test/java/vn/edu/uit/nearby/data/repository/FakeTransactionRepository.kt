package vn.edu.uit.nearby.data.repository

import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.storage.CheckInReceiptStorage
import vn.edu.uit.nearby.domain.model.Appointment
import vn.edu.uit.nearby.domain.model.CheckInFix
import vn.edu.uit.nearby.domain.model.CheckInProgress
import vn.edu.uit.nearby.domain.model.CheckInState
import vn.edu.uit.nearby.domain.model.MeetingPoint
import vn.edu.uit.nearby.domain.model.ReviewContext
import vn.edu.uit.nearby.domain.model.ReviewInput
import vn.edu.uit.nearby.domain.model.ReviewTag
import vn.edu.uit.nearby.domain.model.TradeRole
import vn.edu.uit.nearby.domain.model.TransactionDetail
import vn.edu.uit.nearby.domain.model.TransactionPage
import vn.edu.uit.nearby.domain.model.TransactionStatus
import vn.edu.uit.nearby.domain.model.TransactionSummary
import vn.edu.uit.nearby.domain.repository.TransactionRepository

class FakeCheckInReceiptStorage : CheckInReceiptStorage {
    private val saved = mutableMapOf<Pair<String, TradeRole>, String>()

    override suspend fun find(appointmentId: String, role: TradeRole) = saved[appointmentId to role]

    override suspend fun save(appointmentId: String, role: TradeRole, recordedAt: String) {
        saved[appointmentId to role] = recordedAt
    }
}

/** Records every command as text in [calls]; reads are not recorded. */
class FakeTransactionRepository : TransactionRepository {
    val calls = mutableListOf<String>()

    var detailResult: AppResult<TransactionDetail> = AppResult.Success(detail())
    var commandResult: AppResult<TransactionDetail> = AppResult.Success(detail())
    var meetingResult: AppResult<Unit> = AppResult.Success(Unit)
    var checkInResult: AppResult<String> = AppResult.Success("2026-12-27T03:00:00Z")
    var checkInStateResult: AppResult<CheckInProgress> = AppResult.Success(CheckInProgress(CheckInState.WAITING))
    var tagsResult: AppResult<List<ReviewTag>> = AppResult.Success(emptyList())
    var reviewContextResult: AppResult<ReviewContext> =
        AppResult.Success(ReviewContext("COMPLETED", TradeRole.BUYER, "Minh", 10, true, null, null))
    var reviewResult: AppResult<Unit> = AppResult.Success(Unit)

    private fun <T> record(call: String, result: AppResult<T>): AppResult<T> = result.also { calls += call }

    override suspend fun makeOffer(listingId: String, price: Long, note: String?) =
        record("offer $listingId $price", commandResult)

    override suspend fun listTransactions(role: TradeRole, cursor: String?): AppResult<TransactionPage> =
        AppResult.Success(TransactionPage(emptyList(), null))

    override suspend fun getTransaction(id: String) = detailResult
    override suspend fun accept(id: String, version: Long) = record("accept $id v$version", commandResult)
    override suspend fun reject(id: String, version: Long) = record("reject $id v$version", commandResult)
    override suspend fun withdraw(id: String, version: Long) = record("withdraw $id v$version", commandResult)
    override suspend fun confirmHandover(id: String, version: Long) = record("handover $id v$version", commandResult)
    override suspend fun confirmReceipt(id: String, version: Long) = record("receipt $id v$version", commandResult)
    override suspend fun cancel(id: String, version: Long, reasonCode: String) =
        record("cancel $id v$version $reasonCode", commandResult)

    override suspend fun reserve(listingId: String, buyerId: String) =
        record("reserve $listingId $buyerId", commandResult)

    override suspend fun markSold(listingId: String, buyerId: String) =
        record("markSold $listingId $buyerId", commandResult)

    override suspend fun denySale(id: String, version: Long) = record("denySale $id v$version", commandResult)

    override suspend fun proposeAppointment(
        id: String,
        meetAtIso: String,
        placeName: String,
        point: MeetingPoint?,
        note: String?
    ) = record("propose $id $placeName ${point?.latitude}", meetingResult)

    override suspend fun confirmAppointment(appointmentId: String) = record("confirmMeeting $appointmentId", meetingResult)
    override suspend fun declineAppointment(appointmentId: String) = record("declineMeeting $appointmentId", meetingResult)
    override suspend fun cancelAppointment(appointmentId: String) = record("cancelMeeting $appointmentId", meetingResult)
    override suspend fun reportNoShow(appointmentId: String) = record("noShow $appointmentId", meetingResult)

    override suspend fun checkIn(appointmentId: String, fix: CheckInFix) = record("checkIn $appointmentId", checkInResult)
    override suspend fun checkInStatus(appointmentId: String) = checkInStateResult
    override suspend fun reviewTags() = tagsResult
    override suspend fun reviewContext(transactionId: String) = reviewContextResult

    override suspend fun submitReview(transactionId: String, input: ReviewInput) =
        record("review $transactionId ${input.stars}", reviewResult)

    override suspend fun editReview(reviewId: String, version: Long, input: ReviewInput) =
        record("editReview $reviewId v$version ${input.stars}", reviewResult)

    companion object {
        fun detail(
            status: String = TransactionStatus.ACCEPTED,
            role: TradeRole = TradeRole.BUYER,
            appointments: List<Appointment> = emptyList(),
            onHold: Boolean = false,
            version: Long = 3
        ) = TransactionDetail(
            summary = TransactionSummary(
                "tx-1", "l1", "Xe đạp", null, role, "partner", status, 850_000, null, "2026-12-27T00:00:00Z"
            ),
            listPrice = 900_000,
            note = null,
            sellerConfirmedAt = null,
            buyerConfirmedAt = null,
            autoCompleteAt = null,
            completedAt = null,
            cancelReasonCode = null,
            onHold = onHold,
            version = version,
            appointments = appointments,
            actions = emptySet()
        )

        fun appointment(
            status: String,
            meetAt: String = "2099-01-01T00:00:00Z",
            id: String = "ap-1"
        ) = Appointment(id, "partner", meetAt, "Cổng UIT", MeetingPoint(10.87, 106.8), null, status)
    }
}
