package vn.edu.uit.nearby.ui.map

import androidx.compose.ui.graphics.toArgb
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeColor
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeWidth
import org.maplibre.android.style.layers.PropertyFactory.fillColor
import org.maplibre.android.style.layers.PropertyFactory.fillOpacity
import org.maplibre.android.style.layers.PropertyFactory.lineColor
import org.maplibre.android.style.layers.PropertyFactory.lineWidth
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point
import org.maplibre.geojson.Polygon
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.domain.model.Coordinates
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val METERS_PER_DEGREE = 111_320.0
private const val CIRCLE_STEPS = 64
private const val MY_LOCATION_BLUE = 0xFF1A73E8.toInt()

internal fun Coordinates.toPoint(): Point = Point.fromLngLat(longitude, latitude)

/** A closed ring of points [radiusMeters] away from [center]. */
internal fun circleAround(center: Coordinates, radiusMeters: Double): List<Coordinates> {
    val latitudeRadius = radiusMeters / METERS_PER_DEGREE
    val longitudeRadius = latitudeRadius / cos(Math.toRadians(center.latitude))
    val ring = List(CIRCLE_STEPS) { step ->
        val angle = 2 * PI * step / CIRCLE_STEPS
        Coordinates(center.latitude + latitudeRadius * sin(angle), center.longitude + longitudeRadius * cos(angle))
    }
    return ring + ring.first()
}

/** Replaces the data of [sourceId]; true when the source is new and still needs its layers. */
internal fun Style.putFeatures(sourceId: String, features: List<Feature>): Boolean {
    val data = FeatureCollection.fromFeatures(features)
    val source = getSourceAs<GeoJsonSource>(sourceId)
    if (source != null) {
        source.setGeoJson(data)
        return false
    }
    addSource(GeoJsonSource(sourceId, data))
    return true
}

internal fun Style.showArea(center: Coordinates, radiusMeters: Double) {
    val ring = circleAround(center, radiusMeters).map { it.toPoint() }
    if (putFeatures("area", listOf(Feature.fromGeometry(Polygon.fromLngLats(listOf(ring)))))) {
        addLayer(
            FillLayer("area-fill", "area")
                .withProperties(fillColor(NearbyColors.LeafGreen.toArgb()), fillOpacity(0.25f))
        )
        addLayer(
            LineLayer("area-line", "area")
                .withProperties(lineColor(NearbyColors.DeepPine.toArgb()), lineWidth(2f))
        )
    }
}

/** Larger than the user's dot, so both stay visible when the user stands on the place. */
internal fun Style.showPlace(place: Coordinates) = showDot("place", place, NearbyColors.BrickRed.toArgb(), radius = 13f)

internal fun Style.showMyLocation(location: Coordinates) = showDot("my-location", location, MY_LOCATION_BLUE, radius = 7f)

private fun Style.showDot(id: String, at: Coordinates, color: Int, radius: Float) {
    if (putFeatures(id, listOf(Feature.fromGeometry(at.toPoint())))) {
        addLayer(
            CircleLayer("$id-dot", id).withProperties(
                circleColor(color),
                circleRadius(radius),
                circleStrokeColor(NearbyColors.PureWhite.toArgb()),
                circleStrokeWidth(3f)
            )
        )
    }
}
