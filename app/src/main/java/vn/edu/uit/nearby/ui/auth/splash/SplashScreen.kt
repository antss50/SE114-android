package vn.edu.uit.nearby.ui.auth.splash

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import vn.edu.uit.nearby.core.designsystem.BannerTone
import vn.edu.uit.nearby.core.designsystem.NearbyBanner
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.core.designsystem.NearbyOutlinedButton
import vn.edu.uit.nearby.core.designsystem.NearbyPrimaryButton
import vn.edu.uit.nearby.core.designsystem.NearbyTheme

@Composable
fun SplashRoute(
    onNavigateHome: () -> Unit,
    onNavigateLogin: () -> Unit,
    onNavigateSanction: (reason: String?, suspendedUntil: String?, isBanned: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SplashViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.navEvents.collect { event ->
            when (event) {
                SplashNavEvent.ToHome -> onNavigateHome()
                SplashNavEvent.ToLogin -> onNavigateLogin()
                is SplashNavEvent.ToSanction -> onNavigateSanction(
                    event.reason,
                    event.suspendedUntil,
                    event.isBanned
                )
            }
        }
    }

    SplashScreen(
        state = uiState,
        onRetry = viewModel::restoreSession,
        onGoToLogin = onNavigateLogin,
        modifier = modifier
    )
}

@Composable
fun SplashScreen(
    state: SplashUiState,
    onRetry: () -> Unit,
    onGoToLogin: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NearbyColors.WarmCream)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = NearbyColors.TonalGreenBg,
                modifier = Modifier.size(88.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Storefront,
                        contentDescription = "Biểu tượng Nearby",
                        tint = NearbyColors.DeepPine,
                        modifier = Modifier.size(44.dp)
                    )
                }
            }

            Text(
                text = "Nearby",
                style = MaterialTheme.typography.headlineLarge,
                color = NearbyColors.CharcoalSlate
            )
            Text(
                text = "Chợ đồ cũ tin cậy ngay khu phố của bạn",
                style = MaterialTheme.typography.bodyLarge,
                color = NearbyColors.MutedSlate,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (state.isLoading) {
                CircularProgressIndicator(
                    color = NearbyColors.LeafGreen,
                    strokeWidth = 3.dp
                )
                Text(
                    text = "Đang khôi phục phiên đăng nhập…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NearbyColors.MutedSlate
                )
            } else if (state.showNetworkRetry) {
                NearbyBanner(
                    title = "Không thể kết nối máy chủ",
                    message = "Vui lòng kiểm tra kết nối mạng và thử lại.",
                    tone = BannerTone.WARNING
                )
                NearbyPrimaryButton(
                    text = "Thử lại",
                    onClick = onRetry
                )
                NearbyOutlinedButton(
                    text = "Đăng nhập bằng tài khoản khác",
                    onClick = onGoToLogin
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SplashLoadingPreview() {
    NearbyTheme {
        SplashScreen(
            state = SplashUiState(isLoading = true),
            onRetry = {},
            onGoToLogin = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SplashErrorPreview() {
    NearbyTheme {
        SplashScreen(
            state = SplashUiState(isLoading = false, showNetworkRetry = true),
            onRetry = {},
            onGoToLogin = {}
        )
    }
}

