package com.se114.app.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.se114.app.data.location.Coordinates
import com.se114.app.data.location.LocationRepository
import com.se114.app.data.remote.stomp.StompClientManager
import com.se114.app.data.remote.stomp.StompConnectionState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MapUiState(
    val currentLocation: Coordinates? = null,
    val selectedRendezvous: Coordinates? = null,
    val isLoadingLocation: Boolean = false,
    val stompState: StompConnectionState = StompConnectionState.DISCONNECTED,
    val statusMessage: String? = null
)

class MapViewModel(
    private val locationRepository: LocationRepository,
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
                val coords = locationRepository.getCurrentLocation()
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

    class Factory(
        private val locationRepository: LocationRepository,
        private val stompClientManager: StompClientManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MapViewModel(locationRepository, stompClientManager) as T
        }
    }
}

