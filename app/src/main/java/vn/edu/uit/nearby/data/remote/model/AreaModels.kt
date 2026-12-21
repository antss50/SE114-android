package vn.edu.uit.nearby.data.remote.model

import kotlinx.serialization.Serializable

@Serializable
data class AreaDto(
    val id: String,
    val slot: Int = 1,
    val label: String,
    val localityName: String? = null,
    val status: String,
    val rangeLevel: String = "MEDIUM",
    val active: Boolean = false,
    val verifiedAt: String? = null,
    val expiresAt: String? = null
)

@Serializable
data class DeviceSignalsDto(
    val emulator: Boolean? = null,
    val rooted: Boolean? = null,
    val developerOptions: Boolean? = null,
    val mockLocationApp: Boolean? = null
)

@Serializable
data class VerifyAreaRequest(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Double,
    val fixTime: String,
    val mockLocation: Boolean,
    val deviceSignals: DeviceSignalsDto? = null,
    val appVersion: String? = null,
    val label: String? = null,
    val replaceAreaId: String? = null
)

@Serializable
data class RenewAreaRequest(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Double,
    val fixTime: String,
    val mockLocation: Boolean,
    val deviceSignals: DeviceSignalsDto? = null,
    val appVersion: String? = null
)

@Serializable
data class AreaVerificationResponseDto(
    val area: AreaDto,
    val renewal: Boolean = false
)

@Serializable
data class RenameAreaRequest(
    val label: String
)

@Serializable
data class SetActiveAreaRequest(
    val areaId: String,
    val rangeLevel: String
)

