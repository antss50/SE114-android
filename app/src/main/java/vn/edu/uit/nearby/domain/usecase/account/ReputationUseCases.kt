package vn.edu.uit.nearby.domain.usecase.account

import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.domain.model.NegativeFeedback
import vn.edu.uit.nearby.domain.model.PublicReviewPage
import vn.edu.uit.nearby.domain.repository.ReputationRepository
import javax.inject.Inject

class GetUserReviewsUseCase @Inject constructor(
    private val repository: ReputationRepository
) {
    suspend operator fun invoke(userId: String, cursor: String? = null): AppResult<PublicReviewPage> =
        repository.getUserReviews(userId, cursor)
}

class GetMyNegativeFeedbackUseCase @Inject constructor(
    private val repository: ReputationRepository
) {
    suspend operator fun invoke(): AppResult<List<NegativeFeedback>> = repository.getMyNegativeFeedback()
}
