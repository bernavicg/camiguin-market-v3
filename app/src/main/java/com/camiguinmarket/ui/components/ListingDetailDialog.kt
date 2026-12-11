package com.camiguinmarket.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.camiguinmarket.data.ChatMessage
import com.camiguinmarket.data.Listing
import com.camiguinmarket.data.MessageStatus
import com.camiguinmarket.data.Sender
import com.camiguinmarket.data.media.PhotoStore
import com.camiguinmarket.data.formatPrice
import com.camiguinmarket.data.freshnessOf
import com.camiguinmarket.ui.theme.IslandDeep
import com.camiguinmarket.ui.theme.IslandLagoon
import com.camiguinmarket.ui.theme.IslandTeal
import com.camiguinmarket.ui.theme.Rose600
import com.camiguinmarket.ui.theme.Slate200
import com.camiguinmarket.ui.theme.Slate500
import com.camiguinmarket.ui.theme.Slate700
import com.camiguinmarket.ui.theme.Slate900
import com.camiguinmarket.ui.theme.White

@Composable
fun ListingDetailDialog(
    listing: Listing,
    nowMillis: Long,
    isFavorite: Boolean,
    chats: List<ChatMessage>,
    onClose: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSendMessage: (String) -> Unit,
    onOpenStore: () -> Unit,
) {
    val freshness = freshnessOf(listing, nowMillis)
    val clipboard = LocalClipboardManager.current
    var input by remember { mutableStateOf("") }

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
                        .height(150.dp)
                        .background(Brush.linearGradient(categoryColors(listing.category))),
                ) {
                    val cover = listing.photos.firstOrNull()
                    if (cover != null) {
                        AsyncImage(
                            model = PhotoStore.cardUrl(cover),
                            contentDescription = listing.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp),
                        )
                    } else {
                        Text(
                            text = categoryEmoji(listing.category),
                            fontSize = 60.sp,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }
                    Surface(
                        color = White.copy(alpha = 0.95f),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(12.dp),
                    ) {
                        Text(
                            text = "📍 ${listing.municipality}, Camiguin",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate900,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.align(Alignment.TopStart),
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Save item",
                            tint = if (isFavorite) Rose600 else White,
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
                        text = "${listing.category} • ${listing.condition}",
                        style = MaterialTheme.typography.labelSmall,
                        color = IslandTeal,
                    )
                    Text(
                        text = listing.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Slate900,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        modifier = Modifier.padding(top = 6.dp),
                    ) {
                        Text(
                            text = formatPrice(listing.price),
                            style = MaterialTheme.typography.headlineMedium,
                            color = IslandDeep,
                        )
                        if (listing.unit.isNotBlank()) {
                            Text(
                                text = " ${listing.unit}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate500,
                                modifier = Modifier.padding(bottom = 4.dp),
                            )
                        }
                    }

                    if (listing.sold) {
                        Text(
                            text = "✓ SOLD",
                            style = MaterialTheme.typography.labelLarge,
                            color = Slate700,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    } else if (freshness.isPerishable) {
                        Surface(
                            color = if (freshness.isExpired) Color(0xFFFFE4E6) else IslandLagoon,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp),
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "⏰ FRESHNESS WINDOW",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Slate700,
                                )
                                Text(
                                    text = freshness.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (freshness.isExpired) Rose600 else IslandDeep,
                                )
                            }
                        }
                    }

                    Text(
                        text = listing.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Slate700,
                        modifier = Modifier.padding(top = 12.dp),
                    )

                    Surface(
                        color = White,
                        shape = RoundedCornerShape(16.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Slate200),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                            .clickable(onClick = onOpenStore),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(color = IslandLagoon, shape = RoundedCornerShape(50)) {
                                Text(
                                    text = listing.storeName.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = IslandDeep,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 10.dp),
                            ) {
                                Text(
                                    text = "Store (Tap to Visit)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Slate500,
                                )
                                Text(
                                    text = listing.storeName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Slate900,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = listing.contact,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Slate500,
                                )
                            }
                            Text(
                                text = "Visit →",
                                style = MaterialTheme.typography.labelLarge,
                                color = IslandTeal,
                            )
                        }
                    }

                    Text(
                        text = "📍 Meetup: ${demoMeetupSpot(listing.municipality)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Slate700,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                    Row(modifier = Modifier.padding(top = 6.dp)) {
                        PaymentPill(text = "💙 GCash")
                        Spacer(modifier = Modifier.width(6.dp))
                        PaymentPill(text = "💵 Cash on Meetup")
                    }
                    TextButton(onClick = { clipboard.setText(AnnotatedString(listing.contact)) }) {
                        Text(
                            text = "Copy Contact #",
                            style = MaterialTheme.typography.labelLarge,
                            color = IslandTeal,
                        )
                    }

                    Text(
                        text = "CHAT WITH SELLER (INSTANT REPLY)",
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate500,
                        modifier = Modifier.padding(top = 4.dp),
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 180.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (chats.isEmpty()) {
                            Text(
                                text = "Start a chat with the seller below...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Slate500,
                            )
                        }
                        chats.forEach { message -> ChatBubble(message) }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                    ) {
                        quickPrompts(listing).forEach { prompt ->
                            Surface(
                                color = IslandLagoon,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .clickable { onSendMessage(prompt) },
                            ) {
                                Text(
                                    text = prompt,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = IslandDeep,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = input,
                            onValueChange = { input = it },
                            singleLine = true,
                            placeholder = { Text("Ask the seller...") },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = {
                                onSendMessage(input)
                                input = ""
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = IslandTeal),
                            modifier = Modifier.padding(start = 8.dp),
                        ) {
                            Text(text = "Send")
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(message: ChatMessage) {
    val isBuyer = message.sender == Sender.BUYER
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isBuyer) Arrangement.End else Arrangement.Start,
    ) {
        Surface(
            color = if (isBuyer) IslandTeal else Color(0xFFF1F5F9),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(0.82f),
        ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                if (!isBuyer) {
                    Text(
                        text = "Seller",
                        style = MaterialTheme.typography.labelSmall,
                        color = IslandDeep,
                    )
                }
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isBuyer) White else Slate900,
                )
                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = message.timeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isBuyer) Color(0xFFCCFBF1) else Slate500,
                    )
                    if (isBuyer) {
                        Text(
                            text = " • " + when (message.status) {
                                MessageStatus.SENDING -> "Sending"
                                MessageStatus.SENT -> "Sent"
                                MessageStatus.DELIVERED -> "Delivered"
                                MessageStatus.SEEN -> "Seen"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (message.status == MessageStatus.SEEN) {
                                Color(0xFF99F6E4)
                            } else {
                                Color(0xFFCCFBF1)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentPill(text: String) {
    Surface(
        color = Color(0xFFF1F5F9),
        shape = RoundedCornerShape(50),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = Slate700,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

private fun quickPrompts(listing: Listing): List<String> = listOf(
    "Is this available?",
    "Can I pay with GCash?",
    "Where can I pick up?",
)

private fun demoMeetupSpot(municipality: String): String = when (municipality) {
    "Mambajao" -> "Mambajao Public Market / Yumbing Boulevard"
    "Catarman" -> "Catarman Town Plaza near the Church"
    "Sagay" -> "Sagay Port Terminal"
    "Guinsiliban" -> "Guinsiliban Municipal Hall"
    "Mahinog" -> "Benoni Port Terminal"
    else -> "$municipality Public Market"
}
