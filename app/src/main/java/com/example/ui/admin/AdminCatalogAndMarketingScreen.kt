package com.example.ui.admin

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.GyanviViewModel
import com.example.ui.components.GyanviAsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun BulkCatalogImportDialog(
    initialPlatform: String,
    viewModel: GyanviViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var platform by remember { mutableStateOf(initialPlatform) }
    var rawText by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val content = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                    }.getOrNull().orEmpty()
                }
                if (content.isNotBlank()) {
                    rawText = content
                    errorMsg = null
                } else {
                    errorMsg = "Selected file was empty or unreadable"
                }
            }
        }
    }

    val sampleCsv = remember {
        """
        Name,Category,Subcategory,Collection,Price,StrikePrice,Size,Colour,Description,Stock
        "Royal Bandhani Silk Suit",WOMEN,Suits,"Festive Edit",1299,1899,"S, M, L, XL","Rani Pink","Pure Banarasi Bandhani festive kurta set with dupatta",18
        "Pastel Chikankari Kurti",WOMEN,Kurtis,"Casual Comfort",749,1199,"M, L, XXL","Mint Green","Hand-embroidered Lucknowi Chikankari daily wear kurti",25
        """.trimIndent()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Bulk & 3P Catalog Import ($platform)") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Shopify Pay", "Meesho CSV", "Amazon / Custom").forEach { p ->
                        FilterChip(selected = platform == p, onClick = { platform = p }, label = { Text(p) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = {
                            viewModel.importThirdPartyProducts(platform)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("1-Tap Demo Sync") }
                    OutlinedButton(
                        onClick = { rawText = sampleCsv; errorMsg = null },
                        modifier = Modifier.weight(1f)
                    ) { Text("Load Sample CSV") }
                }
                OutlinedButton(
                    onClick = { filePicker.launch(arrayOf("text/*", "application/json", "*/*")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pick CSV / JSON File")
                }
                OutlinedTextField(
                    value = rawText,
                    onValueChange = { rawText = it; errorMsg = null },
                    label = { Text("Paste CSV or JSON Catalog") },
                    placeholder = { Text("Name,Category,Price,Size,Colour,Description...") },
                    minLines = 5,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth().testTag("bulk_import_text_input")
                )
                if (errorMsg != null) {
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (rawText.isBlank()) {
                        errorMsg = "Paste CSV/JSON or tap 1-Tap Demo Sync"
                    } else {
                        viewModel.importCatalogFromText(platform, rawText) { ok, msg ->
                            if (ok) onDismiss() else errorMsg = msg
                        }
                    }
                },
                modifier = Modifier.testTag("bulk_import_submit_btn")
            ) { Text("Import & Sync") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun AdminCategoriesCollectionsTab(viewModel: GyanviViewModel) {
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val subcategories by viewModel.subcategories.collectAsStateWithLifecycle()
    val collections by viewModel.collections.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()

    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var catName by remember { mutableStateOf("") }
    var catImage by remember { mutableStateOf("drawable:img_cat_ethnic") }
    var alsoCollection by remember { mutableStateOf(true) }

    var subParentName by remember { mutableStateOf("") }
    LaunchedEffect(categories) {
        if (subParentName.isBlank() && categories.isNotEmpty()) {
            subParentName = categories.first().name
        }
    }
    var subName by remember { mutableStateOf("") }
    var editingSubcategory by remember { mutableStateOf<SubcategoryEntity?>(null) }
    var colName by remember { mutableStateOf("") }

    var importDialogPlatform by remember { mutableStateOf<String?>(null) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) catImage = uri.toString()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Bulk & Third-Party Product Import
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Bulk & Third-Party Platform Import", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { importDialogPlatform = "Shopify Pay" }, modifier = Modifier.weight(1f)) {
                            Text("Import Shopify Pay")
                        }
                        OutlinedButton(onClick = { importDialogPlatform = "Meesho CSV" }, modifier = Modifier.weight(1f)) {
                            Text("Bulk CSV / 3P Import")
                        }
                    }
                }
            }
        }

        // Add / Edit Category + Thumbnail Image + Collection
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (editingCategory == null) "Create Category + Collection" else "Edit Category",
                        style = MaterialTheme.typography.titleMedium
                    )
                    OutlinedTextField(
                        value = catName,
                        onValueChange = { catName = it },
                        label = { Text("Category Name (e.g. Shoes, Sarees)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (editingCategory == null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = alsoCollection, onCheckedChange = { alsoCollection = it })
                            Text("Also create Collection for this Category")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                            Text("Thumbnail Image")
                        }
                        Button(onClick = {
                            if (catName.isNotBlank()) {
                                val clean = catName.trim()
                                val targetCat = (editingCategory ?: CategoryEntity(name = clean)).copy(
                                    name = clean,
                                    imageUri = catImage,
                                    collectionTag = clean
                                )
                                viewModel.saveCategoryWithOptionalSubcategory(
                                    category = targetCat,
                                    subcategoryName = "",
                                    alsoCollection = editingCategory == null && alsoCollection
                                )
                                catName = ""
                                editingCategory = null
                            }
                        }) { Text(if (editingCategory == null) "+ Add & Submit" else "Update Category") }
                        if (editingCategory != null) {
                            TextButton(onClick = { editingCategory = null; catName = "" }) { Text("Cancel") }
                        }
                    }
                }
            }
        }

        // Subcategory Create / Edit
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (editingSubcategory == null) "Subcategory — Create New" else "Edit Subcategory", style = MaterialTheme.typography.titleMedium)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        categories.forEach { cat ->
                            FilterChip(selected = subParentName == cat.name, onClick = { subParentName = cat.name }, label = { Text(cat.name) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = subName,
                            onValueChange = { subName = it },
                            label = { Text("Subcategory Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            if (subName.isNotBlank()) {
                                val parent = categories.firstOrNull { it.name == subParentName }
                                val target = (editingSubcategory ?: SubcategoryEntity(
                                    categoryId = parent?.id ?: 0L,
                                    categoryName = subParentName.ifBlank { "Ethnic Wear" },
                                    name = subName.trim()
                                )).copy(
                                    categoryId = parent?.id ?: editingSubcategory?.categoryId ?: 0L,
                                    categoryName = subParentName.ifBlank { editingSubcategory?.categoryName ?: "Ethnic Wear" },
                                    name = subName.trim(),
                                    imageUri = parent?.imageUri ?: "drawable:img_cat_ethnic"
                                )
                                viewModel.saveSubcategory(target)
                                subName = ""
                                editingSubcategory = null
                            }
                        }) { Text(if (editingSubcategory == null) "Create New" else "Update") }
                    }
                }
            }
        }

        // Standalone Collection Creator
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Collections (ID, Image, Name, Products, Track)", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = colName, onValueChange = { colName = it }, label = { Text("New Collection Name") }, singleLine = true, modifier = Modifier.weight(1f))
                        Button(onClick = {
                            if (colName.isNotBlank()) {
                                viewModel.saveCollection(CollectionEntity(name = colName.trim(), imageUri = catImage))
                                colName = ""
                            }
                        }) { Text("Create") }
                    }
                }
            }
        }

        items(collections, key = { "col_${it.id}" }) { col ->
            val liveCount = products.count { it.collectionName.equals(col.name, ignoreCase = true) }
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    GyanviAsyncImage(imageUri = col.imageUri, contentDescription = col.name, modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)))
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("#${col.id} • ${col.name}", style = MaterialTheme.typography.titleSmall)
                        Text("Products: $liveCount • Active: ${col.isActive}", style = MaterialTheme.typography.bodyMedium)
                    }
                    OutlinedButton(onClick = { viewModel.notify("Tracking collection '${col.name}' ($liveCount items)") }) { Text("Track") }
                    IconButton(onClick = { viewModel.deleteCollection(col) }) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete collection", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        item { Text("All Categories (${categories.size}) & Subcategories (${subcategories.size})", style = MaterialTheme.typography.titleMedium) }
        items(categories, key = { "cat_${it.id}" }) { cat ->
            val catSubs = subcategories.filter { it.categoryName == cat.name }
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GyanviAsyncImage(imageUri = cat.imageUri, contentDescription = cat.name, modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cat.name, style = MaterialTheme.typography.titleSmall)
                            Text(catSubs.joinToString(", ") { it.name }.ifBlank { "No subcategories" }, style = MaterialTheme.typography.bodyMedium)
                        }
                        IconButton(onClick = {
                            editingCategory = cat
                            catName = cat.name
                            catImage = cat.imageUri
                        }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit category")
                        }
                        IconButton(onClick = { viewModel.deleteCategory(cat) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete category", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                    if (catSubs.isNotEmpty()) {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            catSubs.forEach { sub ->
                                InputChip(
                                    selected = editingSubcategory?.id == sub.id,
                                    onClick = {
                                        editingSubcategory = sub
                                        subParentName = sub.categoryName
                                        subName = sub.name
                                    },
                                    label = { Text("${sub.name} (Edit)") },
                                    trailingIcon = {
                                        IconButton(onClick = { viewModel.deleteSubcategory(sub) }, modifier = Modifier.size(28.dp)) {
                                            Icon(Icons.Outlined.Delete, contentDescription = "Delete subcategory", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    importDialogPlatform?.let { plat ->
        BulkCatalogImportDialog(
            initialPlatform = plat,
            viewModel = viewModel,
            onDismiss = { importDialogPlatform = null }
        )
    }
}

@Composable
fun AdminBannersCouponsTab(viewModel: GyanviViewModel) {
    val banners by viewModel.banners.collectAsStateWithLifecycle()
    val coupons by viewModel.coupons.collectAsStateWithLifecycle()
    val collections by viewModel.collections.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()

    // Banner form
    var editingBanner by remember { mutableStateOf<BannerEntity?>(null) }
    var bTitle by remember { mutableStateOf("") }
    var bSub by remember { mutableStateOf("") }
    var bType by remember { mutableStateOf("SLIDER") }
    var bRedirectType by remember { mutableStateOf("COLLECTION") }
    var bTarget by remember { mutableStateOf("Festive Edit") }
    var bImg by remember { mutableStateOf("drawable:img_hero_festive") }
    var bMobileImg by remember { mutableStateOf("drawable:img_hero_festive") }
    var bActive by remember { mutableStateOf(true) }

    // Coupon form
    var editingCoupon by remember { mutableStateOf<CouponEntity?>(null) }
    var cCode by remember { mutableStateOf("") }
    var cCollection by remember { mutableStateOf("ALL") }
    var cType by remember { mutableStateOf("PERCENT") }
    var cValue by remember { mutableStateOf("15") }
    var cStart by remember { mutableStateOf("2026-01-01") }
    var cEnd by remember { mutableStateOf("2026-12-31") }
    var cMsg by remember { mutableStateOf("Exclusive Boutique Discount") }

    val bannerPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            bImg = uri.toString()
            if (bMobileImg.startsWith("drawable:")) bMobileImg = uri.toString()
        }
    }
    val mobileBannerPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) bMobileImg = uri.toString()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Add / Edit Banner
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (editingBanner == null) "Add New Banner (Header / Slider / Desktop / Mobile / Separator / Top Picks)" else "Edit Banner",
                        style = MaterialTheme.typography.titleMedium
                    )
                    OutlinedTextField(value = bTitle, onValueChange = { bTitle = it }, label = { Text("Banner Title") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = bSub, onValueChange = { bSub = it }, label = { Text("Subtitle") }, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("HEADER", "SLIDER", "SEPARATOR", "DESKTOP", "MOBILE", "COLLECTION", "TOP_PICKS").forEach { t ->
                            FilterChip(selected = bType == t, onClick = { bType = t }, label = { Text(t) })
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("COLLECTION", "CATEGORY", "PRODUCT", "URL").forEach { rt ->
                            FilterChip(selected = bRedirectType == rt, onClick = { bRedirectType = rt }, label = { Text("Redirect: $rt") })
                        }
                    }
                    val targetSuggestions = remember(bRedirectType, collections, categories, products) {
                        when (bRedirectType) {
                            "COLLECTION" -> collections.map { it.name }
                            "CATEGORY" -> categories.map { it.name }
                            "PRODUCT" -> products.take(10).map { it.name }
                            else -> emptyList()
                        }
                    }
                    if (targetSuggestions.isNotEmpty()) {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            targetSuggestions.forEach { tgt ->
                                FilterChip(selected = bTarget == tgt, onClick = { bTarget = tgt }, label = { Text(tgt.take(20)) })
                            }
                        }
                    }
                    OutlinedTextField(value = bTarget, onValueChange = { bTarget = it }, label = { Text("Redirect Target (Collection/Category/Product/URL)") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            GyanviAsyncImage(imageUri = bImg, contentDescription = "Desktop banner preview", modifier = Modifier.size(64.dp).clip(RoundedCornerShape(8.dp)))
                            Text("Desktop", style = MaterialTheme.typography.labelSmall)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            GyanviAsyncImage(imageUri = bMobileImg.ifBlank { bImg }, contentDescription = "Mobile banner preview", modifier = Modifier.size(64.dp).clip(RoundedCornerShape(8.dp)))
                            Text("Mobile", style = MaterialTheme.typography.labelSmall)
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedButton(onClick = { bannerPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.fillMaxWidth()) {
                                Text("Desktop Image")
                            }
                            OutlinedButton(onClick = { mobileBannerPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.fillMaxWidth()) {
                                Text("Mobile Image")
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Active on App & Website")
                        Switch(checked = bActive, onCheckedChange = { bActive = it })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(onClick = {
                            if (bTitle.isNotBlank()) {
                                val target = (editingBanner ?: BannerEntity(title = bTitle, imageUri = bImg)).copy(
                                    title = bTitle.trim(),
                                    subtitle = bSub.trim(),
                                    imageUri = bImg,
                                    mobileImageUri = bMobileImg.ifBlank { bImg },
                                    bannerType = bType,
                                    redirectType = bRedirectType,
                                    redirectTarget = bTarget.trim(),
                                    isActive = bActive
                                )
                                viewModel.saveBanner(target)
                                bTitle = ""; bSub = ""; editingBanner = null
                            }
                        }) { Text(if (editingBanner == null) "Publish Banner" else "Update Banner") }
                        if (editingBanner != null) {
                            TextButton(onClick = { editingBanner = null; bTitle = ""; bSub = "" }) { Text("Cancel") }
                        }
                    }
                }
            }
        }

        items(banners, key = { "ban_${it.id}" }) { ban ->
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    GyanviAsyncImage(imageUri = ban.imageUri, contentDescription = ban.title, modifier = Modifier.size(54.dp).clip(RoundedCornerShape(8.dp)))
                    if (ban.mobileImageUri.isNotBlank() && ban.mobileImageUri != ban.imageUri) {
                        Spacer(Modifier.width(4.dp))
                        GyanviAsyncImage(imageUri = ban.mobileImageUri, contentDescription = "${ban.title} mobile", modifier = Modifier.size(40.dp, 54.dp).clip(RoundedCornerShape(6.dp)))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${ban.bannerType} • ${ban.title}", style = MaterialTheme.typography.titleSmall)
                        Text("Redirects to ${ban.redirectType}: ${ban.redirectTarget}", style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(checked = ban.isActive, onCheckedChange = { viewModel.saveBanner(ban.copy(isActive = it)) })
                    IconButton(onClick = {
                        editingBanner = ban
                        bTitle = ban.title; bSub = ban.subtitle; bType = ban.bannerType
                        bRedirectType = ban.redirectType; bTarget = ban.redirectTarget
                        bImg = ban.imageUri; bMobileImg = ban.resolvedMobileImage(); bActive = ban.isActive
                    }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit banner")
                    }
                    IconButton(onClick = { viewModel.deleteBanner(ban) }) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete banner", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        // Create / Edit Coupon
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (editingCoupon == null) "Create Coupon Code" else "Edit Coupon Code", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = cCode, onValueChange = { cCode = it.uppercase() }, label = { Text("Coupon Code Name") }, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = cCollection == "ALL", onClick = { cCollection = "ALL" }, label = { Text("ALL") })
                        collections.forEach { col ->
                            FilterChip(selected = cCollection == col.name, onClick = { cCollection = col.name }, label = { Text(col.name) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = cType == "PERCENT", onClick = { cType = "PERCENT" }, label = { Text("Percentage %") })
                        FilterChip(selected = cType == "AMOUNT", onClick = { cType = "AMOUNT" }, label = { Text("Flat Amount ₹") })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = cValue, onValueChange = { cValue = it }, label = { Text("Discount Value") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = cStart, onValueChange = { cStart = it }, label = { Text("Start Date") }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = cEnd, onValueChange = { cEnd = it }, label = { Text("Valid To") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = cMsg, onValueChange = { cMsg = it }, label = { Text("Message") }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            if (cCode.isNotBlank()) {
                                val discVal = cValue.toDoubleOrNull() ?: 10.0
                                val target = (editingCoupon ?: CouponEntity(code = cCode.trim(), discountValue = discVal)).copy(
                                    code = cCode.trim(),
                                    collectionName = cCollection,
                                    discountType = cType,
                                    discountValue = discVal,
                                    startDate = cStart,
                                    validTo = cEnd,
                                    message = cMsg
                                )
                                viewModel.saveCoupon(target)
                                cCode = ""; editingCoupon = null
                            }
                        }) { Text(if (editingCoupon == null) "Create Coupon" else "Update Coupon") }
                        if (editingCoupon != null) {
                            TextButton(onClick = { editingCoupon = null; cCode = "" }) { Text("Cancel") }
                        }
                    }
                }
            }
        }

        items(coupons, key = { "cpn_${it.id}" }) { cpn ->
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${cpn.code} (${cpn.discountValue.toInt()} ${cpn.discountType})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${cpn.collectionName} • ${cpn.startDate} to ${cpn.validTo} • ${cpn.message}", style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(checked = cpn.isActive, onCheckedChange = { viewModel.saveCoupon(cpn.copy(isActive = it)) })
                    IconButton(onClick = {
                        editingCoupon = cpn
                        cCode = cpn.code; cCollection = cpn.collectionName; cType = cpn.discountType
                        cValue = cpn.discountValue.toInt().toString(); cStart = cpn.startDate; cEnd = cpn.validTo; cMsg = cpn.message
                    }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit coupon")
                    }
                    IconButton(onClick = { viewModel.deleteCoupon(cpn) }) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete coupon", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}
