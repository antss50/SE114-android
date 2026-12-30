package vn.edu.uit.nearby.domain.usecase.area

import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.domain.model.AreaRangeLevel
import vn.edu.uit.nearby.domain.model.AreaVerificationResult
import vn.edu.uit.nearby.domain.model.DeviceSignals
import vn.edu.uit.nearby.domain.model.GpsFixSnapshot
import vn.edu.uit.nearby.domain.model.VerifiedArea
import vn.edu.uit.nearby.domain.repository.AreaRepository
import javax.inject.Inject

class GetMyAreasUseCase @Inject constructor(
    private val repository: AreaRepository
) {
    suspend operator fun invoke(): AppResult<List<VerifiedArea>> = repository.getMyAreas()
}

class VerifyAreaUseCase @Inject constructor(
    private val repository: AreaRepository
) {
    suspend operator fun invoke(
        idempotencyKey: String,
        fix: GpsFixSnapshot,
        deviceSignals: DeviceSignals?,
        appVersion: String?,
        label: String? = null,
        replaceAreaId: String? = null
    ): AppResult<AreaVerificationResult> = repository.verifyArea(
        idempotencyKey = idempotencyKey,
        fix = fix,
        deviceSignals = deviceSignals,
        appVersion = appVersion,
        label = label,
        replaceAreaId = replaceAreaId
    )
}

class RenewAreaUseCase @Inject constructor(
    private val repository: AreaRepository
) {
    suspend operator fun invoke(
        areaId: String,
        idempotencyKey: String,
        fix: GpsFixSnapshot,
        deviceSignals: DeviceSignals?,
        appVersion: String?
    ): AppResult<AreaVerificationResult> = repository.renewArea(
        areaId = areaId,
        idempotencyKey = idempotencyKey,
        fix = fix,
        deviceSignals = deviceSignals,
        appVersion = appVersion
    )
}

class RenameAreaUseCase @Inject constructor(
    private val repository: AreaRepository
) {
    suspend operator fun invoke(areaId: String, label: String): AppResult<VerifiedArea> =
        repository.renameArea(areaId, label)
}

class SetActiveAreaUseCase @Inject constructor(
    private val repository: AreaRepository
) {
    suspend operator fun invoke(areaId: String, rangeLevel: AreaRangeLevel): AppResult<VerifiedArea> =
        repository.setActiveArea(areaId, rangeLevel)
}

class DeleteAreaUseCase @Inject constructor(
    private val repository: AreaRepository
) {
    suspend operator fun invoke(areaId: String): AppResult<Unit> = repository.deleteArea(areaId)
}

