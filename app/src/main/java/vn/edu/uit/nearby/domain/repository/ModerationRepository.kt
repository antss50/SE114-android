package vn.edu.uit.nearby.domain.repository

import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.domain.model.Dispute
import vn.edu.uit.nearby.domain.model.DisputeInput
import vn.edu.uit.nearby.domain.model.MyReport
import vn.edu.uit.nearby.domain.model.Page
import vn.edu.uit.nearby.domain.model.ReportInput
import vn.edu.uit.nearby.domain.model.ReportReason
import vn.edu.uit.nearby.domain.model.ReportTarget
import vn.edu.uit.nearby.domain.model.Sanction
import vn.edu.uit.nearby.domain.model.SellerRefund
import vn.edu.uit.nearby.domain.model.SellerRefundMethod
import vn.edu.uit.nearby.domain.model.SellerRefundQr

interface ModerationRepository {
    suspend fun reportReasons(target: ReportTarget): AppResult<List<ReportReason>>
    suspend fun report(input: ReportInput): AppResult<Unit>
    suspend fun myReports(cursor: String? = null): AppResult<Page<MyReport>>

    /** Uploads one photo and returns the id to attach to a report, a dispute or its evidence. */
    suspend fun uploadPhoto(contentType: String, bytes: ByteArray): AppResult<String>

    suspend fun openDispute(input: DisputeInput): AppResult<Dispute>
    suspend fun disputes(cursor: String? = null): AppResult<Page<Dispute>>
    suspend fun dispute(id: String): AppResult<Dispute>
    suspend fun addEvidence(disputeId: String, text: String?, photoIds: List<String>): AppResult<Unit>
    suspend fun withdrawDispute(id: String): AppResult<Dispute>

    suspend fun sellerRefundForTrade(id: String): AppResult<SellerRefund>
    suspend fun sellerRefundQr(id: String): AppResult<SellerRefundQr>
    suspend fun sellerRefundSent(id: String, method: SellerRefundMethod, imageIds: List<String>): AppResult<SellerRefund>
    suspend fun confirmSellerRefund(id: String): AppResult<SellerRefund>
    suspend fun contestSellerRefund(id: String, note: String): AppResult<SellerRefund>

    suspend fun mySanctions(): AppResult<List<Sanction>>

    /** The sanction that refused the last sign-in, or null when that sign-in gave no right to appeal. */
    fun refusedSignInSanctionId(): String?
    suspend fun sanction(id: String): AppResult<Sanction>
    suspend fun appeal(sanctionId: String, statement: String): AppResult<Unit>
}
