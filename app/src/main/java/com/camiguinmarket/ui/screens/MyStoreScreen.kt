package com.camiguinmarket.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.camiguinmarket.data.Listing
import com.camiguinmarket.data.formatPrice
import com.camiguinmarket.data.freshnessOf
import com.camiguinmarket.ui.MarketUiState
import com.camiguinmarket.ui.components.SectionHeader
import com.camiguinmarket.ui.components.StatTile
import com.camiguinmarket.ui.components.categoryEmoji
import com.camiguinmarket.ui.theme.IslandCoral
import com.camiguinmarket.ui.theme.IslandDeep
import com.camiguinmarket.ui.theme.IslandEmerald
import com.camiguinmarket.ui.theme.IslandTeal
import com.camiguinmarket.ui.theme.Rose600
import com.camiguinmarket.ui.theme.Slate200
import com.camiguinmarket.ui.theme.Slate500
import com.camiguinmarket.ui.theme.Slate700
import com.camiguinmarket.ui.theme.Slate900
import com.camiguinmarket.ui.theme.White

@Composable
fun MyStoreScreen(
    state: MarketUiState,
    onOpenPost: () -> Unit,
    onMarkSold: (String) -> Unit,
    onRenew: (String) -> Unit,
    onDelete: (String) -> Unit,
    onOpenListing: (String) -> Unit,
) {
    val store = state.myStore ?: return
    val listings = state.myListings

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.linearGradient(
                        listOf(Color(0xFF115E59), Color(0xFF059669), Color(0xFFC2410C)),
                    ),
                    shape = RoundedCornerShape(24.dp),
                )
                .padding(16.dp),
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = IslandCoral,
                        shape = CircleShape,
                        modifier = Modifier.size(52.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = store.name.take(1).uppercase(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = White,
                            )
                        }
                    }
                    Column(modifier = Modifier.padding(start = 12.dp)) {
                        Text(
                            text = store.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = White,
                        )
                        if (store.verified) {
                            Text(
                                text = "✓ Verified Seller",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFA7F3D0),
                            )
                        }
                    }
                }
                Text(
                    text = "📍 ${store.municipality}, Camiguin • 📱 ${store.contact}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFCCFBF1),
                    modifier = Modifier.padding(top = 10.dp),
                )
                Text(
                    text = store.bio,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFECFDF5),
                    modifier = Modifier.padding(top = 4.dp),
                )
                Button(
                    onClick = onOpenPost,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = White, contentColor = IslandDeep),
                    modifier = Modifier.padding(top = 12.dp),
                ) {
                    Text(text = "+ Post a Listing", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            StatTile(
                label = "Active Listings",
                value = listings.count { !it.sold }.toString(),
                caption = "Live on Camiguin Market",
                modifier = Modifier.weight(1f),
            )
            StatTile(
                label = "Total Store Views",
                value = store.totalViews.toString(),
                caption = "+24 today across island",
                modifier = Modifier.weight(1f),
            )
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            StatTile(
                label = "Buyer Inquiries",
                value = store.inquiries.toString(),
                caption = "GCash & meetup chats",
                modifier = Modifier.weight(1f),
            )
            StatTile(
                label = "Seller Rating",
                value = "★ ${store.rating}",
                caption = "Based on ${store.meetups} island meetups",
                modifier = Modifier.weight(1f),
            )
        }

        SectionHeader(
            title = "Manage My Listings",
            subtitle = "Update stock status, mark items as sold, renew freshness timers, or remove items",
            actionLabel = "+ Add Item",
            onAction = onOpenPost,
        )

        if (listings.isEmpty()) {
            Surface(
                color = White,
                shape = RoundedCornerShape(18.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Slate200),
            ) {
                Text(
                    text = "You have no listings yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Slate500,
                    modifier = Modifier.padding(16.dp),
                )
            }
        } else {
            listings.forEach { listing ->
                MyListingRow(
                    listing = listing,
                    nowMillis = state.nowMillis,
                    onOpen = { onOpenListing(listing.id) },
                    onMarkSold = { onMarkSold(listing.id) },
                    onRenew = { onRenew(listing.id) },
                    onDelete = { onDelete(listing.id) },
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
private fun MyListingRow(
    listing: Listing,
    nowMillis: Long,
    onOpen: () -> Unit,
    onMarkSold: () -> Unit,
    onRenew: () -> Unit,
    onDelete: () -> Unit,
) {
    val freshness = freshnessOf(listing, nowMillis)
    Surface(
        color = White,
        shape = RoundedCornerShape(18.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Slate200),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = categoryEmoji(listing.category), fontSize = 22.sp)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 10.dp),
                ) {
                    Text(
                        text = listing.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Slate900,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textDecoration = if (listing.sold) TextDecoration.LineThrough else null,
                    )
                    Text(
                        text = if (listing.sold) "SOLD" else "ACTIVE",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (listing.sold) Rose600 else IslandEmerald,
                    )
                }
            }
            Text(
                text = "${formatPrice(listing.price)} ${listing.unit} • ${listing.municipality}",
                style = MaterialTheme.typography.labelSmall,
                color = IslandTeal,
                modifier = Modifier.padding(top = 6.dp),
            )
            if (freshness.isPerishable) {
                val badgeColor = when {
                    freshness.isExpired -> Rose600
                    freshness.isUrgent -> IslandCoral
                    else -> IslandDeep
                }
                Text(
                    text = "⏰ ${freshness.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = badgeColor,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (freshness.isPerishable) {
                    TextButton(onClick = onRenew) {
                        Text(text = "🔄 +12h Fresh", style = MaterialTheme.typography.labelSmall)
                    }
                }
                TextButton(onClick = onMarkSold) {
                    Text(
                        text = if (listing.sold) "Relist Item" else "Mark Sold",
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate700,
                    )
                }
                TextButton(onClick = onDelete) {
                    Text(
                        text = "Delete",
                        style = MaterialTheme.typography.labelSmall,
                        color = Rose600,
                    )
                }
            }
        }
    }
}
