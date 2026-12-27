package vn.edu.uit.nearby.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditLocationAlt
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import vn.edu.uit.nearby.ui.listing.components.formatSellerTier
import vn.edu.uit.nearby.core.common.TimeFormatter
import vn.edu.uit.nearby.core.designsystem.BannerTone
import vn.edu.uit.nearby.core.designsystem.NearbyBanner
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.core.designsystem.NearbyTheme
import vn.edu.uit.nearby.domain.model.PhoneFormatter
import vn.edu.uit.nearby.domain.model.UserArea
import vn.edu.uit.nearby.domain.model.UserProfile
import vn.edu.uit.nearby.ui.listing.manage.MyListingsTab

private const val MAX_OPERATING_AREAS = 2

@Composable
fun ProfileStubRoute(
    onBack: () -> Unit,
    onLoggedOutToLogin: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenEditProfile: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenManageAreas: () -> Unit = {},
    onOpenMyListings: () -> Unit = {},
    onOpenFavorites: () -> Unit = {},
    onOpenRendezvousMap: () -> Unit = {},
    onOpenTransactions: () -> Unit = {},
    viewModel: ProfileStubViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.navEvents.collect { event ->
            when (event) {
                ProfileStubNavEvent.ToLogin -> onLoggedOutToLogin()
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

    ProfileStubScreen(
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
        onOpenRendezvousMap = onOpenRendezvousMap,
        onOpenTransactions = onOpenTransactions,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileStubScreen(
    state: ProfileStubUiState,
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
    onOpenRendezvousMap: () -> Unit = {},
    onOpenTransactions: () -> Unit = {}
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
                    onSafeSpotsClick = onOpenRendezvousMap,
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

@Composable
private fun ActiveAreaTopPill(
    area: UserArea?,
    onClick: () -> Unit
) {
    val isVerified = area?.status == "VERIFIED"
    val isExpiring = area?.status == "EXPIRING"
    val dotColor = when {
        isVerified -> NearbyColors.LeafGreen
        isExpiring -> NearbyColors.WarmAmber
        else -> NearbyColors.OutlineSlate
    }
    val areaTitle = area?.localityName?.takeIf { it.isNotBlank() }
        ?: area?.label?.takeIf { it.isNotBlank() }
        ?: "Chưa có khu vực"
    val statusSuffix = when (area?.status) {
        "VERIFIED" -> " • Đã xác minh"
        "EXPIRING" -> " • Sắp hết hạn"
        "EXPIRED" -> " • Hết hạn"
        else -> ""
    }

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = NearbyColors.SurfaceLow,
        border = BorderStroke(1.dp, NearbyColors.GhostGreenBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = "$areaTitle$statusSuffix",
                style = MaterialTheme.typography.labelMedium,
                color = NearbyColors.DeepPine,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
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

@Composable
private fun ProfileHeroCard(
    profile: UserProfile,
    activeArea: UserArea?,
    onEditClick: () -> Unit,
    onAvatarClick: () -> Unit
) {
    val statusInfo = accountStatusUi(profile.status)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = NearbyColors.PureWhite,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, NearbyColors.GhostGreenBorder)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Soft decorative circle matching the reference hero card
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 28.dp, y = (-28).dp)
                    .size(124.dp)
                    .clip(CircleShape)
                    .background(NearbyColors.SurfaceLow)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Avatar with camera badge
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clickable(onClick = onAvatarClick)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = NearbyColors.TonalGreenBg,
                            border = BorderStroke(2.dp, NearbyColors.PureWhite),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (!profile.avatarUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = profile.avatarUrl,
                                    contentDescription = "Ảnh đại diện của ${profile.displayName}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                )
                            } else {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Person,
                                        contentDescription = null,
                                        tint = NearbyColors.DeepPine,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = NearbyColors.LeafGreen,
                            border = BorderStroke(2.dp, NearbyColors.PureWhite),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(26.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.PhotoCamera,
                                    contentDescription = "Đổi ảnh đại diện",
                                    tint = NearbyColors.PureWhite,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = profile.displayName,
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = NearbyColors.CharcoalSlate,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (profile.phoneVerified) {
                                        Icon(
                                            imageVector = Icons.Outlined.Verified,
                                            contentDescription = "Đã xác minh",
                                            tint = NearbyColors.OlivePrimaryText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                if (!profile.phone.isNullOrBlank()) {
                                    Text(
                                        text = PhoneFormatter.formatForDisplay(profile.phone),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NearbyColors.MutedSlate
                                    )
                                }

                                if (!profile.email.isNullOrBlank()) {
                                    Text(
                                        text = profile.email,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NearbyColors.MutedSlate,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Surface(
                                onClick = onEditClick,
                                shape = CircleShape,
                                color = NearbyColors.SurfaceContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = null,
                                        tint = NearbyColors.CharcoalSlate,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Sửa",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = NearbyColors.CharcoalSlate
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(statusInfo.dotColor)
                            )
                            Text(
                                text = statusInfo.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = statusInfo.textColor
                            )
                        }
                    }
                }

                HorizontalDivider(color = NearbyColors.SurfaceContainer)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = NearbyColors.OlivePrimaryText,
                            modifier = Modifier.size(16.dp)
                        )
                        val areaText = activeArea?.let {
                            it.localityName?.takeIf(String::isNotBlank) ?: it.label
                        } ?: "Chưa có khu vực hoạt động"
                        Text(
                            text = areaText,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Medium
                            ),
                            color = NearbyColors.CharcoalSlate,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )

                        activeArea?.let { area ->
                            val badge = areaExpiryBadge(area)
                            if (badge != null) {
                                Surface(
                                    shape = CircleShape,
                                    color = badge.bgColor
                                ) {
                                    Text(
                                        text = badge.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = badge.textColor,
                                        modifier = Modifier.padding(
                                            horizontal = 8.dp,
                                            vertical = 3.dp
                                        )
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarToday,
                            contentDescription = null,
                            tint = NearbyColors.MutedSlate,
                            modifier = Modifier.size(15.dp)
                        )
                        val memberText = buildString {
                            append("Tham gia từ ")
                            append(TimeFormatter.formatMonthYear(profile.createdAt))
                            if (profile.phoneVerified) {
                                append(" • Đã xác minh SĐT")
                            }
                        }
                        Text(
                            text = memberText,
                            style = MaterialTheme.typography.bodySmall,
                            color = NearbyColors.MutedSlate
                        )
                    }

                    if (!profile.displayNameChangeAllowedAt.isNullOrBlank()) {
                        Text(
                            text = "Có thể đổi tên hiển thị sau ${
                                TimeFormatter.formatDate(profile.displayNameChangeAllowedAt)
                            }",
                            style = MaterialTheme.typography.bodySmall,
                            color = NearbyColors.OutlineSlate
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrustScoreCard(
    profile: UserProfile,
    onInfoClick: () -> Unit
) {
    val reputation = profile.reputation
    val ranked = reputation != null && reputation.tier != "NEW"
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = NearbyColors.PureWhite,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, NearbyColors.GhostGreenBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "ĐIỂM UY TÍN KHU PHỐ",
                            style = MaterialTheme.typography.labelSmall,
                            color = NearbyColors.AmberTextDark
                        )
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "Thông tin điểm uy tín",
                            tint = NearbyColors.MutedSlate,
                            modifier = Modifier
                                .size(15.dp)
                                .clickable(onClick = onInfoClick)
                        )
                    }

                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = reputation?.let { "%.0f".format(it.score) } ?: "—",
                            style = MaterialTheme.typography.headlineLarge,
                            color = NearbyColors.OlivePrimaryText
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "/ 100",
                            style = MaterialTheme.typography.titleMedium,
                            color = NearbyColors.MutedSlate,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NearbyColors.WarmAmberBg,
                    border = BorderStroke(1.dp, NearbyColors.AmberBadgeBg)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.EmojiEvents,
                            contentDescription = null,
                            tint = NearbyColors.WarmAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = formatSellerTier(reputation?.tier ?: "NEW"),
                                style = MaterialTheme.typography.labelMedium,
                                color = NearbyColors.AmberTitleDark
                            )
                            Text(
                                text = if (ranked) "Đã xếp hạng" else "Cần 3 đánh giá để xếp hạng",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Normal
                                ),
                                color = NearbyColors.AmberTextDark
                            )
                        }
                    }
                }
            }

            // Tier progress bar
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(NearbyColors.SurfaceContainer)
                ) {
                    if (ranked) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((reputation!!.score / 100.0).toFloat().coerceIn(0f, 1f))
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(NearbyColors.LeafGreen)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Cần lưu ý",
                        style = MaterialTheme.typography.labelSmall,
                        color = NearbyColors.MutedSlate
                    )
                    Text(
                        text = "Uy tín",
                        style = MaterialTheme.typography.labelSmall,
                        color = NearbyColors.OlivePrimaryText
                    )
                    Text(
                        text = "Rất uy tín",
                        style = MaterialTheme.typography.labelSmall,
                        color = NearbyColors.MutedSlate
                    )
                }
            }

            // 2x2 metrics grid
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TrustMetricTile(
                        icon = Icons.Outlined.SwapHoriz,
                        iconTint = NearbyColors.OlivePrimaryText,
                        label = "Giao dịch",
                        value = reputation?.takeIf { it.completedCount > 0 }?.completedCount?.toString() ?: "—",
                        caption = if ((reputation?.completedCount ?: 0) > 0) "Đã hoàn tất" else "Chưa có giao dịch",
                        modifier = Modifier.weight(1f)
                    )
                    TrustMetricTile(
                        icon = Icons.Outlined.StarOutline,
                        iconTint = NearbyColors.WarmAmber,
                        label = "Đánh giá",
                        value = reputation?.takeIf { it.reviewCount > 0 }?.reviewCount?.toString() ?: "—",
                        caption = if ((reputation?.reviewCount ?: 0) > 0) "Đánh giá đã công bố" else "Chưa có đánh giá",
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TrustMetricTile(
                        icon = Icons.Outlined.PhoneAndroid,
                        iconTint = NearbyColors.DeepPine,
                        label = "Số điện thoại",
                        value = if (profile.phoneVerified) "Đã xác minh" else "Chưa xác minh",
                        caption = if (profile.phoneVerified) "Tài khoản chính chủ" else "Cần xác minh SĐT",
                        modifier = Modifier.weight(1f)
                    )
                    val emailValue = when {
                        profile.email.isNullOrBlank() -> "Chưa liên kết"
                        profile.emailVerified -> "Đã xác minh"
                        else -> "Chờ xác minh"
                    }
                    val emailCaption = when {
                        profile.email.isNullOrBlank() -> "Thêm để bảo vệ tài khoản"
                        profile.emailVerified -> "Hỗ trợ khôi phục nhanh"
                        else -> "Kiểm tra hộp thư đến"
                    }
                    TrustMetricTile(
                        icon = Icons.Outlined.Email,
                        iconTint = if (profile.emailVerified) {
                            NearbyColors.DeepPine
                        } else {
                            NearbyColors.WarmAmber
                        },
                        label = "Email",
                        value = emailValue,
                        caption = emailCaption,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // User-friendly note replacing technical algorithm box
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = NearbyColors.SurfaceLow
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = NearbyColors.OlivePrimaryText,
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .size(16.dp)
                    )
                    Text(
                        text = "Điểm uy tín được cập nhật tự động sau mỗi giao dịch hoàn tất và đánh giá từ hàng xóm quanh bạn.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NearbyColors.MutedSlate
                    )
                }
            }
        }
    }
}

@Composable
private fun TrustMetricTile(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    value: String,
    caption: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = NearbyColors.SurfaceLow
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = NearbyColors.MutedSlate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = NearbyColors.CharcoalSlate,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.bodySmall,
                color = NearbyColors.MutedSlate,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun OperatingZonesSection(
    areas: List<UserArea>,
    onAreaClick: (UserArea) -> Unit,
    onManageAreasClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Explore,
                    contentDescription = null,
                    tint = NearbyColors.OlivePrimaryText,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Khu vực hoạt động",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = NearbyColors.CharcoalSlate
                )
            }
            Text(
                text = "${areas.size}/$MAX_OPERATING_AREAS khu vực",
                style = MaterialTheme.typography.labelMedium,
                color = NearbyColors.MutedSlate
            )
        }

        if (areas.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = NearbyColors.PureWhite,
                shadowElevation = 1.dp,
                border = BorderStroke(1.dp, NearbyColors.GhostGreenBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = NearbyColors.SurfaceLow,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = NearbyColors.OlivePrimaryText,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Chưa có khu vực nào",
                            style = MaterialTheme.typography.labelLarge,
                            color = NearbyColors.CharcoalSlate
                        )
                        Text(
                            text = "Xác minh vị trí để mua bán và trao đổi với hàng xóm gần bạn.",
                            style = MaterialTheme.typography.bodySmall,
                            color = NearbyColors.MutedSlate
                        )
                    }
                }
            }
        } else {
            areas.forEachIndexed { index, area ->
                OperatingZoneCard(
                    area = area,
                    isFirst = index == 0,
                    onClick = { onAreaClick(area) }
                )
            }
        }

        Button(
            onClick = onManageAreasClick,
            shape = CircleShape,
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = 0.dp,
                pressedElevation = 0.dp
            ),
            colors = ButtonDefaults.buttonColors(
                containerColor = NearbyColors.TonalGreenBg,
                contentColor = NearbyColors.DeepPine
            ),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.EditLocationAlt,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (areas.isEmpty()) "Xác minh khu vực ngay" else "Quản lý khu vực hoạt động",
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun OperatingZoneCard(
    area: UserArea,
    isFirst: Boolean,
    onClick: () -> Unit
) {
    val title = area.localityName?.takeIf { it.isNotBlank() } ?: area.label
    val tagText = when {
        area.active -> "Chính"
        !area.localityName.isNullOrBlank() && area.label.isNotBlank() -> area.label
        else -> null
    }
    val statusSubtitle = when (area.status) {
        "VERIFIED" -> {
            val days = area.expiresAt?.let { TimeFormatter.daysUntil(it) }
            when {
                days != null && days > 0 -> "Đang hoạt động • Còn $days ngày"
                area.expiresAt != null -> "Đang hoạt động • Đến ${TimeFormatter.formatDate(area.expiresAt)}"
                else -> "Đang hoạt động"
            }
        }
        "EXPIRING" -> {
            val dateText = area.expiresAt?.let(TimeFormatter::formatDate)
            if (dateText != null) "Sắp hết hạn ($dateText) • Cần gia hạn" else "Sắp hết hạn • Cần gia hạn"
        }
        "EXPIRED" -> "Đã hết hạn • Cần xác minh lại"
        else -> "Đang cập nhật"
    }

    val (iconBg, iconTint, trailingIcon, trailingTint) = when (area.status) {
        "VERIFIED" -> AreaVisualStyle(
            iconBg = if (area.active) NearbyColors.TonalGreenBg else NearbyColors.SurfaceContainer,
            iconTint = if (area.active) NearbyColors.DeepPine else NearbyColors.MutedSlate,
            trailingIcon = Icons.Outlined.CheckCircle,
            trailingTint = NearbyColors.OlivePrimaryText
        )
        "EXPIRING" -> AreaVisualStyle(
            iconBg = NearbyColors.WarmAmberBg,
            iconTint = NearbyColors.AmberTextDark,
            trailingIcon = Icons.Outlined.WarningAmber,
            trailingTint = NearbyColors.WarmAmber
        )
        else -> AreaVisualStyle(
            iconBg = NearbyColors.ErrorContainer,
            iconTint = NearbyColors.OnErrorContainer,
            trailingIcon = Icons.Outlined.ErrorOutline,
            trailingTint = NearbyColors.BrickRed
        )
    }

    val leadingIcon = when {
        area.label.contains("nhà", ignoreCase = true) || isFirst -> Icons.Outlined.Home
        else -> Icons.Outlined.Apartment
    }

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = NearbyColors.PureWhite,
        shadowElevation = 1.dp,
        border = BorderStroke(1.dp, NearbyColors.GhostGreenBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = iconBg,
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        color = NearbyColors.CharcoalSlate,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!tagText.isNullOrBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = NearbyColors.SurfaceContainer
                        ) {
                            Text(
                                text = tagText,
                                style = MaterialTheme.typography.labelSmall,
                                color = NearbyColors.MutedSlate,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = statusSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = NearbyColors.MutedSlate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                tint = trailingTint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/** Headline and supporting line of the "Tin đăng của tôi" card. */
internal fun myListingsText(summary: MyListingsSummary?, loadFailed: Boolean): Pair<String, String> = when {
    summary == null && loadFailed -> "Chưa tải được tin đăng" to "Bấm tải lại ở góc trên để thử lại."
    summary == null -> "Đang tải tin đăng…" to "Tin bạn đang bán, đã bán và đã ẩn."
    summary.total == 0 ->
        "Chưa có tin đăng nào" to "Đăng bán hoặc chia sẻ đồ cũ với hàng xóm quanh khu vực của bạn."
    else -> {
        val count = { tab: MyListingsTab -> summary.countsByTab[tab] ?: 0 }
        val others = MyListingsTab.entries
            .filter { it != MyListingsTab.SELLING && count(it) > 0 }
            .joinToString(" • ") { "${count(it)} ${it.labelVi.lowercase()}" }
        "${count(MyListingsTab.SELLING)} tin đang bán" to others.ifEmpty { "Bấm \"Xem tất cả\" để quản lý tin." }
    }
}

@Composable
private fun MyListingsSection(
    summary: MyListingsSummary?,
    loadFailed: Boolean,
    onViewAllClick: () -> Unit
) {
    val (headline, supporting) = myListingsText(summary, loadFailed)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Storefront,
                    contentDescription = null,
                    tint = NearbyColors.OlivePrimaryText,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Tin đăng của tôi",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = NearbyColors.CharcoalSlate
                )
                if (summary != null) {
                    Surface(
                        shape = CircleShape,
                        color = NearbyColors.SurfaceContainer
                    ) {
                        Text(
                            text = summary.total.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = NearbyColors.MutedSlate,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onViewAllClick)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Xem tất cả",
                    style = MaterialTheme.typography.labelMedium,
                    color = NearbyColors.OlivePrimaryText
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = null,
                    tint = NearbyColors.OlivePrimaryText,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = NearbyColors.PureWhite,
            shadowElevation = 1.dp,
            border = BorderStroke(1.dp, NearbyColors.GhostGreenBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NearbyColors.SurfaceLow,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Storefront,
                            contentDescription = null,
                            tint = NearbyColors.OlivePrimaryText,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = headline,
                        style = MaterialTheme.typography.labelLarge,
                        color = NearbyColors.CharcoalSlate
                    )
                    Text(
                        text = supporting,
                        style = MaterialTheme.typography.bodySmall,
                        color = NearbyColors.MutedSlate
                    )
                }
            }
        }
    }
}

@Composable
private fun AccountSection(
    isLoggingOut: Boolean,
    onSettingsClick: () -> Unit,
    onTransactionHistoryClick: () -> Unit,
    onSavedItemsClick: () -> Unit,
    onSafeSpotsClick: () -> Unit,
    onLogoutClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "TÀI KHOẢN & TIỆN ÍCH",
            style = MaterialTheme.typography.labelMedium,
            color = NearbyColors.MutedSlate,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = NearbyColors.PureWhite,
            shadowElevation = 2.dp,
            border = BorderStroke(1.dp, NearbyColors.GhostGreenBorder)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                AccountMenuRow(
                    icon = Icons.Outlined.Settings,
                    iconBg = NearbyColors.SurfaceLow,
                    iconTint = NearbyColors.DeepPine,
                    title = "Cài đặt & Quyền riêng tư",
                    subtitle = "Mật khẩu, email, đồng ý vị trí, danh sách chặn",
                    onClick = onSettingsClick
                )
                HorizontalDivider(
                    color = NearbyColors.SurfaceContainer,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                AccountMenuRow(
                    icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                    iconBg = NearbyColors.SurfaceLow,
                    iconTint = NearbyColors.DeepPine,
                    title = "Lịch sử giao dịch & đánh giá",
                    subtitle = "Xem các giao dịch và nhận xét của bạn",
                    onClick = onTransactionHistoryClick
                )
                HorizontalDivider(
                    color = NearbyColors.SurfaceContainer,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                AccountMenuRow(
                    icon = Icons.Outlined.FavoriteBorder,
                    iconBg = NearbyColors.WarmAmberBg,
                    iconTint = NearbyColors.WarmAmber,
                    title = "Tin đã lưu",
                    subtitle = "Danh sách món đồ bạn đã đánh dấu",
                    onClick = onSavedItemsClick
                )
                HorizontalDivider(
                    color = NearbyColors.SurfaceContainer,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                AccountMenuRow(
                    icon = Icons.Outlined.VerifiedUser,
                    iconBg = NearbyColors.TonalGreenBg,
                    iconTint = NearbyColors.OlivePrimaryText,
                    title = "Điểm hẹn trao đổi an toàn",
                    subtitle = "Gợi ý địa điểm công cộng gần bạn",
                    onClick = onSafeSpotsClick
                )
                HorizontalDivider(
                    color = NearbyColors.SurfaceContainer,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                AccountMenuRow(
                    icon = Icons.AutoMirrored.Outlined.Logout,
                    iconBg = NearbyColors.ErrorContainer,
                    iconTint = NearbyColors.BrickRed,
                    title = if (isLoggingOut) "Đang đăng xuất…" else "Đăng xuất",
                    subtitle = "Thoát tài khoản trên thiết bị này",
                    titleColor = NearbyColors.BrickRed,
                    trailingIcon = Icons.AutoMirrored.Outlined.Logout,
                    trailingTint = NearbyColors.BrickRed,
                    enabled = !isLoggingOut,
                    onClick = onLogoutClick
                )
            }
        }
    }
}

@Composable
private fun AccountMenuRow(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    titleColor: Color = NearbyColors.CharcoalSlate,
    trailingIcon: ImageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
    trailingTint: Color = NearbyColors.OutlineSlate,
    enabled: Boolean = true
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = iconBg,
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = titleColor
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = NearbyColors.MutedSlate
            )
        }

        Icon(
            imageVector = trailingIcon,
            contentDescription = null,
            tint = trailingTint,
            modifier = Modifier.size(20.dp)
        )
    }
}

private data class StatusBadgeUi(
    val label: String,
    val dotColor: Color,
    val textColor: Color
)

private data class PillBadgeUi(
    val label: String,
    val bgColor: Color,
    val textColor: Color
)

private data class AreaVisualStyle(
    val iconBg: Color,
    val iconTint: Color,
    val trailingIcon: ImageVector,
    val trailingTint: Color
)

private fun accountStatusUi(status: String): StatusBadgeUi = when (status) {
    "ACTIVE" -> StatusBadgeUi(
        label = "ĐANG HOẠT ĐỘNG",
        dotColor = NearbyColors.LeafGreen,
        textColor = NearbyColors.OlivePrimaryText
    )
    "SUSPENDED" -> StatusBadgeUi(
        label = "TẠM KHOÁ",
        dotColor = NearbyColors.WarmAmber,
        textColor = NearbyColors.AmberTextDark
    )
    "PENDING_DELETION" -> StatusBadgeUi(
        label = "CHỜ XOÁ TÀI KHOẢN",
        dotColor = NearbyColors.WarmAmber,
        textColor = NearbyColors.AmberTextDark
    )
    "BANNED" -> StatusBadgeUi(
        label = "ĐÃ BỊ KHOÁ",
        dotColor = NearbyColors.BrickRed,
        textColor = NearbyColors.BrickRed
    )
    else -> StatusBadgeUi(
        label = status,
        dotColor = NearbyColors.OutlineSlate,
        textColor = NearbyColors.MutedSlate
    )
}

private fun areaExpiryBadge(area: UserArea): PillBadgeUi? = when (area.status) {
    "VERIFIED" -> {
        val days = area.expiresAt?.let { TimeFormatter.daysUntil(it) }
        if (days != null && days >= 0) {
            PillBadgeUi(
                label = "Còn $days ngày",
                bgColor = NearbyColors.TonalGreenBg,
                textColor = NearbyColors.DeepPine
            )
        } else {
            null
        }
    }
    "EXPIRING" -> PillBadgeUi(
        label = "Sắp hết hạn",
        bgColor = NearbyColors.WarmAmberBg,
        textColor = NearbyColors.AmberTextDark
    )
    "EXPIRED" -> PillBadgeUi(
        label = "Hết hạn",
        bgColor = NearbyColors.ErrorContainer,
        textColor = NearbyColors.OnErrorContainer
    )
    else -> null
}

@Preview(showBackground = true, heightDp = 1200)
@Composable
private fun ProfileStubScreenPreview() {
    NearbyTheme {
        ProfileStubScreen(
            state = ProfileStubUiState(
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
