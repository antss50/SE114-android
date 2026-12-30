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
import vn.edu.uit.nearby.domain.model.NegativeFeedback
import vn.edu.uit.nearby.domain.model.UserProfile
import vn.edu.uit.nearby.domain.repository.PaymentRepository
import vn.edu.uit.nearby.domain.usecase.account.GetMyNegativeFeedbackUseCase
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

data class ProfileUiState(
    val profile: UserProfile? = null,
    /** Null until the first successful load. */
    val myListings: MyListingsSummary? = null,
    val myListingsFailed: Boolean = false,
    /** Null until the first successful load; empty when nobody gave a negative tag. */
    val negativeFeedback: List<NegativeFeedback>? = null,
    val negativeFeedbackFailed: Boolean = false,
    val payout: PayoutInfo = PayoutInfo.Loading,
    val isLoading: Boolean = false,
    val isLoggingOut: Boolean = false,
    val showLogoutDialog: Boolean = false,
    val errorMessage: String? = null
)

sealed interface ProfileNavEvent {
    data object ToLogin : ProfileNavEvent
}

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val observeCachedProfileUseCase: ObserveCachedProfileUseCase,
    private val fetchProfileUseCase: FetchProfileUseCase,
    private val logoutUseCase: LogoutUseCase,
    private val getMyListingsUseCase: GetMyListingsUseCase,
    private val getMyNegativeFeedbackUseCase: GetMyNegativeFeedbackUseCase,
    private val payments: PaymentRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ProfileUiState(profile = observeCachedProfileUseCase().value)
    )
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    private val _navEvents = MutableSharedFlow<ProfileNavEvent>(extraBufferCapacity = 1)
    val navEvents: SharedFlow<ProfileNavEvent> = _navEvents.asSharedFlow()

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
        refreshNegativeFeedback()
        refreshPayoutAccount()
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

    private fun refreshNegativeFeedback() {
        viewModelScope.launch {
            when (val result = getMyNegativeFeedbackUseCase()) {
                is AppResult.Success -> _uiState.update {
                    it.copy(negativeFeedback = result.data, negativeFeedbackFailed = false)
                }
                is AppResult.Error -> _uiState.update { it.copy(negativeFeedbackFailed = true) }
            }
        }
    }

    private fun refreshPayoutAccount() {
        viewModelScope.launch {
            val result = payments.payoutAccount()
            _uiState.update { it.copy(payout = PayoutInfo.from(result, it.payout)) }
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
            _navEvents.emit(ProfileNavEvent.ToLogin)
        }
    }
}

