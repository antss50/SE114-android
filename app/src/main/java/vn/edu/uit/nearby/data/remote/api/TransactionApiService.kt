package vn.edu.uit.nearby.data.remote.api

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import vn.edu.uit.nearby.data.remote.model.AppointmentDto
import vn.edu.uit.nearby.data.remote.model.CancelTransactionRequest
import vn.edu.uit.nearby.data.remote.model.CheckInNonceDto
import vn.edu.uit.nearby.data.remote.model.CheckInProgressDto
import vn.edu.uit.nearby.data.remote.model.CheckInReceiptDto
import vn.edu.uit.nearby.data.remote.model.CheckInRequest
import vn.edu.uit.nearby.data.remote.model.CreateOfferRequest
import vn.edu.uit.nearby.data.remote.model.EditReviewRequest
import vn.edu.uit.nearby.data.remote.model.MarkSoldRequest
import vn.edu.uit.nearby.data.remote.model.ReserveRequest
import vn.edu.uit.nearby.data.remote.model.MeetingRequest
import vn.edu.uit.nearby.data.remote.model.MyReviewDto
import vn.edu.uit.nearby.data.remote.model.RejectOfferRequest
import vn.edu.uit.nearby.data.remote.model.ReviewContextDto
import vn.edu.uit.nearby.data.remote.model.ReviewTagDto
import vn.edu.uit.nearby.data.remote.model.SubmitReviewRequest
import vn.edu.uit.nearby.data.remote.model.TransactionDetailDto
import vn.edu.uit.nearby.data.remote.model.TransactionPageDto
import vn.edu.uit.nearby.data.remote.model.TransactionVersionRequest

interface TransactionApiService {

    @POST("api/v1/transactions")
    suspend fun createOffer(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: CreateOfferRequest
    ): TransactionDetailDto

    @GET("api/v1/transactions")
    suspend fun listTransactions(
        @Query("role") role: String,
        @Query("cursor") cursor: String? = null,
        @Query("limit") limit: Int = 30
    ): TransactionPageDto

    @GET("api/v1/transactions/{id}")
    suspend fun getTransaction(@Path("id") id: String): TransactionDetailDto

    @POST("api/v1/transactions/{id}/accept")
    suspend fun accept(
        @Path("id") id: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: TransactionVersionRequest
    ): TransactionDetailDto

    @POST("api/v1/transactions/{id}/reject")
    suspend fun reject(
        @Path("id") id: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: RejectOfferRequest
    ): TransactionDetailDto

    @POST("api/v1/transactions/{id}/withdraw")
    suspend fun withdraw(
        @Path("id") id: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: TransactionVersionRequest
    ): TransactionDetailDto

    @POST("api/v1/transactions/{id}/confirm-handover")
    suspend fun confirmHandover(
        @Path("id") id: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: TransactionVersionRequest
    ): TransactionDetailDto

    @POST("api/v1/transactions/{id}/confirm-receipt")
    suspend fun confirmReceipt(
        @Path("id") id: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: TransactionVersionRequest
    ): TransactionDetailDto

    @POST("api/v1/transactions/{id}/cancel")
    suspend fun cancel(
        @Path("id") id: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: CancelTransactionRequest
    ): TransactionDetailDto

    @POST("api/v1/transactions/reservations")
    suspend fun reserve(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: ReserveRequest
    ): TransactionDetailDto

    @POST("api/v1/transactions/mark-sold")
    suspend fun markSold(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: MarkSoldRequest
    ): TransactionDetailDto

    @POST("api/v1/transactions/{id}/deny-sale")
    suspend fun denySale(
        @Path("id") id: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: TransactionVersionRequest
    ): TransactionDetailDto

    @POST("api/v1/transactions/{id}/appointments")
    suspend fun proposeAppointment(
        @Path("id") id: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: MeetingRequest
    ): AppointmentDto

    @POST("api/v1/appointments/{id}/confirm")
    suspend fun confirmAppointment(
        @Path("id") appointmentId: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body body: Map<String, String> = emptyMap()
    ): AppointmentDto

    @POST("api/v1/appointments/{id}/decline")
    suspend fun declineAppointment(
        @Path("id") appointmentId: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body body: Map<String, String> = emptyMap()
    ): AppointmentDto

    @POST("api/v1/appointments/{id}/cancel")
    suspend fun cancelAppointment(
        @Path("id") appointmentId: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body body: Map<String, String> = emptyMap()
    ): AppointmentDto

    @POST("api/v1/appointments/{id}/report-no-show")
    suspend fun reportNoShow(
        @Path("id") appointmentId: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body body: Map<String, String> = emptyMap()
    ): AppointmentDto

    @POST("api/v1/appointments/{id}/check-ins/nonce")
    suspend fun issueCheckInNonce(
        @Path("id") appointmentId: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body body: Map<String, String> = emptyMap()
    ): CheckInNonceDto

    @POST("api/v1/appointments/{id}/check-ins")
    suspend fun checkIn(
        @Path("id") appointmentId: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: CheckInRequest
    ): CheckInReceiptDto

    @GET("api/v1/appointments/{id}/check-ins/status")
    suspend fun checkInStatus(@Path("id") appointmentId: String): CheckInProgressDto

    @GET("api/v1/review-tags")
    suspend fun reviewTags(): List<ReviewTagDto>

    @GET("api/v1/transactions/{id}/review")
    suspend fun reviewContext(@Path("id") transactionId: String): ReviewContextDto

    @POST("api/v1/transactions/{id}/reviews")
    suspend fun submitReview(
        @Path("id") transactionId: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: SubmitReviewRequest
    ): MyReviewDto

    @PATCH("api/v1/reviews/{id}")
    suspend fun editReview(
        @Path("id") reviewId: String,
        @Body request: EditReviewRequest
    ): MyReviewDto
}
