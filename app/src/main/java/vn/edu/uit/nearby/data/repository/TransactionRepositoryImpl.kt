package vn.edu.uit.nearby.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.IdempotencyKeyGenerator
import vn.edu.uit.nearby.data.mapper.ErrorMapper
import vn.edu.uit.nearby.data.remote.api.TransactionApiService
import vn.edu.uit.nearby.data.remote.model.AppointmentDto
import vn.edu.uit.nearby.data.remote.model.CancelTransactionRequest
import vn.edu.uit.nearby.data.remote.model.CheckInRequest
import vn.edu.uit.nearby.data.remote.model.CreateOfferRequest
import vn.edu.uit.nearby.data.remote.model.EditReviewRequest
import vn.edu.uit.nearby.data.remote.model.GeoPointDto
import vn.edu.uit.nearby.data.remote.model.MarkSoldRequest
import vn.edu.uit.nearby.data.remote.model.ReserveRequest
import vn.edu.uit.nearby.data.remote.model.MeetingRequest
import vn.edu.uit.nearby.data.remote.model.MyReviewDto
import vn.edu.uit.nearby.data.remote.model.PartnerReviewDto
import vn.edu.uit.nearby.data.remote.model.RejectOfferRequest
import vn.edu.uit.nearby.data.remote.model.ReviewTagDto
import vn.edu.uit.nearby.data.remote.model.SubmitReviewRequest
import vn.edu.uit.nearby.data.remote.model.TransactionDetailDto
import vn.edu.uit.nearby.data.remote.model.TransactionSummaryDto
import vn.edu.uit.nearby.data.remote.model.TransactionVersionRequest
import vn.edu.uit.nearby.di.IoDispatcher
import vn.edu.uit.nearby.domain.model.Appointment
import vn.edu.uit.nearby.domain.model.CheckInFix
import vn.edu.uit.nearby.domain.model.CheckInProgress
import vn.edu.uit.nearby.domain.model.CheckInState
import vn.edu.uit.nearby.domain.model.MeetingPoint
import vn.edu.uit.nearby.domain.model.MyReview
import vn.edu.uit.nearby.domain.model.ReviewContext
import vn.edu.uit.nearby.domain.model.ReviewInput
import vn.edu.uit.nearby.domain.model.ReviewSummary
import vn.edu.uit.nearby.domain.model.ReviewTag
import vn.edu.uit.nearby.domain.model.TradeRole
import vn.edu.uit.nearby.domain.model.TransactionDetail
import vn.edu.uit.nearby.domain.model.TransactionPage
import vn.edu.uit.nearby.domain.model.TransactionSummary
import vn.edu.uit.nearby.domain.repository.TransactionRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TransactionRepositoryImpl @Inject constructor(
    private val api: TransactionApiService,
    private val keys: IdempotencyKeyGenerator,
    private val errorMapper: ErrorMapper,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : TransactionRepository {

    override suspend fun makeOffer(listingId: String, price: Long, note: String?) = safeCall {
        api.createOffer(keys.generate(), CreateOfferRequest(listingId, price, note?.takeIf { it.isNotBlank() }))
            .toDomain()
    }

    override suspend fun listTransactions(role: TradeRole, cursor: String?) = safeCall {
        val page = api.listTransactions(role = role.name, cursor = cursor)
        TransactionPage(items = page.items.map { it.toDomain() }, nextCursor = page.nextCursor)
    }

    override suspend fun getTransaction(id: String) = safeCall { api.getTransaction(id).toDomain() }

    override suspend fun accept(id: String, version: Long) = safeCall {
        api.accept(id, keys.generate(), TransactionVersionRequest(version)).toDomain()
    }

    override suspend fun reject(id: String, version: Long) = safeCall {
        api.reject(id, keys.generate(), RejectOfferRequest(version)).toDomain()
    }

    override suspend fun withdraw(id: String, version: Long) = safeCall {
        api.withdraw(id, keys.generate(), TransactionVersionRequest(version)).toDomain()
    }

    override suspend fun confirmHandover(id: String, version: Long) = safeCall {
        api.confirmHandover(id, keys.generate(), TransactionVersionRequest(version)).toDomain()
    }

    override suspend fun confirmReceipt(id: String, version: Long) = safeCall {
        api.confirmReceipt(id, keys.generate(), TransactionVersionRequest(version)).toDomain()
    }

    override suspend fun cancel(id: String, version: Long, reasonCode: String) = safeCall {
        api.cancel(id, keys.generate(), CancelTransactionRequest(version, reasonCode)).toDomain()
    }

    override suspend fun reserve(listingId: String, buyerId: String) = safeCall {
        api.reserve(keys.generate(), ReserveRequest(listingId, buyerId)).toDomain()
    }

    override suspend fun markSold(listingId: String, buyerId: String) = safeCall {
        api.markSold(keys.generate(), MarkSoldRequest(listingId, buyerId)).toDomain()
    }

    override suspend fun denySale(id: String, version: Long) = safeCall {
        api.denySale(id, keys.generate(), TransactionVersionRequest(version)).toDomain()
    }

    override suspend fun proposeAppointment(
        id: String,
        meetAtIso: String,
        placeName: String,
        point: MeetingPoint?,
        note: String?
    ) = safeCall {
        api.proposeAppointment(
            id,
            keys.generate(),
            MeetingRequest(
                meetAt = meetAtIso,
                placeName = placeName.trim(),
                point = point?.let { GeoPointDto(it.latitude, it.longitude) },
                note = note?.takeIf { it.isNotBlank() }
            )
        )
        Unit
    }

    override suspend fun confirmAppointment(appointmentId: String) = safeCall {
        api.confirmAppointment(appointmentId, keys.generate())
        Unit
    }

    override suspend fun declineAppointment(appointmentId: String) = safeCall {
        api.declineAppointment(appointmentId, keys.generate())
        Unit
    }

    override suspend fun cancelAppointment(appointmentId: String) = safeCall {
        api.cancelAppointment(appointmentId, keys.generate())
        Unit
    }

    override suspend fun reportNoShow(appointmentId: String) = safeCall {
        api.reportNoShow(appointmentId, keys.generate())
        Unit
    }

    override suspend fun checkIn(appointmentId: String, fix: CheckInFix) = safeCall {
        val nonce = api.issueCheckInNonce(appointmentId, keys.generate()).nonce
        api.checkIn(
            appointmentId,
            keys.generate(),
            CheckInRequest(
                nonce = nonce,
                point = GeoPointDto(fix.latitude, fix.longitude),
                accuracyMeters = fix.accuracyMeters,
                fixTime = fix.fixTimeIso
            )
        ).recordedAt
    }

    override suspend fun checkInStatus(appointmentId: String) = safeCall {
        val progress = api.checkInStatus(appointmentId)
        CheckInProgress(CheckInState.fromApi(progress.status), progress.myRecordedAt)
    }

    override suspend fun reviewTags() = safeCall { api.reviewTags().map { it.toDomain() } }

    override suspend fun reviewContext(transactionId: String) = safeCall {
        val dto = api.reviewContext(transactionId)
        ReviewContext(
            transactionStatus = dto.transactionStatus,
            myRole = TradeRole.fromApi(dto.myRole),
            partnerName = dto.partner?.displayName,
            daysLeft = dto.daysLeft,
            canReview = dto.canReview,
            myReview = dto.myReview?.toDomain(),
            partnerReview = dto.partnerReview?.toDomain()
        )
    }

    override suspend fun submitReview(transactionId: String, input: ReviewInput) = safeCall {
        api.submitReview(
            transactionId,
            keys.generate(),
            SubmitReviewRequest(
                stars = input.stars,
                tagCodes = input.tagCodes,
                wouldTradeAgain = input.wouldTradeAgain,
                comment = input.trimmedComment()
            )
        )
        Unit
    }

    override suspend fun editReview(reviewId: String, version: Long, input: ReviewInput) = safeCall {
        api.editReview(
            reviewId,
            EditReviewRequest(
                stars = input.stars,
                tagCodes = input.tagCodes,
                wouldTradeAgain = input.wouldTradeAgain,
                comment = input.trimmedComment(),
                version = version
            )
        )
        Unit
    }

    private suspend inline fun <T> safeCall(crossinline block: suspend () -> T): AppResult<T> =
        withContext(ioDispatcher) {
            try {
                AppResult.Success(block())
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                AppResult.Error(errorMapper.map(t))
            }
        }
}

private fun ReviewInput.trimmedComment(): String? = comment?.trim()?.takeIf { it.isNotEmpty() }

private fun TransactionSummaryDto.toDomain() = TransactionSummary(
    id = id,
    listingId = listingId,
    listingTitle = listingTitle,
    coverThumbnailUrl = coverThumbnailUrl,
    role = TradeRole.fromApi(role),
    counterpartId = counterpartId,
    status = status,
    price = price,
    expiresAt = expiresAt,
    updatedAt = updatedAt,
    paymentMethod = paymentMethod,
    paymentStatus = paymentStatus
)

private fun AppointmentDto.toDomain() = Appointment(
    id = id,
    proposedBy = proposedBy,
    meetAt = meetAt,
    placeName = placeName,
    place = place?.let { MeetingPoint(it.latitude, it.longitude) },
    note = note,
    status = status,
    noShowReportedBy = noShowReportedBy,
    contestDeadlineAt = contestDeadlineAt
)

private fun TransactionDetailDto.toDomain() = TransactionDetail(
    summary = summary.toDomain(),
    listPrice = listPrice,
    note = note,
    saleMarkedAt = saleMarkedAt,
    sellerConfirmedAt = sellerConfirmedAt,
    buyerConfirmedAt = buyerConfirmedAt,
    autoCompleteAt = autoCompleteAt,
    completedAt = completedAt,
    cancelReasonCode = cancelReasonCode,
    onHold = onHold,
    version = version,
    appointments = appointments.map { it.toDomain() },
    actions = actions.toSet()
)

private fun ReviewTagDto.toDomain() = ReviewTag(
    code = code,
    label = label,
    positive = polarity == "POSITIVE",
    appliesTo = appliesTo
)

private fun MyReviewDto.toDomain() = MyReview(
    id = id,
    version = version,
    wouldTradeAgain = wouldTradeAgain,
    content = ReviewSummary(
        stars = stars,
        tags = tags.map { it.toDomain() },
        comment = comment,
        status = status
    )
)

private fun PartnerReviewDto.toDomain() = ReviewSummary(
    stars = stars,
    tags = positiveTags.map { it.toDomain() },
    comment = comment,
    status = "PUBLISHED"
)
