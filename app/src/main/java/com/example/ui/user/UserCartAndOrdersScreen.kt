package com.example.ui.user

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.GyanviViewModel
import com.example.ui.components.GyanviAsyncImage
import com.example.ui.components.OrderStage12Stepper
import com.example.ui.components.OrderStageStepper
import com.example.ui.theme.SuccessGreen
import android.graphics.Bitmap
import com.example.util.QrCodeUtils
import com.example.util.ShareAndExportUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.max

@Composable
fun UserCartScreen(
    viewModel: GyanviViewModel,
    onOrderPlaced: () -> Unit
) {
    val user by viewModel.currentUser.collectAsStateWithLifecycle()
    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val coupons by viewModel.coupons.collectAsStateWithLifecycle()
    val settings by viewModel.storeSettings.collectAsStateWithLifecycle()
    val savedAddresses by viewModel.deliveryAddresses.collectAsStateWithLifecycle()
    val savedMethods by viewModel.savedPaymentMethods.collectAsStateWithLifecycle()

    val productsMap = remember(products) { products.associateBy { it.id } }

    var couponInput by remember { mutableStateOf("") }
    var appliedCoupon by remember { mutableStateOf<CouponEntity?>(null) }
    var paymentMode by remember { mutableStateOf("PREPAID") } // COD, PREPAID, WALLET

    var cName by remember(user?.id) { mutableStateOf(user?.name ?: "") }
    var cPhone by remember(user?.id) { mutableStateOf(user?.phone ?: "") }
    var cAddress by remember(user?.id) { mutableStateOf(user?.primaryAddress ?: "") }
    var cCity by remember(user?.id) { mutableStateOf(user?.city ?: "Surat") }
    var cState by remember(user?.id) { mutableStateOf(user?.state ?: "Gujarat") }
    var cCountry by remember(user?.id) { mutableStateOf(user?.country ?: "India") }
    var cPincode by remember(user?.id) { mutableStateOf(user?.pincode ?: "395002") }

    if (cartItems.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Outlined.ShoppingBag, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(10.dp))
                Text("Your Gyanvi Boutique Bag is Empty", style = MaterialTheme.typography.titleLarge)
                Text("Add dresses from Catalog to place COD, Prepaid, or Wallet orders.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        return
    }

    val activeCoupons = remember(coupons) { coupons.filter { it.isActive } }
    val subtotal = remember(cartItems, productsMap) {
        cartItems.sumOf { ci ->
            val unitP = if (ci.unitPrice > 0.0) ci.unitPrice else (productsMap[ci.productId]?.effectivePriceForSize(ci.selectedSizeName) ?: 0.0)
            unitP * ci.quantity
        }
    }
    val shipping = remember(cartItems, productsMap) {
        cartItems.sumOf { productsMap[it.productId]?.shippingPrice ?: 0.0 }
    }
    val couponDisc = remember(cartItems, productsMap, subtotal, appliedCoupon) {
        computeCollectionCouponDiscount(appliedCoupon, cartItems, productsMap, subtotal)
    }
    val afterCoupon = max(0.0, subtotal - couponDisc)
    val prepaidDisc = remember(afterCoupon, paymentMode, settings) {
        if (paymentMode == "PREPAID") {
            if (settings.prepaidDiscountType == "PERCENT") afterCoupon * (settings.prepaidDiscountValue / 100.0)
            else settings.prepaidDiscountValue
        } else 0.0
    }
    val totalPayable = max(0.0, afterCoupon - prepaidDisc + shipping)
    val codAdvance = remember(totalPayable, paymentMode, settings) {
        if (paymentMode == "COD") {
            if (settings.codAdvanceType == "PERCENT") totalPayable * (settings.codAdvanceValue / 100.0)
            else settings.codAdvanceValue
        } else 0.0
    }
    val totalWeightGrams = remember(cartItems, productsMap) {
        cartItems.sumOf { (productsMap[it.productId]?.weightGrams ?: 450) * it.quantity }
    }
    var estimatorCourier by remember(settings.defaultCourierName) {
        mutableStateOf(settings.defaultCourierName.ifBlank { "Shiprocket Express" })
    }
    val shippingEstimate = remember(cPincode, estimatorCourier, totalWeightGrams, subtotal) {
        estimateShippingRate(cPincode, estimatorCourier, totalWeightGrams, subtotal)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(cartItems, key = { it.id }) { ci ->
            val prod = productsMap[ci.productId]
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GyanviAsyncImage(
                            imageUri = prod?.imageUri ?: "drawable:img_cat_ethnic",
                            contentDescription = prod?.name ?: "Dress",
                            modifier = Modifier.size(68.dp).clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(prod?.name ?: "Dress Item", style = MaterialTheme.typography.titleSmall)
                            Text("${ci.selectedSizeName} (${ci.selectedSizeNumber}) • ${ci.selectedColour}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            val unitP = if (ci.unitPrice > 0.0) ci.unitPrice else (prod?.effectivePriceForSize(ci.selectedSizeName) ?: 0.0)
                            Text("₹${(unitP * ci.quantity).toInt()}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = { viewModel.deleteCartItem(ci) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Remove item", tint = MaterialTheme.colorScheme.error)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FilledTonalIconButton(onClick = { viewModel.updateCartItem(ci.copy(quantity = ci.quantity - 1)) }, modifier = Modifier.size(44.dp)) {
                                Icon(Icons.Filled.Remove, contentDescription = "Decrease")
                            }
                            Text("  ${ci.quantity}  ", style = MaterialTheme.typography.titleSmall)
                            FilledTonalIconButton(onClick = { viewModel.updateCartItem(ci.copy(quantity = ci.quantity + 1)) }, modifier = Modifier.size(44.dp)) {
                                Icon(Icons.Filled.Add, contentDescription = "Increase")
                            }
                        }
                        if (ci.attachedMediaUri.isNotBlank()) {
                            AssistChip(onClick = {}, label = { Text("Media Attached") })
                        }
                    }

                    var noteDraft by remember(ci.id) { mutableStateOf(ci.customerNote) }
                    var ytDraft by remember(ci.id) { mutableStateOf(ci.youtubeBucketLink) }
                    val latestCi by rememberUpdatedState(ci)

                    LaunchedEffect(ci.id, noteDraft, ytDraft) {
                        if (noteDraft != latestCi.customerNote || ytDraft != latestCi.youtubeBucketLink) {
                            delay(350)
                            viewModel.updateCartItem(latestCi.copy(customerNote = noteDraft, youtubeBucketLink = ytDraft))
                        }
                    }

                    OutlinedTextField(
                        value = noteDraft,
                        onValueChange = { noteDraft = it },
                        label = { Text("Order Note") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = ytDraft,
                        onValueChange = { ytDraft = it },
                        label = { Text("Bucket YouTube Video Link") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Coupon Card
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Apply Offer / Coupon Code", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = couponInput,
                            onValueChange = { couponInput = it.uppercase() },
                            label = { Text("Coupon Code") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            val match = coupons.firstOrNull { it.isActive && it.code.equals(couponInput.trim(), ignoreCase = true) }
                            if (match != null) {
                                val disc = computeCollectionCouponDiscount(match, cartItems, productsMap, subtotal)
                                if (disc > 0.0) {
                                    appliedCoupon = match
                                    viewModel.notify("Coupon ${match.code} applied (-₹${disc.toInt()})!")
                                } else {
                                    viewModel.notify("Coupon ${match.code} applies only to '${match.collectionName}' (${match.startDate}..${match.validTo})")
                                }
                            } else {
                                viewModel.notify("Invalid or inactive coupon code")
                            }
                        }) {
                            Text("Apply")
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        activeCoupons.forEach { cp ->
                            SuggestionChip(
                                onClick = {
                                    couponInput = cp.code
                                    val disc = computeCollectionCouponDiscount(cp, cartItems, productsMap, subtotal)
                                    if (disc > 0.0) {
                                        appliedCoupon = cp
                                        viewModel.notify("Coupon ${cp.code} applied (-₹${disc.toInt()})!")
                                    } else {
                                        viewModel.notify("Coupon ${cp.code} applies only to '${cp.collectionName}' (${cp.startDate}..${cp.validTo})")
                                    }
                                },
                                label = { Text("${cp.code} (${cp.collectionName})") }
                            )
                        }
                    }
                }
            }
        }

        // Payment Mode + Price Details
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Choose Payment Mode", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FilterChip(
                            selected = paymentMode == "PREPAID",
                            onClick = { paymentMode = "PREPAID" },
                            label = { Text("Prepaid (${settings.paymentGateway})") },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = paymentMode == "COD",
                            onClick = { paymentMode = "COD" },
                            enabled = settings.codAllowed,
                            label = { Text("COD") },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = paymentMode == "WALLET",
                            onClick = { paymentMode = "WALLET" },
                            label = { Text("Wallet ₹${user?.walletBalance?.toInt() ?: 0}") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (savedMethods.isNotEmpty()) {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            savedMethods.forEach { method ->
                                SuggestionChip(
                                    onClick = {
                                        paymentMode = "PREPAID"
                                        viewModel.notify("Selected ${method.label} (${method.maskedHandle})")
                                    },
                                    label = { Text("${method.label}: ${method.maskedHandle}") }
                                )
                            }
                        }
                    }

                    HorizontalDivider()
                    PriceRow("Subtotal", "₹${subtotal.toInt()}")
                    if (couponDisc > 0) PriceRow("Coupon (${appliedCoupon?.code})", "-₹${couponDisc.toInt()}", SuccessGreen)
                    if (prepaidDisc > 0) PriceRow("Prepaid Discount", "-₹${prepaidDisc.toInt()}", SuccessGreen)
                    PriceRow("Shipping", if (shipping == 0.0) "FREE" else "₹${shipping.toInt()}")
                    HorizontalDivider()
                    PriceRow("Total Payable", "₹${totalPayable.toInt()}", MaterialTheme.colorScheme.primary, bold = true)
                    if (paymentMode == "COD" && codAdvance > 0) {
                        PriceRow("COD Advance Due Now", "₹${codAdvance.toInt()}", MaterialTheme.colorScheme.tertiary)
                        PriceRow("Balance on Delivery", "₹${max(0.0, totalPayable - codAdvance).toInt()}")
                    }
                    HorizontalDivider()
                    Text("Shipping Rate & Delivery Calculator (${totalWeightGrams}g)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Shiprocket Express", "Delhivery Air", "BlueDart Priority", "India Post").forEach { cr ->
                            FilterChip(selected = estimatorCourier == cr, onClick = { estimatorCourier = cr }, label = { Text(cr) })
                        }
                    }
                    Text(shippingEstimate.summaryText, style = MaterialTheme.typography.bodySmall, color = SuccessGreen)
                }
            }
        }

        // Delivery Address & Checkout Button
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Delivery Address & Customer Details", style = MaterialTheme.typography.titleSmall)
                    if (savedAddresses.isNotEmpty()) {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            savedAddresses.forEach { addr ->
                                SuggestionChip(
                                    onClick = {
                                        cName = addr.recipientName
                                        cPhone = addr.phone
                                        cAddress = addr.street
                                        cCity = addr.city
                                        cState = addr.state
                                        cPincode = addr.pincode
                                        viewModel.notify("Filled address: ${addr.label}")
                                    },
                                    label = { Text("${addr.label} (${addr.pincode})") }
                                )
                            }
                        }
                    }
                    OutlinedTextField(value = cName, onValueChange = { cName = it }, label = { Text("Customer Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = cPhone, onValueChange = { cPhone = it }, label = { Text("Mobile Number") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = cAddress, onValueChange = { cAddress = it }, label = { Text("Full Address") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = cCity, onValueChange = { cCity = it }, label = { Text("City") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = cState, onValueChange = { cState = it }, label = { Text("State") }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = cCountry, onValueChange = { cCountry = it }, label = { Text("Country") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = cPincode, onValueChange = { cPincode = it }, label = { Text("Pincode") }, modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(6.dp))
                    Button(
                        onClick = {
                            if (cName.isBlank() || cPhone.isBlank() || cAddress.isBlank()) {
                                viewModel.notify("Please fill Name, Mobile, and Address")
                                return@Button
                            }
                            viewModel.placeOrder(
                                customerName = cName,
                                customerPhone = cPhone,
                                address = cAddress,
                                city = cCity,
                                state = cState,
                                country = cCountry,
                                pincode = cPincode,
                                paymentMode = paymentMode,
                                coupon = appliedCoupon
                            ) { res ->
                                if (res.isSuccess) onOrderPlaced()
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("place_order_button")
                    ) {
                        Text("Place $paymentMode Order • ₹${totalPayable.toInt()}", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun PriceRow(label: String, value: String, color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface, bold: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium, color = color)
        Text(value, style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium, fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold, color = color)
    }
}

@Composable
fun UserOrdersScreen(
    viewModel: GyanviViewModel
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val orders by viewModel.userOrders.collectAsStateWithLifecycle()
    val trackingEvents by viewModel.allTrackingEvents.collectAsStateWithLifecycle()
    val settings by viewModel.storeSettings.collectAsStateWithLifecycle()
    var statusFilter by remember { mutableStateOf("ALL") }
    var selectedQrOrder by remember { mutableStateOf<OrderEntity?>(null) }
    var videoEditOrder by remember { mutableStateOf<OrderEntity?>(null) }
    var liveTrackingOrder by remember { mutableStateOf<OrderEntity?>(null) }
    var returnOrder by remember { mutableStateOf<OrderEntity?>(null) }

    val filtered = remember(orders, statusFilter) {
        if (statusFilter == "ALL") orders else orders.filter { it.orderStatus == statusFilter }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("ALL", "PENDING", "ACCEPTED", "PROCESSING", "TRANSIT", "DELIVERED", "RETURN_REQUESTED", "EXCHANGE_REQUESTED", "REFUNDED", "REJECTED").forEach { st ->
                FilterChip(
                    selected = statusFilter == st,
                    onClick = { statusFilter = st },
                    label = { Text(st.replace("_", " ")) }
                )
            }
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No orders in '$statusFilter'", style = MaterialTheme.typography.titleMedium)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filtered, key = { it.id }) { order ->
                    val dateStr = remember(order.createdAt) { ShareAndExportUtils.formatDateTime(order.createdAt) }
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(order.orderCode, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Text("${order.paymentMode} • ₹${order.totalPayable.toInt()}", style = MaterialTheme.typography.titleSmall)
                            }
                            Text(dateStr, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(order.itemsSummary, style = MaterialTheme.typography.bodyMedium)
                            Text("Courier: ${order.courierName} | AWB: ${order.awbNumber}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)

                            OrderStageStepper(status = order.orderStatus)
                            OrderStage12Stepper(stage12 = order.trackingStage12, orderStatus = order.orderStatus)

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                            ) {
                                FilledTonalButton(onClick = { liveTrackingOrder = order }) {
                                    Icon(Icons.Outlined.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Live Track")
                                }
                                OutlinedButton(onClick = { selectedQrOrder = order }) {
                                    Icon(Icons.Outlined.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("QR Slip")
                                }
                                OutlinedButton(
                                    onClick = {
                                        coroutineScope.launch {
                                            ShareAndExportUtils.printGstInvoiceAsync(context, order, settings)
                                        }
                                    }
                                ) {
                                    Icon(Icons.Outlined.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("GST Invoice")
                                }
                                OutlinedButton(
                                    onClick = {
                                        coroutineScope.launch {
                                            ShareAndExportUtils.printOrderEntityAsync(context, order)
                                        }
                                    }
                                ) {
                                    Icon(Icons.Outlined.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Print Out")
                                }
                                if (order.orderStatus == "DELIVERED") {
                                    OutlinedButton(onClick = { returnOrder = order }) {
                                        Icon(Icons.Outlined.AssignmentReturn, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Return / Exchange")
                                    }
                                }
                                IconButton(onClick = { videoEditOrder = order }) {
                                    Icon(Icons.Outlined.VideoLibrary, contentDescription = "YouTube Video Link")
                                }
                            }
                            if (order.returnReason.isNotBlank()) {
                                Text(
                                    "Request: ${order.orderStatus.replace("_", " ")} • ${order.returnReason}" +
                                        if (order.exchangeSize.isNotBlank()) " (Swap: ${order.exchangeSize})" else "",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    selectedQrOrder?.let { ord ->
        val qrPayload = remember(ord.id, ord.qrPayload, ord.orderCode) { ord.qrPayload.ifBlank { ord.orderCode } }
        val qrBmp by produceState<Bitmap?>(initialValue = null, key1 = qrPayload) {
            value = QrCodeUtils.generateQrBitmapAsync(qrPayload, 420)
        }
        AlertDialog(
            onDismissRequest = { selectedQrOrder = null },
            title = { Text("Shipping QR — ${ord.orderCode}") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    qrBmp?.let { bmp ->
                        Image(bitmap = bmp.asImageBitmap(), contentDescription = "Order QR", modifier = Modifier.size(210.dp))
                    } ?: Box(modifier = Modifier.size(210.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                    Text("${ord.customerName} (${ord.customerPhone})", fontWeight = FontWeight.SemiBold)
                    Text("${ord.address}, ${ord.city}, ${ord.state}, ${ord.country} - ${ord.pincode}", style = MaterialTheme.typography.bodyMedium)
                    Text("AWB: ${ord.awbNumber} • ${ord.courierName}", style = MaterialTheme.typography.labelMedium)
                }
            },
            confirmButton = {
                Button(onClick = {
                    selectedQrOrder = null
                    coroutineScope.launch {
                        ShareAndExportUtils.printOrderEntityAsync(context, ord)
                    }
                }) {
                    Text("Print Out")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedQrOrder = null }) { Text("Close") }
            }
        )
    }

    videoEditOrder?.let { ord ->
        var ytLink by remember { mutableStateOf(ord.youtubeVideoLink) }
        AlertDialog(
            onDismissRequest = { videoEditOrder = null },
            title = { Text("Order Product YouTube Video") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ytLink,
                        onValueChange = { ytLink = it },
                        label = { Text("Paste YouTube Video URL") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (ytLink.isNotBlank()) {
                        FilledTonalButton(onClick = { ShareAndExportUtils.openExternalUrl(context, ytLink) }) {
                            Text("Watch YouTube Video")
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateOrderCustomerInfo(ord.copy(youtubeVideoLink = ytLink))
                    videoEditOrder = null
                }) { Text("Save Link") }
            },
            dismissButton = { TextButton(onClick = { videoEditOrder = null }) { Text("Cancel") } }
        )
    }

    liveTrackingOrder?.let { ord ->
        OrderLiveTrackingDialog(
            order = ord,
            trackingEvents = trackingEvents,
            onPrintGstInvoice = {
                liveTrackingOrder = null
                coroutineScope.launch { ShareAndExportUtils.printGstInvoiceAsync(context, ord, settings) }
            },
            onDismiss = { liveTrackingOrder = null }
        )
    }

    returnOrder?.let { ord ->
        ReturnExchangeOrderDialog(
            order = ord,
            onSubmit = { isEx, reason, sz ->
                viewModel.submitOrderReturnOrExchange(ord, isEx, reason, sz)
                returnOrder = null
            },
            onDismiss = { returnOrder = null }
        )
    }
}
