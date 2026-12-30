package vn.edu.uit.nearby.domain.repository

import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.domain.model.CheckInFix
import vn.edu.uit.nearby.domain.model.CheckInProgress
import vn.edu.uit.nearby.domain.model.MeetingPoint
import vn.edu.uit.nearby.domain.model.ReviewContext
import vn.edu.uit.nearby.domain.model.ReviewInput
import vn.edu.uit.nearby.domain.model.ReviewTag
import vn.edu.uit.nearby.domain.model.TradeRole
import vn.edu.uit.nearby.domain.model.TransactionDetail
import vn.edu.uit.nearby.domain.model.TransactionPage

interface TransactionRepository {
    suspend fun makeOffer(listingId: String, price: Long, note: String?): AppResult<TransactionDetail>
    suspend fun listTransactions(role: TradeRole, cursor: String? = null): AppResult<TransactionPage>
    suspend fun getTransaction(id: String): AppResult<TransactionDetail>
    suspend fun accept(id: String, version: Long): AppResult<TransactionDetail>
    suspend fun reject(id: String, version: Long): AppResult<TransactionDetail>
    suspend fun withdraw(id: String, version: Long): AppResult<TransactionDetail>
    suspend fun confirmHandover(id: String, version: Long): AppResult<TransactionDetail>
    suspend fun confirmReceipt(id: String, version: Long): AppResult<TransactionDetail>
    suspend fun cancel(id: String, version: Long, reasonCode: String): AppResult<TransactionDetail>

    /** Holds the listing at its list price for somebody who chatted about it. */
    suspend fun reserve(listingId: String, buyerId: String): AppResult<TransactionDetail>

    /** Marks the listing sold to its accepted buyer or to a chat partner, who may deny it for 72 hours. */
    suspend fun markSold(listingId: String, buyerId: String): AppResult<TransactionDetail>
    suspend fun denySale(id: String, version: Long): AppResult<TransactionDetail>
    suspend fun proposeAppointment(
        id: String,
        meetAtIso: String,
        placeName: String,
        point: MeetingPoint?,
        note: String?
    ): AppResult<Unit>
    suspend fun confirmAppointment(appointmentId: String): AppResult<Unit>
    suspend fun declineAppointment(appointmentId: String): AppResult<Unit>
    suspend fun cancelAppointment(appointmentId: String): AppResult<Unit>
    suspend fun reportNoShow(appointmentId: String): AppResult<Unit>

    /** Asks a nonce, then sends the fix with it. Returns the time the server recorded. */
    suspend fun checkIn(appointmentId: String, fix: CheckInFix): AppResult<String>
    suspend fun checkInStatus(appointmentId: String): AppResult<CheckInProgress>
    suspend fun reviewTags(): AppResult<List<ReviewTag>>
    suspend fun reviewContext(transactionId: String): AppResult<ReviewContext>
    suspend fun submitReview(transactionId: String, input: ReviewInput): AppResult<Unit>
    suspend fun editReview(reviewId: String, version: Long, input: ReviewInput): AppResult<Unit>
}
