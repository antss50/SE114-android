package vn.edu.uit.nearby.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.data.mapper.ErrorMapper
import vn.edu.uit.nearby.data.remote.api.ReputationApiService
import vn.edu.uit.nearby.data.remote.model.PublicReviewDto
import vn.edu.uit.nearby.di.IoDispatcher
import vn.edu.uit.nearby.domain.model.NegativeFeedback
import vn.edu.uit.nearby.domain.model.PublicReview
import vn.edu.uit.nearby.domain.model.PublicReviewPage
import vn.edu.uit.nearby.domain.model.TradeRole
import vn.edu.uit.nearby.domain.repository.ReputationRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReputationRepositoryImpl @Inject constructor(
    private val api: ReputationApiService,
    private val errorMapper: ErrorMapper,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : ReputationRepository {

    override suspend fun getUserReviews(userId: String, cursor: String?) = safeCall {
        val page = api.getUserReviews(userId = userId, cursor = cursor, limit = REVIEWS_PER_PAGE)
        PublicReviewPage(
            items = page.items.map { it.toDomain() },
            nextCursor = page.nextCursor.takeIf { page.hasMore }
        )
    }

    override suspend fun getMyNegativeFeedback() = safeCall {
        api.getMyReputation().negativeFeedback.map { NegativeFeedback(it.code, it.label, it.count) }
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

    private companion object {
        const val REVIEWS_PER_PAGE = 5
    }
}

private fun PublicReviewDto.toDomain() = PublicReview(
    id = id,
    reviewerName = reviewer?.displayName ?: "Người dùng đã xoá",
    reviewerRole = TradeRole.fromApi(reviewerRole),
    stars = stars.coerceIn(0, 5),
    positiveTags = positiveTags.map { it.label },
    comment = comment?.takeIf { it.isNotBlank() },
    publishedAt = publishedAt
)
