package vn.edu.uit.nearby.ui.listing.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.domain.model.ListingDetail
import vn.edu.uit.nearby.ui.listing.components.ListingImage
import vn.edu.uit.nearby.ui.listing.components.ListingPill
import vn.edu.uit.nearby.ui.listing.components.ListingStatusPill
import vn.edu.uit.nearby.ui.listing.components.formatDistanceMeters

@Composable
internal fun ListingGallery(listing: ListingDetail) {
    val photos = listing.images
    val pagerState = rememberPagerState { photos.size }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.22f)
            .clip(RoundedCornerShape(20.dp))
    ) {
        if (photos.isEmpty()) {
            ListingImage(
                url = null,
                contentDescription = listing.title,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                key = { photos[it].id }
            ) { index ->
                val photo = photos[index]
                ListingImage(
                    url = photo.largeUrl.ifBlank { photo.thumbnailUrl },
                    contentDescription = "Ảnh ${index + 1} của ${listing.title}",
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        ListingStatusPill(
            status = listing.status,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(11.dp)
        )
        if (photos.isNotEmpty()) {
            ListingPill(
                label = "${pagerState.currentPage + 1} / ${photos.size}",
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(11.dp),
                background = Color(0xDB151D1A),
                contentColor = NearbyColors.PureWhite
            )
        }
        formatDistanceMeters(listing.distanceMeters)?.let { distance ->
            ListingPill(
                label = "Gần bạn · $distance",
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(11.dp),
                background = NearbyColors.PureWhite,
                contentColor = NearbyColors.DeepPine
            )
        }
    }
}
