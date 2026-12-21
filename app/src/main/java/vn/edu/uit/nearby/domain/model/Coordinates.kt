package vn.edu.uit.nearby.domain.model

data class Coordinates(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float? = null
)

