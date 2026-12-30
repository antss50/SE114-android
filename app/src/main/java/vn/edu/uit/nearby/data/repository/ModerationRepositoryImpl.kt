package vn.edu.uit.nearby.data.repository

import kotlinx.coroutines.CoroutineDispatcher
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.core.network.AppealToken
import vn.edu.uit.nearby.core.network.PresignedUploader
import vn.edu.uit.nearby.core.storage.AppealAccessStore
import vn.edu.uit.nearby.core.storage.TokenStorage
import vn.edu.uit.nearby.data.mapper.ErrorMapper
import vn.edu.uit.nearby.data.remote.api.ModerationApiService
import vn.edu.uit.nearby.data.remote.model.AddEvidenceRequest
import vn.edu.uit.nearby.data.remote.model.AppealRequest
import vn.edu.uit.nearby.data.remote.model.CreateReportRequest
import vn.edu.uit.nearby.data.remote.model.CursorPageDto
import vn.edu.uit.nearby.data.remote.model.DisputeDto
import vn.edu.uit.nearby.data.remote.model.EvidenceUploadRequest
import vn.edu.uit.nearby.data.remote.model.OpenDisputeRequest
import vn.edu.uit.nearby.data.remote.model.SellerRefundDto
import vn.edu.uit.nearby.data.remote.model.SellerRefundNoteRequest
import vn.edu.uit.nearby.data.remote.model.SellerRefundSentRequest
import vn.edu.uit.nearby.data.remote.model.SanctionDto
import vn.edu.uit.nearby.di.IoDispatcher
import vn.edu.uit.nearby.domain.model.Dispute
import vn.edu.uit.nearby.domain.model.DisputeEvidence
import vn.edu.uit.nearby.domain.model.DisputeInput
import vn.edu.uit.nearby.domain.model.DisputeType
import vn.edu.uit.nearby.domain.model.MyReport
import vn.edu.uit.nearby.domain.model.Page
import vn.edu.uit.nearby.domain.model.ReportInput
import vn.edu.uit.nearby.domain.model.ReportReason
import vn.edu.uit.nearby.domain.model.ReportTarget
import vn.edu.uit.nearby.domain.model.Sanction
import vn.edu.uit.nearby.domain.model.SellerRefund
import vn.edu.uit.nearby.domain.model.SellerRefundMethod
import vn.edu.uit.nearby.domain.model.SellerRefundQr
import vn.edu.uit.nearby.domain.repository.ModerationRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ModerationRepositoryImpl @Inject constructor(
    private val api: ModerationApiService,
    private val uploader: PresignedUploader,
    private val tokenStorage: TokenStorage,
    private val appealAccessStore: AppealAccessStore,
    private val errorMapper: ErrorMapper,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : ModerationRepository {

    override suspend fun reportReasons(target: ReportTarget) = call {
        api.reportReasons(target.name).map { ReportReason(it.id, it.label) }
    }

    override suspend fun report(input: ReportInput) = call {
        api.report(
            CreateReportRequest(input.target.name, input.targetId, input.reasonId, input.description, input.photoIds)
        ).requireSuccess()
    }

    override suspend fun myReports(cursor: String?) = call {
        api.myReports(cursor).toDomain { MyReport(it.id, it.targetType, it.status, it.createdAt, it.handledAt) }
    }

    override suspend fun uploadPhoto(contentType: String, bytes: ByteArray): AppResult<String> {
        val type = PresignedUploader.normalizeContentType(contentType)
        if (!PresignedUploader.isAllowedImage(type, bytes.size.toLong())) {
            return AppResult.Error(DomainError.InvalidImage)
        }
        val ticket = when (val result = call { api.createUploadUrl(EvidenceUploadRequest(type, bytes.size.toLong())) }) {
            is AppResult.Success -> result.data
            is AppResult.Error -> return result
        }
        val upload = uploader.uploadBytes(ticket.uploadUrl, bytes, mapOf("Content-Type" to ticket.contentType))
        if (upload is AppResult.Error) return upload
        return when (val image = call { api.completeUpload(ticket.imageId) }) {
            is AppResult.Success ->
                if (image.data.status == "READY") {
                    AppResult.Success(ticket.imageId)
                } else {
                    AppResult.Error(DomainError.ImageInvalid)
                }
            is AppResult.Error -> image
        }
    }

    override suspend fun openDispute(input: DisputeInput) = call {
        api.openDispute(
            OpenDisputeRequest(
                type = input.type.name,
                transactionId = input.targetId.takeIf { input.type == DisputeType.TRANSACTION },
                reviewId = input.targetId.takeIf { input.type == DisputeType.REVIEW },
                appointmentId = input.targetId.takeIf { input.type == DisputeType.NO_SHOW },
                reasonCode = input.reasonCode,
                description = input.description,
                evidenceImageIds = input.photoIds
            )
        ).toDomain()
    }

    override suspend fun disputes(cursor: String?) = call { api.disputes(cursor).toDomain { it.toDomain() } }

    override suspend fun dispute(id: String) = call { api.dispute(id).toDomain() }

    override suspend fun addEvidence(disputeId: String, text: String?, photoIds: List<String>) = call {
        api.addEvidence(disputeId, AddEvidenceRequest(text, photoIds)).requireSuccess()
    }

    override suspend fun withdrawDispute(id: String) = call { api.withdrawDispute(id).toDomain() }

    override suspend fun sellerRefundForTrade(id: String) = call { api.sellerRefundForTrade(id).toDomain() }

    override suspend fun sellerRefundQr(id: String) = call {
        val qr = api.sellerRefundQr(id)
        SellerRefundQr(qr.qrPayload, qr.transferMemo)
    }

    override suspend fun sellerRefundSent(id: String, method: SellerRefundMethod, imageIds: List<String>) = call {
        api.sellerRefundSent(id, SellerRefundSentRequest(method.name, imageIds)).toDomain()
    }

    override suspend fun confirmSellerRefund(id: String) = call { api.confirmSellerRefund(id).toDomain() }

    override suspend fun contestSellerRefund(id: String, note: String) = call {
        api.contestSellerRefund(id, SellerRefundNoteRequest(note)).toDomain()
    }

    override suspend fun mySanctions() = call { api.mySanctions().map { it.toDomain() } }

    override fun refusedSignInSanctionId(): String? = appealAccessStore.access?.sanctionId

    override suspend fun sanction(id: String) = call { api.sanction(id, appealToken(id)).toDomain() }

    override suspend fun appeal(sanctionId: String, statement: String) = call {
        api.appeal(sanctionId, AppealRequest(statement), appealToken(sanctionId)).requireSuccess()
    }

    /** Only for a locked-out user; a signed-in one appeals a warning with the session token. */
    private fun appealToken(sanctionId: String): AppealToken? = appealAccessStore.access
        ?.takeIf { it.sanctionId == sanctionId && tokenStorage.currentAccessToken() == null }
        ?.let { AppealToken(it.token) }

    private suspend fun <T> call(block: suspend () -> T): AppResult<T> = apiCall(ioDispatcher, errorMapper, block)
}

private fun <T, R> CursorPageDto<T>.toDomain(map: (T) -> R) = Page(items.map(map), nextCursor.takeIf { hasMore })

private fun DisputeDto.toDomain() = Dispute(
    id = id,
    type = type,
    transactionId = transactionId,
    raisedBy = raisedBy,
    reasonCode = reasonCode,
    description = description,
    status = status,
    resolutionActions = resolutionActions,
    resolutionNote = resolutionNote,
    createdAt = createdAt,
    endedAt = resolvedAt ?: withdrawnAt,
    myEvidence = myEvidence.map { DisputeEvidence(it.id, it.text, it.url, it.createdAt) },
    sellerRefund = sellerRefund?.toDomain()
)

private fun SellerRefundDto.toDomain() =
    SellerRefund(disputeId, status, amount, role, note, deadlineAt, proofUrls, method)

private fun SanctionDto.toDomain() = Sanction(
    id = id,
    type = type,
    reason = reason,
    status = status,
    startsAt = startsAt,
    endsAt = endsAt,
    appealDeadline = appealDeadline,
    appealStatus = appealStatus
)
