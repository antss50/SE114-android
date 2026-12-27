package vn.edu.uit.nearby.ui.listing.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import vn.edu.uit.nearby.core.designsystem.NearbyColors
import vn.edu.uit.nearby.domain.model.ListingDetail
import vn.edu.uit.nearby.domain.model.PublicSeller
import vn.edu.uit.nearby.ui.listing.components.formatListingPrice

@Composable
internal fun ListingDetailFooter(
    listing: ListingDetail,
    seller: PublicSeller?,
    onMakeOffer: () -> Unit,
    onMessageSeller: () -> Unit
) {
    val sellerShortName = seller?.displayName
        ?.trim()
        ?.split(" ")
        ?.lastOrNull()
        ?.takeIf { it.isNotBlank() }
        ?: "người bán"

    Surface(
        color = NearbyColors.PureWhite,
        shadowElevation = 8.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(color = NearbyColors.SubtleBorder)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = "TỔNG CỘNG",
                        style = MaterialTheme.typography.labelSmall,
                        color = NearbyColors.MutedSlate,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = formatListingPrice(listing.priceVnd, listing.free),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = NearbyColors.DeepPine
                    )
                }

                if (listing.status == "ACTIVE" || listing.actions?.ownListing == true) {
                    Surface(
                        onClick = onMakeOffer,
                        shape = CircleShape,
                        color = NearbyColors.LeafGreenPressed,
                        border = BorderStroke(1.dp, NearbyColors.SubtleBorder)
                    ) {
                        Text(
                            text = when {
                                listing.actions?.ownListing == true -> "Đề nghị"
                                listing.acceptOffers && !listing.free -> "Trả giá"
                                else -> "Mua"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = NearbyColors.PureWhite,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                        )
                    }
                }

                Button(
                    onClick = onMessageSeller,
                    modifier = Modifier.weight(1f),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NearbyColors.DeepPine,
                        contentColor = NearbyColors.PureWhite
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (listing.actions?.ownListing == true) "Tin nhắn" else "Nhắn tin với $sellerShortName",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
