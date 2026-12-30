package vn.edu.uit.nearby.ui.profile.publicprofile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import vn.edu.uit.nearby.core.common.TimeFormatter
import vn.edu.uit.nearby.core.designsystem.NearbyCard
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.core.designsystem.NearbyTheme
import vn.edu.uit.nearby.domain.model.PublicReview
import vn.edu.uit.nearby.domain.model.TradeRole

/** Published reviews on A11: stars, positive tags and the comment. */
@Composable
internal fun PublicReviewsSection(
    reviews: List<PublicReview>,
    loading: Boolean,
    failed: Boolean,
    hasMore: Boolean,
    onLoadMore: () -> Unit,
    reviewActionLabel: String,
    onReviewAction: (reviewId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    NearbyCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Đánh giá từ người đã giao dịch",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = NearbyColors.CharcoalSlate
            )
            reviews.forEachIndexed { index, review ->
                if (index > 0) HorizontalDivider(color = NearbyColors.GhostGreenBorder)
                PublicReviewRow(review)
                TextButton(onClick = { onReviewAction(review.id) }) {
                    Text(reviewActionLabel, color = NearbyColors.MutedSlate)
                }
            }
            when {
                loading -> CircularProgressIndicator(
                    color = NearbyColors.LeafGreen,
                    modifier = Modifier.size(24.dp)
                )
                failed -> {
                    Text("Chưa tải được đánh giá.", color = NearbyColors.MutedSlate)
                    TextButton(onClick = onLoadMore) { Text("Thử lại") }
                }
                reviews.isEmpty() -> Text("Chưa có đánh giá nào.", color = NearbyColors.MutedSlate)
                hasMore -> TextButton(onClick = onLoadMore) { Text("Xem thêm đánh giá") }
            }
        }
    }
}

@Composable
private fun PublicReviewRow(review: PublicReview) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = review.reviewerName,
                fontWeight = FontWeight.SemiBold,
                color = NearbyColors.CharcoalSlate,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "★".repeat(review.stars) + "☆".repeat(5 - review.stars),
                color = NearbyColors.WarmAmber,
                modifier = Modifier.clearAndSetSemantics { contentDescription = "${review.stars} trên 5 sao" }
            )
        }
        Text(
            text = (if (review.reviewerRole == TradeRole.BUYER) "Người mua" else "Người bán") +
                " • " + TimeFormatter.formatDate(review.publishedAt),
            style = MaterialTheme.typography.bodySmall,
            color = NearbyColors.MutedSlate
        )
        if (review.positiveTags.isNotEmpty()) {
            Text(
                text = review.positiveTags.joinToString(" • "),
                style = MaterialTheme.typography.bodySmall,
                color = NearbyColors.DeepPine
            )
        }
        review.comment?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
    }
}

@Preview(showBackground = true)
@Composable
private fun PublicReviewsSectionPreview() {
    NearbyTheme {
        PublicReviewsSection(
            reviews = listOf(
                PublicReview("r1", "Minh Trần", TradeRole.BUYER, 5, listOf("Thân thiện", "Đúng giờ"), "Đồ đúng mô tả.", "2026-12-20T03:00:00Z"),
                PublicReview("r2", "Người dùng đã xoá", TradeRole.SELLER, 3, emptyList(), null, "2026-12-10T03:00:00Z")
            ),
            loading = false,
            failed = false,
            hasMore = true,
            onLoadMore = {},
            reviewActionLabel = "Báo cáo đánh giá",
            onReviewAction = {}
        )
    }
}
