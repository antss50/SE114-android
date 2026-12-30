package vn.edu.uit.nearby.ui.notification

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.data.repository.FakeNotificationRepository
import vn.edu.uit.nearby.data.repository.notification
import vn.edu.uit.nearby.data.repository.preferences
import vn.edu.uit.nearby.domain.model.NotificationPage
import vn.edu.uit.nearby.domain.model.UnreadBadges

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationViewModelsTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeEach
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterEach
    fun tearDown() = Dispatchers.resetMain()

    private val repo = FakeNotificationRepository()

    @Test
    fun `lists, reads one, then all`() = runTest(dispatcher) {
        repo.pages = { AppResult.Success(NotificationPage(listOf(notification("a"), notification("b")), null)) }
        val viewModel = NotificationListViewModel(repo)
        viewModel.refresh()
        runCurrent()

        viewModel.markRead("a")
        runCurrent()
        assertEquals(listOf(true, false), viewModel.uiState.value.items.map { it.read })

        viewModel.markAllRead()
        runCurrent()
        assertFalse(viewModel.uiState.value.hasUnread)
        assertEquals(2, repo.badgeRefreshes)
        viewModel.viewModelScope.cancel()
    }

    @Test
    fun `a new notification reloads the list`() = runTest(dispatcher) {
        val viewModel = NotificationListViewModel(repo)
        viewModel.refresh()
        runCurrent()
        repo.pages = { AppResult.Success(NotificationPage(listOf(notification("new")), null)) }

        repo.setBadges(UnreadBadges(notifications = 1))
        runCurrent()

        assertEquals("new", viewModel.uiState.value.items.single().id)
        viewModel.viewModelScope.cancel()
    }

    @Test
    fun `a change is saved with the version it was read with`() = runTest(dispatcher) {
        val viewModel = NotificationSettingsViewModel(repo)
        runCurrent()

        viewModel.change { it.copy(chatPush = false) }
        assertTrue(viewModel.uiState.value.saving)
        runCurrent()

        assertEquals(1, repo.updates.single().version)
        assertEquals(2, viewModel.uiState.value.preferences?.version)
    }

    @Test
    fun `a refused change is undone`() = runTest(dispatcher) {
        repo.updateResult = { AppResult.Error(DomainError.Network) }
        val viewModel = NotificationSettingsViewModel(repo)
        runCurrent()
        viewModel.change { it.copy(chatPush = false) }
        runCurrent()
        assertEquals(preferences(), viewModel.uiState.value.preferences)
        assertFalse(viewModel.uiState.value.saving)
    }

    @Test
    fun `a change from another phone reloads`() = runTest(dispatcher) {
        val viewModel = NotificationSettingsViewModel(repo)
        runCurrent()
        repo.updateResult = { AppResult.Error(DomainError.ConcurrentModification(7)) }
        repo.preferencesResult = AppResult.Success(preferences(version = 7))

        viewModel.change { it.copy(chatPush = false) }
        runCurrent()

        assertEquals(7, viewModel.uiState.value.preferences?.version)
        assertEquals("Cài đặt vừa được đổi ở máy khác. Đã tải lại, hãy thử lại.", viewModel.uiState.value.error)
    }

    @Test
    fun `quiet hours need two different times`() = runTest(dispatcher) {
        val viewModel = NotificationSettingsViewModel(repo)
        runCurrent()
        viewModel.change { it.copy(quietHoursEnd = it.quietHoursStart) }
        assertTrue(repo.updates.isEmpty())
        assertEquals("Giờ bắt đầu và kết thúc phải khác nhau.", viewModel.uiState.value.error)
    }
}
