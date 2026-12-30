package vn.edu.uit.nearby.domain.model

enum class AreaRangeLevel(
    val apiValue: String,
    val radiusKm: Int,
    val labelVi: String
) {
    NEAR("NEAR", 2, "Gần (2 km)"),
    MEDIUM("MEDIUM", 4, "Vừa (4 km)"),
    FAR("FAR", 6, "Rộng (6 km)");

    companion object {
        fun fromApi(value: String?): AreaRangeLevel =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: MEDIUM
    }
}

data class VerifiedArea(
    val id: String,
    val slot: Int,
    val label: String,
    val localityName: String?,
    val status: String,
    val rangeLevel: AreaRangeLevel,
    val active: Boolean,
    val verifiedAt: String?,
    val expiresAt: String?
) {
    /** Only VERIFIED and EXPIRING areas unlock trading and can be set active (FR-AR-03/08). */
    val isSelectable: Boolean
        get() = status == "VERIFIED" || status == "EXPIRING"
}

data class GpsFixSnapshot(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Double,
    val fixTimeIso: String,
    val fixEpochMillis: Long,
    val mockLocation: Boolean
)

data class DeviceSignals(
    val emulator: Boolean? = null,
    val rooted: Boolean? = null,
    val developerOptions: Boolean? = null,
    val mockLocationApp: Boolean? = null
)

data class AreaVerificationResult(
    val area: VerifiedArea,
    val renewal: Boolean
)

