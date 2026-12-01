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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import com.example.data.ChatMessageEntity
import com.example.data.ProductEntity
import com.example.data.SellerProfileEntity
import com.example.ui.GyanviViewModel
import com.example.ui.components.GyanviAsyncImage
import com.example.ui.theme.SuccessGreen
import com.example.util.ShareAndExportUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AdminMasterControlScreen(viewModel: GyanviViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sellers by viewModel.sellerProfiles.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val users by viewModel.users.collectAsStateWithLifecycle()
    val supportMessages by viewModel.allSupportMessages.collectAsStateWithLifecycle()
    val settings by viewModel.storeSettings.collectAsStateWithLifecycle()
    val allOrders by viewModel.allOrders.collectAsStateWithLifecycle()
    val expenses by viewModel.expenseEntries.collectAsStateWithLifecycle()
    val activityLogs by viewModel.activityLogs.collectAsStateWithLifecycle()

    var section by remember { mutableStateOf("MODERATION") } // MODERATION, ACCESS, CMS, LOGS
    var replyTargetMsg by remember { mutableStateOf<ChatMessageEntity?>(null) }
    var editingSeller by remember { mutableStateOf<SellerProfileEntity?>(null) }
    var deleteConfirmSeller by remember { mutableStateOf<SellerProfileEntity?>(null) }
    var editingListing by remember { mutableStateOf<ProductEntity?>(null) }

    Column(modifier = Modifier.fillMaxSize().testTag("admin_master_control_root")) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(selected = section == "MODERATION", onClick = { section = "MODERATION" }, label = { Text("Seller KYC & Listings") })
            FilterChip(selected = section == "ACCESS", onClick = { section = "ACCESS" }, label = { Text("Staff RBAC & Support") })
            FilterChip(selected = section == "CMS", onClick = { section = "CMS" }, label = { Text("Biodata, Policies & CMS") })
            FilterChip(selected = section == "LOGS", onClick = { section = "LOGS" }, label = { Text("Audit Logs") })
        }

        when (section) {
            "MODERATION" -> {
                LazyColumn(
                    modifier = Modifier.testTag("admin_moderation_list"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text("Seller KYC Approval Queue (${sellers.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    if (sellers.isEmpty()) {
                        item {
                            Text("No Seller KYC profiles registered yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    items(sellers, key = { it.id }) { seller ->
                        var commInput by remember(seller.id, seller.commissionPercent) {
                            mutableStateOf(seller.commissionPercent.toString())
                        }
                        Card(
                            onClick = { editingSeller = seller },
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.testTag("admin_seller_kyc_card_${seller.id}")
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(seller.storeName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    AssistChip(onClick = { editingSeller = seller }, label = { Text(seller.kycStatus) })
                                    IconButton(
                                        onClick = { editingSeller = seller },
                                        modifier = Modifier.size(48.dp).testTag("admin_open_seller_kyc_${seller.id}")
                                    ) {
                                        Icon(Icons.Outlined.Edit, contentDescription = "Open & Edit Seller KYC")
                                    }
                                    IconButton(
                                        onClick = { deleteConfirmSeller = seller },
                                        modifier = Modifier.size(48.dp).testTag("admin_delete_seller_kyc_${seller.id}")
                                    ) {
                                        Icon(Icons.Outlined.Delete, contentDescription = "Delete Seller KYC", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                                Text("${seller.sellerName} • ${seller.phone} • ${seller.city}", style = MaterialTheme.typography.bodySmall)
                                Text("GST: ${seller.gstNumber.ifBlank { "Unregistered" }} | PAN: ${seller.panNumber}", style = MaterialTheme.typography.labelSmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = commInput,
                                        onValueChange = { commInput = it },
                                        label = { Text("Comm %") },
                                        singleLine = true,
                                        modifier = Modifier.width(88.dp)
                                    )
                                    Button(
                                        onClick = { viewModel.updateSellerKycStatus(seller, "APPROVED", commInput.toDoubleOrNull() ?: seller.commissionPercent) },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) { Text("Approve") }
                                    OutlinedButton(
                                        onClick = { viewModel.updateSellerKycStatus(seller, "REJECTED", commInput.toDoubleOrNull() ?: seller.commissionPercent) },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) { Text("Reject") }
                                }
                            }
                        }
                    }

                    item {
                        Text("Product Approval Queue (${products.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    items(products, key = { "mod_${it.id}" }) { prod ->
                        Card(
                            onClick = { editingListing = prod },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.testTag("admin_product_listing_card_${prod.id}")
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    GyanviAsyncImage(
                                        imageUri = prod.imageUri,
                                        contentDescription = prod.name,
                                        maxSizePx = 160,
                                        modifier = Modifier.size(54.dp).clip(RoundedCornerShape(8.dp))
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(prod.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "Seller: ${prod.sellerName} • ₹${prod.price.toInt()} • Stock: ${prod.stockQty}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        Text("Status: ${prod.approvalStatus} (${prod.status})", style = MaterialTheme.typography.labelSmall, color = SuccessGreen)
                                    }
                                    IconButton(
                                        onClick = { editingListing = prod },
                                        modifier = Modifier.size(48.dp).testTag("admin_open_product_listing_${prod.id}")
                                    ) {
                                        Icon(Icons.Outlined.Edit, contentDescription = "Open & edit listing")
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = { editingListing = prod },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) { Text("Open / Edit") }
                                    Button(
                                        onClick = { viewModel.updateProductApproval(prod, "APPROVED") },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) { Text("Approve") }
                                    TextButton(
                                        onClick = { viewModel.updateProductApproval(prod, "REJECTED") },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) { Text("Reject", color = MaterialTheme.colorScheme.error) }
                                }
                            }
                        }
                    }
                }
            }

            "ACCESS" -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text("Staff RBAC & Customer Access Control (${users.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    items(users, key = { it.id }) { user ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${user.name} (${user.role})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${user.email.ifBlank { user.phone }} • Staff: ${user.staffRole.ifBlank { "NONE" }}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("Block", style = MaterialTheme.typography.labelSmall)
                                        Switch(
                                            checked = user.isBlocked,
                                            onCheckedChange = { blocked ->
                                                viewModel.updateUserAccessControl(user, user.role, user.staffRole, blocked)
                                            }
                                        )
                                    }
                                }
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("", "MANAGER", "CATALOG_LEAD", "FINANCE", "DISPATCH").forEach { sr ->
                                        FilterChip(
                                            selected = user.staffRole == sr,
                                            onClick = {
                                                val nextRole = if (sr.isNotBlank()) "ADMIN" else user.role
                                                viewModel.updateUserAccessControl(user, nextRole, sr, user.isBlocked)
                                            },
                                            label = { Text(if (sr.isBlank()) "Buyer" else sr) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text("Live Buyer Support Tickets (${supportMessages.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    items(supportMessages, key = { it.id }) { msg ->
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${msg.senderName} [${msg.subject}]", style = MaterialTheme.typography.titleSmall)
                                    Text(msg.ticketStatus, style = MaterialTheme.typography.labelSmall, color = SuccessGreen)
                                }
                                Text(msg.message, style = MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = { replyTargetMsg = msg }) { Text("Reply") }
                                    if (msg.ticketStatus != "RESOLVED") {
                                        TextButton(onClick = { viewModel.resolveSupportTicket(msg) }) { Text("Mark Resolved") }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "CMS" -> {
                var ownerName by remember(settings.id) { mutableStateOf(settings.ownerName) }
                var district by remember(settings.id) { mutableStateOf(settings.district) }
                var bizCat by remember(settings.id) { mutableStateOf(settings.businessCategory) }
                var websiteTitle by remember(settings.id) { mutableStateOf(settings.websiteTitle) }
                var aboutUs by remember(settings.id) { mutableStateOf(settings.aboutUsText) }
                var seoDesc by remember(settings.id) { mutableStateOf(settings.seoDescription) }
                var gstNo by remember(settings.id) { mutableStateOf(settings.gstNumber) }
                var panNo by remember(settings.id) { mutableStateOf(settings.panNumber) }
                var regNo by remember(settings.id) { mutableStateOf(settings.regNumber) }
                var hours by remember(settings.id) { mutableStateOf(settings.workingHours) }
                var returnAddr by remember(settings.id) { mutableStateOf(settings.returnAddress) }
                var social by remember(settings.id) { mutableStateOf(settings.socialLinks) }
                var terms by remember(settings.id) { mutableStateOf(settings.termsPolicy) }
                var privacy by remember(settings.id) { mutableStateOf(settings.privacyPolicy) }
                var refund by remember(settings.id) { mutableStateOf(settings.refundPolicy) }
                var shipping by remember(settings.id) { mutableStateOf(settings.shippingPolicy) }
                var logoUri by remember(settings.id) { mutableStateOf(settings.logoUri) }
                var maintenanceMode by remember(settings.id) { mutableStateOf(settings.maintenanceMode) }

                val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
                    if (uri != null) {
                        scope.launch {
                            val local = withContext(Dispatchers.IO) {
                                ShareAndExportUtils.persistPickedMedia(context.applicationContext, uri, "store_logo", "png")
                            }
                            logoUri = local
                        }
                    }
                }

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
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Maintenance Mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Show maintenance alert across Storefront & Website", style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(checked = maintenanceMode, onCheckedChange = { maintenanceMode = it })
                    }

                    OutlinedButton(
                        onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Outlined.Image, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Pick Store Logo (Current: ${logoUri.takeLast(24)})")
                    }

                    OutlinedTextField(value = ownerName, onValueChange = { ownerName = it }, label = { Text("Business Owner Name") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = district, onValueChange = { district = it }, label = { Text("District / Hub") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = bizCat, onValueChange = { bizCat = it }, label = { Text("Business Category") }, modifier = Modifier.weight(1.5f))
                    }
                    OutlinedTextField(value = websiteTitle, onValueChange = { websiteTitle = it }, label = { Text("Live Website Title (Syncs App & Web)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = aboutUs, onValueChange = { aboutUs = it }, label = { Text("About Us Content (App & Website)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = seoDesc, onValueChange = { seoDesc = it }, label = { Text("SEO Meta Description") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = gstNo, onValueChange = { gstNo = it.uppercase() }, label = { Text("GSTIN") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = panNo, onValueChange = { panNo = it.uppercase() }, label = { Text("PAN") }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = regNo, onValueChange = { regNo = it }, label = { Text("UDYAM / Registration Number") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = hours, onValueChange = { hours = it }, label = { Text("Business Working Hours") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = returnAddr, onValueChange = { returnAddr = it }, label = { Text("Return Desk Address") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = social, onValueChange = { social = it }, label = { Text("Social Media Links") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = terms, onValueChange = { terms = it }, label = { Text("Terms & Conditions") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = privacy, onValueChange = { privacy = it }, label = { Text("Privacy Policy") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = refund, onValueChange = { refund = it }, label = { Text("Refund Policy") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = shipping, onValueChange = { shipping = it }, label = { Text("Shipping Policy") }, minLines = 2, modifier = Modifier.fillMaxWidth())

                    Button(
                        onClick = {
                            viewModel.saveStoreSettings(
                                settings.copy(
                                    ownerName = ownerName,
                                    district = district,
                                    businessCategory = bizCat,
                                    websiteTitle = websiteTitle,
                                    aboutUsText = aboutUs,
                                    seoDescription = seoDesc,
                                    gstNumber = gstNo,
                                    panNumber = panNo,
                                    regNumber = regNo,
                                    workingHours = hours,
                                    returnAddress = returnAddr,
                                    socialLinks = social,
                                    termsPolicy = terms,
                                    privacyPolicy = privacy,
                                    refundPolicy = refund,
                                    shippingPolicy = shipping,
                                    logoUri = logoUri,
                                    maintenanceMode = maintenanceMode
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("admin_save_biodata_cms_btn")
                    ) {
                        Text("Save Biodata & CMS Policies", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                ShareAndExportUtils.exportJsonBackupAsync(
                                    context, settings, products, allOrders, sellers, expenses
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Outlined.Backup, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Export Full Store JSON Backup")
                    }
                }
            }

            "LOGS" -> {
                var logQuery by remember { mutableStateOf("") }
                val filteredLogs = remember(activityLogs, logQuery) {
                    if (logQuery.isBlank()) activityLogs
                    else activityLogs.filter {
                        it.title.contains(logQuery, true) || it.detail.contains(logQuery, true) || it.category.contains(logQuery, true)
                    }
                }
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        OutlinedTextField(
                            value = logQuery,
                            onValueChange = { logQuery = it },
                            label = { Text("Search Activity & Security Audit Logs") },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    items(filteredLogs, key = { it.id }) { log ->
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(log.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text(log.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                Text(log.detail, style = MaterialTheme.typography.bodySmall)
                                Text(ShareAndExportUtils.formatShortDateTime(log.createdAt), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }

    replyTargetMsg?.let { target ->
        var replyText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { replyTargetMsg = null },
            title = { Text("Reply to ${target.senderName}") },
            text = {
                OutlinedTextField(
                    value = replyText,
                    onValueChange = { replyText = it },
                    label = { Text("Support Response") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (replyText.isNotBlank()) {
                        viewModel.sendSupportMessage(target.subject, replyText, targetUserId = target.userId, asSupport = true)
                        replyTargetMsg = null
                    }
                }) { Text("Send Reply") }
            },
            dismissButton = { TextButton(onClick = { replyTargetMsg = null }) { Text("Cancel") } }
        )
    }

    editingSeller?.let { seller ->
        AdminSellerKycEditorDialog(
            seller = seller,
            onSave = { updated ->
                viewModel.saveSellerProfile(updated)
                editingSeller = null
            },
            onRequestDelete = {
                editingSeller = null
                deleteConfirmSeller = seller
            },
            onDismiss = { editingSeller = null }
        )
    }

    deleteConfirmSeller?.let { seller ->
        AlertDialog(
            onDismissRequest = { deleteConfirmSeller = null },
            title = { Text("Delete Seller KYC?") },
            text = { Text("Are you sure you want to permanently delete '${seller.storeName}' (${seller.sellerName})?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteSellerProfile(seller)
                        deleteConfirmSeller = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("admin_confirm_delete_seller_btn")
                ) { Text("Delete KYC") }
            },
            dismissButton = { TextButton(onClick = { deleteConfirmSeller = null }) { Text("Cancel") } }
        )
    }

    editingListing?.let { prod ->
        AdminProductListingEditorDialog(
            product = prod,
            categories = (categories.map { it.name } + listOf("WOMEN", "MEN", "GIRLS", "BOYS", "KIDS", "FOOTWEAR", "ACCESSORIES", "OTHER CATEGORIES")).distinct(),
            onSave = { updated ->
                viewModel.saveProduct(updated)
                editingListing = null
            },
            onDelete = {
                viewModel.deleteProduct(prod)
                editingListing = null
            },
            onDismiss = { editingListing = null }
        )
    }
}

@Composable
private fun AdminSellerKycEditorDialog(
    seller: SellerProfileEntity,
    onSave: (SellerProfileEntity) -> Unit,
    onRequestDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var storeName by remember(seller.id) { mutableStateOf(seller.storeName) }
    var sellerName by remember(seller.id) { mutableStateOf(seller.sellerName) }
    var phone by remember(seller.id) { mutableStateOf(seller.phone) }
    var city by remember(seller.id) { mutableStateOf(seller.city) }
    var email by remember(seller.id) { mutableStateOf(seller.email) }
    var gst by remember(seller.id) { mutableStateOf(seller.gstNumber) }
    var pan by remember(seller.id) { mutableStateOf(seller.panNumber) }
    var address by remember(seller.id) { mutableStateOf(seller.address) }
    var bankAcc by remember(seller.id) { mutableStateOf(seller.bankAccountNo) }
    var ifsc by remember(seller.id) { mutableStateOf(seller.bankIfsc) }
    var upi by remember(seller.id) { mutableStateOf(seller.upiId) }
    var commission by remember(seller.id) { mutableStateOf(seller.commissionPercent.toString()) }
    var kycStatus by remember(seller.id) { mutableStateOf(seller.kycStatus) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Seller KYC Details & Edit") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()).testTag("admin_seller_kyc_dialog"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("KYC Status", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("PENDING", "APPROVED", "REJECTED").forEach { st ->
                        FilterChip(selected = kycStatus == st, onClick = { kycStatus = st }, label = { Text(st) })
                    }
                }
                OutlinedTextField(
                    value = storeName,
                    onValueChange = { storeName = it },
                    label = { Text("Store Name *") },
                    modifier = Modifier.fillMaxWidth().testTag("admin_edit_seller_store_input")
                )
                OutlinedTextField(value = sellerName, onValueChange = { sellerName = it }, label = { Text("Seller Name *") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Mobile") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = gst, onValueChange = { gst = it.uppercase() }, label = { Text("GSTIN") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = pan, onValueChange = { pan = it.uppercase() }, label = { Text("PAN") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Warehouse Address") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = bankAcc, onValueChange = { bankAcc = it }, label = { Text("Bank Account No") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = ifsc, onValueChange = { ifsc = it.uppercase() }, label = { Text("IFSC") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = upi, onValueChange = { upi = it }, label = { Text("UPI ID") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(
                    value = commission,
                    onValueChange = { commission = it },
                    label = { Text("Commission %") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = onRequestDelete,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_dialog_delete_seller_btn")
                ) {
                    Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Delete Seller KYC")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (storeName.isNotBlank() && sellerName.isNotBlank()) {
                        onSave(
                            seller.copy(
                                storeName = storeName.trim(),
                                sellerName = sellerName.trim(),
                                phone = phone.trim(),
                                city = city.trim(),
                                email = email.trim(),
                                gstNumber = gst.trim(),
                                panNumber = pan.trim(),
                                address = address.trim(),
                                bankAccountNo = bankAcc.trim(),
                                bankIfsc = ifsc.trim(),
                                upiId = upi.trim(),
                                commissionPercent = commission.toDoubleOrNull() ?: seller.commissionPercent,
                                kycStatus = kycStatus
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("admin_save_seller_kyc_btn")
            ) { Text("Save KYC") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AdminProductListingEditorDialog(
    product: ProductEntity,
    categories: List<String>,
    onSave: (ProductEntity) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(product.id) { mutableStateOf(product.name) }
    var category by remember(product.id) { mutableStateOf(product.categoryName) }
    var subcategory by remember(product.id) { mutableStateOf(product.subcategoryName) }
    var price by remember(product.id) { mutableStateOf(product.price.toInt().toString()) }
    var strikePrice by remember(product.id) { mutableStateOf(product.strikePrice.toInt().toString()) }
    var stockQty by remember(product.id) { mutableStateOf(product.stockQty.toString()) }
    var sizeName by remember(product.id) { mutableStateOf(product.sizeName) }
    var colourName by remember(product.id) { mutableStateOf(product.colourName) }
    var description by remember(product.id) { mutableStateOf(product.description) }
    var approvalStatus by remember(product.id) { mutableStateOf(product.approvalStatus) }
    var listingStatus by remember(product.id) { mutableStateOf(product.status) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Inspect & Edit Listing") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 450.dp).verticalScroll(rememberScrollState()).testTag("admin_product_listing_dialog"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Seller: ${product.sellerName}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text("Approval Status", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("APPROVED", "PENDING", "REJECTED").forEach { st ->
                        FilterChip(selected = approvalStatus == st, onClick = { approvalStatus = st }, label = { Text(st) })
                    }
                }
                Text("Catalog Visibility", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ACTIVE", "INACTIVE", "OUT_OF_STOCK").forEach { st ->
                        FilterChip(selected = listingStatus == st, onClick = { listingStatus = st }, label = { Text(st) })
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Product Title *") },
                    modifier = Modifier.fillMaxWidth().testTag("admin_edit_product_name_input")
                )
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
                OutlinedTextField(value = subcategory, onValueChange = { subcategory = it }, label = { Text("Subcategory") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = price,
                        onValueChange = { price = it },
                        label = { Text("Price ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f).testTag("admin_edit_product_price_input")
                    )
                    OutlinedTextField(
                        value = strikePrice,
                        onValueChange = { strikePrice = it },
                        label = { Text("MRP ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = stockQty,
                        onValueChange = { stockQty = it },
                        label = { Text("Stock Qty") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(value = colourName, onValueChange = { colourName = it }, label = { Text("Colour") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = sizeName, onValueChange = { sizeName = it }, label = { Text("Sizes") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("admin_edit_product_desc_input")
                )
                OutlinedButton(
                    onClick = onDelete,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_delete_product_listing_btn")
                ) {
                    Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Delete Product Listing")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        val qty = stockQty.toIntOrNull() ?: product.stockQty
                        val p = price.toDoubleOrNull() ?: product.price
                        val mrp = strikePrice.toDoubleOrNull() ?: product.strikePrice
                        onSave(
                            product.copy(
                                name = name.trim(),
                                categoryName = category.trim(),
                                subcategoryName = subcategory.trim(),
                                price = p,
                                strikePrice = maxOf(p, mrp),
                                stockQty = qty,
                                sizeName = sizeName.trim(),
                                colourName = colourName.trim(),
                                description = description.trim(),
                                approvalStatus = approvalStatus,
                                status = listingStatus
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("admin_save_product_listing_btn")
            ) { Text("Save Changes") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
