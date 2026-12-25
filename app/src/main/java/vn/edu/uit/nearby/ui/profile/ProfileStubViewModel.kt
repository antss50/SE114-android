package vn.edu.uit.nearby.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.domain.model.UserProfile
import vn.edu.uit.nearby.domain.usecase.auth.FetchProfileUseCase
import vn.edu.uit.nearby.domain.usecase.auth.LogoutUseCase
import vn.edu.uit.nearby.domain.usecase.auth.ObserveCachedProfileUseCase
import vn.edu.uit.nearby.domain.usecase.listing.GetMyListingsUseCase
import vn.edu.uit.nearby.ui.auth.common.AuthErrorFormatter
import vn.edu.uit.nearby.ui.listing.manage.MyListingsTab
import javax.inject.Inject

/** How many listings the user has under each tab of the "Tin đăng của tôi" screen. */
data class MyListingsSummary(val countsByTab: Map<MyListingsTab, Int>) {
    val total: Int get() = countsByTab.values.sum()

    companion object {
        fun from(countsByStatus: Map<String, Int>) = MyListingsSummary(
            MyListingsTab.entries.associateWith { tab -> tab.statuses.sumOf { countsByStatus[it] ?: 0 } }
        )
    }
}

data class ProfileStubUiState(
    val profile: UserProfile? = null,
    /** Null until the first successful load. */
    val myListings: MyListingsSummary? = null,
    val myListingsFailed: Boolean = false,
    val isLoading: Boolean = false,
    val isLoggingOut: Boolean = false,
    val showLogoutDialog: Boolean = false,
    val errorMessage: String? = null
)

sealed interface ProfileStubNavEvent {
    data object ToLogin : ProfileStubNavEvent
}

@HiltViewModel
class ProfileStubViewModel @Inject constructor(
    private val observeCachedProfileUseCase: ObserveCachedProfileUseCase,
    private val fetchProfileUseCase: FetchProfileUseCase,
    private val logoutUseCase: LogoutUseCase,
    private val getMyListingsUseCase: GetMyListingsUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ProfileStubUiState(profile = observeCachedProfileUseCase().value)
    )
    val uiState: StateFlow<ProfileStubUiState> = _uiState.asStateFlow()

    private val _navEvents = MutableSharedFlow<ProfileStubNavEvent>(extraBufferCapacity = 1)
    val navEvents: SharedFlow<ProfileStubNavEvent> = _navEvents.asSharedFlow()

    init {
        viewModelScope.launch {
            observeCachedProfileUseCase().collect { cached ->
                _uiState.update { it.copy(profile = cached) }
            }
        }
        refreshProfile()
    }

    fun refreshProfile() {
        refreshMyListings()
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = fetchProfileUseCase()) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            profile = result.data,
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = AuthErrorFormatter.genericMessage(result.error)
                        )
                    }
                }
            }
        }
    }

    /** The counts cover every status whatever the page holds, so one item is enough. */
    private fun refreshMyListings() {
        viewModelScope.launch {
            when (val result = getMyListingsUseCase(limit = 1)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        myListings = MyListingsSummary.from(result.data.countsByStatus),
                        myListingsFailed = false
                    )
                }
                is AppResult.Error -> _uiState.update { it.copy(myListingsFailed = true) }
            }
        }
    }

    fun requestLogoutConfirmation() {
        _uiState.update { it.copy(showLogoutDialog = true) }
    }

    fun dismissLogoutConfirmation() {
        _uiState.update { it.copy(showLogoutDialog = false) }
    }

    fun confirmLogout() {
        if (_uiState.value.isLoggingOut) return
        viewModelScope.launch {
            _uiState.update { it.copy(showLogoutDialog = false, isLoggingOut = true) }
            logoutUseCase()
            _uiState.update { it.copy(isLoggingOut = false) }
            _navEvents.emit(ProfileStubNavEvent.ToLogin)
        }
    }
}

