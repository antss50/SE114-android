package vn.edu.uit.nearby.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import vn.edu.uit.nearby.core.designsystem.BannerTone
import vn.edu.uit.nearby.core.designsystem.NearbyBanner
import vn.edu.uit.nearby.core.designsystem.NearbyCard
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.core.designsystem.NearbyOutlinedButton
import vn.edu.uit.nearby.core.designsystem.NearbyPrimaryButton
import vn.edu.uit.nearby.core.designsystem.NearbyTheme
import vn.edu.uit.nearby.domain.model.UserArea
import vn.edu.uit.nearby.domain.model.UserProfile

@Composable
fun HomeStubRoute(
    onOpenProfile: () -> Unit,
    onOpenRendezvousMap: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeStubViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    HomeStubScreen(
        state = uiState,
        onOpenProfile = onOpenProfile,
        onOpenRendezvousMap = onOpenRendezvousMap,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeStubScreen(
    state: HomeStubUiState,
    onOpenProfile: () -> Unit,
    onOpenRendezvousMap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeArea = state.profile?.areas?.firstOrNull { it.active }
        ?: state.profile?.areas?.firstOrNull()
    val areaLabel = activeArea?.localityName ?: activeArea?.label ?: "Chưa xác minh khu vực"

    Scaffold(
        modifier = modifier,
        containerColor = NearbyColors.WarmCream,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = NearbyColors.WarmCream,
                    titleContentColor = NearbyColors.CharcoalSlate
                ),
                title = {
                    Surface(
                        shape = CircleShape,
                        color = NearbyColors.CreamSage,
                        border = BorderStroke(1.dp, NearbyColors.LeafGreen.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (activeArea != null) {
                                            NearbyColors.LeafGreen
                                        } else {
                                            NearbyColors.WarmAmber
                                        }
                                    )
                            )
                            Text(
                                text = areaLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = NearbyColors.DeepPine
                            )
                            Icon(
                                imageVector = Icons.Outlined.KeyboardArrowDown,
                                contentDescription = null,
                                tint = NearbyColors.DeepPine,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = NearbyColors.PureWhite,
                tonalElevation = 2.dp
            ) {
                NavigationBarItem(
                    selected = true,
                    onClick = {},
                    icon = {
                        Icon(
                            imageVector = Icons.Outlined.Explore,
                            contentDescription = "Khám phá"
                        )
                    },
                    label = { Text("Khám phá") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = NearbyColors.DeepPine,
                        selectedTextColor = NearbyColors.DeepPine,
                        indicatorColor = NearbyColors.ActiveNavIndicator
                    )
                )
                NavigationBarItem(
                    selected = false,
                    onClick = onOpenProfile,
                    icon = {
                        Icon(
                            imageVector = Icons.Outlined.Person,
                            contentDescription = "Hồ sơ của tôi"
                        )
                    },
                    label = { Text("Hồ sơ") },
                    colors = NavigationBarItemDefaults.colors(
                        unselectedIconColor = NearbyColors.MutedSlate,
                        unselectedTextColor = NearbyColors.MutedSlate
                    )
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = state.profile?.displayName?.let { "Xin chào, $it" } ?: "Xin chào!",
                    style = MaterialTheme.typography.headlineMedium,
                    color = NearbyColors.CharcoalSlate
                )
                Text(
                    text = "Bảng tin đồ cũ quanh khu phố sẽ xuất hiện tại đây khi phân hệ Tin đăng được triển khai.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NearbyColors.MutedSlate
                )
            }

            NearbyBanner(
                title = "Bạn đã xác thực thành công",
                message = "Mở tab Hồ sơ để xem thông tin tài khoản hoặc đăng xuất.",
                tone = BannerTone.SUCCESS
            )

            NearbyCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Map,
                            contentDescription = null,
                            tint = NearbyColors.DeepPine
                        )
                        Text(
                            text = "Bản đồ điểm hẹn",
                            style = MaterialTheme.typography.titleMedium,
                            color = NearbyColors.CharcoalSlate
                        )
                    }
                    Text(
                        text = "Trải nghiệm chọn điểm hẹn công khai trên bản đồ MapLibre.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NearbyColors.MutedSlate
                    )
                    NearbyOutlinedButton(
                        text = "Mở bản đồ điểm hẹn",
                        onClick = onOpenRendezvousMap
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeStubScreenPreview() {
    NearbyTheme {
        HomeStubScreen(
            state = HomeStubUiState(
                profile = UserProfile(
                    id = "1",
                    phone = "+84912345678",
                    email = "an@example.com",
                    displayName = "An Nguyễn",
                    avatarUrl = null,
                    role = "USER",
                    status = "ACTIVE",
                    areas = listOf(
                        UserArea(
                            id = "a1",
                            label = "Nhà",
                            localityName = "Linh Trung",
                            status = "VERIFIED",
                            active = true,
                            expiresAt = null
                        )
                    ),
                    phoneVerified = true,
                    emailVerified = true,
                    createdAt = "2026-10-18T03:00:00Z",
                    displayNameChangeAllowedAt = null
                )
            ),
            onOpenProfile = {},
            onOpenRendezvousMap = {}
        )
    }
}

