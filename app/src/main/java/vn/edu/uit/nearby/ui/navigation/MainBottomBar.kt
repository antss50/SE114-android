package vn.edu.uit.nearby.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.core.designsystem.NearbyTheme
import vn.edu.uit.nearby.core.storage.TokenStorage
import vn.edu.uit.nearby.domain.model.UnreadBadges
import vn.edu.uit.nearby.domain.repository.NotificationRepository
import javax.inject.Inject

enum class MainTab(val label: String, val icon: ImageVector) {
    EXPLORE("Khám phá", Icons.Outlined.Explore),
    CHAT("Trò chuyện", Icons.Outlined.ChatBubbleOutline),
    NOTIFICATIONS("Thông báo", Icons.Outlined.Notifications),
    PROFILE("Hồ sơ", Icons.Outlined.Person)
}

@HiltViewModel
class MainBottomBarViewModel @Inject constructor(
    private val notifications: NotificationRepository,
    private val tokenStorage: TokenStorage
) : ViewModel() {

    val badges: StateFlow<UnreadBadges> = notifications.badges
    val isGuest: Boolean get() = tokenStorage.currentAccessToken().isNullOrBlank()

    fun refresh() {
        if (!isGuest) viewModelScope.launch { notifications.refreshBadges() }
    }
}

/** Every tab but the first needs an account, so a guest is sent to sign in. */
@Composable
fun MainBottomBar(
    selected: MainTab,
    onSelect: (MainTab) -> Unit,
    onLogin: () -> Unit,
    viewModel: MainBottomBarViewModel = hiltViewModel()
) {
    val badges by viewModel.badges.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose {}
    }
    val isGuest = viewModel.isGuest
    MainBottomBarContent(
        selected = selected,
        isGuest = isGuest,
        badges = badges,
        onSelect = { tab -> if (isGuest && tab != MainTab.EXPLORE) onLogin() else onSelect(tab) }
    )
}

@Composable
private fun MainBottomBarContent(
    selected: MainTab,
    isGuest: Boolean,
    badges: UnreadBadges,
    onSelect: (MainTab) -> Unit
) {
    NavigationBar(containerColor = NearbyColors.PureWhite, tonalElevation = 2.dp) {
        MainTab.entries.forEach { tab ->
            val login = isGuest && tab == MainTab.PROFILE
            val unread = when (tab) {
                MainTab.CHAT -> badges.chat
                MainTab.NOTIFICATIONS -> badges.notifications
                else -> 0
            }
            NavigationBarItem(
                selected = tab == selected,
                onClick = { if (tab != selected) onSelect(tab) },
                icon = {
                    BadgedBox(badge = { if (unread > 0) UnreadBadge(unread) }) {
                        Icon(if (login) Icons.AutoMirrored.Outlined.Login else tab.icon, contentDescription = null)
                    }
                },
                label = { Text(if (login) "Đăng nhập" else tab.label) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = NearbyColors.DeepPine,
                    selectedTextColor = NearbyColors.DeepPine,
                    indicatorColor = NearbyColors.ActiveNavIndicator,
                    unselectedIconColor = NearbyColors.MutedSlate,
                    unselectedTextColor = NearbyColors.MutedSlate
                )
            )
        }
    }
}

@Composable
private fun UnreadBadge(count: Int) {
    Badge(
        containerColor = NearbyColors.BrickRed,
        modifier = Modifier.semantics { contentDescription = "$count chưa đọc" }
    ) { Text(if (count > 99) "99+" else count.toString()) }
}

@Preview
@Composable
private fun MainBottomBarPreview() {
    NearbyTheme {
        MainBottomBarContent(MainTab.CHAT, isGuest = false, badges = UnreadBadges(3, 120), onSelect = {})
    }
}
