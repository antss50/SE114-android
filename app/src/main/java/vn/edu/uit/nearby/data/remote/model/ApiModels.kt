package vn.edu.uit.nearby.data.remote.model

import kotlinx.serialization.Serializable

@Serializable
data class CreateRendezvousRequest(
    val title: String,
    val latitude: Double,
    val longitude: Double
)

@Serializable
data class RendezvousResponse(
    val id: String,
    val title: String,
    val latitude: Double,
    val longitude: Double
)

@Serializable
data class RegisterFcmTokenRequest(
    val token: String
)

