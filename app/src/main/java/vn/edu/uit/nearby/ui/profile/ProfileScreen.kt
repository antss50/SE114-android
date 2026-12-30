package vn.edu.uit.nearby.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import vn.edu.uit.nearby.core.designsystem.BannerTone
import vn.edu.uit.nearby.core.designsystem.NearbyBanner
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.core.designsystem.NearbyTheme
import vn.edu.uit.nearby.domain.model.UserArea
import vn.edu.uit.nearby.domain.model.UserProfile

@Composable
fun ProfileRoute(
    onBack: () -> Unit,
    onLoggedOutToLogin: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenEditProfile: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenManageAreas: () -> Unit = {},
    onOpenMyListings: () -> Unit = {},
    onOpenFavorites: () -> Unit = {},
    onOpenTransactions: () -> Unit = {},
    onOpenPublicProfile: (userId: String) -> Unit = {},
    onOpenReports: () -> Unit = {},
    onOpenDisputes: () -> Unit = {},
    onOpenSanctions: () -> Unit = {},
    onOpenPayments: () -> Unit = {},
    onOpenPayoutAccount: () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.navEvents.collect { event ->
            when (event) {
                ProfileNavEvent.ToLogin -> onLoggedOutToLogin()
            }
        }
    }

    // Reload when coming back, e.g. after a trade, so the reputation card and listing counts are
    // current. Saveable, because opening another screen drops this composition but keeps the ViewModel.
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var first by rememberSaveable { mutableStateOf(true) }
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) {
            if (!first) viewModel.refreshProfile()
            first = false
        }
    }

    ProfileScreen(
        state = uiState,
        onBack = onBack,
        onRefresh = viewModel::refreshProfile,
        onLogoutClick = viewModel::requestLogoutConfirmation,
        onDismissLogout = viewModel::dismissLogoutConfirmation,
        onConfirmLogout = viewModel::confirmLogout,
        onOpenEditProfile = onOpenEditProfile,
        onOpenSettings = onOpenSettings,
        onOpenManageAreas = onOpenManageAreas,
        onOpenMyListings = onOpenMyListings,
        onOpenFavorites = onOpenFavorites,
        onOpenTransactions = onOpenTransactions,
        onOpenPublicProfile = onOpenPublicProfile,
        onOpenReports = onOpenReports,
        onOpenDisputes = onOpenDisputes,
        onOpenSanctions = onOpenSanctions,
        onOpenPayments = onOpenPayments,
        onOpenPayoutAccount = onOpenPayoutAccount,
        bottomBar = bottomBar,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    state: ProfileUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onLogoutClick: () -> Unit,
    onDismissLogout: () -> Unit,
    onConfirmLogout: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenEditProfile: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenManageAreas: () -> Unit = {},
    onOpenMyListings: () -> Unit = {},
    onOpenFavorites: () -> Unit = {},
    onOpenTransactions: () -> Unit = {},
    onOpenPublicProfile: (userId: String) -> Unit = {},
    onOpenReports: () -> Unit = {},
    onOpenDisputes: () -> Unit = {},
    onOpenSanctions: () -> Unit = {},
    onOpenPayments: () -> Unit = {},
    onOpenPayoutAccount: () -> Unit = {},
    bottomBar: @Composable () -> Unit = {}
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val showComingSoon: (String) -> Unit = { featureName ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar("$featureName đang được cập nhật.")
        }
    }

    val activeArea = state.profile?.areas?.firstOrNull { it.active }
        ?: state.profile?.areas?.firstOrNull()

    Scaffold(
        modifier = modifier,
        containerColor = NearbyColors.CanvasMint,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = bottomBar,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = NearbyColors.CanvasMint,
                    titleContentColor = NearbyColors.CharcoalSlate
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Quay lại",
                            tint = NearbyColors.CharcoalSlate
                        )
                    }
                },
                title = {
                    ActiveAreaTopPill(
                        area = activeArea,
                        onClick = onOpenManageAreas
                    )
                },
                actions = {
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Tải lại hồ sơ",
                            tint = NearbyColors.CharcoalSlate
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            if (!state.errorMessage.isNullOrBlank()) {
                NearbyBanner(
                    message = state.errorMessage,
                    tone = BannerTone.WARNING
                )
            }

            if (state.isLoading && state.profile == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = NearbyColors.LeafGreen)
                }
            }

            state.profile?.let { profile ->
                ProfileHeroCard(
                    profile = profile,
                    activeArea = activeArea,
                    onEditClick = onOpenEditProfile,
                    onAvatarClick = onOpenEditProfile
                )

                PersonalInfoSection(
                    profile = profile,
                    payout = state.payout,
                    onOpenPersonalInfo = onOpenEditProfile,
                    onOpenPayoutAccount = onOpenPayoutAccount
                )

                TrustScoreCard(
                    profile = profile,
                    onInfoClick = {
                        scope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(
                                "Điểm uy tín tăng dần qua các giao dịch thành công và đánh giá tích cực."
                            )
                        }
                    }
                )

                ImprovementSection(
                    feedback = state.negativeFeedback,
                    loadFailed = state.negativeFeedbackFailed
                )

                OperatingZonesSection(
                    areas = profile.areas,
                    onAreaClick = { onOpenManageAreas() },
                    onManageAreasClick = onOpenManageAreas
                )

                MyListingsSection(
                    summary = state.myListings,
                    loadFailed = state.myListingsFailed,
                    onViewAllClick = onOpenMyListings
                )

                AccountSection(
                    isLoggingOut = state.isLoggingOut,
                    onSettingsClick = onOpenSettings,
                    onTransactionHistoryClick = onOpenTransactions,
                    onSavedItemsClick = onOpenFavorites,
                    onReviewsAboutMeClick = { onOpenPublicProfile(profile.id) },
                    onReportsClick = onOpenReports,
                    onDisputesClick = onOpenDisputes,
                    onSanctionsClick = onOpenSanctions,
                    onPaymentsClick = onOpenPayments,
                    onLogoutClick = onLogoutClick
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (state.showLogoutDialog) {
        AlertDialog(
            onDismissRequest = onDismissLogout,
            containerColor = NearbyColors.PureWhite,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = "Đăng xuất khỏi Nearby?",
                    style = MaterialTheme.typography.titleLarge,
                    color = NearbyColors.CharcoalSlate
                )
            },
            text = {
                Text(
                    text = "Bạn sẽ cần đăng nhập lại để tiếp tục sử dụng tài khoản trên thiết bị này.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NearbyColors.MutedSlate
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirmLogout) {
                    Text(
                        text = "Đăng xuất",
                        style = MaterialTheme.typography.labelLarge,
                        color = NearbyColors.BrickRed
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissLogout) {
                    Text(
                        text = "Huỷ",
                        style = MaterialTheme.typography.labelLarge,
                        color = NearbyColors.DeepPine
                    )
                }
            }
        )
    }
}

@Preview(showBackground = true, heightDp = 1200)
@Composable
private fun ProfileScreenPreview() {
    NearbyTheme {
        ProfileScreen(
            state = ProfileUiState(
                profile = UserProfile(
                    id = "1",
                    phone = "+84912345678",
                    email = "an.nguyen@example.com",
                    displayName = "An Nguyễn",
                    avatarUrl = null,
                    role = "USER",
                    status = "ACTIVE",
                    areas = listOf(
                        UserArea(
                            id = "a1",
                            label = "Nhà",
                            localityName = "Linh Trung, Thủ Đức",
                            status = "VERIFIED",
                            active = true,
                            expiresAt = "2026-12-29T03:00:00Z"
                        ),
                        UserArea(
                            id = "a2",
                            label = "Công ty",
                            localityName = "Khu Công Nghệ Cao",
                            status = "EXPIRING",
                            active = false,
                            expiresAt = "2026-12-13T03:00:00Z"
                        )
                    ),
                    phoneVerified = true,
                    emailVerified = true,
                    createdAt = "2026-10-18T03:00:00Z",
                    displayNameChangeAllowedAt = null
                )
            ),
            onBack = {},
            onRefresh = {},
            onLogoutClick = {},
            onDismissLogout = {},
            onConfirmLogout = {}
        )
    }
}
