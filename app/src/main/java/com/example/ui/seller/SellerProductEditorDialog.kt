package com.example.ui.seller

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Delete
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
import com.example.data.GeminiUiState
import com.example.data.GeneratedProductCopy
import com.example.data.ProductEntity
import com.example.ui.components.GyanviAsyncImage
import com.example.util.ShareAndExportUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class InlineVariantDraft(
    val localId: Int,
    val colourName: String,
    val sizeName: String,
    val sizeNumber: String,
    val price: String,
    val strikePrice: String,
    val codPrice: String,
    val stockQty: String,
    val imageUri: String
)

@Composable
fun SellerProductEditorDialog(
    initial: ProductEntity?,
    categories: List<String>,
    existingGroups: List<Pair<String, String>> = emptyList(),
    sellerId: Long,
    sellerName: String,
    isAdmin: Boolean,
    onDismiss: () -> Unit,
    onSave: (ProductEntity) -> Unit,
    onSaveWithVariants: ((List<ProductEntity>) -> Unit)? = null,
    aiCopyState: GeminiUiState = GeminiUiState.Idle,
    onGenerateAiDescription: ((name: String, category: String, subcategory: String, colour: String, fabric: String, priceInr: Double, onApplied: (GeneratedProductCopy) -> Unit) -> Unit)? = null,
    onClearAiCopyState: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var category by remember { mutableStateOf(initial?.categoryName ?: "WOMEN") }
    var subcategory by remember { mutableStateOf(initial?.subcategoryName ?: "Designer Kurtis") }
    var colourName by remember { mutableStateOf(initial?.colourName ?: "Pink") }
    var sku by remember { mutableStateOf(initial?.sku ?: "s-${(100000..999999).random()}") }
    var hsn by remember { mutableStateOf(initial?.hsnCode ?: "6204") }
    var brandName by remember { mutableStateOf(initial?.brandName ?: sellerName) }
    var fabricMaterial by remember { mutableStateOf(initial?.fabricMaterial ?: "Rayon") }
    var sizeName by remember { mutableStateOf(initial?.sizeName ?: "S, M, L, XL, XXL, XXXL") }
    var sizeNumber by remember { mutableStateOf(initial?.sizeNumber ?: "36, 38, 40, 42, 44, 46") }
    var sizePriceOverrides by remember { mutableStateOf(initial?.sizePriceOverrides ?: "") }
    var weightGrams by remember { mutableStateOf(initial?.weightGrams?.toString() ?: "450") }
    var barcode by remember { mutableStateOf(initial?.barcode ?: "") }
    var costPrice by remember { mutableStateOf(initial?.costPrice?.toInt()?.toString() ?: "240") }
    var price by remember { mutableStateOf(initial?.price?.toInt()?.toString() ?: "344") }
    var strikePrice by remember { mutableStateOf(initial?.strikePrice?.toInt()?.toString() ?: "369") }
    var codPrice by remember {
        mutableStateOf(
            if ((initial?.codPrice ?: 0.0) > 0.0) initial!!.codPrice.toInt().toString()
            else initial?.strikePrice?.toInt()?.toString() ?: "369"
        )
    }
    var gstPct by remember { mutableStateOf(initial?.gstPercent?.toInt()?.toString() ?: "5") }
    var stockQty by remember { mutableStateOf(initial?.stockQty?.toString() ?: "25") }
    var desc by remember { mutableStateOf(initial?.description ?: "") }
    var imageUri by remember { mutableStateOf(initial?.imageUri ?: "drawable:img_hero_kurti") }
    val galleryExtraUris = remember {
        mutableStateListOf<String>().apply {
            initial?.extraMediaUris?.split("|")?.map { it.trim() }?.filter { it.isNotBlank() }?.let { addAll(it) }
        }
    }
    var variantGroupId by remember { mutableStateOf(initial?.variantGroupId ?: "") }

    // Inline additional color/style variants (allows adding another dress of same or different color with changed color, size, price)
    var nextInlineId by remember { mutableIntStateOf(1) }
    var pickingVariantIdx by remember { mutableIntStateOf(-1) }
    val inlineVariants = remember { mutableStateListOf<InlineVariantDraft>() }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val localUri = withContext(Dispatchers.IO) {
                    ShareAndExportUtils.persistPickedMedia(context.applicationContext, uri, "seller_prod", "jpg")
                }
                imageUri = localUri
            }
        }
    }

    val multiGalleryPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(5)) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                uris.forEach { uri ->
                    val saved = withContext(Dispatchers.IO) {
                        ShareAndExportUtils.persistPickedMedia(context.applicationContext, uri, "seller_gal", "jpg")
                    }
                    if (saved !in galleryExtraUris && saved != imageUri) {
                        galleryExtraUris.add(saved)
                    }
                }
            }
        }
    }

    val variantPhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null && pickingVariantIdx in inlineVariants.indices) {
            val targetIdx = pickingVariantIdx
            scope.launch {
                val localUri = withContext(Dispatchers.IO) {
                    ShareAndExportUtils.persistPickedMedia(context.applicationContext, uri, "seller_var", "jpg")
                }
                if (targetIdx in inlineVariants.indices) {
                    inlineVariants[targetIdx] = inlineVariants[targetIdx].copy(imageUri = localUri)
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Upload Product & Color Variants" else "Edit Product & Variants") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Product Name *") },
                    modifier = Modifier.fillMaxWidth().testTag("single_prod_name_input")
                )
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
                OutlinedTextField(value = subcategory, onValueChange = { subcategory = it }, label = { Text("Subcategory") }, modifier = Modifier.fillMaxWidth())

                // Color selection
                Text("Color / Shade", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    QUICK_DRESS_COLOURS.forEach { col ->
                        FilterChip(
                            selected = colourName.equals(col, ignoreCase = true),
                            onClick = { colourName = col },
                            label = { Text(col) }
                        )
                    }
                }
                OutlinedTextField(
                    value = colourName,
                    onValueChange = { colourName = it },
                    label = { Text("Colour Name") },
                    modifier = Modifier.fillMaxWidth().testTag("single_prod_color_input")
                )

                // Link to Existing Variant / Same-Color Group
                if (existingGroups.isNotEmpty()) {
                    Text("Link to Similar Products Group (Optional)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = variantGroupId.isBlank(),
                            onClick = { variantGroupId = "" },
                            label = { Text("Standalone / Auto") }
                        )
                        existingGroups.forEach { (gid, label) ->
                            FilterChip(
                                selected = variantGroupId == gid,
                                onClick = { variantGroupId = gid },
                                label = { Text(label.take(20)) }
                            )
                        }
                    }
                }

                // Size Presets + Inputs + Size-Wise Price Overrides
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AssistChip(onClick = { sizeName = "S, M, L, XL, XXL, XXXL"; sizeNumber = "36, 38, 40, 42, 44, 46" }, label = { Text("S–XXXL") })
                    AssistChip(onClick = { sizeName = "XS, S, M, L, XL, XXL, 3XL, 4XL, 5XL"; sizeNumber = "34, 36, 38, 40, 42, 44, 46, 48, 50" }, label = { Text("XS–5XL") })
                    AssistChip(onClick = { sizeName = "Kids 0-14Y"; sizeNumber = "16, 18, 20, 22, 24, 26, 28, 30" }, label = { Text("Kids 0–14Y") })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = sizeName, onValueChange = { sizeName = it }, label = { Text("Sizes") }, modifier = Modifier.weight(1f).testTag("single_prod_sizes_input"))
                    OutlinedTextField(value = sizeNumber, onValueChange = { sizeNumber = it }, label = { Text("Size Nos.") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(
                    value = sizePriceOverrides,
                    onValueChange = { sizePriceOverrides = it },
                    label = { Text("Size-wise Price (e.g. S:344|XL:369|XXXL:399)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("single_prod_size_prices_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = brandName, onValueChange = { brandName = it }, label = { Text("Brand") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = fabricMaterial, onValueChange = { fabricMaterial = it }, label = { Text("Fabric") }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = sku, onValueChange = { sku = it }, label = { Text("SKU") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = hsn, onValueChange = { hsn = it }, label = { Text("HSN Code") }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = weightGrams, onValueChange = { weightGrams = it }, label = { Text("Weight (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = barcode, onValueChange = { barcode = it }, label = { Text("Barcode") }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = costPrice, onValueChange = { costPrice = it }, label = { Text("Cost ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("Sell/UPI ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f).testTag("single_prod_price_input"))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = strikePrice, onValueChange = { strikePrice = it }, label = { Text("MRP ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = codPrice, onValueChange = { codPrice = it }, label = { Text("COD ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = gstPct, onValueChange = { gstPct = it }, label = { Text("GST %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = stockQty, onValueChange = { stockQty = it }, label = { Text("Stock Qty") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                if (onGenerateAiDescription != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Product Description",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        FilledTonalButton(
                            onClick = {
                                onGenerateAiDescription(
                                    name,
                                    category,
                                    subcategory,
                                    colourName,
                                    fabricMaterial,
                                    price.toDoubleOrNull() ?: 344.0
                                ) { copy ->
                                    desc = copy.toFormattedProductDescription()
                                }
                            },
                            enabled = aiCopyState !is GeminiUiState.Loading,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("seller_ai_write_desc_btn")
                        ) {
                            if (aiCopyState is GeminiUiState.Loading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Writing...")
                            } else {
                                Icon(
                                    Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("AI Write Description")
                            }
                        }
                    }
                    if (aiCopyState is GeminiUiState.Error) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().testTag("seller_ai_copy_error")
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = aiCopyState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = onClearAiCopyState) { Text("Dismiss") }
                            }
                        }
                    }
                }
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, minLines = 2, modifier = Modifier.fillMaxWidth().testTag("single_prod_desc_input"))

                // Cover + Multi-Photo Carousel Picker
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text("Cover Photo")
                    }
                    FilledTonalButton(
                        onClick = { multiGalleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Gallery (${galleryExtraUris.size})")
                    }
                }
                if (galleryExtraUris.isNotEmpty()) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        galleryExtraUris.forEach { gUri ->
                            GyanviAsyncImage(
                                imageUri = gUri,
                                contentDescription = "Gallery image",
                                maxSizePx = 120,
                                modifier = Modifier.size(52.dp).clip(RoundedCornerShape(8.dp))
                            )
                        }
                    }
                }

                // Inline Color/Style Variants Section
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Add Same / Other Color Variants", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Change colour, size & price for each extra dress", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    FilledTonalButton(
                        onClick = {
                            val nextCol = QUICK_DRESS_COLOURS[(inlineVariants.size + 1) % QUICK_DRESS_COLOURS.size]
                            inlineVariants.add(
                                InlineVariantDraft(
                                    localId = nextInlineId++,
                                    colourName = nextCol,
                                    sizeName = sizeName,
                                    sizeNumber = sizeNumber,
                                    price = price,
                                    strikePrice = strikePrice,
                                    codPrice = codPrice,
                                    stockQty = stockQty,
                                    imageUri = imageUri
                                )
                            )
                        },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("single_add_variant_btn")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Variant")
                    }
                }

                inlineVariants.forEachIndexed { vIdx, v ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Variant #${vIdx + 1}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Row {
                                    TextButton(
                                        onClick = {
                                            pickingVariantIdx = vIdx
                                            variantPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                        }
                                    ) { Text("Photo") }
                                    IconButton(onClick = { inlineVariants.removeAt(vIdx) }, modifier = Modifier.size(40.dp)) {
                                        Icon(Icons.Outlined.Delete, contentDescription = "Remove variant", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                QUICK_DRESS_COLOURS.take(6).forEach { col ->
                                    FilterChip(
                                        selected = v.colourName.equals(col, ignoreCase = true),
                                        onClick = { inlineVariants[vIdx] = v.copy(colourName = col) },
                                        label = { Text(col) }
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(
                                    value = v.colourName,
                                    onValueChange = { inlineVariants[vIdx] = v.copy(colourName = it) },
                                    label = { Text("Color") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("variant_color_input_$vIdx")
                                )
                                OutlinedTextField(
                                    value = v.price,
                                    onValueChange = { inlineVariants[vIdx] = v.copy(price = it.filter { ch -> ch.isDigit() }) },
                                    label = { Text("Price ₹") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("variant_price_input_$vIdx")
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(
                                    value = v.sizeName,
                                    onValueChange = { inlineVariants[vIdx] = v.copy(sizeName = it) },
                                    label = { Text("Sizes") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.4f).testTag("variant_sizes_input_$vIdx")
                                )
                                OutlinedTextField(
                                    value = v.codPrice,
                                    onValueChange = { inlineVariants[vIdx] = v.copy(codPrice = it.filter { ch -> ch.isDigit() }) },
                                    label = { Text("COD ₹") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        val qty = stockQty.toIntOrNull() ?: 20
                        val resolvedPrice = price.toDoubleOrNull() ?: 999.0
                        val resolvedStrike = maxOf(resolvedPrice, strikePrice.toDoubleOrNull() ?: 1499.0)
                        val resolvedCod = maxOf(resolvedPrice, codPrice.toDoubleOrNull() ?: resolvedStrike)
                        val resolvedGroupId = when {
                            variantGroupId.isNotBlank() -> variantGroupId
                            inlineVariants.isNotEmpty() -> "GRP-VAR-${System.currentTimeMillis() % 100000}"
                            else -> ""
                        }
                        val mainProduct = (initial ?: ProductEntity(
                            name = name.trim(),
                            categoryName = category,
                            subcategoryName = subcategory,
                            description = desc.ifBlank { "Sold by $sellerName on Gyanvi Marketplace." },
                            price = resolvedPrice,
                            strikePrice = resolvedStrike
                        )).copy(
                            name = name.trim(),
                            categoryName = category,
                            subcategoryName = subcategory,
                            colourName = colourName.trim().ifBlank { "Classic" },
                            description = desc.ifBlank { "Sold by $sellerName on Gyanvi Marketplace." },
                            sizeName = sizeName,
                            sizeNumber = sizeNumber,
                            sizePriceOverrides = sizePriceOverrides.trim(),
                            brandName = brandName.trim().ifBlank { sellerName },
                            fabricMaterial = fabricMaterial.trim().ifBlank { "Rayon" },
                            weightGrams = weightGrams.toIntOrNull() ?: 450,
                            barcode = barcode.trim(),
                            sku = sku.trim(),
                            hsnCode = hsn.trim().ifBlank { "6204" },
                            costPrice = costPrice.toDoubleOrNull() ?: 0.0,
                            price = resolvedPrice,
                            strikePrice = resolvedStrike,
                            upiOfferPrice = resolvedPrice,
                            codPrice = resolvedCod,
                            variantGroupId = resolvedGroupId,
                            gstPercent = gstPct.toDoubleOrNull() ?: 5.0,
                            stockQty = qty,
                            imageUri = imageUri,
                            extraMediaUris = galleryExtraUris.joinToString("|"),
                            sellerId = sellerId,
                            sellerName = sellerName,
                            approvalStatus = if (isAdmin) "APPROVED" else (initial?.approvalStatus ?: "PENDING"),
                            status = if (qty > 0) "ACTIVE" else "OUT_OF_STOCK"
                        )

                        if (inlineVariants.isNotEmpty() && onSaveWithVariants != null) {
                            val variantProducts = inlineVariants.mapIndexed { idx, v ->
                                val vp = v.price.toDoubleOrNull() ?: resolvedPrice
                                val vs = maxOf(vp, v.strikePrice.toDoubleOrNull() ?: resolvedStrike)
                                val vCod = maxOf(vp, v.codPrice.toDoubleOrNull() ?: vs)
                                val vQty = v.stockQty.toIntOrNull() ?: qty
                                mainProduct.copy(
                                    id = 0,
                                    name = "${mainProduct.name} (${v.colourName.trim()})",
                                    colourName = v.colourName.trim().ifBlank { "Classic" },
                                    sizeName = v.sizeName.ifBlank { sizeName },
                                    sizeNumber = v.sizeNumber.ifBlank { sizeNumber },
                                    price = vp,
                                    strikePrice = vs,
                                    upiOfferPrice = vp,
                                    codPrice = vCod,
                                    stockQty = vQty,
                                    imageUri = v.imageUri.ifBlank { imageUri },
                                    sku = "${mainProduct.sku}-V${idx + 1}",
                                    variantGroupId = resolvedGroupId
                                )
                            }
                            onSaveWithVariants(listOf(mainProduct) + variantProducts)
                        } else {
                            onSave(mainProduct)
                        }
                    }
                },
                modifier = Modifier.testTag("single_prod_submit_btn")
            ) {
                Text(if (inlineVariants.isNotEmpty()) "Publish (${1 + inlineVariants.size})" else "Submit")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
