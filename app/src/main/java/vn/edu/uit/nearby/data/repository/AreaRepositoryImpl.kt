package vn.edu.uit.nearby.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import vn.edu.uit.nearby.core.common.AppResult
import vn.edu.uit.nearby.data.mapper.ErrorMapper
import vn.edu.uit.nearby.data.remote.api.AreaApiService
import vn.edu.uit.nearby.data.remote.model.AreaDto
import vn.edu.uit.nearby.data.remote.model.DeviceSignalsDto
import vn.edu.uit.nearby.data.remote.model.RenameAreaRequest
import vn.edu.uit.nearby.data.remote.model.RenewAreaRequest
import vn.edu.uit.nearby.data.remote.model.SetActiveAreaRequest
import vn.edu.uit.nearby.data.remote.model.VerifyAreaRequest
import vn.edu.uit.nearby.di.IoDispatcher
import vn.edu.uit.nearby.domain.model.AreaRangeLevel
import vn.edu.uit.nearby.domain.model.AreaVerificationResult
import vn.edu.uit.nearby.domain.model.DeviceSignals
import vn.edu.uit.nearby.domain.model.GpsFixSnapshot
import vn.edu.uit.nearby.domain.model.VerifiedArea
import vn.edu.uit.nearby.domain.repository.AreaRepository
import vn.edu.uit.nearby.domain.repository.AuthRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AreaRepositoryImpl @Inject constructor(
    private val areaApiService: AreaApiService,
    private val authRepository: AuthRepository,
    private val errorMapper: ErrorMapper,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : AreaRepository {

    override suspend fun getMyAreas(): AppResult<List<VerifiedArea>> = safeCall {
        areaApiService.getMyAreas().map(AreaDto::toDomain)
    }

    override suspend fun verifyArea(
        idempotencyKey: String,
        fix: GpsFixSnapshot,
        deviceSignals: DeviceSignals?,
        appVersion: String?,
        label: String?,
        replaceAreaId: String?
    ): AppResult<AreaVerificationResult> = safeCall {
        val response = areaApiService.verifyArea(
            idempotencyKey = idempotencyKey,
            request = VerifyAreaRequest(
                latitude = fix.latitude,
                longitude = fix.longitude,
                accuracyMeters = fix.accuracyMeters,
                fixTime = fix.fixTimeIso,
                mockLocation = fix.mockLocation,
                deviceSignals = deviceSignals?.toDto(),
                appVersion = appVersion?.take(20),
                label = label?.trim()?.takeIf { it.isNotBlank() },
                replaceAreaId = replaceAreaId
            )
        )
        // Refresh cached profile so Home & Profile immediately reflect the new active area.
        runCatching { authRepository.fetchCurrentProfile() }
        AreaVerificationResult(
            area = response.area.toDomain(),
            renewal = response.renewal
        )
    }

    override suspend fun renewArea(
        areaId: String,
        idempotencyKey: String,
        fix: GpsFixSnapshot,
        deviceSignals: DeviceSignals?,
        appVersion: String?
    ): AppResult<AreaVerificationResult> = safeCall {
        val response = areaApiService.renewArea(
            areaId = areaId,
            idempotencyKey = idempotencyKey,
            request = RenewAreaRequest(
                latitude = fix.latitude,
                longitude = fix.longitude,
                accuracyMeters = fix.accuracyMeters,
                fixTime = fix.fixTimeIso,
                mockLocation = fix.mockLocation,
                deviceSignals = deviceSignals?.toDto(),
                appVersion = appVersion?.take(20)
            )
        )
        // Refresh cached profile so Home & Profile immediately reflect the new active area.
        runCatching { authRepository.fetchCurrentProfile() }
        AreaVerificationResult(
            area = response.area.toDomain(),
            renewal = response.renewal
        )
    }

    override suspend fun renameArea(areaId: String, label: String): AppResult<VerifiedArea> = safeCall {
        val updated = areaApiService.renameArea(
            areaId = areaId,
            request = RenameAreaRequest(label = label.trim())
        ).toDomain()
        runCatching { authRepository.fetchCurrentProfile() }
        updated
    }

    override suspend fun setActiveArea(
        areaId: String,
        rangeLevel: AreaRangeLevel
    ): AppResult<VerifiedArea> = safeCall {
        val updated = areaApiService.setActiveArea(
            SetActiveAreaRequest(areaId = areaId, rangeLevel = rangeLevel.apiValue)
        ).toDomain()
        runCatching { authRepository.fetchCurrentProfile() }
        updated
    }

    override suspend fun deleteArea(areaId: String): AppResult<Unit> = withContext(ioDispatcher) {
        try {
            val response = areaApiService.deleteArea(areaId)
            if (response.isSuccessful) {
                runCatching { authRepository.fetchCurrentProfile() }
                AppResult.Success(Unit)
            } else {
                AppResult.Error(
                    errorMapper.mapHttpError(
                        statusCode = response.code(),
                        rawBody = response.errorBody()?.string(),
                        retryAfterHeader = response.headers()["Retry-After"],
                        fallbackMessage = response.message()
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            AppResult.Error(errorMapper.map(t))
        }
    }

    private suspend inline fun <T> safeCall(crossinline block: suspend () -> T): AppResult<T> =
        withContext(ioDispatcher) {
            try {
                AppResult.Success(block())
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                AppResult.Error(errorMapper.map(t))
            }
        }
}

private fun AreaDto.toDomain() = VerifiedArea(
    id = id,
    slot = slot,
    label = label,
    localityName = localityName,
    status = status,
    rangeLevel = AreaRangeLevel.fromApi(rangeLevel),
    active = active,
    verifiedAt = verifiedAt,
    expiresAt = expiresAt
)

private fun DeviceSignals.toDto() = DeviceSignalsDto(
    emulator = emulator,
    rooted = rooted,
    developerOptions = developerOptions,
    mockLocationApp = mockLocationApp
)

