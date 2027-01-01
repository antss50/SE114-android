package vn.edu.uit.nearby.ui.map

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import vn.edu.uit.nearby.domain.model.Coordinates
import vn.edu.uit.nearby.domain.usecase.GetCurrentLocationUseCase
import javax.inject.Inject

private const val LOCATION_TIMEOUT_MS = 15_000L

private val LOCATION_PERMISSIONS = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION
)

data class MyLocationUiState(
    val location: Coordinates? = null,
    /** Goes up with every fix, so the camera also moves when the phone has not. */
    val fixes: Int = 0,
    val isLocating: Boolean = false,
    val message: String? = null
)

/** Where the user is, for the maps that show it. It stays on the phone. */
@HiltViewModel
class MyLocationViewModel @Inject constructor(
    private val getCurrentLocation: GetCurrentLocationUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(MyLocationUiState())
    val uiState: StateFlow<MyLocationUiState> = _uiState.asStateFlow()

    /** Call only after the location permission is granted. */
    fun locate() {
        if (_uiState.value.isLocating) return
        _uiState.update { it.copy(isLocating = true, message = null) }
        viewModelScope.launch {
            val current = try {
                withTimeoutOrNull(LOCATION_TIMEOUT_MS) { getCurrentLocation() }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            _uiState.update {
                if (current == null) {
                    it.copy(isLocating = false, message = "Không lấy được vị trí của bạn. Hãy bật GPS và thử lại.")
                } else {
                    it.copy(isLocating = false, location = current, fixes = it.fixes + 1)
                }
            }
        }
    }

    fun permissionDenied() =
        _uiState.update { it.copy(message = "Chưa có quyền vị trí nên chưa hiện được vị trí của bạn.") }
}

internal fun Context.hasLocationPermission(): Boolean = LOCATION_PERMISSIONS.any {
    ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
}

/** Asks for the location permission when it is missing, then reads the location. */
@Composable
internal fun rememberLocateAction(viewModel: MyLocationViewModel): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        if (granted.values.any { it }) viewModel.locate() else viewModel.permissionDenied()
    }
    return { if (context.hasLocationPermission()) viewModel.locate() else launcher.launch(LOCATION_PERMISSIONS) }
}
