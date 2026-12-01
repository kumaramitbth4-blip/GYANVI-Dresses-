package com.example.ui.user

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.GyanviViewModel
import com.example.ui.components.GyanviAsyncImage
import com.example.ui.theme.SuccessGreen
import com.example.util.QrCodeUtils
import com.example.util.ShareAndExportUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ProductDetailScreen(
    product: ProductEntity,
    viewModel: GyanviViewModel,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onOpenSearch: () -> Unit = {},
    onOpenCart: () -> Unit = {},
    onOrderPlaced: () -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val allProducts by viewModel.products.collectAsStateWithLifecycle()
    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val coupons by viewModel.coupons.collectAsStateWithLifecycle()
    val settings by viewModel.storeSettings.collectAsStateWithLifecycle()
    val allReviews by viewModel.reviews.collectAsStateWithLifecycle()
    val wishlistedIds by viewModel.wishlistedProductIds.collectAsStateWithLifecycle()
    val followedShops by viewModel.followedShops.collectAsStateWithLifecycle()

    val isWishlisted = product.id in wishlistedIds
    val productReviews = remember(allReviews, product.id) { allReviews.filter { it.productId == product.id } }

    LaunchedEffect(product.id) {
        viewModel.recordProductView(product)
    }

    val sizeNames = remember(product.sizeName) {
        product.sizeName.split(",").map { it.trim() }.filter { it.isNotBlank() }.ifEmpty { listOf("Free Size") }
    }
    val sizeNumbers = remember(product.sizeNumber) {
        product.sizeNumber.split(",").map { it.trim() }.filter { it.isNotBlank() }.ifEmpty { listOf("38") }
    }
    val colours = remember(product.colourName) {
        product.colourName.split(",").map { it.trim() }.filter { it.isNotBlank() }.ifEmpty { listOf("Classic") }
    }
    val sizePriceMap = remember(product.sizePriceOverrides) { product.parseSizePriceMap() }

    var selectedSizeName by remember(product.id) { mutableStateOf(sizeNames.first()) }
    var selectedSizeNumber by remember(product.id) { mutableStateOf(sizeNumbers.first()) }
    var selectedColour by remember(product.id) { mutableStateOf(colours.first()) }
    var quantity by remember(product.id) { mutableIntStateOf(1) }
    var customerNote by remember(product.id) { mutableStateOf("") }
    var attachedMediaUri by remember(product.id) { mutableStateOf("") }
    var youtubeBucketLink by remember(product.id) { mutableStateOf(product.videoLink) }
    var shortVideoUri by remember(product.id, product.shortVideoUri) { mutableStateOf(product.shortVideoUri) }
    var sizeChartExpanded by remember(product.id) { mutableStateOf(false) }

    var showLongImageDialog by remember { mutableStateOf<Bitmap?>(null) }
    var showEnquiryDialog by remember { mutableStateOf(false) }
    var showReviewDialog by remember { mutableStateOf(false) }
    var showShortVideoPlayer by remember { mutableStateOf(false) }
    var showAttachMediaOptions by remember { mutableStateOf(false) }
    var showBuyNowDialog by remember { mutableStateOf(false) }
    var showDeliveryDialog by remember { mutableStateOf(false) }
    var showOfferInfoDialog by remember { mutableStateOf(false) }
    var showSellerDialog by remember { mutableStateOf(false) }
    var showSimilarModal by remember { mutableStateOf(false) }

    val galleryImages = remember(product.imageUri, product.extraMediaUris) { product.allGalleryImages() }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { galleryImages.size.coerceAtLeast(1) })
    LaunchedEffect(product.id) {
        pagerState.scrollToPage(0)
    }

    val similarVariants = remember(allProducts, product.id, product.variantGroupId, product.categoryName) {
        if (product.variantGroupId.isNotBlank()) {
            allProducts.filter { it.variantGroupId == product.variantGroupId && it.status == "ACTIVE" }
                .ifEmpty { listOf(product) }
        } else {
            val siblings = allProducts.filter {
                it.id != product.id && it.categoryName.equals(product.categoryName, ignoreCase = true) && it.status == "ACTIVE"
            }.take(5)
            listOf(product) + siblings
        }
    }
    val similarIds = remember(similarVariants) { similarVariants.map { it.id }.toSet() }
    val youMightLikeProducts = remember(allProducts, product.id) {
        allProducts.filter { it.id != product.id && it.status == "ACTIVE" }
            .sortedByDescending { it.isPromotedAd }
            .take(6)
    }
    val peopleAlsoViewedProducts = remember(allProducts, product.id, similarIds) {
        val preferred = allProducts.filter { it.id != product.id && it.id !in similarIds && it.status == "ACTIVE" }
        (if (preferred.size >= 4) preferred else allProducts.filter { it.id != product.id && it.status == "ACTIVE" }).take(6)
    }

    val effectivePrice = remember(product, selectedSizeName) { product.effectivePriceForSize(selectedSizeName) }
    val effectiveUpiPrice = remember(product, selectedSizeName) { product.effectiveUpiPrice(selectedSizeName) }
    val effectiveCodPrice = remember(product, selectedSizeName) { product.effectiveCodPrice(selectedSizeName) }
    val effectiveStrikePrice = remember(product.strikePrice, effectiveCodPrice, effectiveUpiPrice) {
        maxOf(product.strikePrice, effectiveCodPrice, effectiveUpiPrice)
    }

    val deliveryCity = currentUser?.city?.ifBlank { "Surat" } ?: "Surat"
    val deliveryPincode = currentUser?.pincode?.ifBlank { "395002" } ?: "395002"
    val deliveryDateText = remember {
        SimpleDateFormat("d MMM", Locale.ENGLISH).format(Date(System.currentTimeMillis() + 5L * 86_400_000L))
    }

    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                attachedMediaUri = withContext(Dispatchers.IO) {
                    ShareAndExportUtils.persistPickedMedia(context.applicationContext, uri, "order_media", "jpg")
                }
                viewModel.notify("Media file attached to customization!")
            }
        }
    }
    val shortVideoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val savedUri = withContext(Dispatchers.IO) {
                    ShareAndExportUtils.persistPickedMedia(context.applicationContext, uri, "short_video", "mp4")
                }
                shortVideoUri = savedUri
                viewModel.saveProduct(product.copy(shortVideoUri = savedUri))
                viewModel.notify("Short video uploaded!")
            }
        }
    }

    val qrPayload = remember(product.id, product.name, effectivePrice, product.packerName, product.packerPincode) {
        "GYANVI_PRODUCT:${product.id}|${product.name}|PRICE:${effectivePrice}|PACKER:${product.packerName}|PIN:${product.packerPincode}"
    }
    val qrBitmap by produceState<Bitmap?>(initialValue = null, key1 = qrPayload) {
        value = QrCodeUtils.generateQrBitmapAsync(qrPayload, 360)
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
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("detail_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onOpenSearch,
                        modifier = Modifier.size(48.dp).testTag("detail_search_button")
                    ) {
                        Icon(Icons.Outlined.Search, contentDescription = "Search catalog")
                    }
                    IconButton(
                        onClick = { viewModel.toggleWishlist(product) },
                        modifier = Modifier.size(48.dp).testTag("detail_wishlist_button")
                    ) {
                        Icon(
                            imageVector = if (isWishlisted) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (isWishlisted) "Remove from wishlist" else "Add to wishlist",
                            tint = if (isWishlisted) Color(0xFFD32F2F) else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    val cartTotalQty = remember(cartItems) { cartItems.sumOf { it.quantity } }
                    BadgedBox(
                        badge = {
                            if (cartTotalQty > 0) {
                                Badge { Text(cartTotalQty.toString()) }
                            }
                        }
                    ) {
                        IconButton(
                            onClick = onOpenCart,
                            modifier = Modifier.size(48.dp).testTag("detail_cart_button")
                        ) {
                            Icon(Icons.Outlined.ShoppingCart, contentDescription = "Open Cart")
                        }
                    }
                }
            }
        },
        bottomBar = {
            Surface(tonalElevation = 6.dp, shadowElevation = 8.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (product.enquiryEnabled) {
                        OutlinedButton(
                            onClick = { showEnquiryDialog = true },
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier.height(50.dp).testTag("detail_enquiry_button")
                        ) {
                            Icon(Icons.Outlined.SupportAgent, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Enquiry", maxLines = 1)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.addToCart(
                                product = product.copy(price = effectivePrice),
                                sizeName = selectedSizeName,
                                sizeNumber = selectedSizeNumber,
                                colour = selectedColour,
                                quantity = quantity,
                                note = customerNote,
                                mediaUri = attachedMediaUri,
                                youtubeBucketLink = youtubeBucketLink
                            )
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier.height(50.dp).testTag("detail_add_to_cart")
                    ) {
                        Icon(Icons.Outlined.AddShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add to Cart", maxLines = 1, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = { showBuyNowDialog = true },
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier.weight(1f).height(50.dp).testTag("detail_buy_now")
                    ) {
                        Icon(Icons.Filled.DoubleArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Buy Now", maxLines = 1, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .testTag("product_detail_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Item 0: Delivery location bar + Multi-image HorizontalPager + Similar Variants strip
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        onClick = { showDeliveryDialog = true },
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("detail_delivery_location_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Delivering to $deliveryCity - $deliveryPincode",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Change Location")
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(310.dp)
                            .clip(RoundedCornerShape(18.dp))
                    ) {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize().testTag("detail_image_pager")
                        ) { page ->
                            val img = galleryImages.getOrElse(page) { product.imageUri }
                            GyanviAsyncImage(
                                imageUri = img,
                                contentDescription = "${product.name} image ${page + 1}",
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Surface(
                            color = Color.Black.copy(alpha = 0.58f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)
                        ) {
                            Text(
                                text = product.sku.ifBlank { "s-${product.id}" },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }

                        Surface(
                            onClick = { showSimilarModal = true },
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.94f),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp)
                                .size(48.dp)
                                .testTag("detail_view_similar_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Outlined.CollectionsBookmark,
                                    contentDescription = "View Similar Products",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val dotCount = galleryImages.size.coerceAtLeast(1)
                        repeat(dotCount) { idx ->
                            val active = idx == pagerState.currentPage
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 3.dp)
                                    .height(6.dp)
                                    .width(if (active) 20.dp else 7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        if (active) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant
                                    )
                            )
                        }
                    }

                    SimilarVariantsStrip(
                        activeProduct = product,
                        variants = similarVariants,
                        onSelectVariant = { variant ->
                            viewModel.selectedProductId.value = variant.id
                        }
                    )
                }
            }

            // Item 1: Title + Wishlist/Share + Dynamic Price + UPI Offer + COD + Rating + Catalog Share buttons
            item {
                val disc = if (effectiveStrikePrice > effectiveUpiPrice && effectiveStrikePrice > 0) {
                    (((effectiveStrikePrice - effectiveUpiPrice) / effectiveStrikePrice) * 100).toInt()
                } else 0
                val ratingCount = (product.ordersCount / 3).coerceAtLeast(35) + productReviews.size

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                "${product.categoryName} • ${product.subcategoryName} • ${product.collectionName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                product.name,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { viewModel.toggleWishlist(product) }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .testTag("detail_inline_wishlist_btn")
                        ) {
                            Icon(
                                if (isWishlisted) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "Wishlist",
                                tint = if (isWishlisted) Color(0xFFD32F2F) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text("Wishlist", style = MaterialTheme.typography.labelSmall)
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    coroutineScope.launch {
                                        ShareAndExportUtils.shareProductWithLongImageAsync(
                                            context,
                                            product.copy(price = effectivePrice),
                                            preferWhatsApp = true,
                                            includeTextAsImage = currentUser?.includeTextAsImage ?: true
                                        )
                                        viewModel.recordProductShare(product, "WhatsApp")
                                    }
                                }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .testTag("detail_top_share_btn")
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = "Share")
                            Text("Share", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    if (product.showPrice) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "₹${effectiveUpiPrice.toInt()}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("detail_active_price")
                            )
                            if (effectiveStrikePrice > effectiveUpiPrice) {
                                Text(
                                    "₹${effectiveStrikePrice.toInt()}",
                                    style = MaterialTheme.typography.titleMedium,
                                    textDecoration = TextDecoration.LineThrough,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (disc > 0) {
                                Text(
                                    "$disc% off",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = SuccessGreen,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            IconButton(
                                onClick = { showOfferInfoDialog = true },
                                modifier = Modifier.size(32.dp).testTag("detail_price_info_btn")
                            ) {
                                Icon(Icons.Outlined.Info, contentDescription = "Price offer details", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        Surface(
                            color = Color(0xFFE8F5E9),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("detail_upi_offer_label")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Filled.Verified, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                                Text("UPI Offer applied for you!!", style = MaterialTheme.typography.labelLarge, color = Color(0xFF1B5E20), fontWeight = FontWeight.SemiBold)
                            }
                        }

                        Text(
                            "₹${effectiveCodPrice.toInt()} with COD",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.testTag("detail_cod_price_label")
                        )
                    } else {
                        Text(
                            "Price hidden — Tap Enquiry Now for wholesale/retail quote",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(color = SuccessGreen, shape = RoundedCornerShape(14.dp)) {
                            Text(
                                "${product.rating} ★",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text("($ratingCount)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    Text(product.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FilledTonalButton(
                            onClick = {
                                coroutineScope.launch {
                                    showLongImageDialog = ShareAndExportUtils.createLongCatalogBitmapAsync(context, product.copy(price = effectivePrice))
                                }
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("detail_long_image_btn")
                        ) {
                            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Long Image & Save", maxLines = 1)
                        }
                        Button(
                            onClick = {
                                coroutineScope.launch {
                                    ShareAndExportUtils.shareProductWithLongImageAsync(
                                        context,
                                        product.copy(price = effectivePrice),
                                        preferWhatsApp = true,
                                        includeTextAsImage = currentUser?.includeTextAsImage ?: true
                                    )
                                    viewModel.recordProductShare(product, "WhatsApp")
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("detail_whatsapp_btn")
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("WhatsApp Share", maxLines = 1)
                        }
                    }
                }
            }

            // Item 2: Select Size (per-size dynamic prices), Size Number, Colour, Size Chart, Sold By store card
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Select Size", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                sizeNames.forEachIndexed { idx, sz ->
                                    val overridePrice = sizePriceMap[sz.uppercase()]
                                    FilterChip(
                                        selected = selectedSizeName == sz,
                                        onClick = {
                                            selectedSizeName = sz
                                            sizeNumbers.getOrNull(idx)?.let { selectedSizeNumber = it }
                                        },
                                        label = {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(sz, fontWeight = FontWeight.SemiBold)
                                                if (overridePrice != null && overridePrice != product.price) {
                                                    Text("₹${overridePrice.toInt()}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                                }
                                            }
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("size_chip_$sz")
                                    )
                                }
                            }

                            Text("Size Number", style = MaterialTheme.typography.labelLarge)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                sizeNumbers.forEach { num ->
                                    FilterChip(
                                        selected = selectedSizeNumber == num,
                                        onClick = { selectedSizeNumber = num },
                                        label = { Text(num) }
                                    )
                                }
                            }

                            Text("Colour Name", style = MaterialTheme.typography.labelLarge)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                colours.forEach { col ->
                                    FilterChip(
                                        selected = selectedColour == col,
                                        onClick = { selectedColour = col },
                                        label = { Text(col) },
                                        modifier = Modifier.testTag("color_chip_$col")
                                    )
                                }
                            }

                            HorizontalDivider()
                            SizeChartAccordion(
                                expanded = sizeChartExpanded,
                                onToggle = { sizeChartExpanded = !sizeChartExpanded }
                            )
                            HorizontalDivider()
                            Text("Age: ${product.age}  •  Years: ${product.years}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            Text("Shipping: ${product.shippingType} (${if (product.shippingPrice == 0.0) "Free" else "₹${product.shippingPrice.toInt()}"})  •  COD: ${if (product.codEligible) "Yes" else "Prepaid Only"}", style = MaterialTheme.typography.bodySmall)
                            Text("Returns: ${if (product.returnAllowed) "${product.returnDays} Days Easy Return" else "Non-Returnable"}", style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    Card(
                        onClick = { showSellerDialog = true },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth().testTag("detail_sold_by_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(44.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(4.dp)) {
                                        Text("Sold by", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                    }
                                    Text(product.sellerName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, SuccessGreen)
                                ) {
                                    Text(
                                        "${product.rating} ★",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = SuccessGreen,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "View seller details")
                        }
                    }
                }
            }

            // Item 3: Product Highlights (Color, Fabric, COPY, Additional Details + QR)
            item {
                ProductHighlightsCard(
                    product = product,
                    selectedColour = selectedColour,
                    selectedSizeName = selectedSizeName,
                    selectedSizeNumber = selectedSizeNumber,
                    qrBitmap = qrBitmap,
                    onCopyHighlights = {
                        val copyText = buildString {
                            appendLine(product.name)
                            appendLine("Color: $selectedColour | Fabric: ${product.fabricMaterial}")
                            appendLine("Sizes: ${product.sizeName} | Price: ₹${effectiveUpiPrice.toInt()} (COD ₹${effectiveCodPrice.toInt()})")
                            appendLine("SKU: ${product.sku.ifBlank { "s-${product.id}" }} | Seller: ${product.sellerName}")
                        }.trim()
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(ClipData.newPlainText("Product Highlights", copyText))
                        viewModel.notify("Product highlights copied!")
                    }
                )
            }

            // Item 4: Customize Order, Video & Media (MUST remain index 4 for ExampleRobolectricTest)
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Customize Order, Video & Media", style = MaterialTheme.typography.titleMedium)

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Quantity", style = MaterialTheme.typography.titleSmall)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                FilledTonalIconButton(onClick = { if (quantity > 1) quantity-- }, modifier = Modifier.size(40.dp)) {
                                    Icon(Icons.Filled.Remove, contentDescription = "Decrease quantity")
                                }
                                Text("  $quantity  ", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                FilledTonalIconButton(onClick = { quantity++ }, modifier = Modifier.size(40.dp)) {
                                    Icon(Icons.Filled.Add, contentDescription = "Increase quantity")
                                }
                            }
                        }

                        OutlinedTextField(
                            value = customerNote,
                            onValueChange = { customerNote = it },
                            label = { Text("Add Stitching / Gift Note") },
                            modifier = Modifier.fillMaxWidth().testTag("detail_note_input")
                        )

                        OutlinedTextField(
                            value = youtubeBucketLink,
                            onValueChange = { youtubeBucketLink = it },
                            label = { Text("YouTube Video / Bucket Link") },
                            trailingIcon = {
                                IconButton(onClick = {
                                    if (youtubeBucketLink.isNotBlank()) {
                                        ShareAndExportUtils.openExternalUrl(context, youtubeBucketLink)
                                    } else {
                                        viewModel.notify("Paste a YouTube or video URL first")
                                    }
                                }) {
                                    Icon(Icons.Filled.PlayCircle, contentDescription = "Open YouTube video", tint = MaterialTheme.colorScheme.primary)
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("detail_youtube_input")
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { showAttachMediaOptions = true },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (attachedMediaUri.isBlank()) "Attach Media" else "Media Attached ✓")
                            }
                            OutlinedButton(
                                onClick = { shortVideoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.VideoCall, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (shortVideoUri.isBlank()) "Short Video" else "Replace Video")
                            }
                        }

                        if (shortVideoUri.isNotBlank()) {
                            FilledTonalButton(
                                onClick = { showShortVideoPlayer = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Watch Uploaded Short Video")
                            }
                        }
                    }
                }
            }

            // Item 5: You might also like (Ad)
            item {
                YouMightAlsoLikeStrip(
                    products = youMightLikeProducts,
                    onSelectProduct = { viewModel.selectedProductId.value = it.id }
                )
            }

            // Item 6: Customer Ratings & Reviews breakdown + Delivery ETA Change card
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CustomerRatingsBreakdownSection(
                        product = product,
                        reviews = productReviews,
                        onWriteReview = { showReviewDialog = true }
                    )

                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Outlined.LocalShipping, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "Delivery by $deliveryDateText at $deliveryPincode",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = { showDeliveryDialog = true },
                                modifier = Modifier.testTag("detail_delivery_change_btn")
                            ) {
                                Text("Change", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Item 7: PEOPLE ALSO VIEWED 2-Column Grid
            item {
                PeopleAlsoViewedGrid(
                    products = peopleAlsoViewedProducts,
                    wishlistedIds = wishlistedIds,
                    onToggleWishlist = { viewModel.toggleWishlist(it) },
                    onSelectProduct = { viewModel.selectedProductId.value = it.id }
                )
            }
        }
    }

    // Dialogs
    showLongImageDialog?.let { bmp ->
        AlertDialog(
            onDismissRequest = { showLongImageDialog = null },
            title = { Text("Long Catalog Image Preview") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Long catalog sheet",
                        modifier = Modifier.fillMaxWidth().height(340.dp).clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("Includes name, description, price, size/age/colour, packer info & QR.", style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                Button(onClick = {
                    showLongImageDialog = null
                    coroutineScope.launch {
                        ShareAndExportUtils.shareProductWithLongImageAsync(
                            context,
                            product.copy(price = effectivePrice),
                            existingBitmap = bmp,
                            preferWhatsApp = true,
                            includeTextAsImage = currentUser?.includeTextAsImage ?: true
                        )
                        viewModel.recordProductShare(product, "WhatsApp")
                    }
                }) { Text("Share WhatsApp") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showLongImageDialog = null
                    coroutineScope.launch {
                        val saved = ShareAndExportUtils.saveBitmapToGalleryAsync(context, bmp, "gyanvi_${product.id}")
                        viewModel.notify(if (saved != null) "Long catalog image saved to Gallery!" else "Saved to shared folder")
                    }
                }) { Text("Download") }
            }
        )
    }

    if (showAttachMediaOptions) {
        AlertDialog(
            onDismissRequest = { showAttachMediaOptions = false },
            title = { Text("Attach Reference Media") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            showAttachMediaOptions = false
                            mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Pick Photo / Video from Device") }
                    OutlinedButton(
                        onClick = {
                            attachedMediaUri = product.imageUri
                            showAttachMediaOptions = false
                            viewModel.notify("Boutique product reference attached!")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Attach Current Dress Reference") }
                    if (attachedMediaUri.isNotBlank()) {
                        TextButton(
                            onClick = {
                                attachedMediaUri = ""
                                showAttachMediaOptions = false
                                viewModel.notify("Media attachment cleared")
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Remove Attachment", color = MaterialTheme.colorScheme.error) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAttachMediaOptions = false }) { Text("Close") } }
        )
    }

    if (showEnquiryDialog) {
        ProductEnquiryDialog(
            product = product,
            selectedSizeName = selectedSizeName,
            currentUser = currentUser,
            onSubmit = { n, p, msg ->
                viewModel.submitLead(n, p, product, msg)
                showEnquiryDialog = false
            },
            onDismiss = { showEnquiryDialog = false }
        )
    }

    if (showReviewDialog) {
        ProductReviewDialog(
            onSubmit = { rating, title, msg, img ->
                viewModel.submitReview(product, currentUser?.name ?: "Verified Buyer", rating, title, msg, img)
                showReviewDialog = false
            },
            onDismiss = { showReviewDialog = false }
        )
    }

    if (showBuyNowDialog) {
        ProductBuyNowDialog(
            product = product,
            selectedSizeName = selectedSizeName,
            selectedSizeNumber = selectedSizeNumber,
            selectedColour = selectedColour,
            initialQuantity = quantity,
            customerNote = customerNote,
            attachedMediaUri = attachedMediaUri,
            youtubeBucketLink = youtubeBucketLink,
            currentUser = currentUser,
            coupons = coupons,
            settings = settings,
            viewModel = viewModel,
            onQuantityChange = { quantity = it },
            onOrderPlaced = {
                showBuyNowDialog = false
                onOrderPlaced()
            },
            onDismiss = { showBuyNowDialog = false }
        )
    }

    if (showDeliveryDialog) {
        DeliveryLocationQuickDialog(
            initialCity = deliveryCity,
            initialPincode = deliveryPincode,
            onSave = { city, pin ->
                viewModel.updateDeliveryLocation(city, pin)
                showDeliveryDialog = false
            },
            onDismiss = { showDeliveryDialog = false }
        )
    }

    if (showOfferInfoDialog) {
        ProductPriceOfferInfoDialog(
            product = product,
            selectedSizeName = selectedSizeName,
            onDismiss = { showOfferInfoDialog = false }
        )
    }

    if (showSellerDialog) {
        val sellerProducts = remember(allProducts, product.sellerName, product.id) {
            allProducts.filter { it.sellerName.equals(product.sellerName, ignoreCase = true) && it.id != product.id }
        }
        SellerStoreInfoDialog(
            sellerName = product.sellerName,
            sellerRating = product.rating,
            sellerProducts = sellerProducts,
            onSelectProduct = {
                showSellerDialog = false
                viewModel.selectedProductId.value = it.id
            },
            onFollowStore = {
                val match = followedShops.firstOrNull { it.shopName.equals(product.sellerName, ignoreCase = true) }
                if (match != null) {
                    viewModel.toggleFollowShop(match)
                } else {
                    viewModel.notify("Following ${product.sellerName}!")
                }
                showSellerDialog = false
            },
            onDismiss = { showSellerDialog = false }
        )
    }

    if (showSimilarModal) {
        SimilarVariantsSheetDialog(
            variants = similarVariants,
            onSelectVariant = {
                showSimilarModal = false
                viewModel.selectedProductId.value = it.id
            },
            onDismiss = { showSimilarModal = false }
        )
    }

    if (showShortVideoPlayer && shortVideoUri.isNotBlank()) {
        AlertDialog(
            onDismissRequest = { showShortVideoPlayer = false },
            title = { Text("Short Video — ${product.name}") },
            text = {
                AndroidView(
                    modifier = Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(12.dp)),
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            val controller = MediaController(ctx)
                            controller.setAnchorView(this)
                            setMediaController(controller)
                            setOnErrorListener { _, _, _ ->
                                viewModel.notify("Unable to play selected video format")
                                showShortVideoPlayer = false
                                true
                            }
                            setVideoURI(Uri.parse(shortVideoUri))
                            setOnPreparedListener { mp ->
                                mp.isLooping = true
                                start()
                            }
                        }
                    }
                )
            },
            confirmButton = { Button(onClick = { showShortVideoPlayer = false }) { Text("Close") } }
        )
    }
}
