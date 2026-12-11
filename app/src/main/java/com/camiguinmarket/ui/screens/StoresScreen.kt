package com.camiguinmarket.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.camiguinmarket.ui.MarketUiState
import com.camiguinmarket.ui.components.StoreCard
import com.camiguinmarket.ui.theme.Slate500
import com.camiguinmarket.ui.theme.Slate900
import com.camiguinmarket.ui.visibleStores

@Composable
fun StoresScreen(
    state: MarketUiState,
    onOpenStore: (String) -> Unit,
) {
    val stores = state.visibleStores()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Camiguin Island Stores & Vendors",
            style = MaterialTheme.typography.headlineMedium,
            color = Slate900,
        )
        Text(
            text = "Support local fishermen cooperatives, fruit orchards, pasalubong shops & boat operators.",
            style = MaterialTheme.typography.bodyMedium,
            color = Slate500,
        )

        stores.forEach { store ->
            StoreCard(
                store = store,
                activeListings = state.listings.count { it.storeId == store.id && !it.sold },
                onClick = { onOpenStore(store.id) },
            )
        }

        if (stores.isEmpty()) {
            Text(
                text = "No stores match your filter.",
                style = MaterialTheme.typography.bodyMedium,
                color = Slate500,
                modifier = Modifier.padding(vertical = 24.dp),
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
    }
}
