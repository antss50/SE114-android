package vn.edu.uit.nearby.data.repository

import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.domain.model.Dispute
import vn.edu.uit.nearby.domain.model.DisputeInput
import vn.edu.uit.nearby.domain.model.MyReport
import vn.edu.uit.nearby.domain.model.Page
import vn.edu.uit.nearby.domain.model.ReportInput
import vn.edu.uit.nearby.domain.model.ReportReason
import vn.edu.uit.nearby.domain.model.ReportTarget
import vn.edu.uit.nearby.domain.model.Sanction
import vn.edu.uit.nearby.domain.model.SellerRefundMethod
import vn.edu.uit.nearby.domain.repository.ModerationRepository

class FakeModerationRepository : ModerationRepository {
    var reasons: AppResult<List<ReportReason>> = AppResult.Success(listOf(ReportReason(1, "Lừa đảo")))
    var reportResult: AppResult<Unit> = AppResult.Success(Unit)
    var uploadResult: AppResult<String> = AppResult.Success("photo-1")
    var reportPages: (String?) -> AppResult<Page<MyReport>> = { AppResult.Success(Page(emptyList(), null)) }
    var openResult: AppResult<Dispute> = AppResult.Success(dispute())
    var current: AppResult<Dispute> = AppResult.Success(dispute())
    var evidenceResult: AppResult<Unit> = AppResult.Success(Unit)
    var withdrawResult: AppResult<Dispute> = AppResult.Success(dispute(status = "WITHDRAWN"))
    var sanctions: AppResult<List<Sanction>> = AppResult.Success(listOf(sanction()))
    var refusedSanctionId: String? = null
    var sanctionResult: AppResult<Sanction> = AppResult.Success(sanction())
    var appealResult: AppResult<Unit> = AppResult.Success(Unit)

    val reports = mutableListOf<ReportInput>()
    val opened = mutableListOf<DisputeInput>()
    val evidence = mutableListOf<Pair<String?, List<String>>>()
    val appeals = mutableListOf<Pair<String, String>>()
    val refundProofs = mutableListOf<Pair<SellerRefundMethod, List<String>>>()

    override suspend fun reportReasons(target: ReportTarget) = reasons
    override suspend fun report(input: ReportInput) = reportResult.also { reports += input }
    override suspend fun myReports(cursor: String?) = reportPages(cursor)
    override suspend fun uploadPhoto(contentType: String, bytes: ByteArray) = uploadResult
    override suspend fun openDispute(input: DisputeInput) = openResult.also { opened += input }
    override suspend fun disputes(cursor: String?): AppResult<Page<Dispute>> =
        AppResult.Success(Page(listOf(dispute()), null))
    override suspend fun dispute(id: String) = current
    override suspend fun addEvidence(disputeId: String, text: String?, photoIds: List<String>) =
        evidenceResult.also { evidence += text to photoIds }
    override suspend fun withdrawDispute(id: String) = withdrawResult.also { if (it is AppResult.Success) current = it }
    override suspend fun sellerRefundForTrade(id: String) = AppResult.Error(DomainError.NotFound("SELLER_REFUND_NOT_FOUND", null))
    override suspend fun sellerRefundQr(id: String) = AppResult.Error(DomainError.NotFound("SELLER_REFUND_NOT_FOUND", null))
    override suspend fun sellerRefundSent(
        id: String,
        method: SellerRefundMethod,
        imageIds: List<String>
    ): AppResult.Error {
        refundProofs += method to imageIds
        return AppResult.Error(DomainError.NotFound("SELLER_REFUND_NOT_FOUND", null))
    }
    override suspend fun confirmSellerRefund(id: String) = AppResult.Error(DomainError.NotFound("SELLER_REFUND_NOT_FOUND", null))
    override suspend fun contestSellerRefund(id: String, note: String) = AppResult.Error(DomainError.NotFound("SELLER_REFUND_NOT_FOUND", null))

    override suspend fun mySanctions() = sanctions
    override fun refusedSignInSanctionId() = refusedSanctionId
    override suspend fun sanction(id: String) = sanctionResult
    override suspend fun appeal(sanctionId: String, statement: String) =
        appealResult.also { appeals += sanctionId to statement }
}

fun dispute(status: String = "OPEN", raisedBy: String = "me") = Dispute(
    id = "d1",
    type = "TRANSACTION",
    transactionId = "t1",
    raisedBy = raisedBy,
    reasonCode = "DEFECTIVE",
    description = "Hỏng",
    status = status,
    resolutionActions = emptyList(),
    resolutionNote = null,
    createdAt = "2026-12-27T03:00:00Z",
    endedAt = null,
    myEvidence = emptyList()
)

fun sanction(status: String = "ACTIVE", appealStatus: String? = null, deadline: String? = "2099-01-01T00:00:00Z") =
    Sanction("s1", "WARNING", "Spam", status, "2026-12-20T03:00:00Z", null, deadline, appealStatus)
