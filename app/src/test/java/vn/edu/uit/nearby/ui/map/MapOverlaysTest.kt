package vn.edu.uit.nearby.ui.map

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import vn.edu.uit.nearby.domain.model.Coordinates
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

class MapOverlaysTest {

    @Test
    fun `the area ring is closed and stays at the radius`() {
        val center = Coordinates(10.87, 106.80)

        val ring = circleAround(center, 300.0)

        assertEquals(ring.first(), ring.last())
        ring.forEach { assertEquals(300.0, distanceMeters(center, it), 2.0) }
    }

    private fun distanceMeters(a: Coordinates, b: Coordinates): Double {
        val dLat = Math.toRadians(b.latitude - a.latitude)
        val dLon = Math.toRadians(b.longitude - a.longitude)
        val h = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(a.latitude)) * cos(Math.toRadians(b.latitude)) * sin(dLon / 2).pow(2)
        return 2 * 6_371_000 * asin(sqrt(h))
    }
}
