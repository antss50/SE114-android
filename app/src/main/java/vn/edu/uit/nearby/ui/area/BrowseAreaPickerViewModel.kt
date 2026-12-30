package vn.edu.uit.nearby.ui.area

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import vn.edu.uit.nearby.domain.model.Coordinates
import vn.edu.uit.nearby.domain.model.DEFAULT_BROWSE_COORDINATES
import vn.edu.uit.nearby.domain.usecase.ChooseBrowseLocationUseCase
import vn.edu.uit.nearby.domain.usecase.ClearBrowseLocationUseCase
import vn.edu.uit.nearby.domain.usecase.GetCurrentLocationUseCase
import vn.edu.uit.nearby.domain.usecase.ObserveBrowseLocationUseCase
import javax.inject.Inject

data class BrowseAreaPickerUiState(
    /** Where the map should move to. Null until the saved choice is read. */
    val cameraTarget: Coordinates? = null,
    /** Grows with every move, so the map returns to [cameraTarget] even when it is the same place again. */
    val cameraMoves: Int = 0,
    /** The middle of the map, which is what gets saved. */
    val selected: Coordinates? = null,
    val hasSavedChoice: Boolean = false,
    val isLocating: Boolean = false,
    val isSaving: Boolean = false,
    val message: String? = null
)

/** Lets guests and users without a verified area pick where to browse. */
@HiltViewModel
class BrowseAreaPickerViewModel @Inject constructor(
    observeBrowseLocation: ObserveBrowseLocationUseCase,
    private val chooseBrowseLocation: ChooseBrowseLocationUseCase,
    private val clearBrowseLocation: ClearBrowseLocationUseCase,
    private val getCurrentLocation: GetCurrentLocationUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(BrowseAreaPickerUiState())
    val uiState: StateFlow<BrowseAreaPickerUiState> = _uiState.asStateFlow()

    private val _saved = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val saved: SharedFlow<Unit> = _saved.asSharedFlow()

    init {
        viewModelScope.launch {
            val saved = observeBrowseLocation().first()
            val start = saved ?: DEFAULT_BROWSE_COORDINATES
            _uiState.update { it.copy(cameraTarget = start, selected = start, hasSavedChoice = saved != null) }
        }
    }

    fun onMapCentreChanged(latitude: Double, longitude: Double) =
        _uiState.update { it.copy(selected = Coordinates(latitude, longitude)) }

    /** Call only after the location permission is granted. */
    fun moveToCurrentLocation() {
        if (_uiState.value.isLocating) return
        _uiState.update { it.copy(isLocating = true, message = null) }
        viewModelScope.launch {
            val current = try {
                getCurrentLocation()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            _uiState.update {
                if (current == null) {
                    it.copy(isLocating = false, message = "Không lấy được vị trí. Bạn vẫn có thể kéo bản đồ để chọn.")
                } else {
                    it.copy(
                        isLocating = false,
                        cameraTarget = current,
                        cameraMoves = it.cameraMoves + 1,
                        selected = current
                    )
                }
            }
        }
    }

    fun locationPermissionDenied() =
        _uiState.update { it.copy(message = "Chưa có quyền vị trí. Bạn vẫn có thể kéo bản đồ để chọn.") }

    fun confirm() {
        val selected = _uiState.value.selected ?: return
        save { chooseBrowseLocation(selected) }
    }

    /** Forgets the choice, so the feed goes back to the phone's location. */
    fun useDeviceLocation() = save { clearBrowseLocation() }

    fun consumeMessage() = _uiState.update { it.copy(message = null) }

    private fun save(action: suspend () -> Unit) {
        if (_uiState.value.isSaving) return
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            try {
                action()
                _saved.emit(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(isSaving = false, message = "Chưa lưu được khu vực. Hãy thử lại.") }
            }
        }
    }
}
