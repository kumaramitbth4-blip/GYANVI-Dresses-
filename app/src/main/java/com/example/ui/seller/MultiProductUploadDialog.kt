package com.example.ui.seller

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ProductEntity
import com.example.ui.components.GyanviAsyncImage
import com.example.util.ShareAndExportUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

val QUICK_DRESS_COLOURS = listOf(
    "Pink", "Purple", "Maroon", "Wine Rose", "Black", "Crimson", "Emerald", "Sky Blue", "Mustard", "Ivory"
)

data class MultiProductDraft(
    val localId: Int,
    val name: String,
    val categoryName: String,
    val subcategoryName: String,
    val colourName: String,
    val sizeName: String,
    val sizeNumber: String,
    val sizePriceOverrides: String,
    val price: String,
    val strikePrice: String,
    val codPrice: String,
    val fabricMaterial: String,
    val stockQty: String,
    val description: String,
    val imageUri: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MultiProductUploadDialog(
    categories: List<String>,
    existingGroups: List<Pair<String, String>>, // (variantGroupId, sampleName)
    sellerId: Long,
    sellerName: String,
    isAdmin: Boolean,
    onDismiss: () -> Unit,
    onPublishAll: (List<ProductEntity>) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var nextId by remember { mutableIntStateOf(3) }
    var linkAsSimilarGroup by remember { mutableStateOf(true) }
    var selectedGroupId by remember { mutableStateOf("GRP-BATCH-${System.currentTimeMillis() % 100000}") }
    var sharedCategory by remember { mutableStateOf(categories.firstOrNull { it.equals("WOMEN", ignoreCase = true) } ?: categories.firstOrNull() ?: "WOMEN") }
    var sharedFabric by remember { mutableStateOf("Rayon") }
    var editingImageIdx by remember { mutableIntStateOf(-1) }

    val drafts = remember {
        mutableStateListOf(
            MultiProductDraft(
                localId = 1,
                name = "Floral Fit & Flare Midi Dress",
                categoryName = sharedCategory,
                subcategoryName = "Sarees, Kurtis & Western Wear",
                colourName = "Pink",
                sizeName = "S, M, L, XL, XXL, XXXL",
                sizeNumber = "36, 38, 40, 42, 44, 46",
                sizePriceOverrides = "S:344|M:344|L:354|XL:369|XXXL:399",
                price = "344",
                strikePrice = "369",
                codPrice = "369",
                fabricMaterial = "Rayon",
                stockQty = "30",
                description = "Floral printed A-Line Rayon midi dress with soft flared hem.",
                imageUri = "drawable:img_hero_kurti"
            ),
            MultiProductDraft(
                localId = 2,
                name = "Floral Fit & Flare Midi Dress - Variant 2",
                categoryName = sharedCategory,
                subcategoryName = "Sarees, Kurtis & Western Wear",
                colourName = "Purple",
                sizeName = "S, M, L, XL, XXL",
                sizeNumber = "36, 38, 40, 42, 44",
                sizePriceOverrides = "",
                price = "338",
                strikePrice = "363",
                codPrice = "363",
                fabricMaterial = "Rayon",
                stockQty = "25",
                description = "Same design variant with updated colour, sizes and pricing.",
                imageUri = "drawable:img_cat_ethnic"
            )
        )
    }

    val batchPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val baseTemplate = drafts.lastOrNull()
                uris.forEachIndexed { i, uri ->
                    val savedUri = withContext(Dispatchers.IO) {
                        ShareAndExportUtils.persistPickedMedia(context.applicationContext, uri, "multi_prod", "jpg")
                    }
                    val nextColor = QUICK_DRESS_COLOURS[(drafts.size + i) % QUICK_DRESS_COLOURS.size]
                    val id = nextId++
                    drafts.add(
                        MultiProductDraft(
                            localId = id,
                            name = baseTemplate?.name?.substringBefore(" - ")?.plus(" ($nextColor)")
                                ?: "Boutique Dress #$id",
                            categoryName = sharedCategory,
                            subcategoryName = baseTemplate?.subcategoryName ?: "Sarees, Kurtis & Western Wear",
                            colourName = nextColor,
                            sizeName = baseTemplate?.sizeName ?: "S, M, L, XL, XXL",
                            sizeNumber = baseTemplate?.sizeNumber ?: "36, 38, 40, 42, 44",
                            sizePriceOverrides = baseTemplate?.sizePriceOverrides.orEmpty(),
                            price = baseTemplate?.price ?: "349",
                            strikePrice = baseTemplate?.strikePrice ?: "399",
                            codPrice = baseTemplate?.codPrice ?: "369",
                            fabricMaterial = sharedFabric,
                            stockQty = baseTemplate?.stockQty ?: "25",
                            description = baseTemplate?.description ?: "Multi-upload dress variant by $sellerName.",
                            imageUri = savedUri
                        )
                    )
                }
            }
        }
    }

    val singleRowPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && editingImageIdx in drafts.indices) {
            val targetIdx = editingImageIdx
            scope.launch {
                val savedUri = withContext(Dispatchers.IO) {
                    ShareAndExportUtils.persistPickedMedia(context.applicationContext, uri, "multi_row", "jpg")
                }
                if (targetIdx in drafts.indices) {
                    drafts[targetIdx] = drafts[targetIdx].copy(imageUri = savedUri)
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Multiple Product & Variant Upload", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Filled.Close, contentDescription = "Close Multi-Upload")
                        }
                    },
                    actions = {
                        Button(
                            onClick = {
                                val products = drafts.filter { it.name.isNotBlank() }.mapIndexed { idx, d ->
                                    val sellPrice = d.price.toDoubleOrNull()?.coerceAtLeast(1.0) ?: 344.0
                                    val mrp = maxOf(sellPrice, d.strikePrice.toDoubleOrNull() ?: (sellPrice + 30))
                                    val codP = maxOf(sellPrice, d.codPrice.toDoubleOrNull() ?: mrp)
                                    val qty = d.stockQty.toIntOrNull() ?: 25
                                    ProductEntity(
                                        name = d.name.trim(),
                                        categoryName = d.categoryName.ifBlank { sharedCategory },
                                        subcategoryName = d.subcategoryName.ifBlank { "Designer Dresses" },
                                        description = d.description.ifBlank { "Sold by $sellerName on Gyanvi Dresses." },
                                        sizeName = d.sizeName.ifBlank { "S, M, L, XL, XXL" },
                                        sizeNumber = d.sizeNumber.ifBlank { "36, 38, 40, 42, 44" },
                                        colourName = d.colourName.ifBlank { "Classic" },
                                        fabricMaterial = d.fabricMaterial.ifBlank { sharedFabric },
                                        price = sellPrice,
                                        strikePrice = mrp,
                                        upiOfferPrice = sellPrice,
                                        codPrice = codP,
                                        sizePriceOverrides = d.sizePriceOverrides.trim(),
                                        variantGroupId = if (linkAsSimilarGroup) selectedGroupId else "",
                                        imageUri = d.imageUri,
                                        stockQty = qty,
                                        status = if (qty > 0) "ACTIVE" else "OUT_OF_STOCK",
                                        sellerId = sellerId,
                                        sellerName = sellerName,
                                        sku = "s-${System.currentTimeMillis() % 1000000}$idx",
                                        approvalStatus = if (isAdmin) "APPROVED" else "PENDING"
                                    )
                                }
                                if (products.isNotEmpty()) {
                                    onPublishAll(products)
                                }
                            },
                            enabled = drafts.any { it.name.isNotBlank() },
                            modifier = Modifier.padding(end = 8.dp).testTag("multi_upload_publish_btn")
                        ) {
                            Text("Publish (${drafts.size})")
                        }
                    }
                )
            }
        ) { pad ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(pad)
                    .imePadding()
                    .testTag("multi_upload_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "Upload Multiple Dresses or Same-Design Variants",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Har dress ke liye Colour, Size, aur Price alag-alag set karein. Link ON rakhne par sabhi dresses Product Detail me 'Similar Products' me dikhengi.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Link as Similar Products Group", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                                Switch(
                                    checked = linkAsSimilarGroup,
                                    onCheckedChange = { linkAsSimilarGroup = it },
                                    modifier = Modifier.testTag("multi_link_group_switch")
                                )
                            }
                            if (linkAsSimilarGroup && existingGroups.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FilterChip(
                                        selected = selectedGroupId.startsWith("GRP-BATCH-"),
                                        onClick = { selectedGroupId = "GRP-BATCH-${System.currentTimeMillis() % 100000}" },
                                        label = { Text("New Variant Group") }
                                    )
                                    existingGroups.forEach { (gid, label) ->
                                        FilterChip(
                                            selected = selectedGroupId == gid,
                                            onClick = { selectedGroupId = gid },
                                            label = { Text("Link: ${label.take(18)}") }
                                        )
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                FilledTonalButton(
                                    onClick = { batchPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("multi_pick_photos_btn")
                                ) {
                                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Pick Photos")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val last = drafts.lastOrNull()
                                        val id = nextId++
                                        val suggestedColour = QUICK_DRESS_COLOURS[drafts.size % QUICK_DRESS_COLOURS.size]
                                        drafts.add(
                                            (last ?: MultiProductDraft(
                                                localId = id,
                                                name = "Boutique Dress",
                                                categoryName = sharedCategory,
                                                subcategoryName = "Designer Wear",
                                                colourName = suggestedColour,
                                                sizeName = "S, M, L, XL, XXL",
                                                sizeNumber = "36, 38, 40, 42, 44",
                                                sizePriceOverrides = "",
                                                price = "344",
                                                strikePrice = "369",
                                                codPrice = "369",
                                                fabricMaterial = sharedFabric,
                                                stockQty = "25",
                                                description = "",
                                                imageUri = "drawable:img_hero_festive"
                                            )).copy(
                                                localId = id,
                                                name = "${last?.name?.substringBefore(" (")?.substringBefore(" - ") ?: "Boutique Dress"} ($suggestedColour)",
                                                colourName = suggestedColour
                                            )
                                        )
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("multi_clone_add_btn")
                                ) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Clone + Variant")
                                }
                            }
                        }
                    }
                }

                itemsIndexed(drafts, key = { _, item -> item.localId }) { idx, item ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth().testTag("multi_item_card_$idx")
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                                    GyanviAsyncImage(
                                        imageUri = item.imageUri,
                                        contentDescription = item.name,
                                        maxSizePx = 160,
                                        modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp))
                                    )
                                    Column {
                                        Text("Item #${idx + 1} • ${item.colourName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        TextButton(
                                            onClick = {
                                                editingImageIdx = idx
                                                singleRowPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                            },
                                            contentPadding = PaddingValues(0.dp),
                                            modifier = Modifier.heightIn(min = 36.dp)
                                        ) {
                                            Text("Change Photo")
                                        }
                                    }
                                }
                                if (drafts.size > 1) {
                                    IconButton(
                                        onClick = { drafts.removeAt(idx) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Outlined.Delete, contentDescription = "Remove item", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = item.name,
                                onValueChange = { v -> drafts[idx] = item.copy(name = v) },
                                label = { Text("Product Title *") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("multi_name_$idx")
                            )

                            // Quick Color Change chips + Input
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                QUICK_DRESS_COLOURS.forEach { col ->
                                    FilterChip(
                                        selected = item.colourName.equals(col, ignoreCase = true),
                                        onClick = { drafts[idx] = item.copy(colourName = col) },
                                        label = { Text(col) }
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = item.colourName,
                                    onValueChange = { v -> drafts[idx] = item.copy(colourName = v) },
                                    label = { Text("Color *") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("multi_color_$idx")
                                )
                                OutlinedTextField(
                                    value = item.fabricMaterial,
                                    onValueChange = { v -> drafts[idx] = item.copy(fabricMaterial = v) },
                                    label = { Text("Fabric") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Size Change presets + custom
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                AssistChip(onClick = { drafts[idx] = item.copy(sizeName = "S, M, L, XL, XXL, XXXL", sizeNumber = "36, 38, 40, 42, 44, 46") }, label = { Text("S–XXXL") })
                                AssistChip(onClick = { drafts[idx] = item.copy(sizeName = "M, L, XL", sizeNumber = "38, 40, 42") }, label = { Text("M–XL") })
                                AssistChip(onClick = { drafts[idx] = item.copy(sizeName = "Free Size", sizeNumber = "38") }, label = { Text("Free Size") })
                            }
                            OutlinedTextField(
                                value = item.sizeName,
                                onValueChange = { v -> drafts[idx] = item.copy(sizeName = v) },
                                label = { Text("Sizes (comma separated)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("multi_sizes_$idx")
                            )

                            // Price Change: Sell (UPI Offer), MRP, COD, Stock
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(
                                    value = item.price,
                                    onValueChange = { v -> drafts[idx] = item.copy(price = v.filter { ch -> ch.isDigit() }) },
                                    label = { Text("Sell/UPI ₹") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("multi_price_$idx")
                                )
                                OutlinedTextField(
                                    value = item.strikePrice,
                                    onValueChange = { v -> drafts[idx] = item.copy(strikePrice = v.filter { ch -> ch.isDigit() }) },
                                    label = { Text("MRP ₹") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = item.codPrice,
                                    onValueChange = { v -> drafts[idx] = item.copy(codPrice = v.filter { ch -> ch.isDigit() }) },
                                    label = { Text("COD ₹") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = item.sizePriceOverrides,
                                    onValueChange = { v -> drafts[idx] = item.copy(sizePriceOverrides = v) },
                                    label = { Text("Size Prices (e.g. S:344|XL:369)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(2f)
                                )
                                OutlinedTextField(
                                    value = item.stockQty,
                                    onValueChange = { v -> drafts[idx] = item.copy(stockQty = v.filter { ch -> ch.isDigit() }) },
                                    label = { Text("Stock") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
