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
import com.example.ui.theme.SuccessGreen
import com.example.util.ShareAndExportUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class OpsSubTab(val label: String) {
    LEADS("Leads"),
    USERS("Users & Wallet"),
    REVIEWS("Reviews"),
    COURIERS("Couriers"),
    SUPPLIERS("Suppliers"),
    TRANSACTIONS("Transactions"),
    CAMPAIGNS("Campaigns")
}

@Composable
fun AdminOperationsScreen(viewModel: GyanviViewModel) {
    var subTab by remember { mutableStateOf(OpsSubTab.LEADS) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OpsSubTab.entries.forEach { tab ->
                FilterChip(selected = subTab == tab, onClick = { subTab = tab }, label = { Text(tab.label) })
            }
        }

        when (subTab) {
            OpsSubTab.LEADS -> LeadsSection(viewModel)
            OpsSubTab.USERS -> UsersSection(viewModel)
            OpsSubTab.REVIEWS -> ReviewsSection(viewModel)
            OpsSubTab.COURIERS -> CouriersSection(viewModel)
            OpsSubTab.SUPPLIERS -> SuppliersSection(viewModel)
            OpsSubTab.TRANSACTIONS -> TransactionsSection(viewModel)
            OpsSubTab.CAMPAIGNS -> CampaignsSection(viewModel)
        }
    }
}

@Composable
private fun LeadsSection(viewModel: GyanviViewModel) {
    val leads by viewModel.leads.collectAsStateWithLifecycle()
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Customer Enquiry Leads (${leads.size})", style = MaterialTheme.typography.titleMedium) }
        items(leads, key = { it.id }) { lead ->
            val dt = remember(lead.createdAt) { ShareAndExportUtils.formatDateTime(lead.createdAt) }
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${lead.customerName} (${lead.phoneNumber})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(lead.status, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    Text("Product: ${lead.productName}", style = MaterialTheme.typography.labelLarge)
                    Text(dt, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Message: ${lead.message}", style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.updateLead(lead.copy(status = "CONTACTED")) }) { Text("Mark Contacted") }
                        OutlinedButton(onClick = { viewModel.updateLead(lead.copy(status = "CONVERTED")) }) { Text("Converted") }
                        IconButton(onClick = { viewModel.deleteLead(lead) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete lead", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UsersSection(viewModel: GyanviViewModel) {
    val users by viewModel.users.collectAsStateWithLifecycle()
    val orders by viewModel.allOrders.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val allAddresses by viewModel.allDeliveryAddresses.collectAsStateWithLifecycle()

    val ordersByUser = remember(orders) { orders.groupBy { it.userId } }
    val transactionsByUser = remember(transactions) { transactions.groupBy { it.userId } }
    val addressesByUser = remember(allAddresses) { allAddresses.groupBy { it.userId } }

    var walletUser by remember { mutableStateOf<UserEntity?>(null) }
    var seenUser by remember { mutableStateOf<UserEntity?>(null) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Registered Users (${users.size})", style = MaterialTheme.typography.titleMedium) }
        items(users, key = { it.id }) { u ->
            val uOrders = ordersByUser[u.id].orEmpty()
            val codCount = remember(uOrders) { uOrders.count { it.paymentMode == "COD" } }
            val prepaidCount = remember(uOrders) { uOrders.count { it.paymentMode == "PREPAID" } }
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${u.name} (${u.role})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Wallet: ₹${u.walletBalance.toInt()}", style = MaterialTheme.typography.titleSmall, color = SuccessGreen)
                    }
                    Text("${u.phone} • ${u.email}", style = MaterialTheme.typography.bodyMedium)
                    Text("COD: $codCount  |  PREPAID: $prepaidCount  |  Shares: ${u.shareCount}", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { walletUser = u }, modifier = Modifier.weight(1f)) { Text("Add Wallet Money") }
                        OutlinedButton(onClick = { seenUser = u }, modifier = Modifier.weight(1f)) { Text("Seen / Details") }
                    }
                }
            }
        }
    }

    walletUser?.let { u ->
        var amt by remember { mutableStateOf("500") }
        var note by remember { mutableStateOf("Admin Bonus Wallet Credit") }
        AlertDialog(
            onDismissRequest = { walletUser = null },
            title = { Text("Credit Wallet — ${u.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Current Wallet: ₹${u.walletBalance.toInt()}")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("100", "500", "1000").forEach { preset ->
                            FilterChip(selected = amt == preset, onClick = { amt = preset }, label = { Text("+₹$preset") })
                        }
                    }
                    OutlinedTextField(value = amt, onValueChange = { amt = it }, label = { Text("Amount to Add (₹)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Reason / Note") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    val v = amt.toDoubleOrNull() ?: 0.0
                    if (v > 0) viewModel.adminCreditWallet(u.id, v, note)
                    walletUser = null
                }) { Text("Add Money") }
            },
            dismissButton = { TextButton(onClick = { walletUser = null }) { Text("Cancel") } }
        )
    }

    seenUser?.let { u ->
        val uOrders = ordersByUser[u.id].orEmpty()
        val uTxs = transactionsByUser[u.id].orEmpty()
        val uAddresses = addressesByUser[u.id].orEmpty()
        var customCol by remember(u.id) { mutableStateOf(u.customCollectionsNote) }
        AlertDialog(
            onDismissRequest = { seenUser = null },
            title = { Text("User Overview — ${u.name}") },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Primary Address: ${u.primaryAddress}, ${u.city}, ${u.state}, ${u.country} - ${u.pincode}", style = MaterialTheme.typography.bodyMedium)
                    Text("Saved Delivery Addresses (${uAddresses.size})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    if (uAddresses.isEmpty()) {
                        Text("No extra saved delivery addresses.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        uAddresses.forEach { addr ->
                            Text("• ${addr.label}: ${addr.recipientName} (${addr.phone}) — ${addr.street}, ${addr.city} - ${addr.pincode}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    HorizontalDivider()
                    Text("Orders (${uOrders.size})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    if (uOrders.isEmpty()) {
                        Text("No orders placed yet.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        uOrders.take(8).forEach { ord ->
                            Text("• ${ord.orderCode} | ${ord.orderStatus} | ${ord.paymentMode} | ₹${ord.totalPayable.toInt()}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    HorizontalDivider()
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Wallet ₹${u.walletBalance.toInt()} | Comm ₹${u.commissionBalance.toInt()}", style = MaterialTheme.typography.labelLarge, color = SuccessGreen)
                        FilledTonalButton(onClick = { viewModel.adminCreditWallet(u.id, 500.0, "Admin Quick Overview Credit") }) {
                            Text("+ ₹500 Wallet")
                        }
                    }
                    if (uTxs.isNotEmpty()) {
                        uTxs.take(6).forEach { tx ->
                            Text("• ${tx.type} ₹${tx.amount.toInt()} (${tx.status}) — ${tx.note}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    OutlinedTextField(value = customCol, onValueChange = { customCol = it }, label = { Text("User Custom Collection") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateUserCustomCollection(u.id, customCol)
                    seenUser = null
                }) { Text("Save Collection") }
            },
            dismissButton = { TextButton(onClick = { seenUser = null }) { Text("Close") } }
        )
    }
}

@Composable
private fun ReviewsSection(viewModel: GyanviViewModel) {
    val reviews by viewModel.reviews.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()

    var selectedProd by remember { mutableStateOf(products.firstOrNull()) }
    LaunchedEffect(products) {
        if (selectedProd == null && products.isNotEmpty()) {
            selectedProd = products.first()
        }
    }
    var reviewer by remember { mutableStateOf("") }
    var rating by remember { mutableStateOf("5") }
    var title by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf(SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())) }
    var message by remember { mutableStateOf("") }
    var imageUri by remember { mutableStateOf("") }

    val imgPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) imageUri = uri.toString()
    }

    LazyColumn(modifier = Modifier.fillMaxSize().imePadding(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Create Product Review", style = MaterialTheme.typography.titleMedium)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        products.forEach { p ->
                            FilterChip(selected = selectedProd?.id == p.id, onClick = { selectedProd = p }, label = { Text(p.name.take(18)) })
                        }
                    }
                    OutlinedTextField(value = reviewer, onValueChange = { reviewer = it }, label = { Text("Reviewer Name") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = rating, onValueChange = { rating = it }, label = { Text("Rating (1-5)") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = dateText, onValueChange = { dateText = it }, label = { Text("Date") }, modifier = Modifier.weight(1.5f))
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("Message") }, modifier = Modifier.fillMaxWidth())
                    if (imageUri.isNotBlank()) {
                        GyanviAsyncImage(
                            imageUri = imageUri,
                            contentDescription = "Selected review photo",
                            modifier = Modifier.size(64.dp).clip(RoundedCornerShape(10.dp))
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(onClick = { imgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Text("Choose File") }
                        Button(onClick = {
                            val target = selectedProd ?: products.firstOrNull()
                            if (target != null && reviewer.isNotBlank() && title.isNotBlank()) {
                                viewModel.submitReview(target, reviewer, rating.toIntOrNull() ?: 5, title, message, imageUri, dateText)
                                reviewer = ""; title = ""; message = ""; imageUri = ""
                            }
                        }) { Text("Create") }
                    }
                }
            }
        }
        items(reviews, key = { it.id }) { r ->
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (r.imageUri.isNotBlank()) {
                        GyanviAsyncImage(
                            imageUri = r.imageUri,
                            contentDescription = r.title,
                            modifier = Modifier.size(54.dp).clip(RoundedCornerShape(8.dp))
                        )
                        Spacer(Modifier.width(10.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${r.productName} • ★ ${r.rating}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text("${r.title} — ${r.reviewerName} (${r.dateText})", style = MaterialTheme.typography.titleSmall)
                        Text(r.message, style = MaterialTheme.typography.bodyMedium)
                    }
                    IconButton(onClick = { viewModel.deleteReview(r) }) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete review", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun CouriersSection(viewModel: GyanviViewModel) {
    val couriers by viewModel.couriers.collectAsStateWithLifecycle()
    var cName by remember { mutableStateOf("") }
    var cUrl by remember { mutableStateOf("https://shiprocket.co/tracking/") }
    var cPhone by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<CourierEntity?>(null) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (editing == null) "Add / Submit Courier Partner" else "Change Courier Partner", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = cName, onValueChange = { cName = it }, label = { Text("Courier Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = cUrl, onValueChange = { cUrl = it }, label = { Text("Tracking URL Prefix") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = cPhone, onValueChange = { cPhone = it }, label = { Text("Support Phone") }, modifier = Modifier.fillMaxWidth())
                    Button(onClick = {
                        if (cName.isNotBlank()) {
                            viewModel.saveCourier((editing ?: CourierEntity(name = cName)).copy(name = cName.trim(), trackingUrlPrefix = cUrl, contactPhone = cPhone))
                            cName = ""; cPhone = ""; editing = null
                        }
                    }) { Text(if (editing == null) "Submit Courier" else "Update Courier") }
                }
            }
        }
        items(couriers, key = { it.id }) { c ->
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(c.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${c.contactPhone} • ${c.trackingUrlPrefix}", style = MaterialTheme.typography.bodyMedium)
                    }
                    IconButton(onClick = { editing = c; cName = c.name; cUrl = c.trackingUrlPrefix; cPhone = c.contactPhone }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Change courier")
                    }
                    IconButton(onClick = { viewModel.deleteCourier(c) }) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete courier", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun SuppliersSection(viewModel: GyanviViewModel) {
    val suppliers by viewModel.suppliers.collectAsStateWithLifecycle()
    var sName by remember { mutableStateOf("") }
    var sPhone by remember { mutableStateOf("") }
    var sCity by remember { mutableStateOf("") }
    var sGst by remember { mutableStateOf("") }
    var sNotes by remember { mutableStateOf("") }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Add Textile Supplier", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = sName, onValueChange = { sName = it }, label = { Text("Supplier Name") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = sPhone, onValueChange = { sPhone = it }, label = { Text("Phone") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = sCity, onValueChange = { sCity = it }, label = { Text("City") }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = sGst, onValueChange = { sGst = it }, label = { Text("GST Number") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sNotes, onValueChange = { sNotes = it }, label = { Text("Notes / Fabrics") }, modifier = Modifier.fillMaxWidth())
                    Button(onClick = {
                        if (sName.isNotBlank()) {
                            viewModel.saveSupplier(SupplierEntity(name = sName, phone = sPhone, city = sCity, gstNumber = sGst, notes = sNotes))
                            sName = ""; sPhone = ""; sCity = ""; sGst = ""; sNotes = ""
                        }
                    }) { Text("Save Supplier") }
                }
            }
        }
        items(suppliers, key = { it.id }) { s ->
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${s.name} (${s.city})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${s.phone} • GST: ${s.gstNumber}", style = MaterialTheme.typography.bodyMedium)
                        Text(s.notes, style = MaterialTheme.typography.labelMedium)
                    }
                    IconButton(onClick = { viewModel.deleteSupplier(s) }) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete supplier", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun TransactionsSection(viewModel: GyanviViewModel) {
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("All Transactions & Payouts (${transactions.size})", style = MaterialTheme.typography.titleMedium) }
        items(transactions, key = { it.id }) { tx ->
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${tx.userName} • ${tx.type} (${tx.status})", style = MaterialTheme.typography.titleSmall)
                        Text(tx.note, style = MaterialTheme.typography.bodyMedium)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("₹${tx.amount.toInt()}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = SuccessGreen)
                        if (tx.status == "PENDING") {
                            TextButton(onClick = { viewModel.approveWithdrawal(tx) }) { Text("Approve") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CampaignsSection(viewModel: GyanviViewModel) {
    val context = LocalContext.current
    val campaigns by viewModel.campaigns.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val collections by viewModel.collections.collectAsStateWithLifecycle()
    val campaignGroups by viewModel.campaignGroups.collectAsStateWithLifecycle()

    var title by remember { mutableStateOf("Heavy Discount") }
    var body by remember { mutableStateOf("Flat 20% OFF on Festive Ethnic Wear! Limited time boutique offer.") }
    var discountOffer by remember { mutableStateOf("FLAT 20% OFF") }
    var type by remember { mutableStateOf("PRODUCT") }
    var targetName by remember { mutableStateOf("Festive Edit") }
    var imgUri by remember { mutableStateOf("") }
    var webNotif by remember { mutableStateOf(true) }
    var appNotif by remember { mutableStateOf(true) }
    var groupName by remember { mutableStateOf("") }
    var groupUrl by remember { mutableStateOf("") }

    var standaloneGroupName by remember { mutableStateOf("") }
    var standaloneGroupUrl by remember { mutableStateOf("") }

    val imgPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) imgUri = uri.toString()
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Campaign — Create Push Notification", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Notification Title (e.g. Heavy Discount)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = discountOffer, onValueChange = { discountOffer = it }, label = { Text("Discount Offer Tag (e.g. FLAT 20% OFF)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Notification Body") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = type == "PRODUCT", onClick = { type = "PRODUCT" }, label = { Text("Type: Product") })
                        FilterChip(selected = type == "COLLECTION", onClick = { type = "COLLECTION" }, label = { Text("Type: Collection") })
                    }
                    val targetChips = remember(type, products, collections) {
                        if (type == "PRODUCT") products.take(10).map { it.name } else collections.map { it.name }
                    }
                    if (targetChips.isNotEmpty()) {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            targetChips.forEach { tgt ->
                                FilterChip(selected = targetName == tgt, onClick = { targetName = tgt }, label = { Text(tgt.take(20)) })
                            }
                        }
                    }
                    OutlinedTextField(value = targetName, onValueChange = { targetName = it }, label = { Text("Target Product / Collection") }, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Web Notification"); Switch(checked = webNotif, onCheckedChange = { webNotif = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("APP Notification"); Switch(checked = appNotif, onCheckedChange = { appNotif = it })
                    }
                    if (imgUri.isNotBlank()) {
                        GyanviAsyncImage(
                            imageUri = imgUri,
                            contentDescription = "Campaign banner preview",
                            modifier = Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(10.dp))
                        )
                    }
                    OutlinedTextField(value = groupName, onValueChange = { groupName = it }, label = { Text("Campaign Group Label (Optional)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = groupUrl, onValueChange = { groupUrl = it }, label = { Text("Campaign Group URL (Optional)") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { imgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Text("Image Upload") }
                        Button(onClick = {
                            if (title.isNotBlank()) {
                                viewModel.publishCampaign(
                                    context,
                                    CampaignNotificationEntity(
                                        title = title.trim(),
                                        body = body.trim(),
                                        discountOffer = discountOffer.trim(),
                                        type = type,
                                        targetName = targetName.trim(),
                                        imageUri = imgUri,
                                        webNotificationOn = webNotif,
                                        appNotificationOn = appNotif,
                                        groupName = groupName.trim(),
                                        groupUrl = groupUrl.trim()
                                    )
                                )
                            }
                        }) { Text("Submit Campaign") }
                    }
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Campaign Groups (Name & URL Link)", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = standaloneGroupName, onValueChange = { standaloneGroupName = it }, label = { Text("Group Name (e.g. Festive VIP WhatsApp)") }, modifier = Modifier.fillMaxWidth().testTag("campaign_group_name_input"))
                    OutlinedTextField(value = standaloneGroupUrl, onValueChange = { standaloneGroupUrl = it }, label = { Text("URL Link (https://...)") }, modifier = Modifier.fillMaxWidth().testTag("campaign_group_url_input"))
                    Button(
                        onClick = {
                            if (standaloneGroupName.isNotBlank() && standaloneGroupUrl.isNotBlank()) {
                                viewModel.saveCampaignGroup(standaloneGroupName, standaloneGroupUrl)
                                standaloneGroupName = ""
                                standaloneGroupUrl = ""
                            }
                        },
                        modifier = Modifier.testTag("campaign_group_create_btn")
                    ) { Text("Create Campaign Group") }
                }
            }
        }
        items(campaignGroups, key = { "grp_${it.id}" }) { grp ->
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(grp.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(grp.urlLink, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { ShareAndExportUtils.copyToClipboard(context, grp.name, grp.urlLink) }) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy group URL")
                    }
                    IconButton(onClick = { ShareAndExportUtils.openExternalUrl(context, grp.urlLink) }) {
                        Icon(Icons.Outlined.OpenInNew, contentDescription = "Open group URL")
                    }
                    IconButton(onClick = { viewModel.deleteCampaignGroup(grp) }) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete campaign group", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
        items(campaigns, key = { it.id }) { cmp ->
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (cmp.imageUri.isNotBlank()) {
                        GyanviAsyncImage(imageUri = cmp.imageUri, contentDescription = cmp.title, modifier = Modifier.size(52.dp).clip(RoundedCornerShape(8.dp)))
                        Spacer(Modifier.width(10.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "${cmp.title} (${cmp.type})" + if (cmp.discountOffer.isNotBlank()) " • ${cmp.discountOffer}" else "",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(cmp.body, style = MaterialTheme.typography.bodyMedium)
                        Text("Web: ${if (cmp.webNotificationOn) "ON" else "OFF"} • App: ${if (cmp.appNotificationOn) "ON" else "OFF"} ${if (cmp.groupName.isNotBlank()) "• Group: ${cmp.groupName}" else ""}", style = MaterialTheme.typography.labelSmall)
                    }
                    IconButton(onClick = { viewModel.deleteCampaign(cmp) }) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete campaign", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}
