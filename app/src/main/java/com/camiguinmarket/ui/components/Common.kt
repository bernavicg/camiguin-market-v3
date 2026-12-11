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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.camiguinmarket.data.Category
import com.camiguinmarket.data.Freshness
import com.camiguinmarket.data.Listing
import com.camiguinmarket.data.Store
import com.camiguinmarket.data.formatPrice
import com.camiguinmarket.data.freshnessOf
import com.camiguinmarket.ui.theme.Amber300
import com.camiguinmarket.ui.theme.IslandCoral
import com.camiguinmarket.ui.theme.IslandDeep
import com.camiguinmarket.ui.theme.IslandEmerald
import com.camiguinmarket.ui.theme.IslandLagoon
import com.camiguinmarket.ui.theme.IslandTeal
import com.camiguinmarket.ui.theme.Rose600
import com.camiguinmarket.ui.theme.Slate200
import com.camiguinmarket.ui.theme.Slate500
import com.camiguinmarket.ui.theme.Slate700
import com.camiguinmarket.ui.theme.Slate900
import com.camiguinmarket.ui.theme.White

fun categoryColors(category: String): List<Color> = when (category) {
    "Fresh Seafood" -> listOf(Color(0xFF0891B2), Color(0xFF0D9488), Color(0xFF1D4ED8))
    "Farm Harvest" -> listOf(Color(0xFFF59E0B), Color(0xFFEAB308), Color(0xFFF97316))
    "Delicacies" -> listOf(Color(0xFFF97316), Color(0xFFF59E0B), Color(0xFFF43F5E))
    "Vehicles & Boats" -> listOf(Color(0xFF334155), Color(0xFF0F766E), Color(0xFF134E4A))
    "Rentals & Services" -> listOf(Color(0xFF0EA5E9), Color(0xFF2563EB), Color(0xFF0F766E))
    "Gadgets & Home" -> listOf(Color(0xFF4F46E5), Color(0xFF0F766E), Color(0xFF115E59))
    else -> listOf(IslandTeal, IslandEmerald, IslandDeep)
}

fun categoryEmoji(category: String): String =
    Category.fromLabel(category)?.emoji ?: "🛒"

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = Slate900,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate500,
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = IslandTeal,
                modifier = Modifier
                    .clickable(onClick = onAction)
                    .padding(start = 8.dp, top = 4.dp, bottom = 4.dp),
            )
        }
    }
}

@Composable
fun SelectableChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    leading: String? = null,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) IslandTeal else White,
        border = androidx.compose.foundation.BorderStroke(1.dp, if (selected) IslandTeal else Slate200),
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(end = 6.dp, bottom = 6.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leading != null) {
                Text(text = leading, fontSize = 12.sp, modifier = Modifier.padding(end = 5.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) White else Slate700,
            )
        }
    }
}

@Composable
fun FreshnessBadge(freshness: Freshness, sold: Boolean) {
    val (background, textColor, label) = when {
        sold -> Triple(Color(0xFF0F172A), Amber300, "✓ SOLD")
        !freshness.isPerishable -> return
        freshness.isExpired -> Triple(Rose600, White, "Expired")
        freshness.isUrgent -> Triple(IslandCoral, White, freshness.label)
        else -> Triple(IslandDeep, Color(0xFFA7F3D0), freshness.label)
    }
    Surface(
        color = background,
        shape = RoundedCornerShape(8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun ListingCard(
    listing: Listing,
    nowMillis: Long,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val freshness = freshnessOf(listing, nowMillis)
    Card(
        modifier = modifier
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .background(Brush.linearGradient(categoryColors(listing.category))),
        ) {
            Text(
                text = categoryEmoji(listing.category),
                fontSize = 44.sp,
                modifier = Modifier.align(Alignment.Center),
            )
            Surface(
                color = White.copy(alpha = 0.95f),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp),
            ) {
                Text(
                    text = "📍 ${listing.municipality}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate900,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp),
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = if (isFavorite) "Remove from saved" else "Save item",
                    tint = if (isFavorite) Rose600 else Slate700,
                )
            }
            if (freshness.isPerishable || listing.sold) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp),
                ) {
                    FreshnessBadge(freshness = freshness, sold = listing.sold)
                }
            }
        }

        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = listing.storeName,
                style = MaterialTheme.typography.labelSmall,
                color = IslandTeal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = listing.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (listing.sold) Slate500 else Slate900,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
            Row(
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.padding(top = 6.dp),
            ) {
                Text(
                    text = formatPrice(listing.price),
                    style = MaterialTheme.typography.titleLarge,
                    color = IslandDeep,
                )
                if (listing.unit.isNotBlank()) {
                    Text(
                        text = " ${listing.unit}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate500,
                        modifier = Modifier.padding(bottom = 2.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = listing.category,
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate500,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "View →",
                    style = MaterialTheme.typography.labelLarge,
                    color = IslandTeal,
                )
            }
        }
    }
}

@Composable
fun StoreCard(
    store: Store,
    activeListings: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Surface(
                color = IslandLagoon,
                shape = CircleShape,
                modifier = Modifier.size(46.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = store.name.take(1).uppercase(),
                        style = MaterialTheme.typography.titleLarge,
                        color = IslandDeep,
                    )
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = store.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = Slate900,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (store.verified) {
                        Text(
                            text = " ✓",
                            style = MaterialTheme.typography.labelSmall,
                            color = IslandEmerald,
                        )
                    }
                    Text(
                        text = "  ★ ${store.rating}",
                        style = MaterialTheme.typography.labelSmall,
                        color = IslandCoral,
                    )
                }
                Text(
                    text = store.bio,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Slate500,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 3.dp),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "📍 ${store.municipality}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate700,
                    )
                    Text(
                        text = "Visit Store →",
                        style = MaterialTheme.typography.labelLarge,
                        color = IslandTeal,
                    )
                }
            }
        }
    }
}

@Composable
fun StatTile(
    label: String,
    value: String,
    caption: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = White,
        shape = RoundedCornerShape(18.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Slate200),
        modifier = modifier.padding(4.dp),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = Slate500)
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = IslandDeep,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(text = caption, style = MaterialTheme.typography.labelSmall, color = Slate500)
        }
    }
}

@Composable
fun IconCircle(emoji: String, background: Color = IslandLagoon) {
    Surface(color = background, shape = CircleShape, modifier = Modifier.size(38.dp)) {
        Box(contentAlignment = Alignment.Center) {
            Text(text = emoji, fontSize = 16.sp)
        }
    }
}

@Composable
fun SandCard(content: @Composable () -> Unit) {
    Surface(
        color = White,
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Slate200),
    ) {
        Column(modifier = Modifier.padding(14.dp)) { content() }
    }
}
