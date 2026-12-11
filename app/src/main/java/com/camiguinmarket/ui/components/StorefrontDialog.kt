package com.camiguinmarket.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.camiguinmarket.data.Listing
import com.camiguinmarket.data.Store
import com.camiguinmarket.ui.theme.IslandDeep
import com.camiguinmarket.ui.theme.Slate500
import com.camiguinmarket.ui.theme.Slate900
import com.camiguinmarket.ui.theme.White

@Composable
fun StorefrontDialog(
    store: Store,
    listings: List<Listing>,
    nowMillis: Long,
    favorites: Set<String>,
    onClose: () -> Unit,
    onOpenListing: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
) {
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = White,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 660.dp),
        ) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF115E59), Color(0xFF047857), Color(0xFFC2410C)),
                            ),
                        ),
                ) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(14.dp),
                    ) {
                        Text(
                            text = store.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = White,
                        )
                        Text(
                            text = "★ ${store.rating} • 📍 ${store.municipality}, Camiguin",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFCCFBF1),
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.align(Alignment.TopEnd),
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = White)
                    }
                }

                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = store.bio,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Slate500,
                    )
                    Text(
                        text = store.specialty,
                        style = MaterialTheme.typography.labelLarge,
                        color = IslandDeep,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    Text(
                        text = "📱 ${store.contact}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate500,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                    Text(
                        text = "${listings.size} active listings",
                        style = MaterialTheme.typography.titleMedium,
                        color = Slate900,
                        modifier = Modifier.padding(top = 14.dp, bottom = 8.dp),
                    )
                    listings.chunked(2).forEach { rowListings ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            rowListings.forEach { listing ->
                                ListingCard(
                                    listing = listing,
                                    nowMillis = nowMillis,
                                    isFavorite = listing.id in favorites,
                                    onClick = { onOpenListing(listing.id) },
                                    onToggleFavorite = { onToggleFavorite(listing.id) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (rowListings.size == 1) {
                                Box(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                    if (listings.isEmpty()) {
                        Text(
                            text = "This store has no active listings right now.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Slate500,
                            modifier = Modifier.padding(bottom = 12.dp),
                        )
                    }
                    Text(
                        text = "${store.totalViews} total views • ${store.meetups} island meetups",
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate500,
                    )
                }
            }
        }
    }
}
