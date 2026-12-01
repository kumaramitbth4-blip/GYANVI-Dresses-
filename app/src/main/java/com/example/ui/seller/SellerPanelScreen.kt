package com.example.ui.seller

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.OrderEntity
import com.example.data.ProductEntity
import com.example.data.SellerProfileEntity
import com.example.ui.GyanviViewModel
import com.example.ui.components.GyanviAsyncImage
import com.example.ui.components.LiveRouteMapCanvas
import com.example.ui.components.OrderStage12Stepper
import com.example.ui.theme.SuccessGreen

private enum class SellerTab(val label: String) {
    OVERVIEW("Dashboard"),
    INVENTORY("Products"),
    ORDERS("Orders"),
    RETURNS("Returns"),
    KYC_PAYOUTS("KYC & Bank")
}

@Composable
fun SellerPanelScreen(viewModel: GyanviViewModel) {
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val mySeller by viewModel.mySellerProfile.collectAsStateWithLifecycle()
    val allSellers by viewModel.sellerProfiles.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val allOrders by viewModel.allOrders.collectAsStateWithLifecycle()
    val allTrackingEvents by viewModel.allTrackingEvents.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val allReturnTickets by viewModel.allReturnTickets.collectAsStateWithLifecycle()
    val allSellerClaims by viewModel.allSellerReturnClaims.collectAsStateWithLifecycle()
    val aiCopyState by viewModel.geminiCopyState.collectAsStateWithLifecycle()

    val activeSeller = remember(mySeller, allSellers) {
        mySeller ?: allSellers.firstOrNull()
    }
    val sellerId = activeSeller?.id ?: 1L
    val sellerProducts = remember(products, sellerId) {
        val own = products.filter { it.sellerId == sellerId }
        own.ifEmpty { products }
    }
    val sellerOrders = remember(allOrders, sellerId) {
        val own = allOrders.filter { it.sellerId == sellerId }
        own.ifEmpty { allOrders }
    }

    var selectedTab by remember { mutableStateOf(SellerTab.OVERVIEW) }
    var showAddProduct by remember { mutableStateOf(false) }
    var showMultiUpload by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var inspectingOrder by remember { mutableStateOf<OrderEntity?>(null) }

    val existingGroups = remember(products) {
        products.filter { it.variantGroupId.isNotBlank() }
            .distinctBy { it.variantGroupId }
            .map { it.variantGroupId to it.name }
    }

    Column(modifier = Modifier.fillMaxSize().testTag("seller_panel_root")) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SellerTab.entries.forEach { tab ->
                FilterChip(
                    selected = selectedTab == tab,
                    onClick = { selectedTab = tab },
                    label = { Text(tab.label) },
                    modifier = Modifier.testTag("seller_tab_${tab.name.lowercase()}")
                )
            }
        }

        when (selectedTab) {
            SellerTab.OVERVIEW -> {
                val totalSales = remember(sellerOrders) {
                    sellerOrders.filter { it.orderStatus != "REJECTED" && it.orderStatus != "REFUNDED" && it.orderStatus != "RTO" }.sumOf { it.totalPayable }
                }
                val commRate = activeSeller?.commissionPercent ?: 8.0
                val netEarnings = totalSales * (1.0 - commRate / 100.0)
                val pendingOrders = sellerOrders.count { it.orderStatus == "PENDING" || it.orderStatus == "ACCEPTED" }

                LazyColumn(
                    modifier = Modifier.testTag("seller_overview_list"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = activeSeller?.storeName ?: "Register Your Seller Store",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = activeSeller?.let { "${it.sellerName} • ${it.city}" }
                                                ?: "Complete KYC to start selling across India",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                    AssistChip(
                                        onClick = { selectedTab = SellerTab.KYC_PAYOUTS },
                                        label = { Text("KYC: ${activeSeller?.kycStatus ?: "NEW"}") }
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SellerKpi("Listed Products", "${sellerProducts.size}", "Active: ${sellerProducts.count { it.status == "ACTIVE" }}", Modifier.weight(1f))
                            SellerKpi("Seller Orders", "${sellerOrders.size}", "$pendingOrders pending", Modifier.weight(1f))
                        }
                    }

                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SellerKpi("Available Balance", "₹${(activeSeller?.availableBalance ?: netEarnings).toInt()}", "Commission $commRate%", Modifier.weight(1f))
                            SellerKpi("Pending Payout", "₹${(activeSeller?.pendingPayout ?: 0.0).toInt()}", "Net Sales ₹${netEarnings.toInt()}", Modifier.weight(1f))
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { editingProduct = null; showAddProduct = true },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("seller_add_product_btn")
                            ) {
                                Icon(Icons.Outlined.AddBusiness, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add Single", maxLines = 1)
                            }
                            FilledTonalButton(
                                onClick = { showMultiUpload = true },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("seller_multi_upload_btn")
                            ) {
                                Icon(Icons.Outlined.LibraryAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Multi-Upload", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { selectedTab = SellerTab.KYC_PAYOUTS },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Outlined.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("KYC", maxLines = 1)
                            }
                        }
                    }

                    item {
                        Card(
                            onClick = { selectedTab = SellerTab.RETURNS },
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth().testTag("seller_dashboard_returns_card")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("Return/RTO Orders & Claims", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        "Track RTO, Rate Card, Download CSV, Help & Wrong Return Claims (${allSellerClaims.size} claims)",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                FilledTonalButton(
                                    onClick = { selectedTab = SellerTab.RETURNS },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Open")
                                }
                            }
                        }
                    }
                }
            }

            SellerTab.INVENTORY -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { editingProduct = null; showAddProduct = true },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("seller_inventory_add_product_btn")
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Single Upload", maxLines = 1)
                            }
                            FilledTonalButton(
                                onClick = { showMultiUpload = true },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("seller_inventory_multi_upload_btn")
                            ) {
                                Icon(Icons.Outlined.LibraryAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Multi-Upload", maxLines = 1)
                            }
                        }
                    }
                    items(sellerProducts, key = { it.id }) { prod ->
                        Card(
                            onClick = { editingProduct = prod; showAddProduct = true },
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                GyanviAsyncImage(
                                    imageUri = prod.imageUri,
                                    contentDescription = prod.name,
                                    maxSizePx = 220,
                                    modifier = Modifier.size(64.dp).clip(RoundedCornerShape(10.dp))
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(prod.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${prod.categoryName} • SKU: ${prod.sku.ifBlank { "GD-${prod.id}" }} • HSN: ${prod.hsnCode}", style = MaterialTheme.typography.labelSmall)
                                    Text("₹${prod.price.toInt()} (Cost ₹${prod.costPrice.toInt()}, GST ${prod.gstPercent.toInt()}%)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                    Text("Approval: ${prod.approvalStatus} • Stock: ${prod.stockQty}", style = MaterialTheme.typography.labelSmall, color = SuccessGreen)
                                }
                                IconButton(
                                    onClick = { editingProduct = prod; showAddProduct = true },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit seller listing")
                                }
                                IconButton(
                                    onClick = { viewModel.deleteProduct(prod) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete seller listing", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }

            SellerTab.ORDERS -> {
                LazyColumn(
                    modifier = Modifier.testTag("seller_orders_list"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (sellerOrders.isEmpty()) {
                        item {
                            Text("No orders received yet.", style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                    items(sellerOrders, key = { it.id }) { order ->
                        val comm = order.totalPayable * ((activeSeller?.commissionPercent ?: 8.0) / 100.0)
                        val payout = (order.totalPayable - comm).coerceAtLeast(0.0)
                        Card(
                            onClick = { inspectingOrder = order },
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.testTag("seller_order_card_${order.orderCode}")
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("${order.orderCode} • ${order.orderStatus}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("Net Payout: ₹${payout.toInt()}", style = MaterialTheme.typography.labelLarge, color = SuccessGreen)
                                }
                                Text(order.itemsSummary, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "Buyer: ${order.customerName} (${order.city}) • ${order.paymentMode} • Stage ${order.trackingStage12}/12",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Courier: ${order.courierName} | AWB: ${order.awbNumber.ifBlank { "Pending" }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    FilledTonalButton(
                                        onClick = { inspectingOrder = order },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("seller_inspect_order_${order.orderCode}")
                                    ) {
                                        Icon(Icons.Outlined.FactCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Inspect & Verify")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            SellerTab.RETURNS -> {
                SellerReturnsHubScreen(
                    viewModel = viewModel,
                    sellerId = sellerId,
                    sellerProducts = sellerProducts,
                    sellerOrders = sellerOrders,
                    returnTickets = allReturnTickets,
                    sellerClaims = allSellerClaims,
                    categories = categories,
                    defaultCallbackPhone = activeSeller?.phone ?: currentUser?.phone.orEmpty()
                )
            }

            SellerTab.KYC_PAYOUTS -> {
                SellerKycForm(
                    existing = activeSeller,
                    defaultName = currentUser?.name ?: "",
                    defaultPhone = currentUser?.phone ?: "",
                    defaultEmail = currentUser?.email ?: "",
                    onSave = { viewModel.saveSellerProfile(it) },
                    onDelete = { viewModel.deleteSellerProfile(it) }
                )
            }
        }
    }

    if (showAddProduct) {
        SellerProductEditorDialog(
            initial = editingProduct,
            categories = (categories.map { it.name } + listOf("WOMEN", "MEN", "GIRLS", "BOYS", "KIDS", "FOOTWEAR", "ACCESSORIES", "OTHER CATEGORIES")).distinct(),
            existingGroups = existingGroups,
            sellerId = sellerId,
            sellerName = activeSeller?.storeName ?: (currentUser?.name ?: "Partner Boutique"),
            isAdmin = currentUser?.role == "ADMIN",
            onDismiss = { showAddProduct = false },
            onSave = { prod ->
                viewModel.saveProduct(prod)
                showAddProduct = false
            },
            onSaveWithVariants = { allVariants ->
                viewModel.saveMultipleProducts(allVariants, "Product + Variants")
                showAddProduct = false
            },
            aiCopyState = aiCopyState,
            onGenerateAiDescription = { n, cat, sub, col, fab, pr, onApplied ->
                viewModel.generateAiProductCopy(n, cat, sub, col, fab, pr, onApplied)
            },
            onClearAiCopyState = { viewModel.resetGeminiCopyState() }
        )
    }

    if (showMultiUpload) {
        MultiProductUploadDialog(
            categories = (categories.map { it.name } + listOf("WOMEN", "MEN", "GIRLS", "BOYS", "KIDS", "FOOTWEAR", "ACCESSORIES", "OTHER CATEGORIES")).distinct(),
            existingGroups = existingGroups,
            sellerId = sellerId,
            sellerName = activeSeller?.storeName ?: (currentUser?.name ?: "Partner Boutique"),
            isAdmin = currentUser?.role == "ADMIN",
            onDismiss = { showMultiUpload = false },
            onPublishAll = { batch ->
                viewModel.saveMultipleProducts(batch, "Multi-Upload")
                showMultiUpload = false
            }
        )
    }

    inspectingOrder?.let { ord ->
        val freshOrder = allOrders.firstOrNull { it.id == ord.id } ?: ord
        val orderEvents = remember(allTrackingEvents, freshOrder.id) {
            allTrackingEvents.filter { it.orderId == freshOrder.id }.sortedByDescending { it.stageNumber }
        }
        SellerOrderInspectionDialog(
            order = freshOrder,
            latestHubText = orderEvents.firstOrNull()?.locationText.orEmpty(),
            commissionPercent = activeSeller?.commissionPercent ?: 8.0,
            onUpdateStatus = { newStatus, courier, awb ->
                viewModel.updateOrderStatus(freshOrder, newStatus, courier, awb)
                inspectingOrder = null
            },
            onSaveCourierAwb = { courier, awb ->
                viewModel.updateOrderCustomerInfo(freshOrder.copy(courierName = courier, awbNumber = awb))
            },
            onDismiss = { inspectingOrder = null }
        )
    }
}

@Composable
private fun SellerOrderInspectionDialog(
    order: OrderEntity,
    latestHubText: String,
    commissionPercent: Double,
    onUpdateStatus: (status: String, courier: String, awb: String) -> Unit,
    onSaveCourierAwb: (courier: String, awb: String) -> Unit,
    onDismiss: () -> Unit
) {
    var courier by remember(order.id) { mutableStateOf(order.courierName) }
    var awb by remember(order.id) { mutableStateOf(order.awbNumber) }
    val commAmt = order.totalPayable * (commissionPercent / 100.0)
    val netPayout = (order.totalPayable - commAmt).coerceAtLeast(0.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Inspect Order — ${order.orderCode}") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()).testTag("seller_order_inspect_dialog"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Status: ${order.orderStatus}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("₹${order.totalPayable.toInt()} (${order.paymentMode})", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Text("Seller Net Payout: ₹${netPayout.toInt()} (after ${commissionPercent}% fee)", style = MaterialTheme.typography.labelMedium, color = SuccessGreen)
                    }
                }

                Text("Buyer & Shipping Verification", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Text("${order.customerName} • Ph: ${order.customerPhone}", style = MaterialTheme.typography.bodySmall)
                Text("${order.address}, ${order.city}, ${order.state}, ${order.country} - ${order.pincode}", style = MaterialTheme.typography.bodySmall)
                Text("Items (${order.totalQty}): ${order.itemsSummary}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                if (order.customerNote.isNotBlank()) {
                    Text("Buyer Note: ${order.customerNote}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                }
                Text("Delivery OTP: ${order.deliveryOtp}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)

                OrderStage12Stepper(stage12 = order.trackingStage12, orderStatus = order.orderStatus)
                LiveRouteMapCanvas(
                    liveLat = order.liveLat,
                    liveLng = order.liveLng,
                    stage12 = order.trackingStage12,
                    destinationCity = order.city,
                    destinationState = order.state,
                    destinationPincode = order.pincode,
                    currentHubText = latestHubText
                )

                HorizontalDivider()
                Text("Courier & AWB Verification", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = courier,
                    onValueChange = { courier = it },
                    label = { Text("Courier Partner") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = awb,
                    onValueChange = { awb = it },
                    label = { Text("AWB / Tracking No.") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("seller_inspect_awb_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onUpdateStatus("ACCEPTED", courier, awb) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("seller_verify_accept_btn")
                    ) { Text("Verify & Accept") }
                    FilledTonalButton(
                        onClick = { onUpdateStatus("PROCESSING", courier, awb) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("seller_verify_pack_btn")
                    ) { Text("QC & Pack") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onUpdateStatus("TRANSIT", courier, awb) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("seller_verify_dispatch_btn")
                    ) { Text("Dispatch") }
                    OutlinedButton(
                        onClick = { onUpdateStatus("REJECTED", courier, awb) },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("seller_verify_reject_btn")
                    ) { Text("Reject") }
                }
                OutlinedButton(
                    onClick = { onSaveCourierAwb(courier, awb) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("Save Courier & AWB Only")
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
private fun SellerKpi(title: String, value: String, subtitle: String, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = SuccessGreen)
        }
    }
}

@Composable
private fun SellerKycForm(
    existing: SellerProfileEntity?,
    defaultName: String,
    defaultPhone: String,
    defaultEmail: String,
    onSave: (SellerProfileEntity) -> Unit,
    onDelete: (SellerProfileEntity) -> Unit
) {
    val keyId = existing?.id ?: -1L
    var sellerName by remember(keyId) { mutableStateOf(existing?.sellerName ?: defaultName) }
    var storeName by remember(keyId) { mutableStateOf(existing?.storeName ?: "") }
    var phone by remember(keyId) { mutableStateOf(existing?.phone ?: defaultPhone) }
    var email by remember(keyId) { mutableStateOf(existing?.email ?: defaultEmail) }
    var gst by remember(keyId) { mutableStateOf(existing?.gstNumber ?: "") }
    var pan by remember(keyId) { mutableStateOf(existing?.panNumber ?: "") }
    var address by remember(keyId) { mutableStateOf(existing?.address ?: "") }
    var city by remember(keyId) { mutableStateOf(existing?.city ?: "Surat") }
    var bankAcc by remember(keyId) { mutableStateOf(existing?.bankAccountNo ?: "") }
    var ifsc by remember(keyId) { mutableStateOf(existing?.bankIfsc ?: "") }
    var upi by remember(keyId) { mutableStateOf(existing?.upiId ?: "") }
    var confirmDeleteDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Seller Registration & KYC Verification", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            if (existing != null) {
                AssistChip(onClick = {}, label = { Text(existing.kycStatus) })
            }
        }
        OutlinedTextField(value = storeName, onValueChange = { storeName = it }, label = { Text("Store / Boutique Name *") }, modifier = Modifier.fillMaxWidth().testTag("seller_store_name_input"))
        OutlinedTextField(value = sellerName, onValueChange = { sellerName = it }, label = { Text("Owner / Seller Name *") }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Mobile") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.weight(1f))
            OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, modifier = Modifier.weight(1f))
        }
        OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Business Email") }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = gst, onValueChange = { gst = it.uppercase() }, label = { Text("GSTIN (Optional)") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = pan, onValueChange = { pan = it.uppercase() }, label = { Text("PAN Number") }, modifier = Modifier.weight(1f))
        }
        OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Warehouse / Pickup Address") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        HorizontalDivider()
        Text("Settlement Bank & UPI", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        OutlinedTextField(value = bankAcc, onValueChange = { bankAcc = it }, label = { Text("Bank Account Number") }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = ifsc, onValueChange = { ifsc = it.uppercase() }, label = { Text("IFSC Code") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = upi, onValueChange = { upi = it }, label = { Text("UPI ID") }, modifier = Modifier.weight(1f))
        }
        Button(
            onClick = {
                if (storeName.isNotBlank() && sellerName.isNotBlank()) {
                    onSave(
                        (existing ?: SellerProfileEntity(sellerName = sellerName, storeName = storeName, phone = phone)).copy(
                            sellerName = sellerName.trim(),
                            storeName = storeName.trim(),
                            phone = phone.trim(),
                            email = email.trim(),
                            gstNumber = gst.trim(),
                            panNumber = pan.trim(),
                            address = address.trim(),
                            city = city.trim(),
                            bankAccountNo = bankAcc.trim(),
                            bankIfsc = ifsc.trim(),
                            upiId = upi.trim(),
                            kycStatus = existing?.kycStatus ?: "PENDING"
                        )
                    )
                }
            },
            enabled = storeName.isNotBlank() && sellerName.isNotBlank(),
            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("seller_save_kyc_btn")
        ) {
            Text("Save Seller Store & Submit KYC", fontWeight = FontWeight.Bold)
        }

        if (existing != null) {
            OutlinedButton(
                onClick = { confirmDeleteDialog = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("seller_delete_kyc_btn")
            ) {
                Icon(Icons.Outlined.DeleteForever, contentDescription = "Delete Seller KYC", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Delete Seller KYC Profile", fontWeight = FontWeight.Bold)
            }
        }
    }

    if (confirmDeleteDialog && existing != null) {
        AlertDialog(
            onDismissRequest = { confirmDeleteDialog = false },
            title = { Text("Delete Seller KYC?") },
            text = {
                Text(
                    "Remove KYC & Bank profile for '${existing.storeName}'? You can submit a fresh KYC later.",
                    modifier = Modifier.testTag("seller_delete_kyc_dialog")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDeleteDialog = false
                        onDelete(existing)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("seller_confirm_delete_kyc_btn")
                ) { Text("Delete KYC") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }
}
