package vn.edu.uit.nearby.domain.repository

import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.domain.model.AreaRangeLevel
import vn.edu.uit.nearby.domain.model.AreaVerificationResult
import vn.edu.uit.nearby.domain.model.DeviceSignals
import vn.edu.uit.nearby.domain.model.GpsFixSnapshot
import vn.edu.uit.nearby.domain.model.VerifiedArea

interface AreaRepository {

    suspend fun getMyAreas(): AppResult<List<VerifiedArea>>

    suspend fun verifyArea(
        idempotencyKey: String,
        fix: GpsFixSnapshot,
        deviceSignals: DeviceSignals?,
        appVersion: String?,
        label: String? = null,
        replaceAreaId: String? = null
    ): AppResult<AreaVerificationResult>

    suspend fun renewArea(
        areaId: String,
        idempotencyKey: String,
        fix: GpsFixSnapshot,
        deviceSignals: DeviceSignals?,
        appVersion: String?
    ): AppResult<AreaVerificationResult>

    suspend fun renameArea(areaId: String, label: String): AppResult<VerifiedArea>

    suspend fun setActiveArea(areaId: String, rangeLevel: AreaRangeLevel): AppResult<VerifiedArea>

    suspend fun deleteArea(areaId: String): AppResult<Unit>
}

