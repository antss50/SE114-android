package vn.edu.uit.nearby.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import vn.edu.uit.nearby.domain.model.UserProfile
import vn.edu.uit.nearby.domain.usecase.auth.FetchProfileUseCase
import vn.edu.uit.nearby.domain.usecase.auth.ObserveCachedProfileUseCase
import javax.inject.Inject

data class HomeStubUiState(
    val profile: UserProfile? = null
)

@HiltViewModel
class HomeStubViewModel @Inject constructor(
    observeCachedProfileUseCase: ObserveCachedProfileUseCase,
    private val fetchProfileUseCase: FetchProfileUseCase
) : ViewModel() {

    val uiState: StateFlow<HomeStubUiState> = observeCachedProfileUseCase()
        .map { HomeStubUiState(profile = it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = HomeStubUiState(profile = observeCachedProfileUseCase().value)
        )

    init {
        if (observeCachedProfileUseCase().value == null) {
            viewModelScope.launch {
                fetchProfileUseCase()
            }
        }
    }
}

