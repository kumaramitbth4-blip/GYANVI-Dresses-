package com.example.ui.user

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.LiveRouteMapCanvas
import com.example.ui.components.OrderStage12Stepper
import com.example.ui.theme.SuccessGreen
import com.example.util.ShareAndExportUtils

@Composable
fun SavedAddressesDialog(
    addresses: List<DeliveryAddressEntity>,
    currentUser: UserEntity,
    onSaveAddress: (DeliveryAddressEntity) -> Unit,
    onSetDefault: (DeliveryAddressEntity) -> Unit,
    onDeleteAddress: (DeliveryAddressEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var showAddForm by remember { mutableStateOf(false) }
    var label by remember { mutableStateOf("Home") }
    var recName by remember { mutableStateOf(currentUser.name) }
    var phone by remember { mutableStateOf(currentUser.phone) }
    var street by remember { mutableStateOf("") }
    var city by remember { mutableStateOf(currentUser.city.ifBlank { "Surat" }) }
    var state by remember { mutableStateOf(currentUser.state.ifBlank { "Gujarat" }) }
    var pincode by remember { mutableStateOf(currentUser.pincode.ifBlank { "395002" }) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Saved Delivery Addresses (${addresses.size})") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                addresses.forEach { addr ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("${addr.label} • ${addr.recipientName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                if (addr.isDefault) {
                                    Text("DEFAULT", style = MaterialTheme.typography.labelSmall, color = SuccessGreen, fontWeight = FontWeight.Bold)
                                }
                            }
                            Text("${addr.street}, ${addr.city}, ${addr.state} - ${addr.pincode}", style = MaterialTheme.typography.bodySmall)
                            Text("Ph: ${addr.phone}", style = MaterialTheme.typography.labelSmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (!addr.isDefault) {
                                    TextButton(onClick = { onSetDefault(addr) }) { Text("Set Default") }
                                }
                                TextButton(onClick = { onDeleteAddress(addr) }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }

                if (showAddForm) {
                    HorizontalDivider()
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Home", "Office", "Boutique").forEach { l ->
                            FilterChip(selected = label == l, onClick = { label = l }, label = { Text(l) })
                        }
                    }
                    OutlinedTextField(value = recName, onValueChange = { recName = it }, label = { Text("Recipient Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Mobile") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = street, onValueChange = { street = it }, label = { Text("Street / House No") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = state, onValueChange = { state = it }, label = { Text("State") }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = pincode, onValueChange = { pincode = it.filter { c -> c.isDigit() }.take(6) }, label = { Text("PIN Code") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            if (recName.isNotBlank() && street.isNotBlank() && pincode.length == 6) {
                                onSaveAddress(
                                    DeliveryAddressEntity(
                                        userId = currentUser.id,
                                        label = label,
                                        recipientName = recName.trim(),
                                        phone = phone.trim(),
                                        street = street.trim(),
                                        city = city.trim(),
                                        state = state.trim(),
                                        pincode = pincode.trim(),
                                        isDefault = addresses.isEmpty()
                                    )
                                )
                                showAddForm = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save Address") }
                } else {
                    OutlinedButton(onClick = { showAddForm = true }, modifier = Modifier.fillMaxWidth().testTag("add_new_address_btn")) {
                        Icon(Icons.Outlined.AddLocationAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add New Address")
                    }
                }
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Done") } }
    )
}

@Composable
fun SavedPaymentMethodsDialog(
    methods: List<SavedPaymentMethodEntity>,
    onSaveMethod: (SavedPaymentMethodEntity) -> Unit,
    onSetDefault: (SavedPaymentMethodEntity) -> Unit,
    onDeleteMethod: (SavedPaymentMethodEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var methodType by remember { mutableStateOf("UPI") }
    var label by remember { mutableStateOf("Personal UPI") }
    var handleInput by remember { mutableStateOf("") }
    var cardBrand by remember { mutableStateOf("VISA") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Saved UPI & Masked Cards") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        "Security Notice: Store only UPI handles or last 4 card digits. Never enter CVV, PIN, or full 16-digit card numbers.",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(8.dp)
                    )
                }

                methods.forEach { m ->
                    Card(shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${m.label} (${m.brand})", style = MaterialTheme.typography.titleSmall)
                                Text(m.maskedHandle, style = MaterialTheme.typography.bodySmall)
                            }
                            if (!m.isDefault) {
                                TextButton(onClick = { onSetDefault(m) }) { Text("Default") }
                            } else {
                                Text("DEFAULT", style = MaterialTheme.typography.labelSmall, color = SuccessGreen, fontWeight = FontWeight.Bold)
                            }
                            IconButton(onClick = { onDeleteMethod(m) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Remove payment method", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }

                HorizontalDivider()
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = methodType == "UPI", onClick = { methodType = "UPI"; label = "Personal UPI" }, label = { Text("UPI ID") })
                    FilterChip(selected = methodType == "CARD", onClick = { methodType = "CARD"; label = "Primary Card" }, label = { Text("Card Last 4") })
                }
                OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Nickname (e.g. GPay / HDFC)") }, modifier = Modifier.fillMaxWidth())
                if (methodType == "CARD") {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("VISA", "MASTERCARD", "RUPAY").forEach { b ->
                            FilterChip(selected = cardBrand == b, onClick = { cardBrand = b }, label = { Text(b) })
                        }
                    }
                    OutlinedTextField(
                        value = handleInput,
                        onValueChange = { handleInput = it.filter { c -> c.isDigit() }.take(4) },
                        label = { Text("Last 4 Digits Only (e.g. 4812)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    OutlinedTextField(
                        value = handleInput,
                        onValueChange = { handleInput = it },
                        label = { Text("UPI Handle (e.g. name@okaxis)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Button(
                    onClick = {
                        if (handleInput.isNotBlank()) {
                            onSaveMethod(
                                SavedPaymentMethodEntity(
                                    userId = 0L,
                                    methodType = methodType,
                                    label = label.trim().ifBlank { methodType },
                                    maskedHandle = handleInput.trim(),
                                    brand = if (methodType == "UPI") "UPI" else cardBrand,
                                    isDefault = methods.isEmpty()
                                )
                            )
                            handleInput = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("save_payment_method_btn")
                ) { Text("Save Safely") }
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Done") } }
    )
}

@Composable
fun LiveSupportChatDialog(
    messages: List<ChatMessageEntity>,
    onSendMessage: (subject: String, message: String) -> Unit,
    onDismiss: () -> Unit
) {
    var subject by remember { mutableStateOf("Order Help") }
    var input by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Live Buyer Support Chat") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Order Help", "Return & Refund", "Size & Fit", "Seller Query").forEach { s ->
                        FilterChip(selected = subject == s, onClick = { subject = s }, label = { Text(s) })
                    }
                }
                if (messages.isEmpty()) {
                    Text("Ask our boutique support team anything — we reply within minutes!", style = MaterialTheme.typography.bodySmall)
                } else {
                    messages.forEach { msg ->
                        val isSupport = msg.senderRole == "SUPPORT"
                        Surface(
                            color = if (isSupport) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("${msg.senderName} • ${msg.ticketStatus}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                Text(msg.message, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        label = { Text("Type message...") },
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            if (input.isNotBlank()) {
                                onSendMessage(subject, input)
                                input = ""
                            }
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send support message")
                    }
                }
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun OrderLiveTrackingDialog(
    order: OrderEntity,
    trackingEvents: List<OrderTrackingEventEntity>,
    onPrintGstInvoice: () -> Unit,
    onDismiss: () -> Unit
) {
    val events = remember(trackingEvents, order.id) {
        trackingEvents.filter { it.orderId == order.id }.sortedByDescending { it.stageNumber }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Live Tracking — ${order.orderCode}") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LiveRouteMapCanvas(
                    liveLat = order.liveLat,
                    liveLng = order.liveLng,
                    stage12 = order.trackingStage12,
                    destinationCity = order.city,
                    destinationState = order.state,
                    destinationPincode = order.pincode,
                    currentHubText = events.firstOrNull()?.locationText.orEmpty()
                )
                OrderStage12Stepper(stage12 = order.trackingStage12, orderStatus = order.orderStatus)

                Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Delivery Partner: ${order.deliveryPartnerName} (${order.deliveryPartnerPhone})", style = MaterialTheme.typography.labelLarge)
                        Text("4-Digit Delivery OTP: ${order.deliveryOtp} (Share only at handover)", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                }

                Text("12-Stage Dispatch Timeline", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                if (events.isEmpty()) {
                    Text(
                        "Stage ${order.trackingStage12}/12: ${TWELVE_TRACKING_STAGES.getOrElse(order.trackingStage12 - 1) { "Order Placed" }}",
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    events.forEach { ev ->
                        Text(
                            "• Stage ${ev.stageNumber}/12: ${ev.stageTitle} — ${ev.locationText} (${ShareAndExportUtils.formatShortDateTime(ev.createdAt)})",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onPrintGstInvoice) {
                Icon(Icons.Outlined.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("GST Invoice")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun ReturnExchangeOrderDialog(
    order: OrderEntity,
    onSubmit: (isExchange: Boolean, reason: String, exchangeSize: String) -> Unit,
    onDismiss: () -> Unit
) {
    var isExchange by remember { mutableStateOf(false) }
    var reason by remember { mutableStateOf("Size fit issue") }
    var targetSize by remember { mutableStateOf("M (38)") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Return / Exchange — ${order.orderCode}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !isExchange,
                        onClick = { isExchange = false },
                        label = { Text("Return & Refund") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = isExchange,
                        onClick = { isExchange = true },
                        label = { Text("Size Exchange") },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (isExchange) {
                    Text("Select Replacement Size:", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("XS (34)", "S (36)", "M (38)", "L (40)", "XL (42)", "XXL (44)", "3XL (46)").forEach { sz ->
                            FilterChip(selected = targetSize == sz, onClick = { targetSize = sz }, label = { Text(sz) })
                        }
                    }
                }
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason for Return / Exchange *") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSubmit(isExchange, reason, targetSize) }) {
                Text(if (isExchange) "Request Exchange" else "Request Return")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

