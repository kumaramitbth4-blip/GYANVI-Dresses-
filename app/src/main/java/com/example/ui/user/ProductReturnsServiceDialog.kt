package com.example.ui.user

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.AssignmentReturn
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.OrderEntity
import com.example.data.ProductReturnTicketEntity
import com.example.data.UserEntity
import com.example.ui.components.GyanviAsyncImage
import com.example.ui.theme.SuccessGreen
import com.example.util.ShareAndExportUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

@Composable
fun ProductReturnsServiceDialog(
    currentUser: UserEntity,
    orders: List<OrderEntity>,
    tickets: List<ProductReturnTicketEntity>,
    isHindi: Boolean = false,
    onSubmitReturnTicket: (
        order: OrderEntity?,
        productSummary: String,
        serviceType: String,
        returnReason: String,
        otherOptionDetails: String,
        trackingNumber: String,
        awbNumber: String,
        courierName: String,
        pickupAddress: String,
        imageUris: List<String>,
        videoUris: List<String>
    ) -> Unit,
    onUpdateReturnTicket: (
        ticket: ProductReturnTicketEntity,
        trackingNumber: String,
        awbNumber: String,
        courierName: String,
        otherOptionDetails: String,
        imageUris: List<String>,
        videoUris: List<String>
    ) -> Unit,
    onDeleteReturnTicket: (ProductReturnTicketEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableStateOf("NEW") } // NEW or TICKETS
    var selectedOrderId by remember(orders) { mutableStateOf<Long?>(orders.firstOrNull()?.id) }
    val selectedOrder = remember(orders, selectedOrderId) {
        orders.firstOrNull { it.id == selectedOrderId }
    }

    var productSummary by remember(selectedOrder) {
        mutableStateOf(selectedOrder?.itemsSummary ?: "")
    }
    var serviceType by remember { mutableStateOf("CUSTOMER_RETURN_SERVICE") }
    var selectedReasonChip by remember { mutableStateOf("Size / Fit Issue") }
    var returnReason by remember { mutableStateOf("Size / Fit Issue") }
    var showOtherFields by remember { mutableStateOf(false) }
    var otherOptionDetails by remember { mutableStateOf("") }
    var trackingNumber by remember(selectedOrder) {
        mutableStateOf(
            selectedOrder?.let { "TRK-${it.orderCode.filter { ch -> ch.isDigit() }.ifBlank { "1042" }}" } ?: ""
        )
    }
    var awbNumber by remember(selectedOrder) {
        mutableStateOf(
            selectedOrder?.awbNumber?.takeUnless { it.startsWith("PENDING", ignoreCase = true) } ?: ""
        )
    }
    var courierName by remember(selectedOrder) {
        mutableStateOf(selectedOrder?.courierName?.ifBlank { "Shiprocket Reverse" } ?: "Shiprocket Reverse")
    }
    var pickupAddress by remember(currentUser, selectedOrder) {
        mutableStateOf(
            selectedOrder?.let { "${it.address}, ${it.city}, ${it.state} - ${it.pincode}" }
                ?: listOf(currentUser.primaryAddress, currentUser.city, currentUser.state, currentUser.pincode)
                    .filter { it.isNotBlank() }
                    .joinToString(", ")
        )
    }

    var pickedImages by remember { mutableStateOf<List<String>>(emptyList()) }
    var pickedVideos by remember { mutableStateOf<List<String>>(emptyList()) }
    var videoLinkInput by remember { mutableStateOf("") }
    var editingTicket by remember { mutableStateOf<ProductReturnTicketEntity?>(null) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(5)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val persisted = withContext(Dispatchers.IO) {
                    uris.map { uri ->
                        ShareAndExportUtils.persistPickedMedia(context.applicationContext, uri, "return_img", "jpg")
                    }
                }
                pickedImages = (pickedImages + persisted).distinct()
            }
        }
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val persisted = withContext(Dispatchers.IO) {
                    ShareAndExportUtils.persistPickedMedia(context.applicationContext, uri, "return_vid", "mp4")
                }
                pickedVideos = (pickedVideos + persisted).distinct()
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 560.dp)
                .heightIn(max = 720.dp)
                .testTag("product_returns_service_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            Icons.AutoMirrored.Outlined.AssignmentReturn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = if (isHindi) "प्रोडक्ट्स रिटर्न और कस्टमर सर्विस" else "Products Return & Customer Service",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Tracking, AWB, Photo/Video Proof & Support Ticket",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp).testTag("close_product_returns_dialog")
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close")
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Mode Tabs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = activeTab == "NEW",
                        onClick = { activeTab = "NEW" },
                        label = { Text(if (isHindi) "नया रिटर्न टिकट" else "New Return Request") },
                        leadingIcon = { Icon(Icons.Outlined.AddCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.weight(1f).testTag("return_tab_new")
                    )
                    FilterChip(
                        selected = activeTab == "TICKETS",
                        onClick = { activeTab = "TICKETS" },
                        label = { Text("My Tickets (${tickets.size})") },
                        leadingIcon = { Icon(Icons.Outlined.ConfirmationNumber, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.weight(1f).testTag("return_tab_tickets")
                    )
                }

                Spacer(Modifier.height(10.dp))

                if (activeTab == "NEW") {
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Customer Return Service Promise Card
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Outlined.SupportAgent, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("7-Day Customer Return & Pickup Service", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    Text(
                                        "Attach product photos/unboxing video, enter Tracking & AWB number, and raise an instant return ticket.",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }

                        // Order / Other Selector
                        Text("Select Order or Choose Other", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            orders.forEach { ord ->
                                FilterChip(
                                    selected = selectedOrderId == ord.id,
                                    onClick = { selectedOrderId = ord.id },
                                    label = { Text("${ord.orderCode} • ₹${ord.totalPayable.toInt()}") },
                                    modifier = Modifier.testTag("return_order_chip_${ord.orderCode}")
                                )
                            }
                            FilterChip(
                                selected = selectedOrderId == null,
                                onClick = {
                                    selectedOrderId = null
                                    showOtherFields = true
                                    if (productSummary == selectedOrder?.itemsSummary) productSummary = ""
                                },
                                label = { Text("Other / Custom Order") },
                                modifier = Modifier.testTag("return_order_other_chip")
                            )
                        }

                        OutlinedTextField(
                            value = productSummary,
                            onValueChange = { productSummary = it },
                            label = { Text("Product Name / Order Details *") },
                            placeholder = { Text("e.g. Royal Crimson Anarkali (M) or Other item") },
                            modifier = Modifier.fillMaxWidth().testTag("return_product_summary_input")
                        )

                        // Service Type
                        Text("Customer Return Service Type", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "CUSTOMER_RETURN_SERVICE" to "Customer Return Service",
                                "RETURN_REFUND" to "Return & Refund",
                                "SIZE_EXCHANGE" to "Size / Exchange",
                                "DEFECTIVE_ITEM" to "Defective / Damaged",
                                "OTHER" to "Other Option"
                            ).forEach { (key, label) ->
                                FilterChip(
                                    selected = serviceType == key,
                                    onClick = {
                                        serviceType = key
                                        if (key == "OTHER") showOtherFields = true
                                    },
                                    label = { Text(label) },
                                    modifier = if (key == "OTHER") Modifier.testTag("return_service_other_chip") else Modifier
                                )
                            }
                        }

                        // Return Reason & Other Option
                        Text("Return Reason", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "Size / Fit Issue",
                                "Quality Issue",
                                "Wrong Product",
                                "Damaged Parcel",
                                "Other Option"
                            ).forEach { chip ->
                                FilterChip(
                                    selected = selectedReasonChip == chip,
                                    onClick = {
                                        selectedReasonChip = chip
                                        if (chip == "Other Option") {
                                            showOtherFields = true
                                            returnReason = "Other Option"
                                        } else {
                                            returnReason = chip
                                        }
                                    },
                                    label = { Text(chip) },
                                    modifier = if (chip == "Other Option") Modifier.testTag("return_reason_other_chip") else Modifier
                                )
                            }
                        }

                        OutlinedTextField(
                            value = returnReason,
                            onValueChange = { returnReason = it },
                            label = { Text("Return Ticket Reason / Issue Description") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth().testTag("return_reason_input")
                        )

                        // Explicit Other Option Section
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Other Return Option / Custom Request", style = MaterialTheme.typography.labelLarge)
                            FilterChip(
                                selected = showOtherFields,
                                onClick = { showOtherFields = !showOtherFields },
                                label = { Text(if (showOtherFields) "Other Added" else "+ Add Other Option") },
                                modifier = Modifier.testTag("return_other_option_toggle")
                            )
                        }
                        if (showOtherFields || serviceType == "OTHER" || selectedReasonChip == "Other Option" || selectedOrderId == null) {
                            OutlinedTextField(
                                value = otherOptionDetails,
                                onValueChange = { otherOptionDetails = it },
                                label = { Text("Other Option Details (Custom Return / Pickup / Bank Preference)") },
                                placeholder = { Text("Enter custom return instructions, alternate SKU, or other option") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth().testTag("return_other_details_input")
                            )
                        }

                        // Tracking Number & AWB Number
                        Text("Tracking & Courier AWB Details", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = trackingNumber,
                                onValueChange = { trackingNumber = it },
                                label = { Text("Tracking Number") },
                                placeholder = { Text("TRK-XXXXXXX") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("return_tracking_input")
                            )
                            OutlinedButton(
                                onClick = {
                                    trackingNumber = "TRK-${Random.nextInt(1000000, 9999999)}"
                                    if (awbNumber.isBlank()) {
                                        awbNumber = "AWB-RET-${Random.nextInt(100000, 999999)}"
                                    }
                                },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("return_auto_tracking_btn")
                            ) {
                                Text("Auto")
                            }
                        }

                        OutlinedTextField(
                            value = awbNumber,
                            onValueChange = { awbNumber = it },
                            label = { Text("AWB Number") },
                            placeholder = { Text("e.g. SR482910IN or AWB-RET-123456") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("return_awb_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("Shiprocket Reverse", "Delhivery Pickup", "BlueDart Reverse", "Other Courier").forEach { c ->
                                FilterChip(
                                    selected = courierName == c,
                                    onClick = { courierName = c },
                                    label = { Text(c) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = pickupAddress,
                            onValueChange = { pickupAddress = it },
                            label = { Text("Pickup / Return Address") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth().testTag("return_pickup_address_input")
                        )

                        // Image & Video Uploads (Zero-Permission Android Photo Picker)
                        Text("Media Proof (Image Upload & Video Upload)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    imagePickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("return_upload_image_btn")
                            ) {
                                Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Images (${pickedImages.size})", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = {
                                    videoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                    )
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("return_upload_video_btn")
                            ) {
                                Icon(Icons.Outlined.VideoCall, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Video (${pickedVideos.size})", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }

                        if (pickedImages.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pickedImages.forEach { uri ->
                                    Box(modifier = Modifier.size(72.dp)) {
                                        GyanviAsyncImage(
                                            imageUri = uri,
                                            contentDescription = "Return proof photo",
                                            maxSizePx = 180,
                                            modifier = Modifier.size(72.dp).clip(RoundedCornerShape(10.dp))
                                        )
                                        FilledTonalIconButton(
                                            onClick = { pickedImages = pickedImages - uri },
                                            modifier = Modifier.size(28.dp).align(Alignment.TopEnd)
                                        ) {
                                            Icon(Icons.Outlined.Close, contentDescription = "Remove image", modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = videoLinkInput,
                                onValueChange = { videoLinkInput = it },
                                label = { Text("Unboxing Video URL / Clip Link (Optional)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("return_video_link_input")
                            )
                            FilledTonalButton(
                                onClick = {
                                    val clean = videoLinkInput.trim()
                                    if (clean.isNotBlank()) {
                                        pickedVideos = (pickedVideos + clean).distinct()
                                        videoLinkInput = ""
                                    }
                                },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("return_add_video_link_btn")
                            ) {
                                Text("Attach")
                            }
                        }

                        if (pickedVideos.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                pickedVideos.forEachIndexed { idx, vid ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                                Icon(Icons.Outlined.Videocam, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = "Video #${idx + 1}: ${vid.substringAfterLast('/')}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            IconButton(
                                                onClick = { pickedVideos = pickedVideos - vid },
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(Icons.Outlined.Delete, contentDescription = "Remove video")
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = {
                                onSubmitReturnTicket(
                                    selectedOrder,
                                    productSummary.ifBlank { selectedOrder?.itemsSummary ?: "Custom Return Product" },
                                    serviceType,
                                    returnReason.ifBlank { selectedReasonChip },
                                    otherOptionDetails,
                                    trackingNumber,
                                    awbNumber,
                                    courierName,
                                    pickupAddress,
                                    pickedImages,
                                    pickedVideos
                                )
                                activeTab = "TICKETS"
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("submit_return_ticket_btn")
                        ) {
                            Icon(Icons.Outlined.ConfirmationNumber, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (isHindi) "रिटर्न टिकट सबमिट करें" else "Raise Return Ticket & Submit")
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .testTag("my_return_tickets_list"),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (tickets.isEmpty()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Outlined.AssignmentReturn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text("No return tickets raised yet.", style = MaterialTheme.typography.titleSmall)
                                    Text("Tap 'New Return Request' to upload images/videos, add Tracking & AWB numbers, and raise a ticket.", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        } else {
                            tickets.forEach { ticket ->
                                val imgs = remember(ticket.imageUris) { ticket.imageUris.split("|").filter { it.isNotBlank() } }
                                val vids = remember(ticket.videoUris) { ticket.videoUris.split("|").filter { it.isNotBlank() } }
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.fillMaxWidth().testTag("return_ticket_card_${ticket.ticketNumber}")
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "${ticket.ticketNumber} • ${ticket.orderCode}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Surface(
                                                color = if (ticket.ticketStatus == "RESOLVED") SuccessGreen.copy(alpha = 0.15f) else MaterialTheme.colorScheme.secondaryContainer,
                                                shape = RoundedCornerShape(20.dp)
                                            ) {
                                                Text(
                                                    ticket.ticketStatus,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (ticket.ticketStatus == "RESOLVED") SuccessGreen else MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                        Text(ticket.productSummary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                        Text(
                                            "Service: ${ticket.serviceType.replace("_", " ")} • Reason: ${ticket.returnReason}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        if (ticket.otherOptionDetails.isNotBlank()) {
                                            Text(
                                                "Other Option: ${ticket.otherOptionDetails}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text("Tracking No: ${ticket.trackingNumber}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                                Text("AWB No: ${ticket.awbNumber} (${ticket.courierName})", style = MaterialTheme.typography.labelMedium, color = SuccessGreen)
                                            }
                                        }

                                        if (imgs.isNotEmpty()) {
                                            Text("Uploaded Photos (${imgs.size}):", style = MaterialTheme.typography.labelSmall)
                                            Row(
                                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                imgs.forEach { uri ->
                                                    GyanviAsyncImage(
                                                        imageUri = uri,
                                                        contentDescription = "Uploaded return image",
                                                        maxSizePx = 140,
                                                        modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp))
                                                    )
                                                }
                                            }
                                        }

                                        if (vids.isNotEmpty()) {
                                            Row(
                                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                vids.forEachIndexed { idx, vid ->
                                                    AssistChip(
                                                        onClick = {
                                                            runCatching {
                                                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(vid))
                                                                context.startActivity(intent)
                                                            }
                                                        },
                                                        label = { Text("Video #${idx + 1}") },
                                                        leadingIcon = { Icon(Icons.Outlined.PlayCircle, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                                    )
                                                }
                                            }
                                        }

                                        if (ticket.supportReply.isNotBlank()) {
                                            Text(
                                                "Support Note: ${ticket.supportReply}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = { editingTicket = ticket },
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("edit_return_ticket_${ticket.id}")
                                            ) {
                                                Text("Update Tracking / Media")
                                            }
                                            if (ticket.ticketStatus == "OPEN") {
                                                TextButton(
                                                    onClick = { onDeleteReturnTicket(ticket) },
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                ) {
                                                    Text("Cancel", color = MaterialTheme.colorScheme.error)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingTicket?.let { tkt ->
        var editTracking by remember(tkt.id) { mutableStateOf(tkt.trackingNumber) }
        var editAwb by remember(tkt.id) { mutableStateOf(tkt.awbNumber) }
        var editCourier by remember(tkt.id) { mutableStateOf(tkt.courierName) }
        var editOther by remember(tkt.id) { mutableStateOf(tkt.otherOptionDetails) }
        var editImages by remember(tkt.id) { mutableStateOf(tkt.imageUris.split("|").filter { it.isNotBlank() }) }
        var editVideos by remember(tkt.id) { mutableStateOf(tkt.videoUris.split("|").filter { it.isNotBlank() }) }

        val editImgPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(5)) { uris ->
            if (uris.isNotEmpty()) {
                scope.launch {
                    val saved = withContext(Dispatchers.IO) {
                        uris.map { ShareAndExportUtils.persistPickedMedia(context.applicationContext, it, "return_img", "jpg") }
                    }
                    editImages = (editImages + saved).distinct()
                }
            }
        }
        val editVidPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                scope.launch {
                    val saved = withContext(Dispatchers.IO) {
                        ShareAndExportUtils.persistPickedMedia(context.applicationContext, uri, "return_vid", "mp4")
                    }
                    editVideos = (editVideos + saved).distinct()
                }
            }
        }

        AlertDialog(
            onDismissRequest = { editingTicket = null },
            title = { Text("Update Ticket ${tkt.ticketNumber}") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()).testTag("edit_return_ticket_dialog"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = editTracking, onValueChange = { editTracking = it }, label = { Text("Tracking Number") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = editAwb, onValueChange = { editAwb = it }, label = { Text("AWB Number") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = editCourier, onValueChange = { editCourier = it }, label = { Text("Courier Partner") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = editOther, onValueChange = { editOther = it }, label = { Text("Other Option Details") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { editImgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("+ Image (${editImages.size})") }
                        OutlinedButton(
                            onClick = { editVidPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("+ Video (${editVideos.size})") }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateReturnTicket(tkt, editTracking, editAwb, editCourier, editOther, editImages, editVideos)
                    editingTicket = null
                }) { Text("Save Updates") }
            },
            dismissButton = {
                TextButton(onClick = { editingTicket = null }) { Text("Cancel") }
            }
        )
    }
}
