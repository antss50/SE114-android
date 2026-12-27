package vn.edu.uit.nearby.domain.model

/** A published review on a public profile. The API never returns negative tags here. */
data class PublicReview(
    val id: String,
    val reviewerName: String,
    val reviewerRole: TradeRole,
    val stars: Int,
    val positiveTags: List<String>,
    val comment: String?,
    val publishedAt: String
)

data class PublicReviewPage(
    val items: List<PublicReview>,
    val nextCursor: String?
)

/** How often a negative tag was given to the caller, never linked to a review or reviewer. */
data class NegativeFeedback(val code: String, val label: String, val count: Long)
