package vn.edu.uit.nearby.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import vn.edu.uit.nearby.core.designsystem.NearbyCard
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.domain.model.NegativeFeedback

/** "Điều cần cải thiện": negative tags as totals, visible to the owner only. Hidden when there are none. */
@Composable
internal fun ImprovementSection(
    feedback: List<NegativeFeedback>?,
    loadFailed: Boolean,
    modifier: Modifier = Modifier
) {
    if (feedback.isNullOrEmpty() && !(feedback == null && loadFailed)) return
    NearbyCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Điều cần cải thiện",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = NearbyColors.CharcoalSlate
            )
            if (feedback == null) {
                Text("Chưa tải được góp ý. Bấm nút tải lại ở góc trên để thử lại.", color = NearbyColors.MutedSlate)
                return@Column
            }
            feedback.forEach { item ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(item.label, modifier = Modifier.weight(1f), color = NearbyColors.CharcoalSlate)
                    Text("${item.count} lần", color = NearbyColors.MutedSlate)
                }
            }
            Text(
                text = "Tổng hợp từ các đánh giá đã công bố. Chỉ bạn thấy mục này.",
                style = MaterialTheme.typography.bodySmall,
                color = NearbyColors.MutedSlate
            )
        }
    }
}
