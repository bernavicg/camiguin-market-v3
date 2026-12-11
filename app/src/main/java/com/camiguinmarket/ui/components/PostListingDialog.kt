package com.camiguinmarket.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.camiguinmarket.data.Category
import com.camiguinmarket.data.Municipality
import com.camiguinmarket.data.Store
import com.camiguinmarket.data.media.PhotoStore
import com.camiguinmarket.ui.NewListingForm
import com.camiguinmarket.ui.theme.IslandTeal
import com.camiguinmarket.ui.theme.Slate500
import com.camiguinmarket.ui.theme.Slate700
import com.camiguinmarket.ui.theme.White

private val CONDITIONS = listOf(
    "Fresh / Perishable",
    "Brand New",
    "Pre-loved",
    "Service / Rental",
)

private val FRESHNESS_HOURS = listOf(6L to "+6 Hours", 12L to "+12 Hours", 24L to "+24 Hours", 72L to "+3 Days")

@Composable
fun PostListingDialog(
    store: Store,
    photos: List<String>,
    uploading: Boolean,
    maxPhotos: Int,
    uploadEnabled: Boolean,
    onAddPhotos: (List<Pair<ByteArray, String>>) -> Unit,
    onRemovePhoto: (String) -> Unit,
    onDismiss: () -> Unit,
    onPublish: (NewListingForm) -> Unit,
) {
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isNullOrEmpty()) return@rememberLauncherForActivityResult
        val picked = uris.mapNotNull { uri ->
            runCatching {
                val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                if (bytes == null) null else bytes to mime
            }.getOrNull()
        }
        onAddPhotos(picked)
    }

    var title by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("/ kg") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(Category.FRESH_SEAFOOD) }
    var municipality by remember {
        mutableStateOf(Municipality.towns.firstOrNull { it.label == store.municipality } ?: Municipality.MAMBAJAO)
    }
    var condition by remember { mutableStateOf(CONDITIONS.first()) }
    var freshnessHours by remember { mutableStateOf(12L) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = White,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 680.dp),
        ) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(Color(0xFF115E59), Color(0xFF047857))))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Post a Listing",
                            style = MaterialTheme.typography.titleLarge,
                            color = White,
                        )
                        Text(
                            text = "List directly under your store across Camiguin Island",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFD1FAE5),
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = White)
                    }
                }

                Column(modifier = Modifier.padding(16.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        singleLine = true,
                        label = { Text("Product Name *") },
                        placeholder = { Text("e.g., Fresh Bariles (2kg) or Sweet Lanzones") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(modifier = Modifier.padding(top = 12.dp)) {
                        OutlinedTextField(
                            value = price,
                            onValueChange = { price = it.filter { char -> char.isDigit() } },
                            singleLine = true,
                            label = { Text("Price (₱) *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = unit,
                            onValueChange = { unit = it },
                            singleLine = true,
                            label = { Text("Unit") },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 8.dp),
                        )
                    }

                    FieldLabel(text = "Category *")
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        Category.entries.forEach { option ->
                            SelectableChip(
                                label = option.label,
                                selected = category == option,
                                onClick = { category = option },
                                leading = option.emoji,
                            )
                        }
                    }

                    FieldLabel(text = "Municipality *")
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        Municipality.towns.forEach { town ->
                            SelectableChip(
                                label = town.label,
                                selected = municipality == town,
                                onClick = { municipality = town },
                            )
                        }
                    }

                    FieldLabel(text = "Condition / Freshness *")
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        CONDITIONS.forEach { option ->
                            SelectableChip(
                                label = option,
                                selected = condition == option,
                                onClick = { condition = option },
                            )
                        }
                    }

                    if (condition == "Fresh / Perishable") {
                        FieldLabel(text = "⏰ FRESHNESS COUNTDOWN WINDOW")
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            FRESHNESS_HOURS.forEach { (hours, label) ->
                                SelectableChip(
                                    label = label,
                                    selected = freshnessHours == hours,
                                    onClick = { freshnessHours = hours },
                                )
                            }
                        }
                    }

                    FieldLabel(text = "PRODUCT PHOTOS (UP TO $maxPhotos)")
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        photos.forEach { url ->
                            Box(
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .size(84.dp),
                            ) {
                                AsyncImage(
                                    model = PhotoStore.thumbnailUrl(url),
                                    contentDescription = "Product photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(84.dp)
                                        .clip(RoundedCornerShape(12.dp)),
                                )
                                IconButton(
                                    onClick = { onRemovePhoto(url) },
                                    modifier = Modifier.align(Alignment.TopEnd),
                                ) {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = "Remove photo",
                                        tint = White,
                                    )
                                }
                            }
                        }

                        if (photos.size < maxPhotos) {
                            Surface(
                                color = Color(0xFFF1F5F9),
                                shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Slate500.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .size(84.dp)
                                    .clickable(enabled = uploadEnabled && !uploading) {
                                        picker.launch("image/*")
                                    },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (uploading) {
                                        CircularProgressIndicator(
                                            color = IslandTeal,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    } else {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(text = "+", style = MaterialTheme.typography.headlineSmall)
                                            Text(
                                                text = "Add",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Slate700,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (!uploadEnabled) {
                        Text(
                            text = "Photo upload is not set up yet. You can publish without photos.",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate500,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }

                    FieldLabel(text = "DESCRIPTION & MEETUP SPOT")
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Describe freshness, specs, or meetup spot") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(96.dp),
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text(text = "Cancel", color = Slate500)
                        }
                        Button(
                            onClick = {
                                onPublish(
                                    NewListingForm(
                                        title = title,
                                        category = category,
                                        price = price,
                                        municipality = municipality,
                                        condition = condition,
                                        freshnessHours = freshnessHours,
                                        unit = unit,
                                        description = description,
                                        photos = photos,
                                    ),
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = IslandTeal),
                        ) {
                            Text(text = "Publish to My Store")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = Slate700,
        modifier = Modifier.padding(top = 14.dp, bottom = 6.dp),
    )
}
