package vn.edu.uit.nearby.data.remote.api

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import vn.edu.uit.nearby.data.remote.model.BankDto
import vn.edu.uit.nearby.data.remote.model.ChoosePaymentMethodRequest
import vn.edu.uit.nearby.data.remote.model.CursorPageDto
import vn.edu.uit.nearby.data.remote.model.PaymentDetailDto
import vn.edu.uit.nearby.data.remote.model.PaymentOptionsDto
import vn.edu.uit.nearby.data.remote.model.PaymentSummaryDto
import vn.edu.uit.nearby.data.remote.model.PayoutAccountDto
import vn.edu.uit.nearby.data.remote.model.SavePayoutAccountRequest
import vn.edu.uit.nearby.data.remote.model.VietQrIssuedDto

interface PaymentApiService {

    @GET("api/v1/transactions/{id}/payment-options")
    suspend fun options(@Path("id") transactionId: String): PaymentOptionsDto

    @PUT("api/v1/transactions/{id}/payment-method")
    suspend fun chooseMethod(
        @Path("id") transactionId: String,
        @Body request: ChoosePaymentMethodRequest
    ): PaymentOptionsDto

    @POST("api/v1/transactions/{id}/payments/vietqr")
    suspend fun issueVietQr(
        @Path("id") transactionId: String,
        @Header("Idempotency-Key") idempotencyKey: String
    ): VietQrIssuedDto

    @GET("api/v1/payments/{id}")
    suspend fun payment(@Path("id") id: String): PaymentDetailDto

    @POST("api/v1/payments/{id}/confirm-received")
    suspend fun confirmReceived(@Path("id") paymentId: String): PaymentDetailDto

    @GET("api/v1/payments")
    suspend fun history(
        @Query("role") role: String? = null,
        @Query("cursor") cursor: String? = null
    ): CursorPageDto<PaymentSummaryDto>

    /** 204 without a body when there is no account. */
    @GET("api/v1/users/me/payout-account")
    suspend fun payoutAccount(): Response<PayoutAccountDto>

    @PUT("api/v1/users/me/payout-account")
    suspend fun savePayoutAccount(@Body request: SavePayoutAccountRequest): PayoutAccountDto

    @GET("api/v1/banks")
    suspend fun banks(): List<BankDto>
}
