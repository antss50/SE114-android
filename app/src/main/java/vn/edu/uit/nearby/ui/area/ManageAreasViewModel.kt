package vn.edu.uit.nearby.ui.area

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.domain.model.AreaRangeLevel
import vn.edu.uit.nearby.domain.model.VerifiedArea
import vn.edu.uit.nearby.domain.usecase.area.DeleteAreaUseCase
import vn.edu.uit.nearby.domain.usecase.area.GetMyAreasUseCase
import vn.edu.uit.nearby.domain.usecase.area.RenameAreaUseCase
import vn.edu.uit.nearby.domain.usecase.area.SetActiveAreaUseCase
import vn.edu.uit.nearby.ui.auth.common.AuthErrorFormatter
import javax.inject.Inject

data class ManageAreasUiState(
    val areas: List<VerifiedArea> = emptyList(),
    val isLoading: Boolean = true,
    val isMutating: Boolean = false,
    val renamingArea: VerifiedArea? = null,
    val renameInput: String = "",
    val renameError: String? = null,
    val deletingArea: VerifiedArea? = null,
    val openTransactionListingIds: List<String> = emptyList(),
    val showReplaceChoiceDialog: Boolean = false,
    val bannerMessage: String? = null,
    val isBannerError: Boolean = false
)

@HiltViewModel
class ManageAreasViewModel @Inject constructor(
    private val getMyAreasUseCase: GetMyAreasUseCase,
    private val renameAreaUseCase: RenameAreaUseCase,
    private val setActiveAreaUseCase: SetActiveAreaUseCase,
    private val deleteAreaUseCase: DeleteAreaUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ManageAreasUiState())
    val uiState: StateFlow<ManageAreasUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, bannerMessage = null, openTransactionListingIds = emptyList()) }
            when (val result = getMyAreasUseCase()) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            areas = result.data,
                            isLoading = false
                        )
                    }
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            bannerMessage = AuthErrorFormatter.genericMessage(result.error),
                            isBannerError = true
                        )
                    }
                }
            }
        }
    }

    fun selectActiveAreaAndRange(area: VerifiedArea, rangeLevel: AreaRangeLevel) {
        if (_uiState.value.isMutating || !area.isSelectable) return
        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true, bannerMessage = null) }
            when (val result = setActiveAreaUseCase(area.id, rangeLevel)) {
                is AppResult.Success -> {
                    val updated = result.data
                    _uiState.update { state ->
                        state.copy(
                            isMutating = false,
                            areas = state.areas.map { item ->
                                if (item.id == updated.id) updated else item.copy(active = false)
                            },
                            bannerMessage = "Đã đặt \"${updated.label}\" (${updated.rangeLevel.labelVi}) làm khu vực hoạt động.",
                            isBannerError = false
                        )
                    }
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isMutating = false,
                            bannerMessage = AuthErrorFormatter.genericMessage(result.error),
                            isBannerError = true
                        )
                    }
                }
            }
        }
    }

    fun openRenameDialog(area: VerifiedArea) {
        _uiState.update {
            it.copy(
                renamingArea = area,
                renameInput = area.label,
                renameError = null
            )
        }
    }

    fun onRenameInputChange(value: String) {
        _uiState.update { it.copy(renameInput = value.take(30), renameError = null) }
    }

    fun dismissRenameDialog() {
        _uiState.update { it.copy(renamingArea = null, renameError = null) }
    }

    fun confirmRename() {
        val state = _uiState.value
        val target = state.renamingArea ?: return
        val trimmed = state.renameInput.trim()
        if (trimmed.isEmpty() || trimmed.length > 30) {
            _uiState.update { it.copy(renameError = "Tên khu vực phải từ 1 đến 30 ký tự.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true, renameError = null) }
            when (val result = renameAreaUseCase(target.id, trimmed)) {
                is AppResult.Success -> {
                    val updated = result.data
                    _uiState.update { current ->
                        current.copy(
                            isMutating = false,
                            renamingArea = null,
                            areas = current.areas.map { if (it.id == updated.id) updated else it },
                            bannerMessage = "Đã đổi tên khu vực thành \"${updated.label}\".",
                            isBannerError = false
                        )
                    }
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isMutating = false,
                            renameError = AuthErrorFormatter.genericMessage(result.error)
                        )
                    }
                }
            }
        }
    }

    fun requestDeleteArea(area: VerifiedArea) {
        _uiState.update {
            it.copy(deletingArea = area, openTransactionListingIds = emptyList())
        }
    }

    fun dismissDeleteDialog() {
        _uiState.update { it.copy(deletingArea = null) }
    }

    fun confirmDeleteArea() {
        val target = _uiState.value.deletingArea ?: return
        if (_uiState.value.isMutating) return
        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true, deletingArea = null, bannerMessage = null) }
            when (val result = deleteAreaUseCase(target.id)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isMutating = false,
                            bannerMessage = "Đã xoá khu vực \"${target.label}\".",
                            isBannerError = false
                        )
                    }
                    // Reload from server because removing the active area automatically promotes
                    // the remaining valid area to active on the backend (FA3).
                    refresh()
                }
                is AppResult.Error -> {
                    when (val error = result.error) {
                        is DomainError.AreaHasOpenTransactions -> _uiState.update {
                            it.copy(
                                isMutating = false,
                                openTransactionListingIds = error.listingIds,
                                bannerMessage = "Hoàn tất hoặc huỷ giao dịch đang mở trước khi xoá khu vực này.",
                                isBannerError = true
                            )
                        }
                        else -> _uiState.update {
                            it.copy(
                                isMutating = false,
                                bannerMessage = AuthErrorFormatter.genericMessage(error),
                                isBannerError = true
                            )
                        }
                    }
                }
            }
        }
    }

    fun openReplaceChoiceDialog() {
        _uiState.update { it.copy(showReplaceChoiceDialog = true) }
    }

    fun dismissReplaceChoiceDialog() {
        _uiState.update { it.copy(showReplaceChoiceDialog = false) }
    }
}

