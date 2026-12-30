package vn.edu.uit.nearby.data.repository

import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.domain.model.NegativeFeedback
import vn.edu.uit.nearby.domain.model.PublicReview
import vn.edu.uit.nearby.domain.model.PublicReviewPage
import vn.edu.uit.nearby.domain.model.TradeRole
import vn.edu.uit.nearby.domain.repository.ReputationRepository

class FakeReputationRepository : ReputationRepository {
    var reviewsByCursor: Map<String?, AppResult<PublicReviewPage>> =
        mapOf(null to AppResult.Success(PublicReviewPage(emptyList(), null)))
    var negativeFeedbackResult: AppResult<List<NegativeFeedback>> = AppResult.Success(emptyList())

    override suspend fun getUserReviews(userId: String, cursor: String?) = reviewsByCursor.getValue(cursor)

    override suspend fun getMyNegativeFeedback() = negativeFeedbackResult

    companion object {
        fun review(id: String) =
            PublicReview(id, "Lan", TradeRole.BUYER, 5, listOf("Đúng giờ"), null, "2026-12-20T03:00:00Z")
    }
}
