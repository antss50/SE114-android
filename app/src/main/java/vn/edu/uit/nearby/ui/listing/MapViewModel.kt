package vn.edu.uit.nearby.ui.listing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import vn.edu.uit.nearby.core.realtime.StompClientManager
import vn.edu.uit.nearby.core.realtime.StompConnectionState
import vn.edu.uit.nearby.domain.model.Coordinates
import vn.edu.uit.nearby.domain.usecase.GetCurrentLocationUseCase
import javax.inject.Inject

data class MapUiState(
    val currentLocation: Coordinates? = null,
    val selectedRendezvous: Coordinates? = null,
    val isLoadingLocation: Boolean = false,
    val stompState: StompConnectionState = StompConnectionState.DISCONNECTED,
    val statusMessage: String? = null
)

@HiltViewModel
class MapViewModel @Inject constructor(
    private val getCurrentLocationUseCase: GetCurrentLocationUseCase,
    stompClientManager: StompClientManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(MapUiState())
    val uiState: StateFlow<MapUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            stompClientManager.connectionState.collect { state ->
                _uiState.update { it.copy(stompState = state) }
            }
        }
    }

    fun fetchCurrentLocation() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingLocation = true, statusMessage = null) }
            try {
                val coords = getCurrentLocationUseCase()
                _uiState.update {
                    it.copy(
                        currentLocation = coords,
                        isLoadingLocation = false,
                        statusMessage = if (coords == null) "Không lấy được vị trí GNSS/GPS" else null
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingLocation = false,
                        statusMessage = e.localizedMessage ?: "Lỗi định vị"
                    )
                }
            }
        }
    }

    fun selectRendezvousPoint(latitude: Double, longitude: Double) {
        _uiState.update {
            it.copy(
                selectedRendezvous = Coordinates(latitude = latitude, longitude = longitude),
                statusMessage = null
            )
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}

