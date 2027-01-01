package vn.edu.uit.nearby.ui.listing.map

import androidx.compose.ui.graphics.toArgb
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression.get
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeColor
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeWidth
import org.maplibre.android.style.layers.PropertyFactory.textAllowOverlap
import org.maplibre.android.style.layers.PropertyFactory.textColor
import org.maplibre.android.style.layers.PropertyFactory.textField
import org.maplibre.android.style.layers.PropertyFactory.textFont
import org.maplibre.android.style.layers.PropertyFactory.textHaloColor
import org.maplibre.android.style.layers.PropertyFactory.textHaloWidth
import org.maplibre.android.style.layers.PropertyFactory.textOffset
import org.maplibre.android.style.layers.PropertyFactory.textSize
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.geojson.Feature
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.domain.model.MapListingCluster
import vn.edu.uit.nearby.domain.model.MapListingPoint
import vn.edu.uit.nearby.ui.listing.components.formatListingPrice
import vn.edu.uit.nearby.ui.map.putFeatures
import vn.edu.uit.nearby.ui.map.toPoint

private const val LISTINGS = "listings"
private const val CLUSTERS = "clusters"
private const val LABEL = "label"
private const val LISTING_ID = "listingId"
private const val CLUSTER_ZOOM_STEP = 2.0
private val FONT = arrayOf("Noto Sans Bold")

internal fun Style.showResults(points: List<MapListingPoint>, clusters: List<MapListingCluster>) {
    val listings = points.map { point ->
        Feature.fromGeometry(point.location.toPoint()).apply {
            addStringProperty(LISTING_ID, point.listingId)
            addStringProperty(LABEL, formatListingPrice(point.priceVnd, point.priceVnd == 0L))
        }
    }
    if (putFeatures(LISTINGS, listings)) {
        addLayer(dots(LISTINGS, radius = 9f))
        addLayer(
            SymbolLayer("$LISTINGS-label", LISTINGS).withProperties(
                textField(get(LABEL)),
                textFont(FONT),
                textSize(12f),
                textOffset(arrayOf(0f, 1.5f)),
                textColor(NearbyColors.CharcoalSlate.toArgb()),
                textHaloColor(NearbyColors.PureWhite.toArgb()),
                textHaloWidth(1.5f)
            )
        )
    }
    val groups = clusters.map { cluster ->
        Feature.fromGeometry(cluster.center.toPoint()).apply {
            addStringProperty(LABEL, cluster.listings.toString())
        }
    }
    if (putFeatures(CLUSTERS, groups)) {
        addLayer(dots(CLUSTERS, radius = 18f))
        addLayer(
            SymbolLayer("$CLUSTERS-label", CLUSTERS).withProperties(
                textField(get(LABEL)),
                textFont(FONT),
                textSize(13f),
                textColor(NearbyColors.PureWhite.toArgb()),
                textAllowOverlap(true)
            )
        )
    }
}

private fun dots(source: String, radius: Float) = CircleLayer("$source-dot", source).withProperties(
    circleColor(NearbyColors.DeepPine.toArgb()),
    circleRadius(radius),
    circleStrokeColor(NearbyColors.PureWhite.toArgb()),
    circleStrokeWidth(2f)
)

/** Opens the listing under a tap, or zooms into the group under it. */
internal fun MapLibreMap.openResultAt(at: LatLng, onOpenListing: (String) -> Unit): Boolean {
    val screen = projection.toScreenLocation(at)
    val listing = queryRenderedFeatures(screen, "$LISTINGS-dot", "$LISTINGS-label").firstOrNull()
    if (listing != null) {
        onOpenListing(listing.getStringProperty(LISTING_ID))
        return true
    }
    if (queryRenderedFeatures(screen, "$CLUSTERS-dot").isEmpty()) return false
    animateCamera(CameraUpdateFactory.newLatLngZoom(at, cameraPosition.zoom + CLUSTER_ZOOM_STEP))
    return true
}
