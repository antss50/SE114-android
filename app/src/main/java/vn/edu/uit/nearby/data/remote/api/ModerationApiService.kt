package vn.edu.uit.nearby.data.remote.api

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Tag
import vn.edu.uit.nearby.core.network.AppealToken
import vn.edu.uit.nearby.data.remote.model.AddEvidenceRequest
import vn.edu.uit.nearby.data.remote.model.AppealRequest
import vn.edu.uit.nearby.data.remote.model.CreateReportRequest
import vn.edu.uit.nearby.data.remote.model.CursorPageDto
import vn.edu.uit.nearby.data.remote.model.DisputeDto
import vn.edu.uit.nearby.data.remote.model.EvidenceImageDto
import vn.edu.uit.nearby.data.remote.model.EvidenceTicketDto
import vn.edu.uit.nearby.data.remote.model.EvidenceUploadRequest
import vn.edu.uit.nearby.data.remote.model.MyReportDto
import vn.edu.uit.nearby.data.remote.model.OpenDisputeRequest
import vn.edu.uit.nearby.data.remote.model.ReportReasonDto
import vn.edu.uit.nearby.data.remote.model.SanctionDto

interface ModerationApiService {

    @GET("api/v1/report-reasons")
    suspend fun reportReasons(@Query("targetType") targetType: String): List<ReportReasonDto>

    @POST("api/v1/reports")
    suspend fun report(@Body request: CreateReportRequest): Response<Unit>

    @GET("api/v1/reports/mine")
    suspend fun myReports(@Query("cursor") cursor: String? = null): CursorPageDto<MyReportDto>

    @POST("api/v1/evidence-images/upload-url")
    suspend fun createUploadUrl(@Body request: EvidenceUploadRequest): EvidenceTicketDto

    @POST("api/v1/evidence-images/{id}/complete")
    suspend fun completeUpload(@Path("id") imageId: String): EvidenceImageDto

    @POST("api/v1/disputes")
    suspend fun openDispute(@Body request: OpenDisputeRequest): DisputeDto

    @GET("api/v1/disputes")
    suspend fun disputes(@Query("cursor") cursor: String? = null): CursorPageDto<DisputeDto>

    @GET("api/v1/disputes/{id}")
    suspend fun dispute(@Path("id") id: String): DisputeDto

    @POST("api/v1/disputes/{id}/evidence")
    suspend fun addEvidence(@Path("id") disputeId: String, @Body request: AddEvidenceRequest): Response<Unit>

    @POST("api/v1/disputes/{id}/withdraw")
    suspend fun withdrawDispute(@Path("id") id: String): DisputeDto

    @GET("api/v1/sanctions/mine")
    suspend fun mySanctions(): List<SanctionDto>

    @GET("api/v1/sanctions/{id}")
    suspend fun sanction(@Path("id") id: String, @Tag appealToken: AppealToken?): SanctionDto

    @POST("api/v1/sanctions/{id}/appeal")
    suspend fun appeal(
        @Path("id") sanctionId: String,
        @Body request: AppealRequest,
        @Tag appealToken: AppealToken?
    ): Response<Unit>
}
