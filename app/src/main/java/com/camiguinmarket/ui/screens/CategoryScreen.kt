package com.camiguinmarket.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.camiguinmarket.data.Category
import com.camiguinmarket.data.SortOption
import com.camiguinmarket.ui.MarketUiState
import com.camiguinmarket.ui.components.ListingCard
import com.camiguinmarket.ui.components.SelectableChip
import com.camiguinmarket.ui.theme.Slate500
import com.camiguinmarket.ui.theme.Slate900
import com.camiguinmarket.ui.theme.White
import com.camiguinmarket.ui.visibleListings

@Composable
fun CategoryScreen(
    state: MarketUiState,
    onSelectCategory: (Category?) -> Unit,
    onSelectSort: (SortOption) -> Unit,
    onOpenListing: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
) {
    val listings = state.visibleListings()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Browse by Category",
            style = MaterialTheme.typography.headlineMedium,
            color = Slate900,
        )
        Text(
            text = "Select a category below to filter products across Camiguin Island.",
            style = MaterialTheme.typography.bodyMedium,
            color = Slate500,
        )

        Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
            SelectableChip(
                label = "All Categories (${state.listings.size})",
                selected = state.categoryFilter == null,
                onClick = { onSelectCategory(null) },
            )
            Category.entries.forEach { category ->
                SelectableChip(
                    label = "${category.label} (${state.listings.count { it.category == category.label }})",
                    selected = state.categoryFilter == category,
                    onClick = { onSelectCategory(category) },
                    leading = category.emoji,
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            Text(
                text = "Sort:",
                style = MaterialTheme.typography.labelLarge,
                color = Slate500,
                modifier = Modifier.padding(end = 8.dp),
            )
            SortOption.entries.forEach { option ->
                SelectableChip(
                    label = option.label,
                    selected = state.sort == option,
                    onClick = { onSelectSort(option) },
                )
            }
        }

        Surface(
            color = White,
            shape = RoundedCornerShape(14.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, androidx.compose.ui.graphics.Color(0xFFE2E8F0)),
        ) {
            Text(
                text = "${listings.size} listings available",
                style = MaterialTheme.typography.labelLarge,
                color = Slate500,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }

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
                text = "No listings in this category yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = Slate500,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
    }
}
