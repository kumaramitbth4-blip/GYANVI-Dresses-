package com.example.ui.admin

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
import androidx.compose.ui.draw.clip
import com.example.data.OrderEntity
import com.example.data.ProductReturnTicketEntity
import com.example.data.SellerReturnClaimEntity
import com.example.ui.GyanviViewModel
import com.example.ui.components.GyanviAsyncImage
import com.example.ui.theme.SuccessGreen
import com.example.util.ShareAndExportUtils
import kotlinx.coroutines.launch

@Composable
fun AdminOrdersScreen(viewModel: GyanviViewModel) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val orders by viewModel.allOrders.collectAsStateWithLifecycle()
    val couriers by viewModel.couriers.collectAsStateWithLifecycle()
    val settings by viewModel.storeSettings.collectAsStateWithLifecycle()
    val returnTickets by viewModel.allReturnTickets.collectAsStateWithLifecycle()
    val sellerClaims by viewModel.allSellerReturnClaims.collectAsStateWithLifecycle()

    var activeSection by remember { mutableStateOf("ORDERS") } // ORDERS or RETURNS
    var selectedStatus by remember { mutableStateOf("ALL") }
    var shipDialogOrder by remember { mutableStateOf<OrderEntity?>(null) }
    var editCustomerOrder by remember { mutableStateOf<OrderEntity?>(null) }
    var managingReturnTicket by remember { mutableStateOf<ProductReturnTicketEntity?>(null) }
    var managingSellerClaim by remember { mutableStateOf<SellerReturnClaimEntity?>(null) }

    val statusCounts = remember(orders) { orders.groupingBy { it.orderStatus }.eachCount() }
    val pendingCount = statusCounts["PENDING"] ?: 0
    val filtered = remember(orders, selectedStatus) {
        if (selectedStatus == "ALL") orders else orders.filter { it.orderStatus == selectedStatus }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = activeSection == "ORDERS",
                onClick = { activeSection = "ORDERS" },
                label = { Text("Orders (${orders.size})") },
                modifier = Modifier.testTag("admin_orders_tab")
            )
            FilterChip(
                selected = activeSection == "RETURNS",
                onClick = { activeSection = "RETURNS" },
                label = { Text("Return Tickets (${returnTickets.size + sellerClaims.size})") },
                modifier = Modifier.testTag("admin_return_tickets_tab")
            )
        }

        if (activeSection == "RETURNS") {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize().testTag("admin_return_tickets_list")
            ) {
                if (returnTickets.isEmpty()) {
                    item {
                        Text(
                            "No customer return tickets submitted yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(returnTickets, key = { it.id }) { ticket ->
                    val imgs = remember(ticket.imageUris) { ticket.imageUris.split("|").filter { it.isNotBlank() } }
                    val vids = remember(ticket.videoUris) { ticket.videoUris.split("|").filter { it.isNotBlank() } }
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${ticket.ticketNumber} • ${ticket.ticketStatus}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                Text(ticket.orderCode, style = MaterialTheme.typography.labelLarge)
                            }
                            Text("Customer: ${ticket.customerName} | Ph: ${ticket.customerPhone}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("Product: ${ticket.productSummary}", style = MaterialTheme.typography.bodyMedium)
                            Text("Service: ${ticket.serviceType} | Reason: ${ticket.returnReason}", style = MaterialTheme.typography.bodySmall)
                            if (ticket.otherOptionDetails.isNotBlank()) {
                                Text("Other Option: ${ticket.otherOptionDetails}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            }
                            Text("Tracking: ${ticket.trackingNumber} | AWB: ${ticket.awbNumber} (${ticket.courierName})", style = MaterialTheme.typography.labelMedium, color = SuccessGreen)
                            Text("Media Proof: ${imgs.size} Images • ${vids.size} Videos", style = MaterialTheme.typography.labelSmall)
                            if (imgs.isNotEmpty()) {
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    imgs.forEach { uri ->
                                        GyanviAsyncImage(
                                            imageUri = uri,
                                            contentDescription = "Customer return photo",
                                            maxSizePx = 140,
                                            modifier = Modifier.size(52.dp).clip(RoundedCornerShape(8.dp))
                                        )
                                    }
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { managingReturnTicket = ticket },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_manage_return_ticket_${ticket.id}")
                                ) {
                                    Text("Manage Ticket / AWB")
                                }
                                if (ticket.ticketStatus != "RESOLVED") {
                                    FilledTonalButton(
                                        onClick = {
                                            viewModel.updateProductReturnTicket(
                                                ticket = ticket,
                                                ticketStatus = "RESOLVED",
                                                supportReply = ticket.supportReply.ifBlank { "Return verified & resolved by Gyanvi Support." }
                                            )
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Resolve")
                                    }
                                }
                            }
                        }
                    }
                }
                if (sellerClaims.isNotEmpty()) {
                    item {
                        HorizontalDivider()
                        Spacer(Modifier.height(4.dp))
                        Text("Seller Return/RTO & Wrong-Return Claims (${sellerClaims.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    items(sellerClaims, key = { "clm_${it.id}" }) { claim ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${claim.claimNumber} • ${claim.claimStatus}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                    Text(claim.orderCode, style = MaterialTheme.typography.labelLarge)
                                }
                                Text(claim.issueTitle, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(claim.description, style = MaterialTheme.typography.bodySmall)
                                Text("Track: ${claim.trackingNumber} | AWB: ${claim.awbNumber} | RTO: ${claim.rtoStatus}", style = MaterialTheme.typography.labelSmall, color = SuccessGreen)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { managingSellerClaim = claim },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Review / Compensate")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
        if (pendingCount > 0) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("$pendingCount Pending Orders awaiting approval", style = MaterialTheme.typography.titleSmall)
                    Button(
                        onClick = { viewModel.bulkAcceptPendingOrders() },
                        modifier = Modifier.testTag("admin_bulk_accept_orders")
                    ) {
                        Text("Bulk Accept All")
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "ALL", "PENDING", "ACCEPTED", "HOLD", "PROCESSING", "READY_TO_SHIP",
                "TRANSIT", "DELIVERED", "RETURN_REQUESTED", "EXCHANGE_REQUESTED",
                "QUALITY_CHECK", "RETURNED", "RTO", "REFUNDED", "REJECTED"
            ).forEach { st ->
                val count = if (st == "ALL") orders.size else (statusCounts[st] ?: 0)
                FilterChip(
                    selected = selectedStatus == st,
                    onClick = { selectedStatus = st },
                    label = { Text("${st.replace("_", " ")} ($count)") }
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(filtered, key = { it.id }) { order ->
                val dt = remember(order.createdAt) { ShareAndExportUtils.formatDateTime(order.createdAt) }
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${order.orderCode} • ${order.orderStatus.replace("_", " ")}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            Text("₹${order.totalPayable.toInt()} (${order.paymentMode})", style = MaterialTheme.typography.titleSmall)
                        }
                        Text("Customer: ${order.customerName} | Ph: ${order.customerPhone}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text("Address: ${order.address}, ${order.city}, ${order.state}, ${order.country} - ${order.pincode}", style = MaterialTheme.typography.bodyMedium)
                        Text("Qty: ${order.totalQty} | Date & Time: $dt", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(order.itemsSummary, style = MaterialTheme.typography.bodyMedium)
                        if (order.customerNote.isNotBlank()) {
                            Text("Customer Note: ${order.customerNote}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                        }
                        if (order.youtubeVideoLink.isNotBlank()) {
                            AssistChip(
                                onClick = { ShareAndExportUtils.openExternalUrl(context, order.youtubeVideoLink) },
                                label = { Text("Watch Attached Video") },
                                leadingIcon = { Icon(Icons.Outlined.PlayCircle, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                        if (order.attachedMediaUri.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GyanviAsyncImage(
                                    imageUri = order.attachedMediaUri,
                                    contentDescription = "Customer order media",
                                    maxSizePx = 160,
                                    modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp))
                                )
                                Text("Buyer Media Attached", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        if (order.returnReason.isNotBlank()) {
                            Text(
                                "Return/Exchange: ${order.returnReason}" + if (order.exchangeSize.isNotBlank()) " (Swap -> ${order.exchangeSize})" else "",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Text("Courier: ${order.courierName} | AWB: ${order.awbNumber} | Stage ${order.trackingStage12}/12 (OTP: ${order.deliveryOtp})", style = MaterialTheme.typography.labelMedium, color = SuccessGreen)

                        Spacer(Modifier.height(4.dp))
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (order.orderStatus == "PENDING" || order.orderStatus == "HOLD") {
                                Button(onClick = { viewModel.updateOrderStatus(order, "ACCEPTED") }) { Text("Accept") }
                                OutlinedButton(onClick = { viewModel.updateOrderStatus(order, "HOLD") }) { Text("Hold") }
                                OutlinedButton(onClick = { viewModel.updateOrderStatus(order, "REJECTED") }) { Text("Reject") }
                            }
                            if (order.orderStatus == "ACCEPTED") {
                                FilledTonalButton(onClick = { viewModel.updateOrderStatus(order, "PROCESSING") }) { Text("Mark Processing") }
                            }
                            if (order.orderStatus == "PROCESSING") {
                                FilledTonalButton(onClick = { viewModel.updateOrderStatus(order, "READY_TO_SHIP") }) { Text("Ready to Ship") }
                            }
                            if (order.orderStatus == "ACCEPTED" || order.orderStatus == "PROCESSING" || order.orderStatus == "READY_TO_SHIP") {
                                Button(onClick = { shipDialogOrder = order }) { Text("Ship Now") }
                            }
                            if (order.orderStatus == "TRANSIT") {
                                FilledTonalButton(onClick = { viewModel.updateOrderStatus(order, "DELIVERED") }) { Text("Manual Deliver") }
                                OutlinedButton(onClick = { viewModel.updateOrderStatus(order, "RTO") }) { Text("Mark RTO") }
                            }
                            if (order.orderStatus == "RETURN_REQUESTED" || order.orderStatus == "EXCHANGE_REQUESTED") {
                                Button(onClick = { viewModel.updateOrderStatus(order, "QUALITY_CHECK") }) { Text("Quality Check") }
                            }
                            if (order.orderStatus == "QUALITY_CHECK" || order.orderStatus == "RETURNED" || order.orderStatus == "RTO") {
                                Button(onClick = { viewModel.approveReturnOrRtoRefund(order, "REFUNDED") }) { Text("Approve Refund") }
                            }
                            OutlinedButton(onClick = { editCustomerOrder = order }) { Text("Customer Info") }
                            OutlinedButton(onClick = { coroutineScope.launch { ShareAndExportUtils.printOrderEntityAsync(context, order) } }) {
                                Icon(Icons.Outlined.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Print Out")
                            }
                            OutlinedButton(onClick = { coroutineScope.launch { ShareAndExportUtils.printGstInvoiceAsync(context, order, settings) } }) {
                                Icon(Icons.Outlined.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("GST Invoice")
                            }
                        }
                    }
                }
            }
        }
        }
    }

    managingReturnTicket?.let { tkt ->
        var editTracking by remember(tkt.id) { mutableStateOf(tkt.trackingNumber) }
        var editAwb by remember(tkt.id) { mutableStateOf(tkt.awbNumber) }
        var editStatus by remember(tkt.id) { mutableStateOf(tkt.ticketStatus) }
        var editReply by remember(tkt.id) { mutableStateOf(tkt.supportReply) }
        AlertDialog(
            onDismissRequest = { managingReturnTicket = null },
            title = { Text("Manage Return ${tkt.ticketNumber}") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()).testTag("admin_manage_return_dialog"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Order: ${tkt.orderCode} • ${tkt.productSummary}", style = MaterialTheme.typography.bodySmall)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("OPEN", "PICKUP_SCHEDULED", "IN_TRANSIT", "QC_PASSED", "RESOLVED", "REJECTED").forEach { st ->
                            FilterChip(
                                selected = editStatus == st,
                                onClick = { editStatus = st },
                                label = { Text(st) }
                            )
                        }
                    }
                    OutlinedTextField(value = editTracking, onValueChange = { editTracking = it }, label = { Text("Tracking Number") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = editAwb, onValueChange = { editAwb = it }, label = { Text("AWB Number") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = editReply, onValueChange = { editReply = it }, label = { Text("Support Reply to Customer") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateProductReturnTicket(
                        ticket = tkt,
                        trackingNumber = editTracking,
                        awbNumber = editAwb,
                        ticketStatus = editStatus,
                        supportReply = editReply
                    )
                    managingReturnTicket = null
                }) { Text("Save Ticket") }
            },
            dismissButton = {
                TextButton(onClick = { managingReturnTicket = null }) { Text("Cancel") }
            }
        )
    }

    managingSellerClaim?.let { clm ->
        var editClaimStatus by remember(clm.id) { mutableStateOf(clm.claimStatus) }
        var editRtoStatus by remember(clm.id) { mutableStateOf(clm.rtoStatus) }
        var editComp by remember(clm.id) { mutableStateOf(clm.compensationAmount.toInt().toString()) }
        var editReply by remember(clm.id) { mutableStateOf(clm.adminReply) }
        AlertDialog(
            onDismissRequest = { managingSellerClaim = null },
            title = { Text("Manage Seller Claim ${clm.claimNumber}") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(clm.issueTitle, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("OPEN", "UNDER_REVIEW", "APPROVED", "COMPENSATED", "REJECTED").forEach { st ->
                            FilterChip(selected = editClaimStatus == st, onClick = { editClaimStatus = st }, label = { Text(st) })
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("IN_TRANSIT", "OUT_FOR_DELIVERY", "DELIVERED", "LOST", "NO_RETURN_NO_CHARGE", "DISPOSED").forEach { st ->
                            FilterChip(selected = editRtoStatus == st, onClick = { editRtoStatus = st }, label = { Text(st) })
                        }
                    }
                    OutlinedTextField(value = editComp, onValueChange = { editComp = it.filter { c -> c.isDigit() } }, label = { Text("Compensation ₹") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = editReply, onValueChange = { editReply = it }, label = { Text("Admin Resolution Note") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateSellerReturnClaim(
                        claim = clm,
                        claimStatus = editClaimStatus,
                        rtoStatus = editRtoStatus,
                        compensationAmount = editComp.toDoubleOrNull() ?: 0.0,
                        adminReply = editReply
                    )
                    managingSellerClaim = null
                }) { Text("Save Claim") }
            },
            dismissButton = { TextButton(onClick = { managingSellerClaim = null }) { Text("Cancel") } }
        )
    }

    shipDialogOrder?.let { ord ->
        var selCourier by remember { mutableStateOf(ord.courierName) }
        var awb by remember { mutableStateOf(if (ord.awbNumber.startsWith("PENDING")) "SR${(100000..999999).random()}IN" else ord.awbNumber) }
        AlertDialog(
            onDismissRequest = { shipDialogOrder = null },
            title = { Text("Ship Order ${ord.orderCode}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Select Courier:", style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        couriers.forEach { c ->
                            FilterChip(selected = selCourier == c.name, onClick = { selCourier = c.name }, label = { Text(c.name) })
                        }
                    }
                    OutlinedTextField(value = selCourier, onValueChange = { selCourier = it }, label = { Text("Courier Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = awb, onValueChange = { awb = it }, label = { Text("AWB Number") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateOrderStatus(ord, "TRANSIT", selCourier, awb)
                    shipDialogOrder = null
                }) { Text("Dispatch & Transit") }
            },
            dismissButton = { TextButton(onClick = { shipDialogOrder = null }) { Text("Cancel") } }
        )
    }

    editCustomerOrder?.let { ord ->
        var cName by remember { mutableStateOf(ord.customerName) }
        var cPhone by remember { mutableStateOf(ord.customerPhone) }
        var cAddr by remember { mutableStateOf(ord.address) }
        var cCity by remember { mutableStateOf(ord.city) }
        var cState by remember { mutableStateOf(ord.state) }
        var cPin by remember { mutableStateOf(ord.pincode) }
        AlertDialog(
            onDismissRequest = { editCustomerOrder = null },
            title = { Text("Edit Customer Info — ${ord.orderCode}") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = cName, onValueChange = { cName = it }, label = { Text("Customer Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = cPhone, onValueChange = { cPhone = it }, label = { Text("Mobile Number") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = cAddr, onValueChange = { cAddr = it }, label = { Text("Address") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = cCity, onValueChange = { cCity = it }, label = { Text("City") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = cState, onValueChange = { cState = it }, label = { Text("State") }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = cPin, onValueChange = { cPin = it }, label = { Text("Pincode") }, modifier = Modifier.fillMaxWidth())
                    OutlinedButton(
                        onClick = { coroutineScope.launch { ShareAndExportUtils.printOrderEntityAsync(context, ord) } },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Print Out Order Slip")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateOrderCustomerInfo(
                        ord.copy(customerName = cName, customerPhone = cPhone, address = cAddr, city = cCity, state = cState, pincode = cPin)
                    )
                    editCustomerOrder = null
                }) { Text("Save & Update Slip") }
            },
            dismissButton = {
                TextButton(onClick = { editCustomerOrder = null }) { Text("Cancel") }
            }
        )
    }
}
