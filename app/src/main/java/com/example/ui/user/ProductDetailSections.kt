package com.example.ui.user

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.GyanviAsyncImage
import com.example.ui.theme.SuccessGreen

@Composable
fun SimilarVariantsStrip(
    activeProduct: ProductEntity,
    variants: List<ProductEntity>,
    onSelectVariant: (ProductEntity) -> Unit
) {
    if (variants.size <= 1) return
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().testTag("similar_products_strip")
    ) {
        Text(
            "${variants.size} Similar Products",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            variants.forEach { variant ->
                val isSelected = variant.id == activeProduct.id
                Card(
                    onClick = { onSelectVariant(variant) },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
                        else MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier.width(86.dp).testTag("similar_variant_${variant.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        GyanviAsyncImage(
                            imageUri = variant.imageUri,
                            contentDescription = "${variant.colourName} variant",
                            maxSizePx = 180,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(88.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Text(
                            variant.colourName,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                        Text(
                            "₹${variant.price.toInt()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SizeChartAccordion(
    expanded: Boolean,
    onToggle: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(vertical = 8.dp)
                .testTag("size_chart_toggle"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Size Chart", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Icon(
                imageVector = if (expanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                contentDescription = "Toggle Size Chart"
            )
        }
        AnimatedVisibility(visible = expanded) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Size", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("Bust (in)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("Waist (in)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("Length (in)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    }
                    HorizontalDivider()
                    listOf(
                        listOf("S (36)", "36", "30", "44"),
                        listOf("M (38)", "38", "32", "45"),
                        listOf("L (40)", "40", "34", "45"),
                        listOf("XL (42)", "42", "36", "46"),
                        listOf("XXL (44)", "44", "38", "46"),
                        listOf("XXXL (46)", "46", "40", "47")
                    ).forEach { row ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            row.forEach { cell ->
                                Text(cell, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProductHighlightsCard(
    product: ProductEntity,
    selectedColour: String,
    selectedSizeName: String,
    selectedSizeNumber: String,
    qrBitmap: Bitmap?,
    onCopyHighlights: () -> Unit
) {
    var additionalExpanded by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Product Highlights", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                TextButton(
                    onClick = onCopyHighlights,
                    modifier = Modifier.testTag("copy_highlights_btn")
                ) {
                    Text("COPY", fontWeight = FontWeight.Bold)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Color", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(selectedColour, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.testTag("highlight_color_value"))
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Fabric", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(product.fabricMaterial.ifBlank { "Rayon" }, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Selected Size", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("$selectedSizeName ($selectedSizeNumber)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Returns & COD", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "${if (product.returnAllowed) "${product.returnDays}D Return" else "No Return"} • ${if (product.codEligible) "COD Ready" else "Prepaid"}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            HorizontalDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { additionalExpanded = !additionalExpanded }
                    .padding(vertical = 4.dp)
                    .testTag("additional_details_toggle"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Additional Details", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Icon(
                    imageVector = if (additionalExpanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                    contentDescription = "Toggle Additional Details"
                )
            }
            AnimatedVisibility(visible = additionalExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(product.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Packer: ${product.packerName}", style = MaterialTheme.typography.bodySmall)
                            Text("Address: ${product.packerAddress} - ${product.packerPincode}", style = MaterialTheme.typography.bodySmall)
                            Text("Weight: ${product.weightGrams}gm • Dimensions: ${product.dimensionsText}", style = MaterialTheme.typography.bodySmall)
                            Text("SKU: ${product.sku.ifBlank { "s-${product.id}" }} • HSN: ${product.hsnCode}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.width(8.dp))
                        qrBitmap?.let { bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Product QR Code",
                                modifier = Modifier.size(76.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun YouMightAlsoLikeStrip(
    title: String = "You might also like",
    products: List<ProductEntity>,
    onSelectProduct: (ProductEntity) -> Unit
) {
    if (products.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Surface(
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Text(
                    "Ad",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            products.take(6).forEach { p ->
                val disc = if (p.strikePrice > p.price && p.strikePrice > 0) (((p.strikePrice - p.price) / p.strikePrice) * 100).toInt() else 0
                Card(
                    onClick = { onSelectProduct(p) },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.width(146.dp)
                ) {
                    Column {
                        GyanviAsyncImage(
                            imageUri = p.imageUri,
                            contentDescription = p.name,
                            maxSizePx = 220,
                            modifier = Modifier.fillMaxWidth().height(132.dp)
                        )
                        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(p.subcategoryName.ifBlank { p.categoryName }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("₹${p.price.toInt()}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                if (p.strikePrice > p.price) {
                                    Text("₹${p.strikePrice.toInt()}", style = MaterialTheme.typography.labelSmall, textDecoration = TextDecoration.LineThrough, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (disc > 0) {
                                    Text("$disc% off", style = MaterialTheme.typography.labelSmall, color = SuccessGreen)
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Surface(color = SuccessGreen, shape = RoundedCornerShape(6.dp)) {
                                    Text("★ ${p.rating}", style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                }
                                Text("(${(p.ordersCount / 3).coerceAtLeast(12)})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CustomerRatingsBreakdownSection(
    product: ProductEntity,
    reviews: List<ReviewEntity>,
    onWriteReview: () -> Unit
) {
    var showAllReviews by remember { mutableStateOf(false) }
    val helpfulIds = remember { mutableStateMapOf<Long, Boolean>() }

    val baseRatingsCount = (product.ordersCount / 3).coerceAtLeast(35) + reviews.size
    val veryGood = (baseRatingsCount * 0.46f).toInt().coerceAtLeast(1) + reviews.count { it.rating == 5 }
    val good = (baseRatingsCount * 0.20f).toInt() + reviews.count { it.rating == 4 }
    val ok = (baseRatingsCount * 0.14f).toInt() + reviews.count { it.rating == 3 }
    val bad = (baseRatingsCount * 0.11f).toInt() + reviews.count { it.rating == 2 }
    val veryBad = (baseRatingsCount * 0.09f).toInt() + reviews.count { it.rating <= 1 }
    val maxBucket = maxOf(veryGood, good, ok, bad, veryBad, 1)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Customer Ratings & Reviews", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            FilledTonalButton(onClick = onWriteReview, modifier = Modifier.heightIn(min = 42.dp)) {
                Text("Write Review")
            }
        }

        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = Color(0xFFE8F5E9),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.width(108.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Surface(color = SuccessGreen, shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    "${product.rating} ★",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Text("$baseRatingsCount ratings", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${reviews.size + 14} reviews", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(
                            Triple("Very Good", veryGood, SuccessGreen),
                            Triple("Good", good, Color(0xFF4CAF50)),
                            Triple("Ok-Ok", ok, Color(0xFFFFB300)),
                            Triple("Bad", bad, Color(0xFFFB8C00)),
                            Triple("Very Bad", veryBad, Color(0xFFE53935))
                        ).forEach { (label, count, barColor) ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(56.dp))
                                LinearProgressIndicator(
                                    progress = { (count.toFloat() / maxBucket.toFloat()).coerceIn(0.05f, 1f) },
                                    color = barColor,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(4.dp))
                                )
                                Text("$count", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(24.dp))
                            }
                        }
                    }
                }

                val visibleReviews = if (showAllReviews) reviews else reviews.take(2)
                visibleReviews.forEach { rev ->
                    HorizontalDivider()
                    val isHelpful = helpfulIds[rev.id] == true
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                color = if (rev.rating >= 4) SuccessGreen else Color(0xFFFFB300),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text("${rev.rating} ★", style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                            Text(rev.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text("• ${rev.dateText}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(rev.message, style = MaterialTheme.typography.bodyMedium)
                        Text("~ ${rev.reviewerName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (rev.imageUri.isNotBlank()) {
                            GyanviAsyncImage(
                                imageUri = rev.imageUri,
                                contentDescription = rev.title,
                                maxSizePx = 160,
                                modifier = Modifier.size(64.dp).clip(RoundedCornerShape(8.dp))
                            )
                        }
                        TextButton(
                            onClick = { helpfulIds[rev.id] = !isHelpful },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Icon(
                                if (isHelpful) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                                contentDescription = "Helpful",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Helpful (${if (isHelpful) 3 else 2})")
                        }
                    }
                }

                if (reviews.size > 2) {
                    TextButton(
                        onClick = { showAllReviews = !showAllReviews },
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text(if (showAllReviews) "SHOW LESS REVIEWS" else "VIEW ALL REVIEWS", fontWeight = FontWeight.Bold)
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                    }
                }
            }
        }
    }
}

@Composable
fun PeopleAlsoViewedGrid(
    products: List<ProductEntity>,
    wishlistedIds: Set<Long>,
    onToggleWishlist: (ProductEntity) -> Unit,
    onSelectProduct: (ProductEntity) -> Unit
) {
    if (products.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("PEOPLE ALSO VIEWED", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        products.take(4).chunked(2).forEach { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { p ->
                    val disc = if (p.strikePrice > p.price && p.strikePrice > 0) (((p.strikePrice - p.price) / p.strikePrice) * 100).toInt() else 0
                    val isWished = p.id in wishlistedIds
                    Card(
                        onClick = { onSelectProduct(p) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column {
                            Box(modifier = Modifier.fillMaxWidth().height(155.dp)) {
                                GyanviAsyncImage(
                                    imageUri = p.imageUri,
                                    contentDescription = p.name,
                                    maxSizePx = 240,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Surface(
                                    onClick = { onToggleWishlist(p) },
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            if (isWished) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                            contentDescription = "Wishlist",
                                            tint = if (isWished) Color(0xFFD32F2F) else Color.DarkGray,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (p.isPromotedAd) {
                                        Surface(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), shape = RoundedCornerShape(4.dp)) {
                                            Text("Ad", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                                        }
                                    }
                                    Text(p.name, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("₹${p.price.toInt()}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    if (p.strikePrice > p.price) {
                                        Text("₹${p.strikePrice.toInt()}", style = MaterialTheme.typography.labelSmall, textDecoration = TextDecoration.LineThrough, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (disc > 0) {
                                        Text("$disc% off", style = MaterialTheme.typography.labelSmall, color = SuccessGreen)
                                    }
                                }
                                Text("₹${p.effectiveCodPrice().toInt()} with COD", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Surface(color = SuccessGreen, shape = RoundedCornerShape(6.dp)) {
                                    Text("${p.rating} ★", style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                }
                            }
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun DeliveryLocationQuickDialog(
    initialCity: String,
    initialPincode: String,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var city by remember { mutableStateOf(initialCity) }
    var pincode by remember { mutableStateOf(initialPincode) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Change Delivery Location") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = pincode,
                    onValueChange = { pincode = it.filter { ch -> ch.isDigit() }.take(6) },
                    label = { Text("PIN Code") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(city.trim().ifBlank { "Surat" }, pincode.trim().ifBlank { "395002" }) }) {
                Text("Update")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
