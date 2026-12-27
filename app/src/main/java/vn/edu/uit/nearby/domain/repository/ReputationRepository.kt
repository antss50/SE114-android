package vn.edu.uit.nearby.domain.repository

import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.domain.model.NegativeFeedback
import vn.edu.uit.nearby.domain.model.PublicReviewPage

interface ReputationRepository {
    suspend fun getUserReviews(userId: String, cursor: String? = null): AppResult<PublicReviewPage>
    suspend fun getMyNegativeFeedback(): AppResult<List<NegativeFeedback>>
}
