package vn.edu.uit.nearby.data.repository

import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.domain.model.AreaRangeLevel
import vn.edu.uit.nearby.domain.model.AreaVerificationResult
import vn.edu.uit.nearby.domain.model.DeviceSignals
import vn.edu.uit.nearby.domain.model.GpsFixSnapshot
import vn.edu.uit.nearby.domain.model.VerifiedArea
import vn.edu.uit.nearby.domain.repository.AreaRepository

class FakeAreaRepository : AreaRepository {

    var areasResult: AppResult<List<VerifiedArea>> = AppResult.Success(listOf(defaultArea()))
    var verifyResult: AppResult<AreaVerificationResult> = AppResult.Success(
        AreaVerificationResult(defaultArea(), renewal = false)
    )
    var renewResult: AppResult<AreaVerificationResult> = AppResult.Success(
        AreaVerificationResult(defaultArea(), renewal = true)
    )
    var renameResult: AppResult<VerifiedArea> = AppResult.Success(defaultArea(label = "Công ty"))
    var setActiveResult: AppResult<VerifiedArea> = AppResult.Success(
        defaultArea(rangeLevel = AreaRangeLevel.FAR, active = true)
    )
    var deleteResult: AppResult<Unit> = AppResult.Success(Unit)

    val verifyIdempotencyKeys = mutableListOf<String>()
    val renewIdempotencyKeys = mutableListOf<String>()

    override suspend fun getMyAreas(): AppResult<List<VerifiedArea>> = areasResult

    override suspend fun verifyArea(
        idempotencyKey: String,
        fix: GpsFixSnapshot,
        deviceSignals: DeviceSignals?,
        appVersion: String?,
        label: String?,
        replaceAreaId: String?
    ): AppResult<AreaVerificationResult> {
        verifyIdempotencyKeys += idempotencyKey
        return verifyResult
    }

    override suspend fun renewArea(
        areaId: String,
        idempotencyKey: String,
        fix: GpsFixSnapshot,
        deviceSignals: DeviceSignals?,
        appVersion: String?
    ): AppResult<AreaVerificationResult> {
        renewIdempotencyKeys += idempotencyKey
        return renewResult
    }

    override suspend fun renameArea(areaId: String, label: String): AppResult<VerifiedArea> = renameResult

    override suspend fun setActiveArea(
        areaId: String,
        rangeLevel: AreaRangeLevel
    ): AppResult<VerifiedArea> = setActiveResult

    override suspend fun deleteArea(areaId: String): AppResult<Unit> = deleteResult

    companion object {
        fun defaultArea(
            id: String = "area-1",
            slot: Int = 1,
            label: String = "Nhà",
            status: String = "VERIFIED",
            rangeLevel: AreaRangeLevel = AreaRangeLevel.MEDIUM,
            active: Boolean = true
        ) = VerifiedArea(
            id = id,
            slot = slot,
            label = label,
            localityName = null,
            status = status,
            rangeLevel = rangeLevel,
            active = active,
            verifiedAt = "2026-12-01T00:00:00Z",
            expiresAt = "2026-12-31T00:00:00Z"
        )
    }
}

