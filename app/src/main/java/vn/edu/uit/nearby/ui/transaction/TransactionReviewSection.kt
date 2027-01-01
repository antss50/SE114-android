package vn.edu.uit.nearby.ui.transaction

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import vn.edu.uit.nearby.core.designsystem.BannerTone
import vn.edu.uit.nearby.core.designsystem.NearbyBanner
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.core.designsystem.NearbyOutlinedButton
import vn.edu.uit.nearby.core.designsystem.NearbyPrimaryButton
import vn.edu.uit.nearby.core.designsystem.NearbyTextButton
import vn.edu.uit.nearby.core.designsystem.NearbyTextField
import vn.edu.uit.nearby.domain.model.MyReview
import vn.edu.uit.nearby.domain.model.ReviewInput
import vn.edu.uit.nearby.domain.model.ReviewSummary
import vn.edu.uit.nearby.domain.model.ReviewTag

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ReviewCard(
    state: TransactionDetailUiState,
    partnerTags: List<ReviewTag>,
    onStartEditing: () -> Unit,
    onStopEditing: () -> Unit,
    onSubmitReview: (ReviewInput) -> Unit
) {
    val context = state.review.context
    val myReview = context?.myReview
    TradeCard {
        SectionTitle("Đánh giá")
        NearbyBanner(message = "Giao dịch đã hoàn tất.", tone = BannerTone.SUCCESS)
        when {
            context == null -> CircularProgressIndicator(color = NearbyColors.DeepPine, modifier = Modifier.size(24.dp))
            context.canReview -> {
                Text("Đánh giá ${context.partnerName ?: "bên kia"} (còn ${context.daysLeft} ngày). Mỗi bên chỉ đánh giá một lần.")
                ReviewForm(
                    initial = null,
                    tags = partnerTags,
                    submitLabel = "Gửi đánh giá",
                    submitting = state.review.submitting,
                    onSubmit = onSubmitReview
                )
            }
            myReview == null -> Text("Đã hết hạn đánh giá.", color = NearbyColors.MutedSlate)
            state.review.editing && myReview.isPending -> {
                Text("Sửa đánh giá của bạn. Khi đánh giá đã công bố thì không sửa được nữa.")
                ReviewForm(
                    initial = myReview,
                    tags = partnerTags,
                    submitLabel = "Lưu thay đổi",
                    submitting = state.review.submitting,
                    onSubmit = onSubmitReview
                )
                NearbyTextButton("Bỏ thay đổi", onClick = onStopEditing, enabled = !state.review.submitting)
            }
            else -> {
                ReviewView(title = "Đánh giá của bạn", review = myReview.content)
                if (myReview.isPending) {
                    Text(
                        REVIEW_PUBLICATION_RULE,
                        style = MaterialTheme.typography.bodySmall,
                        color = NearbyColors.MutedSlate
                    )
                    CardActions { NearbyOutlinedButton("Sửa đánh giá", onClick = onStartEditing, compact = true) }
                }
            }
        }
        context?.partnerReview?.let { ReviewView(title = "${context.partnerName ?: "Bên kia"} đánh giá bạn", review = it) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReviewForm(
    initial: MyReview?,
    tags: List<ReviewTag>,
    submitLabel: String,
    submitting: Boolean,
    onSubmit: (ReviewInput) -> Unit
) {
    val key = initial?.let { "${it.id}:${it.version}" }
    var stars by rememberSaveable(key) { mutableIntStateOf(initial?.content?.stars ?: 5) }
    var wouldTradeAgain by rememberSaveable(key) { mutableStateOf(initial?.wouldTradeAgain ?: true) }
    var comment by rememberSaveable(key) { mutableStateOf(initial?.content?.comment.orEmpty()) }
    var selected by rememberSaveable(key) { mutableStateOf(initial?.content?.tags.orEmpty().map { it.code }) }
    val fitting = tags.filter { tagFitsStars(it.positive, stars) }
    Row {
        (1..5).forEach { value ->
            IconButton(onClick = {
                stars = value
                val allowed = tags.filter { tagFitsStars(it.positive, value) }.map { it.code }.toSet()
                selected = selected.filter { it in allowed }
            }) {
                Icon(
                    imageVector = if (value <= stars) Icons.Filled.Star else Icons.Outlined.StarOutline,
                    contentDescription = "$value sao",
                    tint = NearbyColors.WarmAmber
                )
            }
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        fitting.forEach { tag ->
            FilterChip(
                selected = tag.code in selected,
                onClick = { selected = if (tag.code in selected) selected - tag.code else selected + tag.code },
                label = { Text(tag.label) }
            )
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Sẽ giao dịch lại", modifier = Modifier.weight(1f))
        Switch(checked = wouldTradeAgain, onCheckedChange = { wouldTradeAgain = it })
    }
    NearbyTextField(value = comment, onValueChange = { comment = it.take(500) }, label = "Nhận xét (không bắt buộc)")
    CardActions {
        NearbyPrimaryButton(
            text = submitLabel,
            loading = submitting,
            enabled = !submitting,
            onClick = { onSubmit(ReviewInput(stars, selected, wouldTradeAgain, comment)) },
            compact = true
        )
    }
}

@Composable
private fun ReviewView(title: String, review: ReviewSummary) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, fontWeight = FontWeight.SemiBold)
        Text("★".repeat(review.stars) + "☆".repeat(5 - review.stars), color = NearbyColors.WarmAmber)
        if (review.tags.isNotEmpty()) Text(review.tags.joinToString { it.label }, color = NearbyColors.MutedSlate)
        review.comment?.let { Text("\"$it\"") }
    }
}
