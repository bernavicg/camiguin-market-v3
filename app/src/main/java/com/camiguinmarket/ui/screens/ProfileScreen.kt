package com.camiguinmarket.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.camiguinmarket.data.Municipality
import com.camiguinmarket.ui.MarketUiState
import com.camiguinmarket.ui.components.ListingCard
import com.camiguinmarket.ui.components.SectionHeader
import com.camiguinmarket.ui.components.SelectableChip
import com.camiguinmarket.ui.components.categoryEmoji
import com.camiguinmarket.ui.inquiries
import com.camiguinmarket.ui.savedListings
import com.camiguinmarket.ui.theme.IslandDeep
import com.camiguinmarket.ui.theme.IslandLagoon
import com.camiguinmarket.ui.theme.IslandTeal
import com.camiguinmarket.ui.theme.Slate200
import com.camiguinmarket.ui.theme.Slate500
import com.camiguinmarket.ui.theme.Slate700
import com.camiguinmarket.ui.theme.Slate900
import com.camiguinmarket.ui.theme.White

@Composable
fun ProfileScreen(
    state: MarketUiState,
    onSaveProfile: (String, Municipality, String, String) -> Unit,
    onHideExpiredChange: (Boolean) -> Unit,
    onResetDemo: () -> Unit,
    onOpenListing: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
) {
    val profile = state.profile ?: return
    var name by remember(profile) { mutableStateOf(profile.name) }
    var municipality by remember(profile) {
        mutableStateOf(Municipality.entries.firstOrNull { it.label == profile.municipality } ?: Municipality.MAMBAJAO)
    }
    var contact by remember(profile) { mutableStateOf(profile.contact) }
    var bio by remember(profile) { mutableStateOf(profile.bio) }

    val saved = state.savedListings()
    val inquiries = state.inquiries()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(color = IslandLagoon, shape = CircleShape, modifier = Modifier.size(54.dp)) {
                androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = profile.name.take(1).uppercase(),
                        style = MaterialTheme.typography.headlineMedium,
                        color = IslandDeep,
                    )
                }
            }
            Column(modifier = Modifier.padding(start = 12.dp)) {
                Text(
                    text = profile.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = Slate900,
                )
                Text(
                    text = "📍 ${profile.municipality}, Camiguin",
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate500,
                )
            }
        }

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            singleLine = true,
            label = { Text("Full Name") },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )

        Text(
            text = "HOME MUNICIPALITY",
            style = MaterialTheme.typography.labelSmall,
            color = Slate500,
        )
        Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
            Municipality.towns.forEach { town ->
                SelectableChip(
                    label = town.label,
                    selected = municipality == town,
                    onClick = { municipality = town },
                )
            }
        }

        OutlinedTextField(
            value = contact,
            onValueChange = { contact = it },
            singleLine = true,
            label = { Text("Mobile / GCash / Messenger") },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = bio,
            onValueChange = { bio = it },
            label = { Text("Bio / Preferred Meetup") },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp),
        )

        Button(
            onClick = { onSaveProfile(name, municipality, contact, bio) },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = IslandTeal),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = "Save Profile Changes")
        }

        Surface(
            color = White,
            shape = RoundedCornerShape(20.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Slate200),
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "App Preferences",
                    style = MaterialTheme.typography.titleMedium,
                    color = Slate900,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Hide Expired Harvests",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Slate700,
                    )
                    Switch(
                        checked = state.hideExpired,
                        onCheckedChange = onHideExpiredChange,
                        colors = SwitchDefaults.colors(checkedTrackColor = IslandTeal),
                    )
                }
                OutlinedButton(
                    onClick = onResetDemo,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.padding(top = 6.dp),
                ) {
                    Text(text = "Reset Demo Marketplace Data")
                }
            }
        }

        SectionHeader(
            title = "❤️ Saved Items",
            subtitle = "Items you saved while browsing Camiguin Market",
        )
        if (saved.isEmpty()) {
            Text(
                text = "No saved items yet. Tap the heart on any listing.",
                style = MaterialTheme.typography.bodyMedium,
                color = Slate500,
            )
        } else {
            saved.chunked(2).forEach { rowListings ->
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
        }

        SectionHeader(
            title = "💬 Recent Inquiries",
            subtitle = "Tap a conversation to continue chatting with the seller",
        )
        if (inquiries.isEmpty()) {
            Text(
                text = "No messages sent yet. Open any item and send a chat inquiry!",
                style = MaterialTheme.typography.bodyMedium,
                color = Slate500,
            )
        } else {
            inquiries.forEach { listing ->
                val lastMessage = state.chats[listing.id]?.lastOrNull()
                val count = state.chats[listing.id]?.size ?: 0
                Surface(
                    color = White,
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Slate200),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenListing(listing.id) },
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(text = categoryEmoji(listing.category), fontSize = 20.sp)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 10.dp),
                        ) {
                            Text(
                                text = listing.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = Slate900,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = lastMessage?.text ?: "",
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate500,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = "$count",
                            style = MaterialTheme.typography.labelLarge,
                            color = IslandTeal,
                        )
                    }
                }
            }
        }

        Text(
            text = "Camiguin Market • Island Born of Fire",
            style = MaterialTheme.typography.labelSmall,
            color = Slate500,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
        )
    }
}
