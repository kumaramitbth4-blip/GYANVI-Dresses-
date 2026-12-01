package com.example.ui.user

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.GyanviViewModel
import com.example.ui.components.GyanviAsyncImage
import com.example.ui.theme.SuccessGreen
import com.example.util.ShareAndExportUtils
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ProductEnquiryDialog(
    product: ProductEntity,
    selectedSizeName: String,
    currentUser: UserEntity?,
    onSubmit: (name: String, phone: String, message: String) -> Unit,
    onDismiss: () -> Unit
) {
    var enqName by remember { mutableStateOf(currentUser?.name ?: "") }
    var enqPhone by remember { mutableStateOf(currentUser?.phone ?: "") }
    var enqMessage by remember { mutableStateOf("Please share bulk/retail quote for ${product.name} ($selectedSizeName)") }
    var enqError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Enquiry Now — ${product.name}") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = enqName, onValueChange = { enqName = it; enqError = null }, label = { Text("Your Name") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = enqPhone, onValueChange = { enqPhone = it; enqError = null }, label = { Text("Mobile Number") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = enqMessage, onValueChange = { enqMessage = it }, label = { Text("Requirement / Message") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                if (enqError != null) {
                    Text(enqError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (enqName.isBlank() || enqPhone.isBlank()) {
                    enqError = "Please enter your name and mobile number"
                } else {
                    onSubmit(enqName.trim(), enqPhone.trim(), enqMessage.trim())
                }
            }) { Text("Submit Enquiry") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun ProductReviewDialog(
    onSubmit: (rating: Int, title: String, message: String, imageUri: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var rTitle by remember { mutableStateOf("") }
    var rMsg by remember { mutableStateOf("") }
    var rRating by remember { mutableIntStateOf(5) }
    var rImg by remember { mutableStateOf("") }
    var rError by remember { mutableStateOf<String?>(null) }

    val reviewImgPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                rImg = withContext(Dispatchers.IO) {
                    ShareAndExportUtils.persistPickedMedia(context.applicationContext, uri, "review_img", "jpg")
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Review") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    (1..5).forEach { star ->
                        IconButton(onClick = { rRating = star }) {
                            Icon(
                                if (star <= rRating) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                contentDescription = "Star $star",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
                OutlinedTextField(value = rTitle, onValueChange = { rTitle = it; rError = null }, label = { Text("Headline") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = rMsg, onValueChange = { rMsg = it; rError = null }, label = { Text("Your Review") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedButton(onClick = { reviewImgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                    Text(if (rImg.isBlank()) "Choose Photo (Optional)" else "Photo Attached ✓")
                }
                if (rError != null) {
                    Text(rError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (rTitle.isBlank() || rMsg.isBlank()) {
                    rError = "Please enter review headline and message"
                } else {
                    onSubmit(rRating, rTitle.trim(), rMsg.trim(), rImg)
                }
            }) { Text("Submit") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun ProductBuyNowDialog(
    product: ProductEntity,
    selectedSizeName: String,
    selectedSizeNumber: String,
    selectedColour: String,
    initialQuantity: Int,
    customerNote: String,
    attachedMediaUri: String,
    youtubeBucketLink: String,
    currentUser: UserEntity?,
    coupons: List<CouponEntity>,
    settings: StoreSettingsEntity,
    viewModel: GyanviViewModel,
    onQuantityChange: (Int) -> Unit,
    onOrderPlaced: () -> Unit,
    onDismiss: () -> Unit
) {
    var quantity by remember { mutableIntStateOf(initialQuantity) }
    var buyPaymentMode by remember { mutableStateOf("PREPAID") }
    var buyCouponInput by remember { mutableStateOf("") }
    var appliedCoupon by remember { mutableStateOf<CouponEntity?>(null) }
    var buyName by remember(currentUser?.id) { mutableStateOf(currentUser?.name ?: "") }
    var buyPhone by remember(currentUser?.id) { mutableStateOf(currentUser?.phone ?: "") }
    var buyAddress by remember(currentUser?.id) { mutableStateOf(currentUser?.primaryAddress ?: "") }
    var buyCity by remember(currentUser?.id) { mutableStateOf(currentUser?.city ?: "Surat") }
    var buyState by remember(currentUser?.id) { mutableStateOf(currentUser?.state ?: "Gujarat") }
    var buyCountry by remember(currentUser?.id) { mutableStateOf(currentUser?.country ?: "India") }
    var buyPincode by remember(currentUser?.id) { mutableStateOf(currentUser?.pincode ?: "395002") }
    var buyError by remember { mutableStateOf<String?>(null) }

    val unitPrice = remember(product, selectedSizeName, buyPaymentMode) {
        if (buyPaymentMode == "COD") product.effectiveCodPrice(selectedSizeName)
        else product.effectivePriceForSize(selectedSizeName)
    }
    val subtotal = unitPrice * quantity
    val shipping = product.shippingPrice
    val directCartList = remember(product.id, selectedSizeName, selectedSizeNumber, selectedColour, quantity, unitPrice) {
        listOf(
            CartItemEntity(
                userId = 0L,
                productId = product.id,
                selectedSizeName = selectedSizeName,
                selectedSizeNumber = selectedSizeNumber,
                selectedColour = selectedColour,
                quantity = quantity,
                unitPrice = unitPrice
            )
        )
    }
    val directProductsMap = remember(product) { mapOf(product.id to product) }
    val couponDisc = computeCollectionCouponDiscount(appliedCoupon, directCartList, directProductsMap, subtotal)
    val afterCoupon = max(0.0, subtotal - couponDisc)
    val prepaidDisc = if (buyPaymentMode == "PREPAID") {
        if (settings.prepaidDiscountType == "PERCENT") afterCoupon * (settings.prepaidDiscountValue / 100.0)
        else settings.prepaidDiscountValue
    } else 0.0
    val totalPayable = max(0.0, afterCoupon - prepaidDisc + shipping)
    val codAdvance = if (buyPaymentMode == "COD") {
        if (settings.codAdvanceType == "PERCENT") totalPayable * (settings.codAdvanceValue / 100.0)
        else settings.codAdvanceValue
    } else 0.0
    val canCod = settings.codAllowed && product.codEligible

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Buy Now — Direct Checkout") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(product.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Size: $selectedSizeName ($selectedSizeNumber) • $selectedColour", style = MaterialTheme.typography.bodySmall)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Qty: $quantity × ₹${unitPrice.toInt()}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                FilledTonalIconButton(onClick = { if (quantity > 1) { quantity--; onQuantityChange(quantity) } }, modifier = Modifier.size(44.dp)) {
                                    Icon(Icons.Filled.Remove, contentDescription = "Decrease quantity", modifier = Modifier.size(18.dp))
                                }
                                Text(" $quantity ", style = MaterialTheme.typography.labelLarge)
                                FilledTonalIconButton(onClick = { quantity++; onQuantityChange(quantity) }, modifier = Modifier.size(44.dp)) {
                                    Icon(Icons.Filled.Add, contentDescription = "Increase quantity", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = buyCouponInput,
                        onValueChange = { buyCouponInput = it.uppercase(); buyError = null },
                        label = { Text("Coupon Code") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = {
                        val match = coupons.firstOrNull { it.isActive && it.code.equals(buyCouponInput.trim(), ignoreCase = true) }
                        if (match != null) {
                            val disc = computeCollectionCouponDiscount(match, directCartList, directProductsMap, subtotal)
                            if (disc > 0.0) {
                                appliedCoupon = match
                                buyError = null
                                viewModel.notify("Coupon ${match.code} applied (-₹${disc.toInt()})!")
                            } else {
                                buyError = "Coupon ${match.code} is valid for '${match.collectionName}' (${match.startDate}..${match.validTo})"
                            }
                        } else {
                            buyError = "Invalid or inactive coupon code"
                        }
                    }) { Text("Apply") }
                }
                if (coupons.any { it.isActive }) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        coupons.filter { it.isActive }.forEach { cp ->
                            SuggestionChip(
                                onClick = {
                                    buyCouponInput = cp.code
                                    val disc = computeCollectionCouponDiscount(cp, directCartList, directProductsMap, subtotal)
                                    if (disc > 0.0) {
                                        appliedCoupon = cp
                                        buyError = null
                                    } else {
                                        buyError = "Coupon ${cp.code} is valid for '${cp.collectionName}' (${cp.startDate}..${cp.validTo})"
                                    }
                                },
                                label = { Text(cp.code) }
                            )
                        }
                    }
                }

                Text("Payment Mode", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = buyPaymentMode == "PREPAID", onClick = { buyPaymentMode = "PREPAID"; buyError = null }, label = { Text("Prepaid (UPI Offer)") })
                    FilterChip(selected = buyPaymentMode == "COD", onClick = { buyPaymentMode = "COD"; buyError = null }, enabled = canCod, label = { Text(if (canCod) "COD" else "COD Off") })
                    FilterChip(selected = buyPaymentMode == "WALLET", onClick = { buyPaymentMode = "WALLET"; buyError = null }, label = { Text("Wallet ₹${currentUser?.walletBalance?.toInt() ?: 0}") })
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        DetailPriceRow("Subtotal", "₹${subtotal.toInt()}")
                        if (couponDisc > 0) DetailPriceRow("Coupon (${appliedCoupon?.code})", "-₹${couponDisc.toInt()}", SuccessGreen)
                        if (prepaidDisc > 0) DetailPriceRow("Prepaid Discount", "-₹${prepaidDisc.toInt()}", SuccessGreen)
                        DetailPriceRow("Shipping", if (shipping == 0.0) "FREE" else "₹${shipping.toInt()}")
                        HorizontalDivider()
                        DetailPriceRow("Total Payable", "₹${totalPayable.toInt()}", MaterialTheme.colorScheme.primary, bold = true)
                        if (buyPaymentMode == "COD" && codAdvance > 0) {
                            DetailPriceRow("COD Advance Due Now", "₹${codAdvance.toInt()}", MaterialTheme.colorScheme.tertiary)
                            DetailPriceRow("Balance on Delivery", "₹${max(0.0, totalPayable - codAdvance).toInt()}")
                        }
                    }
                }

                Text("Delivery Address", style = MaterialTheme.typography.labelLarge)
                OutlinedTextField(value = buyName, onValueChange = { buyName = it; buyError = null }, label = { Text("Customer Name") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("buy_now_name"))
                OutlinedTextField(value = buyPhone, onValueChange = { buyPhone = it; buyError = null }, label = { Text("Mobile Number") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth().testTag("buy_now_phone"))
                OutlinedTextField(value = buyAddress, onValueChange = { buyAddress = it; buyError = null }, label = { Text("Full Address") }, modifier = Modifier.fillMaxWidth().testTag("buy_now_address"))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = buyCity, onValueChange = { buyCity = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = buyState, onValueChange = { buyState = it }, label = { Text("State") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = buyCountry, onValueChange = { buyCountry = it }, label = { Text("Country") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = buyPincode, onValueChange = { buyPincode = it }, label = { Text("Pincode") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                if (buyError != null) {
                    Text(buyError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (buyName.isBlank() || buyPhone.isBlank() || buyAddress.isBlank()) {
                        buyError = "Please enter Name, Mobile, and Delivery Address"
                        return@Button
                    }
                    viewModel.placeDirectOrder(
                        product = product.copy(price = unitPrice),
                        sizeName = selectedSizeName,
                        sizeNumber = selectedSizeNumber,
                        colour = selectedColour,
                        quantity = quantity,
                        note = customerNote,
                        mediaUri = attachedMediaUri,
                        youtubeBucketLink = youtubeBucketLink,
                        customerName = buyName.trim(),
                        customerPhone = buyPhone.trim(),
                        address = buyAddress.trim(),
                        city = buyCity.trim(),
                        state = buyState.trim(),
                        country = buyCountry.trim(),
                        pincode = buyPincode.trim(),
                        paymentMode = buyPaymentMode,
                        coupon = appliedCoupon
                    ) { res ->
                        res.onSuccess { onOrderPlaced() }.onFailure { err -> buyError = err.message ?: "Unable to place order" }
                    }
                },
                modifier = Modifier.testTag("detail_confirm_buy_now")
            ) {
                Text("Confirm & Buy • ₹${totalPayable.toInt()}")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun ProductPriceOfferInfoDialog(
    product: ProductEntity,
    selectedSizeName: String,
    onDismiss: () -> Unit
) {
    val upiPrice = product.effectiveUpiPrice(selectedSizeName)
    val codPrice = product.effectiveCodPrice(selectedSizeName)
    val mrp = maxOf(product.strikePrice, codPrice)
    val upiSavings = max(0.0, codPrice - upiPrice)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Price & UPI Offer Details") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DetailPriceRow("MRP / Listed Price", "₹${mrp.toInt()}")
                DetailPriceRow("COD Price ($selectedSizeName)", "₹${codPrice.toInt()}")
                DetailPriceRow("UPI Offer Savings", "-₹${upiSavings.toInt()}", SuccessGreen)
                HorizontalDivider()
                DetailPriceRow("Effective UPI Price", "₹${upiPrice.toInt()}", MaterialTheme.colorScheme.primary, bold = true)
                Text(
                    "Instant UPI discount is automatically applied on Prepaid UPI / GPay / PhonePe checkout.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Got it") } }
    )
}

@Composable
fun SellerStoreInfoDialog(
    sellerName: String,
    sellerRating: Double,
    sellerProducts: List<ProductEntity>,
    onSelectProduct: (ProductEntity) -> Unit,
    onFollowStore: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(sellerName, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = SuccessGreen, shape = RoundedCornerShape(6.dp)) {
                        Text("$sellerRating ★", style = MaterialTheme.typography.labelMedium, color = Color.White, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                    Text("${sellerProducts.size} Active Catalog Items • Surat Textile Hub", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                HorizontalDivider()
                Text("More from $sellerName", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                sellerProducts.take(4).forEach { sp ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectProduct(sp) }
                            .padding(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GyanviAsyncImage(imageUri = sp.imageUri, contentDescription = sp.name, maxSizePx = 120, modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sp.name, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
                            Text("${sp.colourName} • ₹${sp.price.toInt()}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        },
        confirmButton = { Button(onClick = onFollowStore) { Text("Follow Store") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun SimilarVariantsSheetDialog(
    variants: List<ProductEntity>,
    onSelectVariant: (ProductEntity) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Similar Products (${variants.size})") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                variants.forEach { v ->
                    Card(
                        onClick = { onSelectVariant(v) },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GyanviAsyncImage(imageUri = v.imageUri, contentDescription = v.name, maxSizePx = 160, modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(v.name, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("Color: ${v.colourName} • Sizes: ${v.sizeName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                Text("₹${v.price.toInt()} (COD ₹${v.effectiveCodPrice().toInt()})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
private fun DetailPriceRow(
    label: String,
    value: String,
    color: Color = MaterialTheme.colorScheme.onSurface,
    bold: Boolean = false
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, color = color)
        Text(value, style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall, fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold, color = color)
    }
}
