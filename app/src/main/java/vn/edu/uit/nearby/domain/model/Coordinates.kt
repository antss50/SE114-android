package vn.edu.uit.nearby.domain.model

data class Coordinates(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float? = null
)

/** Where browsing starts when there is no verified area, chosen area or GPS fix (UIT, Thủ Đức). */
val DEFAULT_BROWSE_COORDINATES = Coordinates(latitude = 10.8700, longitude = 106.8000)

