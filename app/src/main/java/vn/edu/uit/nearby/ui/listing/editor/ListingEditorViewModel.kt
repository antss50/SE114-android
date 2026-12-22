package vn.edu.uit.nearby.ui.listing.editor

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
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.core.common.IdempotencyKeyGenerator
import vn.edu.uit.nearby.core.network.PresignedUploader
import vn.edu.uit.nearby.domain.model.Coordinates
import vn.edu.uit.nearby.domain.model.CreateListingInput
import vn.edu.uit.nearby.domain.model.ListingCategory
import vn.edu.uit.nearby.domain.model.ListingCondition
import vn.edu.uit.nearby.domain.model.PostingEligibility
import vn.edu.uit.nearby.domain.model.UpdateListingInput
import vn.edu.uit.nearby.domain.model.VerifiedArea
import vn.edu.uit.nearby.domain.repository.ListingRepository
import vn.edu.uit.nearby.domain.usecase.GetCurrentLocationUseCase
import vn.edu.uit.nearby.domain.usecase.area.GetMyAreasUseCase
import vn.edu.uit.nearby.domain.usecase.listing.CreateListingUseCase
import vn.edu.uit.nearby.domain.usecase.listing.GetCategoriesUseCase
import vn.edu.uit.nearby.domain.usecase.listing.GetPostingEligibilityUseCase
import vn.edu.uit.nearby.domain.usecase.listing.UpdateListingUseCase
import vn.edu.uit.nearby.domain.usecase.listing.UploadListingImageUseCase
import vn.edu.uit.nearby.ui.auth.common.AuthErrorFormatter
import java.util.UUID
import javax.inject.Inject

data class DraftImageItem(
    val localId: String = UUID.randomUUID().toString(),
    val imageId: String? = null,
    val thumbnailUrl: String? = null,
    val status: String = "UPLOADING", // UPLOADING, READY, REJECTED, FAILED
    val errorMessage: String? = null
)

data class ListingEditorUiState(
    val editingListingId: String? = null,
    val editingVersion: Int = 0,
    val isReserved: Boolean = false,
    val isLoadingInitial: Boolean = true,
    val eligibility: PostingEligibility? = null,
    val gateFailuresDialog: List<String> = emptyList(),
    val categories: List<ListingCategory> = emptyList(),
    val validAreas: List<VerifiedArea> = emptyList(),
    val selectedAreaId: String? = null,
    val images: List<DraftImageItem> = emptyList(),
    val title: String = "",
    val description: String = "",
    val selectedCategoryId: Int? = null,
    val condition: ListingCondition = ListingCondition.LIKE_NEW,
    val priceText: String = "",
    val isFree: Boolean = false,
    val acceptOffers: Boolean = true,
    val meetingSpot: String = "",
    val pin: Coordinates? = null,
    val isCapturingPin: Boolean = false,
    val fieldErrors: Map<String, String> = emptyMap(),
    val bannerMessage: String? = null,
    val isBannerError: Boolean = false,
    val isSubmitting: Boolean = false
) {
    val isEditMode: Boolean get() = editingListingId != null
    val readyImageIds: List<String> get() = images.mapNotNull { if (it.status == "READY") it.imageId else null }
    val hasUploadingImages: Boolean get() = images.any { it.status == "UPLOADING" }
}

sealed interface ListingEditorNavEvent {
    data class OpenListingDetail(val listingId: String) : ListingEditorNavEvent
}

@HiltViewModel
class ListingEditorViewModel @Inject constructor(
    private val getPostingEligibilityUseCase: GetPostingEligibilityUseCase,
    private val getCategoriesUseCase: GetCategoriesUseCase,
    private val getMyAreasUseCase: GetMyAreasUseCase,
    private val uploadListingImageUseCase: UploadListingImageUseCase,
    private val createListingUseCase: CreateListingUseCase,
    private val updateListingUseCase: UpdateListingUseCase,
    private val listingRepository: ListingRepository,
    private val getCurrentLocationUseCase: GetCurrentLocationUseCase,
    private val idempotencyKeyGenerator: IdempotencyKeyGenerator
) : ViewModel() {

    private val _uiState = MutableStateFlow(ListingEditorUiState())
    val uiState: StateFlow<ListingEditorUiState> = _uiState.asStateFlow()

    private val _navEvents = MutableSharedFlow<ListingEditorNavEvent>(extraBufferCapacity = 1)
    val navEvents: SharedFlow<ListingEditorNavEvent> = _navEvents.asSharedFlow()

    // Reused across network retries of the same create submission (FL1 A4) to prevent duplicate posts.
    private var submitIdempotencyKey: String? = null
    private var initializedKey: String? = null

    fun initialize(listingId: String?) {
        val key = listingId ?: "__NEW__"
        if (initializedKey == key) return
        initializedKey = key

        viewModelScope.launch {
            _uiState.update { it.copy(editingListingId = listingId, isLoadingInitial = true, bannerMessage = null) }

            val categories = (getCategoriesUseCase() as? AppResult.Success)?.data.orEmpty()
            val areas = (getMyAreasUseCase() as? AppResult.Success)?.data
                ?.filter { it.isSelectable }
                .orEmpty()

            if (listingId == null) {
                val eligibility = (getPostingEligibilityUseCase() as? AppResult.Success)?.data
                val defaultArea = areas.firstOrNull { it.active } ?: areas.firstOrNull()
                _uiState.update {
                    it.copy(
                        isLoadingInitial = false,
                        eligibility = eligibility,
                        gateFailuresDialog = eligibility?.gateFailures.orEmpty(),
                        categories = categories,
                        selectedCategoryId = categories.firstOrNull()?.id,
                        validAreas = areas,
                        selectedAreaId = defaultArea?.id
                    )
                }
                captureCurrentGpsPin()
            } else {
                when (val detailResult = listingRepository.getListingDetail(listingId)) {
                    is AppResult.Success -> {
                        val d = detailResult.data
                        _uiState.update {
                            it.copy(
                                isLoadingInitial = false,
                                editingListingId = d.id,
                                editingVersion = d.version,
                                isReserved = d.status == "RESERVED",
                                categories = categories,
                                validAreas = areas,
                                selectedAreaId = areas.firstOrNull { a -> a.active }?.id ?: areas.firstOrNull()?.id,
                                images = d.images.map { photo ->
                                    DraftImageItem(
                                        imageId = photo.id,
                                        thumbnailUrl = photo.thumbnailUrl.ifBlank { photo.largeUrl },
                                        status = "READY"
                                    )
                                },
                                title = d.title,
                                description = d.description.orEmpty(),
                                selectedCategoryId = d.categoryId,
                                condition = ListingCondition.fromApi(d.condition),
                                priceText = if (d.free) "0" else d.priceVnd.toString(),
                                isFree = d.free,
                                acceptOffers = d.acceptOffers,
                                meetingSpot = d.meetingSpot.orEmpty(),
                                pin = d.pin ?: d.publicPoint
                            )
                        }
                    }
                    is AppResult.Error -> {
                        _uiState.update {
                            it.copy(
                                isLoadingInitial = false,
                                categories = categories,
                                validAreas = areas,
                                bannerMessage = AuthErrorFormatter.genericMessage(detailResult.error),
                                isBannerError = true
                            )
                        }
                    }
                }
            }
        }
    }

    fun dismissGateFailuresDialog() {
        _uiState.update { it.copy(gateFailuresDialog = emptyList()) }
    }

    fun onTitleChange(value: String) {
        submitIdempotencyKey = null
        _uiState.update {
            it.copy(title = value.take(100), fieldErrors = it.fieldErrors - "title")
        }
    }

    fun onDescriptionChange(value: String) {
        submitIdempotencyKey = null
        _uiState.update {
            it.copy(description = value.take(2000), fieldErrors = it.fieldErrors - "description")
        }
    }

    fun onCategorySelect(categoryId: Int) {
        submitIdempotencyKey = null
        _uiState.update { it.copy(selectedCategoryId = categoryId, fieldErrors = it.fieldErrors - "categoryId") }
    }

    fun onConditionSelect(condition: ListingCondition) {
        submitIdempotencyKey = null
        _uiState.update { it.copy(condition = condition) }
    }

    fun onPriceChange(value: String) {
        if (_uiState.value.isReserved) return
        submitIdempotencyKey = null
        val digits = value.filter(Char::isDigit).take(10)
        _uiState.update {
            it.copy(
                priceText = digits,
                isFree = digits == "0",
                fieldErrors = it.fieldErrors - "priceVnd"
            )
        }
    }

    fun onToggleFree(free: Boolean) {
        if (_uiState.value.isReserved) return
        submitIdempotencyKey = null
        _uiState.update {
            it.copy(
                isFree = free,
                priceText = if (free) "0" else if (it.priceText == "0") "" else it.priceText,
                acceptOffers = if (free) false else it.acceptOffers
            )
        }
    }

    fun onToggleAcceptOffers(accept: Boolean) {
        submitIdempotencyKey = null
        _uiState.update { it.copy(acceptOffers = accept) }
    }

    fun onMeetingSpotChange(value: String) {
        submitIdempotencyKey = null
        _uiState.update { it.copy(meetingSpot = value.take(100), fieldErrors = it.fieldErrors - "meetingSpot") }
    }

    fun onSelectArea(areaId: String) {
        if (_uiState.value.isEditMode) return
        submitIdempotencyKey = null
        _uiState.update { it.copy(selectedAreaId = areaId) }
    }

    fun captureCurrentGpsPin() {
        if (_uiState.value.isCapturingPin) return
        viewModelScope.launch {
            _uiState.update { it.copy(isCapturingPin = true) }
            val coords = runCatching { getCurrentLocationUseCase() }.getOrNull()
            _uiState.update { state ->
                state.copy(
                    isCapturingPin = false,
                    pin = coords ?: state.pin,
                    bannerMessage = if (coords == null && state.pin == null) {
                        "Chưa lấy được GPS. Hãy bật vị trí hoặc cấp quyền để ghim tin trong khu vực."
                    } else {
                        state.bannerMessage
                    },
                    isBannerError = coords == null && state.pin == null
                )
            }
        }
    }

    fun onAddImage(mimeType: String?, bytes: ByteArray?) {
        val currentCount = _uiState.value.images.size
        if (currentCount >= MAX_IMAGES) {
            _uiState.update {
                it.copy(bannerMessage = "Mỗi tin đăng chỉ được tối đa $MAX_IMAGES ảnh.", isBannerError = true)
            }
            return
        }
        if (bytes == null || bytes.isEmpty()) return
        val normalized = PresignedUploader.normalizeContentType(mimeType)
        if (!PresignedUploader.isAllowedImage(normalized, bytes.size.toLong())) {
            _uiState.update {
                it.copy(bannerMessage = "Chỉ nhận JPEG, PNG, WebP tối đa 5 MB.", isBannerError = true)
            }
            return
        }

        val draft = DraftImageItem(status = "UPLOADING")
        _uiState.update { it.copy(images = it.images + draft, bannerMessage = null) }

        viewModelScope.launch {
            when (val result = uploadListingImageUseCase(normalized, bytes)) {
                is AppResult.Success -> {
                    val uploaded = result.data
                    _uiState.update { state ->
                        state.copy(
                            images = state.images.map { item ->
                                if (item.localId == draft.localId) {
                                    item.copy(
                                        imageId = uploaded.imageId,
                                        thumbnailUrl = uploaded.thumbnailUrl,
                                        status = uploaded.status,
                                        errorMessage = if (uploaded.status == "REJECTED") {
                                            "Ảnh bị từ chối (${uploaded.rejectReason ?: "không hợp lệ"})."
                                        } else {
                                            null
                                        }
                                    )
                                } else {
                                    item
                                }
                            }
                        )
                    }
                }
                is AppResult.Error -> {
                    _uiState.update { state ->
                        state.copy(
                            images = state.images.map { item ->
                                if (item.localId == draft.localId) {
                                    item.copy(
                                        status = "FAILED",
                                        errorMessage = AuthErrorFormatter.genericMessage(result.error)
                                    )
                                } else {
                                    item
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    fun removeImage(localId: String) {
        submitIdempotencyKey = null
        _uiState.update { it.copy(images = it.images.filterNot { img -> img.localId == localId }) }
    }

    fun moveImageToCover(localId: String) {
        submitIdempotencyKey = null
        _uiState.update { state ->
            val target = state.images.firstOrNull { it.localId == localId } ?: return@update state
            state.copy(images = listOf(target) + state.images.filterNot { it.localId == localId })
        }
    }

    fun submit() {
        val state = _uiState.value
        if (state.isSubmitting) return

        val errors = validateForm(state)
        if (errors.isNotEmpty()) {
            _uiState.update {
                it.copy(
                    fieldErrors = errors,
                    bannerMessage = errors.values.firstOrNull(),
                    isBannerError = true
                )
            }
            return
        }

        val priceVnd = if (state.isFree) 0L else state.priceText.toLongOrNull() ?: 0L
        val categoryId = state.selectedCategoryId ?: return
        val pin = state.pin ?: return
        val readyIds = state.readyImageIds

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, bannerMessage = null, fieldErrors = emptyMap()) }

            val result = if (state.isEditMode) {
                updateListingUseCase(
                    UpdateListingInput(
                        listingId = state.editingListingId.orEmpty(),
                        title = state.title.trim(),
                        description = state.description.trim().ifEmpty { null },
                        condition = state.condition,
                        priceVnd = priceVnd,
                        acceptOffers = state.acceptOffers,
                        meetingSpot = state.meetingSpot.trim().ifEmpty { null },
                        categoryId = categoryId,
                        latitude = pin.latitude,
                        longitude = pin.longitude,
                        imageIds = readyIds,
                        version = state.editingVersion
                    )
                )
            } else {
                val key = submitIdempotencyKey ?: idempotencyKeyGenerator.generate().also {
                    submitIdempotencyKey = it
                }
                createListingUseCase(
                    idempotencyKey = key,
                    input = CreateListingInput(
                        areaId = state.selectedAreaId.orEmpty(),
                        title = state.title.trim(),
                        description = state.description.trim().ifEmpty { null },
                        condition = state.condition,
                        priceVnd = priceVnd,
                        acceptOffers = state.acceptOffers,
                        meetingSpot = state.meetingSpot.trim().ifEmpty { null },
                        categoryId = categoryId,
                        latitude = pin.latitude,
                        longitude = pin.longitude,
                        imageIds = readyIds
                    )
                )
            }

            when (result) {
                is AppResult.Success -> {
                    submitIdempotencyKey = null
                    _uiState.update { it.copy(isSubmitting = false) }
                    _navEvents.emit(ListingEditorNavEvent.OpenListingDetail(result.data.id))
                }
                is AppResult.Error -> {
                    if (result.error !is DomainError.Network) {
                        submitIdempotencyKey = null
                    }
                    handleSubmitError(result.error)
                }
            }
        }
    }

    private fun validateForm(state: ListingEditorUiState): Map<String, String> {
        val errors = mutableMapOf<String, String>()
        if (state.hasUploadingImages) {
            errors["images"] = "Vui lòng chờ ảnh tải lên và xử lý hoàn tất."
        } else if (state.readyImageIds.isEmpty()) {
            errors["images"] = "Cần ít nhất 1 ảnh hợp lệ cho tin đăng."
        }
        val titleLen = state.title.trim().length
        if (titleLen !in 5..100) {
            errors["title"] = "Tiêu đề phải từ 5 đến 100 ký tự."
        }
        if (state.selectedCategoryId == null) {
            errors["categoryId"] = "Vui lòng chọn danh mục."
        }
        val price = if (state.isFree) 0L else state.priceText.toLongOrNull()
        if (price == null || price !in 0L..1_000_000_000L) {
            errors["priceVnd"] = "Giá phải từ 0 đến 1.000.000.000 đ."
        }
        if (!state.isEditMode && state.selectedAreaId.isNullOrBlank()) {
            errors["areaId"] = "Bạn cần có ít nhất 1 khu vực đã xác minh để đăng tin."
        }
        if (state.pin == null) {
            errors["pin"] = "Cần lấy vị trí GPS hợp lệ trong bán kính 1.500 m quanh khu vực."
        }
        return errors
    }

    private fun handleSubmitError(error: DomainError) {
        when (error) {
            is DomainError.TradingGateFailed -> _uiState.update {
                it.copy(isSubmitting = false, gateFailuresDialog = error.reasons)
            }
            is DomainError.Validation -> _uiState.update {
                it.copy(
                    isSubmitting = false,
                    fieldErrors = error.fieldErrors,
                    bannerMessage = error.fieldErrors.values.firstOrNull(),
                    isBannerError = true
                )
            }
            else -> _uiState.update {
                it.copy(
                    isSubmitting = false,
                    bannerMessage = AuthErrorFormatter.genericMessage(error),
                    isBannerError = true
                )
            }
        }
    }

    companion object {
        const val MAX_IMAGES = 10
    }
}

