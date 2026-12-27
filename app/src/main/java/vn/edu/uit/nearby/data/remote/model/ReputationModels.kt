package vn.edu.uit.nearby.data.remote.model

import kotlinx.serialization.Serializable

@Serializable
data class ReviewUserDto(
    val id: String? = null,
    val displayName: String? = null,
    val avatarUrl: String? = null
)

@Serializable
data class PublicReviewDto(
    val id: String,
    val reviewer: ReviewUserDto? = null,
    val reviewerRole: String,
    val stars: Int,
    val positiveTags: List<ReviewTagDto> = emptyList(),
    val comment: String? = null,
    val publishedAt: String
)

@Serializable
data class PublicReviewPageDto(
    val items: List<PublicReviewDto> = emptyList(),
    val nextCursor: String? = null,
    val hasMore: Boolean = false
)

@Serializable
data class NegativeTagCountDto(val code: String, val label: String, val count: Long)

@Serializable
data class ReputationPanelDto(val negativeFeedback: List<NegativeTagCountDto> = emptyList())
