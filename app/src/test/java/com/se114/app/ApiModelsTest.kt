package com.se114.app

import com.se114.app.data.remote.model.CreateRendezvousRequest
import com.se114.app.data.remote.model.RendezvousResponse
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class ApiModelsTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun serializeAndDeserializeRendezvousModels() {
        val request = CreateRendezvousRequest(
            title = "Cổng trường UIT",
            latitude = 10.8700,
            longitude = 106.8030
        )
        val encoded = json.encodeToString(request)
        val decodedRequest = json.decodeFromString<CreateRendezvousRequest>(encoded)
        assertEquals(request, decodedRequest)

        val responseJson = """
            {"id":"rdv-1","title":"Cổng trường UIT","latitude":10.87,"longitude":106.803,"extra":"ignored"}
        """.trimIndent()
        val response = json.decodeFromString<RendezvousResponse>(responseJson)
        assertEquals("rdv-1", response.id)
        assertEquals(10.87, response.latitude, 0.0001)
    }
}

