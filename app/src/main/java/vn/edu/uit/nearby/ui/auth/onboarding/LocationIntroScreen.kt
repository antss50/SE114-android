package vn.edu.uit.nearby.ui.auth.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import vn.edu.uit.nearby.core.designsystem.NearbyCard
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.core.designsystem.NearbyOutlinedButton
import vn.edu.uit.nearby.core.designsystem.NearbyPrimaryButton
import vn.edu.uit.nearby.core.designsystem.NearbyTheme

@Composable
fun LocationIntroRoute(
    onContinueToHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    LocationIntroScreen(
        onContinue = onContinueToHome,
        onSkip = onContinueToHome,
        modifier = modifier
    )
}

@Composable
fun LocationIntroScreen(
    onContinue: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NearbyColors.WarmCream)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        Surface(
            shape = CircleShape,
            color = NearbyColors.TonalGreenBg,
            modifier = Modifier.size(96.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.LocationOn,
                    contentDescription = "Biểu tượng vị trí khu phố",
                    tint = NearbyColors.DeepPine,
                    modifier = Modifier.size(48.dp)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Kết nối hàng xóm quanh bạn",
                style = MaterialTheme.typography.headlineLarge,
                color = NearbyColors.CharcoalSlate,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Nearby giúp bạn tìm và trao đổi đồ cũ ngay trong khu phố với độ tin cậy cao.",
                style = MaterialTheme.typography.bodyLarge,
                color = NearbyColors.MutedSlate,
                textAlign = TextAlign.Center
            )
        }

        NearbyCard {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VerifiedUser,
                        contentDescription = null,
                        tint = NearbyColors.LeafGreen
                    )
                    Text(
                        text = "Cam kết bảo vệ quyền riêng tư vị trí",
                        style = MaterialTheme.typography.titleMedium,
                        color = NearbyColors.CharcoalSlate
                    )
                }
                Text(
                    text = "• Quyền vị trí chính xác chỉ được xin khi bạn xác minh khu vực hoạt động hoặc đăng tin.\n" +
                        "• Người khác chỉ nhìn thấy tên khu vực chung, không bao giờ thấy địa chỉ nhà hay toạ độ chính xác của bạn.\n" +
                        "• Bạn có thể rút lại đồng ý bất kỳ lúc nào trong phần Cài đặt.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NearbyColors.MutedSlate
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f, fill = false))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            NearbyPrimaryButton(
                text = "Vào trang chủ Nearby",
                onClick = onContinue
            )
            NearbyOutlinedButton(
                text = "Để sau",
                onClick = onSkip
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun LocationIntroScreenPreview() {
    NearbyTheme {
        LocationIntroScreen(
            onContinue = {},
            onSkip = {}
        )
    }
}

