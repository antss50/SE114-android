package vn.edu.uit.nearby.ui.area

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import vn.edu.uit.nearby.BuildConfig
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.core.common.DomainError
import vn.edu.uit.nearby.core.common.IdempotencyKeyGenerator
import vn.edu.uit.nearby.core.common.VerificationGuidance
import vn.edu.uit.nearby.core.location.GpsVerificationProvider
import vn.edu.uit.nearby.domain.model.GpsFixSnapshot
import vn.edu.uit.nearby.domain.model.VerifiedArea
import vn.edu.uit.nearby.domain.usecase.account.GetLocationConsentUseCase
import vn.edu.uit.nearby.domain.usecase.account.GrantLocationConsentUseCase
import vn.edu.uit.nearby.domain.usecase.area.RenameAreaUseCase
import vn.edu.uit.nearby.domain.usecase.area.RenewAreaUseCase
import vn.edu.uit.nearby.domain.usecase.area.VerifyAreaUseCase
import vn.edu.uit.nearby.ui.auth.common.AuthErrorFormatter
import javax.inject.Inject

enum class VerifyAreaMode {
    NEW,
    RENEW,
    REPLACE
}

data class VerifyAreaUiState(
    val mode: VerifyAreaMode = VerifyAreaMode.NEW,
    val targetAreaId: String? = null,
    val targetAreaLabel: String? = null,
    val isCheckingConsent: Boolean = true,
    val hasLocationConsent: Boolean = false,
    val locationTermsVersion: String = "1.0",
    val isGrantingConsent: Boolean = false,
    val isCapturingFix: Boolean = false,
    val capturedFix: GpsFixSnapshot? = null,
    val labelInput: String = "",
    val isSubmitting: Boolean = false,
    val cooldownSeconds: Long = 0L,
    val guidanceMessages: List<VerificationGuidance> = emptyList(),
    val outOfRenewRadiusMeters: Long? = null,
    val areaLimitReached: Boolean = false,
    val errorMessage: String? = null,
    val verifiedArea: VerifiedArea? = null,
    val wasRenewed: Boolean = false,
    val isSavingLabel: Boolean = false,
    val labelSaved: Boolean = false
)

@HiltViewModel
class VerifyAreaViewModel @Inject constructor(
    private val getLocationConsentUseCase: GetLocationConsentUseCase,
    private val grantLocationConsentUseCase: GrantLocationConsentUseCase,
    private val verifyAreaUseCase: VerifyAreaUseCase,
    private val renewAreaUseCase: RenewAreaUseCase,
    private val renameAreaUseCase: RenameAreaUseCase,
    private val gpsProvider: GpsVerificationProvider,
    private val idempotencyKeyGenerator: IdempotencyKeyGenerator
) : ViewModel() {

    private val _uiState = MutableStateFlow(VerifyAreaUiState())
    val uiState: StateFlow<VerifyAreaUiState> = _uiState.asStateFlow()

    // Kept per captured GPS fix: reused when retrying after a network timeout (FA1 A2)
    // so the server replays the original result instead of creating a duplicate area;
    // reset once any HTTP response arrives or when a fresh fix is captured.
    private var currentIdempotencyKey: String? = null
    private var cooldownJob: Job? = null
    private var initialized: Boolean = false

    fun initialize(mode: VerifyAreaMode, targetAreaId: String?, targetAreaLabel: String?) {
        if (initialized) return
        initialized = true
        _uiState.update {
            it.copy(
                mode = mode,
                targetAreaId = targetAreaId,
                targetAreaLabel = targetAreaLabel
            )
        }
        checkConsent()
    }

    fun switchToMode(mode: VerifyAreaMode, targetAreaId: String? = null, targetAreaLabel: String? = null) {
        currentIdempotencyKey = null
        _uiState.update {
            it.copy(
                mode = mode,
                targetAreaId = targetAreaId,
                targetAreaLabel = targetAreaLabel,
                outOfRenewRadiusMeters = null,
                areaLimitReached = false,
                guidanceMessages = emptyList(),
                errorMessage = null
            )
        }
    }

    fun checkConsent() {
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingConsent = true, errorMessage = null) }
            when (val result = getLocationConsentUseCase()) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isCheckingConsent = false,
                            hasLocationConsent = result.data.granted,
                            locationTermsVersion = result.data.currentTermsVersion
                        )
                    }
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isCheckingConsent = false,
                            errorMessage = AuthErrorFormatter.genericMessage(result.error)
                        )
                    }
                }
            }
        }
    }

    fun grantLocationConsent() {
        if (_uiState.value.isGrantingConsent) return
        viewModelScope.launch {
            _uiState.update { it.copy(isGrantingConsent = true, errorMessage = null) }
            when (val result = grantLocationConsentUseCase(_uiState.value.locationTermsVersion)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isGrantingConsent = false,
                            hasLocationConsent = result.data.granted,
                            locationTermsVersion = result.data.currentTermsVersion
                        )
                    }
                }
                is AppResult.Error -> {
                    if (result.error is DomainError.OutdatedTermsVersion) {
                        checkConsent()
                    }
                    _uiState.update {
                        it.copy(
                            isGrantingConsent = false,
                            errorMessage = AuthErrorFormatter.genericMessage(result.error)
                        )
                    }
                }
            }
        }
    }

    fun captureFreshFix() {
        if (_uiState.value.isCapturingFix) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isCapturingFix = true,
                    errorMessage = null,
                    guidanceMessages = emptyList(),
                    outOfRenewRadiusMeters = null
                )
            }
            val fix = gpsProvider.captureFix()
            if (fix == null) {
                _uiState.update {
                    it.copy(
                        isCapturingFix = false,
                        errorMessage = "Không lấy được tín hiệu GPS. Hãy bật vị trí và ra chỗ thoáng rồi thử lại."
                    )
                }
            } else {
                currentIdempotencyKey = idempotencyKeyGenerator.generate()
                _uiState.update {
                    it.copy(
                        isCapturingFix = false,
                        capturedFix = fix,
                        errorMessage = null
                    )
                }
            }
        }
    }

    fun onLabelInputChange(value: String) {
        _uiState.update { it.copy(labelInput = value.take(30)) }
    }

    fun submitVerification() {
        val state = _uiState.value
        if (state.isSubmitting || state.cooldownSeconds > 0L) return
        val fix = state.capturedFix
        if (fix == null) {
            _uiState.update {
                it.copy(errorMessage = "Vui lòng lấy tín hiệu GPS hiện tại trước khi xác minh.")
            }
            return
        }

        val key = currentIdempotencyKey ?: idempotencyKeyGenerator.generate().also {
            currentIdempotencyKey = it
        }
        val signals = gpsProvider.collectDeviceSignals()

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSubmitting = true,
                    errorMessage = null,
                    guidanceMessages = emptyList(),
                    outOfRenewRadiusMeters = null,
                    areaLimitReached = false
                )
            }

            val result = when (state.mode) {
                VerifyAreaMode.RENEW -> renewAreaUseCase(
                    areaId = state.targetAreaId.orEmpty(),
                    idempotencyKey = key,
                    fix = fix,
                    deviceSignals = signals,
                    appVersion = BuildConfig.VERSION_NAME
                )
                VerifyAreaMode.REPLACE -> verifyAreaUseCase(
                    idempotencyKey = key,
                    fix = fix,
                    deviceSignals = signals,
                    appVersion = BuildConfig.VERSION_NAME,
                    label = state.labelInput.trim().ifEmpty { null },
                    replaceAreaId = state.targetAreaId
                )
                VerifyAreaMode.NEW -> verifyAreaUseCase(
                    idempotencyKey = key,
                    fix = fix,
                    deviceSignals = signals,
                    appVersion = BuildConfig.VERSION_NAME,
                    label = state.labelInput.trim().ifEmpty { null },
                    replaceAreaId = null
                )
            }

            when (result) {
                is AppResult.Success -> {
                    currentIdempotencyKey = null
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            verifiedArea = result.data.area,
                            wasRenewed = result.data.renewal,
                            labelInput = result.data.area.label
                        )
                    }
                }
                is AppResult.Error -> {
                    // Preserve idempotency key ONLY on transport/network failures;
                    // any HTTP error means the server already processed or rejected the request.
                    if (result.error !is DomainError.Network) {
                        currentIdempotencyKey = null
                    }
                    handleVerificationError(result.error)
                }
            }
        }
    }

    fun saveLabelAfterVerification() {
        val state = _uiState.value
        val area = state.verifiedArea ?: return
        val trimmed = state.labelInput.trim()
        if (trimmed.isEmpty() || state.isSavingLabel) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSavingLabel = true, errorMessage = null) }
            when (val result = renameAreaUseCase(area.id, trimmed)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSavingLabel = false,
                            verifiedArea = result.data,
                            labelSaved = true
                        )
                    }
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isSavingLabel = false,
                            errorMessage = AuthErrorFormatter.genericMessage(result.error)
                        )
                    }
                }
            }
        }
    }

    private fun handleVerificationError(error: DomainError) {
        when (error) {
            DomainError.LocationConsentRequired -> {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        hasLocationConsent = false,
                        errorMessage = "Bạn cần đồng ý điều khoản vị trí chính xác trước khi xác minh."
                    )
                }
            }
            is DomainError.AreaVerificationRejected -> {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        guidanceMessages = error.guidance,
                        errorMessage = if (error.guidance.isEmpty()) {
                            "Không thể xác minh vị trí hiện tại. Vui lòng thử lại ngoài trời."
                        } else {
                            null
                        }
                    )
                }
            }
            is DomainError.OutOfRenewRadius -> {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        outOfRenewRadiusMeters = error.distanceMeters ?: 1500L,
                        guidanceMessages = error.guidance
                    )
                }
            }
            is DomainError.AreaLimitReached -> {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        areaLimitReached = true,
                        errorMessage = "Bạn đã đạt tối đa 2 khu vực. Hãy quay lại chọn Xoá hoặc Thay thế một khu vực cũ."
                    )
                }
            }
            is DomainError.RateLimited -> {
                val msg = when (error.reason) {
                    "DAILY_ATTEMPTS" -> "Bạn đã thử tối đa 5 lần hôm nay. Vui lòng thử lại sau."
                    "AREA_CHANGES" -> "Bạn đã thay đổi khu vực tối đa 3 lần trong 30 ngày."
                    else -> AuthErrorFormatter.genericMessage(error)
                }
                _uiState.update {
                    it.copy(isSubmitting = false, errorMessage = msg)
                }
                error.retryAfterSeconds?.takeIf { it > 0L }?.let(::startCooldown)
            }
            else -> {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = AuthErrorFormatter.genericMessage(error)
                    )
                }
            }
        }
    }

    private fun startCooldown(seconds: Long) {
        cooldownJob?.cancel()
        cooldownJob = viewModelScope.launch {
            var remaining = seconds
            while (remaining > 0L) {
                _uiState.update { it.copy(cooldownSeconds = remaining) }
                delay(1_000L)
                remaining--
            }
            _uiState.update { it.copy(cooldownSeconds = 0L) }
        }
    }
}

