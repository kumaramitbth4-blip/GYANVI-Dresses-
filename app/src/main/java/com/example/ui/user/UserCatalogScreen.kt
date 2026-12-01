package com.example.ui.user

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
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
import com.example.ui.ProductSort
import com.example.ui.components.GyanviAsyncImage
import com.example.ui.components.ProductShowcaseCard
import com.example.util.ShareAndExportUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun UserCatalogScreen(
    viewModel: GyanviViewModel,
    onProductClick: (ProductEntity) -> Unit,
    onShareWhatsApp: (ProductEntity) -> Unit,
    onEnquiryProduct: (ProductEntity) -> Unit,
    onQuickAdd: (ProductEntity) -> Unit,
    onOpenCategoriesAll: () -> Unit
) {
    val products by viewModel.products.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val subcategories by viewModel.subcategories.collectAsStateWithLifecycle()
    val collections by viewModel.collections.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategoryFilter.collectAsStateWithLifecycle()
    val selectedSubcategory by viewModel.selectedSubcategoryFilter.collectAsStateWithLifecycle()
    val selectedCollection by viewModel.selectedCollectionFilter.collectAsStateWithLifecycle()
    val selectedSize by viewModel.selectedSizeFilter.collectAsStateWithLifecycle()
    val codOnly by viewModel.codOnlyFilter.collectAsStateWithLifecycle()
    val sortOption by viewModel.productSort.collectAsStateWithLifecycle()
    val settings by viewModel.storeSettings.collectAsStateWithLifecycle()
    val wishlistedIds by viewModel.wishlistedProductIds.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var showFilterSheet by remember { mutableStateOf(false) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(emptySet<Long>()) }
    var showBatchDialog by remember { mutableStateOf(false) }

    val filteredProducts = remember(
        products, searchQuery, selectedCategory, selectedSubcategory,
        selectedCollection, selectedSize, codOnly, sortOption
    ) {
        products
            .filter { it.status == "ACTIVE" }
            .filter { p ->
                searchQuery.isBlank() ||
                    p.name.contains(searchQuery, ignoreCase = true) ||
                    p.categoryName.contains(searchQuery, ignoreCase = true) ||
                    p.subcategoryName.contains(searchQuery, ignoreCase = true) ||
                    p.colourName.contains(searchQuery, ignoreCase = true) ||
                    p.description.contains(searchQuery, ignoreCase = true)
            }
            .filter { p -> selectedCategory == "ALL" || p.categoryName == selectedCategory }
            .filter { p -> selectedSubcategory == "ALL" || p.subcategoryName == selectedSubcategory }
            .filter { p -> selectedCollection == "ALL" || p.collectionName == selectedCollection }
            .filter { p -> selectedSize == "ALL" || p.sizeName.contains(selectedSize, ignoreCase = true) || p.sizeNumber.contains(selectedSize, ignoreCase = true) }
            .filter { p -> !codOnly || p.codEligible }
            .let { list ->
                when (sortOption) {
                    ProductSort.NEWEST -> list.sortedByDescending { it.id }
                    ProductSort.PRICE_LOW_HIGH -> list.sortedBy { it.price }
                    ProductSort.PRICE_HIGH_LOW -> list.sortedByDescending { it.price }
                    ProductSort.TOP_RATED -> list.sortedByDescending { it.rating }
                }
            }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Search Bar + Filter + Categories button
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.searchQuery.value = it },
                placeholder = { Text("Search dresses, kurtis, size, colour...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = "Search") },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { viewModel.searchQuery.value = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("catalog_search_input")
            )

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = { showFilterSheet = true },
                    modifier = Modifier.heightIn(min = 42.dp).testTag("catalog_filter_button")
                ) {
                    Icon(Icons.Outlined.FilterList, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Filter")
                }

                OutlinedButton(
                    onClick = onOpenCategoriesAll,
                    modifier = Modifier.heightIn(min = 42.dp)
                ) {
                    Icon(Icons.Outlined.Category, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Categories")
                }

                FilterChip(
                    selected = selectionMode,
                    onClick = {
                        selectionMode = !selectionMode
                        if (!selectionMode) selectedIds = emptySet()
                    },
                    label = { Text(if (selectionMode) "Selecting (${selectedIds.size})" else "Multi-Select") },
                    leadingIcon = {
                        Icon(
                            if (selectionMode) Icons.Filled.Checklist else Icons.Outlined.Checklist,
                            contentDescription = "Multi-select products",
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier.testTag("catalog_multiselect_btn")
                )

                if (selectionMode) {
                    val allFilteredIds = filteredProducts.map { it.id }.toSet()
                    val allSelected = allFilteredIds.isNotEmpty() && allFilteredIds.all { it in selectedIds }
                    TextButton(
                        onClick = {
                            selectedIds = if (allSelected) emptySet() else allFilteredIds
                        },
                        modifier = Modifier.testTag("catalog_select_all_btn")
                    ) {
                        Text(if (allSelected) "Clear All" else "Select All")
                    }
                }

                if (selectedCategory != "ALL" || selectedCollection != "ALL" || codOnly || selectedSize != "ALL") {
                    TextButton(onClick = { viewModel.clearFilters() }) {
                        Text("Reset")
                    }
                }
            }

            // Sort By Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProductSort.entries.forEach { sort ->
                    val label = when (sort) {
                        ProductSort.NEWEST -> "Newest"
                        ProductSort.PRICE_LOW_HIGH -> "Price: Low-High"
                        ProductSort.PRICE_HIGH_LOW -> "Price: High-Low"
                        ProductSort.TOP_RATED -> "Top Rated"
                    }
                    FilterChip(
                        selected = sortOption == sort,
                        onClick = { viewModel.productSort.value = sort },
                        label = { Text(label) }
                    )
                }
            }

            // Active Filter Pills
            if (selectedCategory != "ALL" || selectedSubcategory != "ALL" || selectedCollection != "ALL" || selectedSize != "ALL" || codOnly) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (selectedCategory != "ALL") {
                        InputChip(selected = true, onClick = { viewModel.selectedCategoryFilter.value = "ALL" }, label = { Text("Cat: $selectedCategory ✕") })
                    }
                    if (selectedSubcategory != "ALL") {
                        InputChip(selected = true, onClick = { viewModel.selectedSubcategoryFilter.value = "ALL" }, label = { Text("Sub: $selectedSubcategory ✕") })
                    }
                    if (selectedCollection != "ALL") {
                        InputChip(selected = true, onClick = { viewModel.selectedCollectionFilter.value = "ALL" }, label = { Text("Col: $selectedCollection ✕") })
                    }
                    if (selectedSize != "ALL") {
                        InputChip(selected = true, onClick = { viewModel.selectedSizeFilter.value = "ALL" }, label = { Text("Size: $selectedSize ✕") })
                    }
                    if (codOnly) {
                        InputChip(selected = true, onClick = { viewModel.codOnlyFilter.value = false }, label = { Text("COD Only ✕") })
                    }
                }
            }
        }

        if (filteredProducts.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Outlined.Checkroom, contentDescription = null, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(10.dp))
                    Text("No dresses match your filters", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { viewModel.clearFilters() }) {
                        Text("Show All Dresses")
                    }
                }
            }
        } else {
            val chunkedProducts = remember(filteredProducts) { filteredProducts.chunked(2) }
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(chunkedProducts, key = { pair -> pair.first().id }) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { prod ->
                            val isSelected = prod.id in selectedIds
                            ProductShowcaseCard(
                                product = prod,
                                compact = settings.compactCards,
                                isWishlisted = prod.id in wishlistedIds,
                                selectionMode = selectionMode,
                                isSelected = isSelected,
                                onToggleSelect = {
                                    selectedIds = if (isSelected) selectedIds - prod.id else selectedIds + prod.id
                                },
                                onLongClick = {
                                    if (!selectionMode) {
                                        selectionMode = true
                                        selectedIds = setOf(prod.id)
                                    } else {
                                        selectedIds = if (isSelected) selectedIds - prod.id else selectedIds + prod.id
                                    }
                                },
                                onToggleWishlist = { viewModel.toggleWishlist(prod) },
                                onClick = { onProductClick(prod) },
                                onShareWhatsApp = { onShareWhatsApp(prod) },
                                onQuickEnquiry = { onEnquiryProduct(prod) },
                                onQuickAdd = { onQuickAdd(prod) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            if (selectionMode) {
                val chosenProducts = remember(filteredProducts, selectedIds) {
                    filteredProducts.filter { it.id in selectedIds }
                }
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth().testTag("catalog_batch_bar")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${chosenProducts.size} selected (with Description)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(
                                onClick = { showBatchDialog = true },
                                enabled = chosenProducts.isNotEmpty(),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.testTag("batch_desc_preview_btn")
                            ) {
                                Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("View / Edit Desc")
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (chosenProducts.isEmpty()) {
                                        viewModel.notify("Tap dresses above to select")
                                    } else {
                                        coroutineScope.launch {
                                            val count = ShareAndExportUtils.saveMultipleProductsToGalleryAsync(
                                                context = context,
                                                products = chosenProducts,
                                                includeTextAsImage = currentUser?.includeTextAsImage ?: true
                                            )
                                            ShareAndExportUtils.copyToClipboard(
                                                context,
                                                "Gyanvi Dresses Description",
                                                ShareAndExportUtils.buildBatchShareText(chosenProducts)
                                            )
                                            viewModel.notify("Saved $count dress photos with description to Gallery & copied caption!")
                                        }
                                    }
                                },
                                enabled = chosenProducts.isNotEmpty(),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("batch_gallery_btn")
                            ) {
                                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Gallery")
                            }
                            Button(
                                onClick = {
                                    if (chosenProducts.isNotEmpty()) {
                                        coroutineScope.launch {
                                            ShareAndExportUtils.shareMultipleProductsAsync(
                                                context = context,
                                                products = chosenProducts,
                                                preferWhatsApp = true,
                                                includeTextAsImage = currentUser?.includeTextAsImage ?: true
                                            )
                                            viewModel.recordBatchProductShare(chosenProducts, "WhatsApp Batch")
                                        }
                                    }
                                },
                                enabled = chosenProducts.isNotEmpty(),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("batch_share_btn")
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Share All")
                            }
                        }
                    }
                }

                if (showBatchDialog && chosenProducts.isNotEmpty()) {
                    BatchCatalogActionDialog(
                        selectedProducts = chosenProducts,
                        initialIncludeDescOnImage = currentUser?.includeTextAsImage ?: true,
                        onGallerySaved = { count, _ ->
                            viewModel.notify("Saved $count dress photos with description to Gallery & copied caption!")
                        },
                        onShareCompleted = { shared ->
                            viewModel.recordBatchProductShare(shared, "WhatsApp Batch")
                        },
                        onDismiss = { showBatchDialog = false }
                    )
                }
            }
        }
    }

    if (showFilterSheet) {
        AlertDialog(
            onDismissRequest = { showFilterSheet = false },
            title = { Text("Filter Dresses") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Category", style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = selectedCategory == "ALL", onClick = { viewModel.selectedCategoryFilter.value = "ALL" }, label = { Text("All") })
                        categories.forEach { cat ->
                            FilterChip(selected = selectedCategory == cat.name, onClick = { viewModel.selectedCategoryFilter.value = cat.name }, label = { Text(cat.name) })
                        }
                    }

                    Text("Subcategory", style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = selectedSubcategory == "ALL", onClick = { viewModel.selectedSubcategoryFilter.value = "ALL" }, label = { Text("All") })
                        subcategories.forEach { sub ->
                            FilterChip(selected = selectedSubcategory == sub.name, onClick = { viewModel.selectedSubcategoryFilter.value = sub.name }, label = { Text(sub.name) })
                        }
                    }

                    Text("Collection", style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = selectedCollection == "ALL", onClick = { viewModel.selectedCollectionFilter.value = "ALL" }, label = { Text("All") })
                        collections.forEach { col ->
                            FilterChip(selected = selectedCollection == col.name, onClick = { viewModel.selectedCollectionFilter.value = col.name }, label = { Text(col.name) })
                        }
                    }

                    Text("Size Name / Number", style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("ALL", "XS", "S", "M", "L", "XL", "XXL", "38", "40").forEach { sz ->
                            FilterChip(selected = selectedSize == sz, onClick = { viewModel.selectedSizeFilter.value = sz }, label = { Text(sz) })
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = codOnly, onCheckedChange = { viewModel.codOnlyFilter.value = it })
                        Text("COD Eligible Only")
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showFilterSheet = false }) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.clearFilters(); showFilterSheet = false }) { Text("Reset") }
            }
        )
    }
}

@Composable
fun CategoriesViewAllScreen(
    viewModel: GyanviViewModel,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onSelectCategory: (String, String?) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val subcategories by viewModel.subcategories.collectAsStateWithLifecycle()

    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var catName by remember { mutableStateOf("") }
    var catNameError by remember { mutableStateOf<String?>(null) }
    var catImage by remember { mutableStateOf("drawable:img_cat_ethnic") }
    var subName by remember { mutableStateOf("") }
    var selectedParentCat by remember { mutableStateOf<CategoryEntity?>(null) }
    var showImageSourceDialog by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                catImage = withContext(Dispatchers.IO) {
                    ShareAndExportUtils.persistPickedMedia(context.applicationContext, uri, "cat_img", "jpg")
                }
                viewModel.notify("Category image selected!")
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 2.dp,
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Text(
                        text = "Categories & Subcategories",
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Quick Add / Edit / Submit Category & Subcategory Box
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            if (editingCategory == null) "Add Category & Subcategory" else "Edit Category",
                            style = MaterialTheme.typography.titleMedium
                        )
                        OutlinedTextField(
                            value = catName,
                            onValueChange = { catName = it; catNameError = null },
                            label = { Text("Category Name (e.g. Shoes, Ethnic Wear)") },
                            isError = catNameError != null,
                            supportingText = catNameError?.let { err -> { Text(err) } },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("cat_editor_name_input")
                        )
                        OutlinedTextField(
                            value = subName,
                            onValueChange = { subName = it },
                            label = { Text("Subcategory Name (Optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("cat_editor_sub_input")
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GyanviAsyncImage(
                                imageUri = catImage,
                                contentDescription = "Selected category image",
                                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp))
                            )
                            OutlinedButton(onClick = { showImageSourceDialog = true }) {
                                Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Set Image")
                            }
                            Button(
                                onClick = {
                                    if (catName.isBlank()) {
                                        catNameError = "Please enter a category name"
                                    } else {
                                        val saved = (editingCategory ?: CategoryEntity(name = catName.trim())).copy(
                                            name = catName.trim(),
                                            imageUri = catImage
                                        )
                                        viewModel.saveCategoryWithOptionalSubcategory(saved, subName)
                                        catName = ""
                                        subName = ""
                                        catNameError = null
                                        editingCategory = null
                                    }
                                },
                                modifier = Modifier.testTag("cat_editor_submit_btn")
                            ) {
                                Text(if (editingCategory == null) "+ Add & Submit" else "Update")
                            }
                            if (editingCategory != null) {
                                TextButton(onClick = {
                                    editingCategory = null
                                    catName = ""
                                    subName = ""
                                    catNameError = null
                                }) { Text("Cancel") }
                            }
                        }
                    }
                }
            }

            items(categories, key = { it.id }) { cat ->
                val catSubs = remember(subcategories, cat.id, cat.name) {
                    subcategories.filter {
                        it.categoryId == cat.id || it.categoryName.equals(cat.name, ignoreCase = true)
                    }
                }
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            GyanviAsyncImage(
                                imageUri = cat.imageUri,
                                contentDescription = cat.name,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cat.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("${catSubs.size} subcategories", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = {
                                editingCategory = cat
                                catName = cat.name
                                catImage = cat.imageUri
                                catNameError = null
                            }) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Change category")
                            }
                            IconButton(onClick = { viewModel.deleteCategory(cat) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Delete category", tint = MaterialTheme.colorScheme.error)
                            }
                        }

                        if (catSubs.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                catSubs.forEach { sub ->
                                    InputChip(
                                        selected = false,
                                        onClick = { onSelectCategory(cat.name, sub.name) },
                                        label = { Text(sub.name) },
                                        trailingIcon = {
                                            IconButton(onClick = { viewModel.deleteSubcategory(sub) }, modifier = Modifier.size(28.dp)) {
                                                Icon(Icons.Filled.Close, contentDescription = "Delete subcategory", modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(onClick = { onSelectCategory(cat.name, null) }) {
                                Text("Browse ${cat.name}")
                            }
                            OutlinedButton(onClick = { selectedParentCat = cat }) {
                                Text("+ Subcategory")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showImageSourceDialog) {
        val studioPresets = listOf(
            "Ethnic Silk" to "drawable:img_cat_ethnic",
            "Kurti Studio" to "drawable:img_hero_kurti",
            "Festive Gown" to "drawable:img_hero_festive",
            "Kids Couture" to "drawable:img_cat_kids",
            "Brand Crest" to "drawable:img_gyanvi_logo"
        )
        AlertDialog(
            onDismissRequest = { showImageSourceDialog = false },
            title = { Text("Choose Category Image") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            showImageSourceDialog = false
                            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Pick from Device Gallery")
                    }
                    Text("Or select a Studio Image:", style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        studioPresets.forEach { (label, uri) ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable {
                                    catImage = uri
                                    showImageSourceDialog = false
                                    viewModel.notify("Selected '$label' image")
                                }
                            ) {
                                GyanviAsyncImage(
                                    imageUri = uri,
                                    contentDescription = label,
                                    modifier = Modifier.size(58.dp).clip(RoundedCornerShape(10.dp))
                                )
                                Text(label, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showImageSourceDialog = false }) { Text("Close") }
            }
        )
    }

    selectedParentCat?.let { parent ->
        var newSub by remember(parent.id) { mutableStateOf("") }
        var subError by remember(parent.id) { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { selectedParentCat = null },
            title = { Text("Add Subcategory to ${parent.name}") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    OutlinedTextField(
                        value = newSub,
                        onValueChange = { newSub = it; subError = null },
                        label = { Text("Subcategory Name") },
                        isError = subError != null,
                        supportingText = subError?.let { err -> { Text(err) } },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("add_sub_dialog_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newSub.isBlank()) {
                            subError = "Please enter subcategory name"
                        } else {
                            viewModel.saveSubcategory(
                                SubcategoryEntity(
                                    categoryId = parent.id,
                                    categoryName = parent.name,
                                    name = newSub.trim(),
                                    imageUri = parent.imageUri
                                )
                            )
                            selectedParentCat = null
                        }
                    },
                    modifier = Modifier.testTag("add_sub_dialog_save")
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { selectedParentCat = null }) { Text("Cancel") } }
        )
    }
}
