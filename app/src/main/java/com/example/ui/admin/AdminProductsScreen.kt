package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ProductEntity
import com.example.ui.GyanviViewModel
import com.example.ui.components.GyanviAsyncImage
import com.example.ui.theme.SuccessGreen

@Composable
fun AdminProductsScreen(viewModel: GyanviViewModel) {
    val products by viewModel.products.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val subcategories by viewModel.subcategories.collectAsStateWithLifecycle()
    val collections by viewModel.collections.collectAsStateWithLifecycle()
    val aiCopyState by viewModel.geminiCopyState.collectAsStateWithLifecycle()

    var statusTab by remember { mutableStateOf("ALL") }
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var showAddForm by remember { mutableStateOf(false) }
    var showMultiUpload by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    val existingGroups = remember(products) {
        products.filter { it.variantGroupId.isNotBlank() }
            .distinctBy { it.variantGroupId }
            .map { it.variantGroupId to it.name }
    }

    val statusCounts = remember(products) { products.groupingBy { it.status }.eachCount() }
    val filtered = remember(products, statusTab) {
        if (statusTab == "ALL") products else products.filter { it.status == statusTab }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { editingProduct = null; showAddForm = true },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_add_product_btn")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add Single", maxLines = 1)
            }
            FilledTonalButton(
                onClick = { showMultiUpload = true },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_multi_upload_btn")
            ) {
                Icon(Icons.Outlined.LibraryAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Multi-Upload", maxLines = 1)
            }
            OutlinedButton(
                onClick = { showImportDialog = true },
                modifier = Modifier.heightIn(min = 48.dp).testTag("admin_import_products_btn")
            ) {
                Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Import", maxLines = 1)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("ALL", "ACTIVE", "INACTIVE", "OUT_OF_STOCK").forEach { tab ->
                val count = if (tab == "ALL") products.size else (statusCounts[tab] ?: 0)
                FilterChip(
                    selected = statusTab == tab,
                    onClick = { statusTab = tab },
                    label = { Text("${tab.replace("_", " ")} ($count)") }
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(filtered, key = { it.id }) { prod ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            GyanviAsyncImage(
                                imageUri = prod.imageUri,
                                contentDescription = prod.name,
                                modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(prod.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${prod.categoryName} > ${prod.subcategoryName} • Seller: ${prod.sellerName}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Text("₹${prod.price.toInt()} (MRP ₹${prod.strikePrice.toInt()} • Cost ₹${prod.costPrice.toInt()} • GST ${prod.gstPercent.toInt()}%) • Stock: ${prod.stockQty} • ${prod.approvalStatus}", style = MaterialTheme.typography.bodySmall)
                            }
                            Switch(
                                checked = prod.status == "ACTIVE",
                                onCheckedChange = { on ->
                                    val newStock = if (on && prod.stockQty <= 0) 10 else prod.stockQty
                                    viewModel.saveProduct(prod.copy(status = if (on) "ACTIVE" else "INACTIVE", stockQty = newStock))
                                }
                            )
                        }

                        // Active product metrics: Orders, Quantity, Return, Revenue
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                MetricMini("Orders", "${prod.ordersCount}")
                                MetricMini("Qty", "${prod.stockQty}")
                                MetricMini("Return", "${prod.returnsCount}")
                                MetricMini("Revenue", "₹${prod.revenueTotal.toInt()}")
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { editingProduct = prod; showAddForm = true },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Edit")
                            }
                            OutlinedButton(
                                onClick = { viewModel.saveProduct(prod.copy(status = "OUT_OF_STOCK", stockQty = 0)) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Out of Stock")
                            }
                            IconButton(onClick = { viewModel.deleteProduct(prod) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Delete product", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddForm) {
        com.example.ui.seller.SellerProductEditorDialog(
            initial = editingProduct,
            categories = (categories.map { it.name } + listOf("WOMEN", "MEN", "GIRLS", "BOYS", "KIDS", "FOOTWEAR", "ACCESSORIES", "OTHER CATEGORIES")).distinct(),
            existingGroups = existingGroups,
            sellerId = editingProduct?.sellerId ?: 1L,
            sellerName = editingProduct?.sellerName ?: "GYANVI DRESSES",
            isAdmin = true,
            onDismiss = { showAddForm = false },
            onSave = { product ->
                viewModel.saveProduct(product)
                showAddForm = false
            },
            onSaveWithVariants = { allVariants ->
                viewModel.saveMultipleProducts(allVariants, "Admin Variants")
                showAddForm = false
            },
            aiCopyState = aiCopyState,
            onGenerateAiDescription = { n, cat, sub, col, fab, pr, onApplied ->
                viewModel.generateAiProductCopy(n, cat, sub, col, fab, pr, onApplied)
            },
            onClearAiCopyState = { viewModel.resetGeminiCopyState() }
        )
    }

    if (showMultiUpload) {
        com.example.ui.seller.MultiProductUploadDialog(
            categories = (categories.map { it.name } + listOf("WOMEN", "MEN", "GIRLS", "BOYS", "KIDS", "FOOTWEAR", "ACCESSORIES", "OTHER CATEGORIES")).distinct(),
            existingGroups = existingGroups,
            sellerId = 1L,
            sellerName = "GYANVI DRESSES",
            isAdmin = true,
            onDismiss = { showMultiUpload = false },
            onPublishAll = { batch ->
                viewModel.saveMultipleProducts(batch, "Admin Multi-Upload")
                showMultiUpload = false
            }
        )
    }

    if (showImportDialog) {
        BulkCatalogImportDialog(
            initialPlatform = "Shopify Pay",
            viewModel = viewModel,
            onDismiss = { showImportDialog = false }
        )
    }
}

@Composable
private fun MetricMini(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = SuccessGreen)
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}
