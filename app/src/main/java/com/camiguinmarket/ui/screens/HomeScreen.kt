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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.camiguinmarket.data.Category
import com.camiguinmarket.data.Municipality
import com.camiguinmarket.ui.MarketUiState
import com.camiguinmarket.ui.components.ListingCard
import com.camiguinmarket.ui.components.SectionHeader
import com.camiguinmarket.ui.components.StoreCard
import com.camiguinmarket.ui.components.categoryEmoji
import com.camiguinmarket.ui.freshHighlights
import com.camiguinmarket.ui.visibleStores
import com.camiguinmarket.ui.theme.IslandCoral
import com.camiguinmarket.ui.theme.IslandDeep
import com.camiguinmarket.ui.theme.IslandEmerald
import com.camiguinmarket.ui.theme.IslandLagoon
import com.camiguinmarket.ui.theme.IslandTeal
import com.camiguinmarket.ui.theme.Slate500
import com.camiguinmarket.ui.theme.Slate700
import com.camiguinmarket.ui.theme.Slate900
import com.camiguinmarket.ui.theme.White
import com.camiguinmarket.ui.visibleListings

@Composable
fun HomeScreen(
    state: MarketUiState,
    onOpenListing: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onSelectCategory: (Category?) -> Unit,
    onOpenStore: (String) -> Unit,
    onOpenPost: () -> Unit,
    onQueryChange: (String) -> Unit,
    onHideExpiredChange: (Boolean) -> Unit,
    onSeeAllCategories: () -> Unit,
) {
    val listings = state.visibleListings()
    val highlights = state.freshHighlights()
    val stores = state.visibleStores()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        HeroCard(
            query = state.homeQuery,
            municipality = state.municipality,
            onQueryChange = onQueryChange,
            onOpenPost = onOpenPost,
        )

        SectionHeader(
            title = "Quick Categories",
            actionLabel = "See All",
            onAction = onSeeAllCategories,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(Category.entries.toList()) { category ->
                CategoryTile(
                    category = category,
                    count = state.listings.count { it.category == category.label },
                    onClick = { onSelectCategory(category) },
                )
            }
        }

        SectionHeader(
            title = "Fresh Catch & Harvests",
            subtitle = "Live countdown timers for newly landed fish, fruits & baked delicacies",
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Hide expired items",
                style = MaterialTheme.typography.labelLarge,
                color = Slate700,
            )
            Switch(
                checked = state.hideExpired,
                onCheckedChange = onHideExpiredChange,
                colors = SwitchDefaults.colors(checkedThumbColor = White, checkedTrackColor = IslandTeal),
            )
        }

        if (highlights.isEmpty()) {
            Surface(
                color = White,
                shape = RoundedCornerShape(18.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, IslandLagoon),
            ) {
                Text(
                    text = "No active fresh items in this area.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Slate500,
                    modifier = Modifier.padding(16.dp),
                )
            }
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(highlights, key = { it.id }) { listing ->
                    ListingCard(
                        listing = listing,
                        nowMillis = state.nowMillis,
                        isFavorite = listing.id in state.favorites,
                        onClick = { onOpenListing(listing.id) },
                        onToggleFavorite = { onToggleFavorite(listing.id) },
                        modifier = Modifier.width(190.dp),
                    )
                }
            }
        }

        SectionHeader(
            title = "Featured Island Stores",
            subtitle = "Trusted local coops, orchards, and island vendors",
        )
        stores.take(3).forEach { store ->
            StoreCard(
                store = store,
                activeListings = state.listings.count { it.storeId == store.id && !it.sold },
                onClick = { onOpenStore(store.id) },
            )
        }

        SectionHeader(
            title = "Latest Island Listings",
            subtitle = "${listings.size} items",
            actionLabel = "+ Post",
            onAction = onOpenPost,
        )
        listings.chunked(2).forEach { rowListings ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                rowListings.forEach { listing ->
                    ListingCard(
                        listing = listing,
                        nowMillis = state.nowMillis,
                        isFavorite = listing.id in state.favorites,
                        onClick = { onOpenListing(listing.id) },
                        onToggleFavorite = { onToggleFavorite(listing.id) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (rowListings.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
        if (listings.isEmpty()) {
            Text(
                text = "No matching listings found.",
                style = MaterialTheme.typography.bodyMedium,
                color = Slate500,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
private fun HeroCard(
    query: String,
    municipality: Municipality,
    onQueryChange: (String) -> Unit,
    onOpenPost: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                brush = Brush.linearGradient(
                    listOf(Color(0xFF115E59), Color(0xFF047857), Color(0xFF134E4A)),
                ),
                shape = RoundedCornerShape(24.dp),
            )
            .padding(18.dp),
    ) {
        Column {
            Text(
                text = "🌋 ISLAND BORN OF FIRE • LOCAL MARKETPLACE",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF99F6E4),
            )
            Text(
                text = "Fresh Island Harvests & Local Deals!",
                style = MaterialTheme.typography.headlineMedium,
                color = White,
                modifier = Modifier.padding(top = 6.dp),
            )
            Text(
                text = "Buy freshly caught Bariles, sweet Catarman Lanzones, Vjandep Pastel, gadgets, and island rentals directly from neighbors across Camiguin's 5 municipalities.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFD1FAE5),
                modifier = Modifier.padding(top = 6.dp),
            )
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                placeholder = { Text("Search listings, stores, municipalities...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = White,
                    unfocusedContainerColor = White,
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (municipality == Municipality.ALL) {
                        "Showing: All Camiguin"
                    } else {
                        "📍 ${municipality.label}, Camiguin"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFCCFBF1),
                )
                Button(
                    onClick = onOpenPost,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = IslandCoral),
                ) {
                    Text(text = "+ Post Listing", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun CategoryTile(
    category: Category,
    count: Int,
    onClick: () -> Unit,
) {
    Surface(
        color = White,
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
        modifier = Modifier
            .width(104.dp)
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(text = categoryEmoji(category.label), fontSize = 24.sp)
            Text(
                text = category.label,
                style = MaterialTheme.typography.labelSmall,
                color = Slate900,
                textAlign = TextAlign.Center,
                maxLines = 2,
                modifier = Modifier.padding(top = 4.dp),
            )
            Text(
                text = "$count",
                style = MaterialTheme.typography.labelSmall,
                color = Slate500,
            )
        }
    }
}
