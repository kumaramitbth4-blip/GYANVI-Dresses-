package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import android.annotation.SuppressLint
import android.content.Context
import android.webkit.WebView
import android.webkit.WebViewClient
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.memory.MemoryCache
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import com.example.data.ProductEntity
import com.example.ui.AppMode
import com.example.ui.theme.ChampagneGoldLight
import com.example.ui.theme.SuccessGreen
import com.example.util.ShareAndExportUtils

private object GyanviImageLoaderHolder {
    @Volatile
    private var instance: ImageLoader? = null

    fun get(context: Context): ImageLoader {
        val appContext = context.applicationContext
        return instance ?: synchronized(this) {
            instance ?: ImageLoader.Builder(appContext)
                .crossfade(120)
                .memoryCache {
                    MemoryCache.Builder(appContext)
                        .maxSizePercent(0.25)
                        .build()
                }
                .respectCacheHeaders(false)
                .build()
                .also { instance = it }
        }
    }
}

@Composable
fun GyanviAsyncImage(
    imageUri: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    maxSizePx: Int = 720
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val imageLoader = remember(appContext) { GyanviImageLoaderHolder.get(appContext) }
    val model = remember(imageUri) { ShareAndExportUtils.resolveImageModel(imageUri) }
    val request = remember(appContext, model, maxSizePx) {
        ImageRequest.Builder(appContext)
            .data(model)
            .size(maxSizePx)
            .precision(Precision.INEXACT)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .build()
    }
    AsyncImage(
        model = request,
        imageLoader = imageLoader,
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = contentScale
    )
}

@Composable
fun BrandTopBar(
    storeName: String,
    appMode: AppMode,
    cartCount: Int,
    notificationCount: Int = 0,
    onModeChange: (AppMode) -> Unit,
    onSearchClick: () -> Unit,
    onNotificationsClick: () -> Unit = {},
    onQrClick: () -> Unit,
    onCartClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                GyanviAsyncImage(
                    imageUri = "drawable:img_gyanvi_logo",
                    contentDescription = "Gyanvi Dresses Logo",
                    maxSizePx = 160,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = storeName.ifBlank { "GYANVI DRESSES" },
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = MaterialTheme.typography.headlineSmall.fontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when (appMode) {
                            AppMode.USER_APP -> "Buyer Storefront"
                            AppMode.SELLER_PANEL -> "Seller Partner Hub"
                            AppMode.DELIVERY_PANEL -> "Delivery Partner Dispatch"
                            AppMode.ADMIN_PANEL -> "Admin Master Control"
                            AppMode.WEBSITE_VIEW -> "Live Web Storefront"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onSearchClick,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("top_search_button")
                ) {
                    Icon(Icons.Outlined.Search, contentDescription = "Search products")
                }
                BadgedBox(
                    badge = {
                        if (notificationCount > 0) {
                            Badge { Text(notificationCount.toString()) }
                        }
                    }
                ) {
                    IconButton(
                        onClick = onNotificationsClick,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("top_notifications_button")
                    ) {
                        Icon(Icons.Outlined.Notifications, contentDescription = "Notifications")
                    }
                }
                IconButton(
                    onClick = onQrClick,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("top_qr_button")
                ) {
                    Icon(Icons.Outlined.QrCodeScanner, contentDescription = "QR Generator and Scanner")
                }
                if (appMode == AppMode.USER_APP) {
                    BadgedBox(
                        badge = {
                            if (cartCount > 0) {
                                Badge { Text(cartCount.toString()) }
                            }
                        }
                    ) {
                        IconButton(
                            onClick = onCartClick,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("top_cart_button")
                        ) {
                            Icon(Icons.Outlined.ShoppingBag, contentDescription = "Cart")
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Compact 5-role Switcher fitting all 5 targets visibly without horizontal overflow
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                ModePill("Shop", Icons.Filled.Storefront, appMode == AppMode.USER_APP, Modifier.weight(1f).testTag("mode_user_app")) {
                    onModeChange(AppMode.USER_APP)
                }
                ModePill("Seller", Icons.Filled.Store, appMode == AppMode.SELLER_PANEL, Modifier.weight(1f).testTag("mode_seller_panel")) {
                    onModeChange(AppMode.SELLER_PANEL)
                }
                ModePill("Rider", Icons.Filled.DeliveryDining, appMode == AppMode.DELIVERY_PANEL, Modifier.weight(1f).testTag("mode_delivery_panel")) {
                    onModeChange(AppMode.DELIVERY_PANEL)
                }
                ModePill("Admin", Icons.Filled.AdminPanelSettings, appMode == AppMode.ADMIN_PANEL, Modifier.weight(1f).testTag("mode_admin_panel")) {
                    onModeChange(AppMode.ADMIN_PANEL)
                }
                ModePill("Web", Icons.Filled.Language, appMode == AppMode.WEBSITE_VIEW, Modifier.weight(1f).testTag("mode_website")) {
                    onModeChange(AppMode.WEBSITE_VIEW)
                }
            }
        }
    }
}

@Composable
private fun ModePill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(9.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                icon,
                contentDescription = label,
                modifier = Modifier.size(16.dp),
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ProductShowcaseCard(
    product: ProductEntity,
    compact: Boolean = false,
    isWishlisted: Boolean = false,
    selectionMode: Boolean = false,
    isSelected: Boolean = false,
    onToggleSelect: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    onToggleWishlist: (() -> Unit)? = null,
    onClick: () -> Unit,
    onShareWhatsApp: () -> Unit,
    onQuickEnquiry: () -> Unit,
    onQuickAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val discountPct = remember(product.price, product.strikePrice) {
        if (product.strikePrice > product.price && product.strikePrice > 0) {
            (((product.strikePrice - product.price) / product.strikePrice) * 100).toInt()
        } else 0
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selectionMode && isSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            width = if (selectionMode && isSelected) 2.dp else 1.dp,
            color = if (selectionMode && isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.combinedClickable(
                onClick = {
                    if (selectionMode && onToggleSelect != null) onToggleSelect() else onClick()
                },
                onLongClick = onLongClick
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compact) 150.dp else 190.dp)
            ) {
                GyanviAsyncImage(
                    imageUri = product.imageUri,
                    contentDescription = product.name,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .align(Alignment.BottomCenter)
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f))))
                )
                if (selectionMode) {
                    Surface(
                        onClick = { onToggleSelect?.invoke() },
                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.92f),
                        shape = CircleShape,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(34.dp)
                            .align(Alignment.TopStart)
                            .testTag("select_badge_${product.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isSelected) Icons.Filled.Check else Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = if (isSelected) "Selected" else "Select product",
                                tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                } else if (discountPct > 0) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .padding(8.dp)
                            .align(Alignment.TopStart)
                    ) {
                        Text(
                            "$discountPct% OFF",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (onToggleWishlist != null) {
                        Surface(
                            onClick = onToggleWishlist,
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.92f),
                            shadowElevation = 2.dp,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isWishlisted) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = if (isWishlisted) "Remove from wishlist" else "Add to wishlist",
                                    tint = if (isWishlisted) Color(0xFFD32F2F) else Color(0xFF424242),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                    if (product.videoLink.isNotBlank() || product.shortVideoUri.isNotBlank()) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.65f),
                            shape = CircleShape
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.PlayCircle, contentDescription = "Video available", tint = Color.White, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("Video", style = MaterialTheme.typography.labelSmall, color = Color.White)
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = ChampagneGoldLight,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            "★ ${product.rating}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF2B1F00),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    if (product.codEligible) {
                        Surface(
                            color = Color.White.copy(alpha = 0.9f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                "COD",
                                style = MaterialTheme.typography.labelSmall,
                                color = SuccessGreen,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "${product.categoryName} • ${product.subcategoryName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (product.description.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = product.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Size: ${product.sizeName} (${product.sizeNumber}) • ${product.colourName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                if (product.showPrice) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "₹${product.price.toInt()}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        if (product.strikePrice > product.price) {
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "₹${product.strikePrice.toInt()}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textDecoration = TextDecoration.LineThrough
                            )
                        }
                    }
                } else {
                    Text(
                        text = "Enquire for Price",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }

                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilledTonalButton(
                        onClick = onQuickAdd,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Outlined.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add to Cart", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onShareWhatsApp,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = "Share on WhatsApp", tint = SuccessGreen, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Share", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        if (product.enquiryEnabled) {
                            OutlinedIconButton(
                                onClick = onQuickEnquiry,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Outlined.SupportAgent, contentDescription = "Enquiry Now", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

private val ORDER_STAGES = listOf("PENDING", "ACCEPTED", "PROCESSING", "TRANSIT", "DELIVERED")

@Composable
fun OrderStageStepper(status: String, modifier: Modifier = Modifier) {
    val currentIndex = remember(status) {
        ORDER_STAGES.indexOf(status).let { if (it == -1) 0 else it }
    }

    if (status == "REJECTED") {
        Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = RoundedCornerShape(10.dp),
            modifier = modifier.fillMaxWidth()
        ) {
            Text(
                "Order Rejected / Cancelled",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.padding(10.dp)
            )
        }
        return
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        ORDER_STAGES.forEachIndexed { index, stage ->
            val reached = index <= currentIndex
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(
                            if (reached) SuccessGreen else MaterialTheme.colorScheme.surfaceVariant
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (reached) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                    } else {
                        Text("${index + 1}", style = MaterialTheme.typography.labelSmall)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stage.lowercase().replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (reached) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun OrderStage12Stepper(
    stage12: Int,
    orderStatus: String,
    modifier: Modifier = Modifier
) {
    val stages = com.example.data.TWELVE_TRACKING_STAGES
    val current = if (orderStatus == "DELIVERED") 12 else stage12.coerceIn(1, 12)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        LinearProgressIndicator(
            progress = { current / 12f },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
            color = SuccessGreen
        )
        Text(
            text = "Stage $current/12: ${stages.getOrElse(current - 1) { "In Progress" }}",
            style = MaterialTheme.typography.labelLarge,
            color = SuccessGreen,
            fontWeight = FontWeight.Bold
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun LiveRouteMapCanvas(
    liveLat: Double,
    liveLng: Double,
    stage12: Int,
    destinationCity: String,
    destinationState: String = "",
    destinationPincode: String = "",
    currentHubText: String = "",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
    val progress = (stage12.coerceIn(1, 12) - 1) / 11f
    var isSatelliteMode by remember { mutableStateOf(true) }
    var showGoogleSatelliteDialog by remember { mutableStateOf(false) }

    val fallbackPlace = remember(liveLat, liveLng, currentHubText, destinationCity, destinationState, destinationPincode) {
        ShareAndExportUtils.resolveFallbackPlaceName(
            lat = liveLat,
            lng = liveLng,
            fallbackHub = currentHubText,
            city = destinationCity,
            state = destinationState,
            pincode = destinationPincode
        )
    }
    val resolvedPlaceName by produceState(
        initialValue = fallbackPlace,
        key1 = liveLat,
        key2 = liveLng,
        key3 = currentHubText
    ) {
        value = ShareAndExportUtils.resolveLocationPlaceNameAsync(
            context = context,
            lat = liveLat,
            lng = liveLng,
            fallbackHub = currentHubText,
            city = destinationCity,
            state = destinationState,
            pincode = destinationPincode
        )
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (isSatelliteMode) Color(0xFF162920) else surfaceVariant)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                if (isSatelliteMode) {
                    // Rich Satellite Terrain Imagery Backdrop
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(Color(0xFF182C22), Color(0xFF233B2E), Color(0xFF1A2D2A)),
                            start = Offset.Zero,
                            end = Offset(w, h)
                        )
                    )
                    // Terrain plots & urban sector patches
                    drawRect(color = Color(0xFF2B4635).copy(alpha = 0.65f), topLeft = Offset(w * 0.06f, h * 0.14f), size = androidx.compose.ui.geometry.Size(w * 0.24f, h * 0.28f))
                    drawRect(color = Color(0xFF334E3B).copy(alpha = 0.55f), topLeft = Offset(w * 0.52f, h * 0.16f), size = androidx.compose.ui.geometry.Size(w * 0.28f, h * 0.24f))
                    drawRect(color = Color(0xFF2D3F3B).copy(alpha = 0.60f), topLeft = Offset(w * 0.64f, h * 0.58f), size = androidx.compose.ui.geometry.Size(w * 0.26f, h * 0.25f))

                    // River / coastline satellite contour
                    val riverPath = Path().apply {
                        moveTo(0f, h * 0.55f)
                        cubicTo(w * 0.30f, h * 0.48f, w * 0.62f, h * 0.72f, w, h * 0.44f)
                    }
                    drawPath(path = riverPath, color = Color(0xFF1A4F6B).copy(alpha = 0.85f), style = Stroke(width = 14f))

                    // Satellite grid lines
                    for (i in 1..4) {
                        val x = w * (i / 5f)
                        drawLine(Color.White.copy(alpha = 0.08f), Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                    }
                    for (j in 1..3) {
                        val y = h * (j / 4f)
                        drawLine(Color.White.copy(alpha = 0.08f), Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                    }
                }

                val start = Offset(w * 0.12f, h * 0.72f)
                val mid1 = Offset(w * 0.40f, h * 0.36f)
                val mid2 = Offset(w * 0.68f, h * 0.56f)
                val end = Offset(w * 0.88f, h * 0.30f)

                val fullPath = Path().apply {
                    moveTo(start.x, start.y)
                    cubicTo(mid1.x, mid1.y, mid2.x, mid2.y, end.x, end.y)
                }
                drawPath(
                    path = fullPath,
                    color = if (isSatelliteMode) Color(0xFFFFD54F).copy(alpha = 0.78f) else Color.Gray.copy(alpha = 0.45f),
                    style = Stroke(width = 6f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)))
                )

                val riderPos = when {
                    progress < 0.35f -> Offset(
                        start.x + (mid1.x - start.x) * (progress / 0.35f),
                        start.y + (mid1.y - start.y) * (progress / 0.35f)
                    )
                    progress < 0.70f -> Offset(
                        mid1.x + (mid2.x - mid1.x) * ((progress - 0.35f) / 0.35f),
                        mid1.y + (mid2.y - mid1.y) * ((progress - 0.35f) / 0.35f)
                    )
                    else -> Offset(
                        mid2.x + (end.x - mid2.x) * ((progress - 0.70f) / 0.30f),
                        mid2.y + (end.y - mid2.y) * ((progress - 0.70f) / 0.30f)
                    )
                }

                // Origin Hub dot (Surat)
                drawCircle(color = if (isSatelliteMode) Color(0xFFFF8A65) else primaryColor, radius = 12f, center = start)
                // Destination Hub dot
                drawCircle(color = SuccessGreen, radius = 12f, center = end)
                // Live Rider pulse + dot
                val markerColor = if (isSatelliteMode) Color(0xFF40C4FF) else primaryColor
                drawCircle(color = markerColor.copy(alpha = 0.28f), radius = 26f, center = riderPos)
                drawCircle(color = markerColor, radius = 13f, center = riderPos)
                drawCircle(color = Color.White, radius = 5f, center = riderPos)
            }

            // Top Controls: Satellite / Route Switch + Google Satellite Viewer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = { isSatelliteMode = !isSatelliteMode },
                    color = Color.Black.copy(alpha = 0.68f),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.testTag("map_satellite_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (isSatelliteMode) Icons.Outlined.SatelliteAlt else Icons.Outlined.Map,
                            contentDescription = "Toggle Satellite View",
                            tint = Color(0xFFFFD54F),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (isSatelliteMode) "Google Satellite • On" else "Route Vector",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }

                Surface(
                    onClick = { showGoogleSatelliteDialog = true },
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.testTag("open_google_satellite_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Outlined.Public,
                            contentDescription = "Open Google Satellite Map",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "Google Satellite",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        if (isSatelliteMode) Color.Black.copy(alpha = 0.58f)
                        else Color.Transparent
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Surat Hub",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isSatelliteMode) Color.White else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "GPS: ${String.format(java.util.Locale.US, "%.4f", liveLat)}, ${String.format(java.util.Locale.US, "%.4f", liveLng)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSatelliteMode) Color(0xFFFFD54F) else MaterialTheme.colorScheme.primary
                )
                Text(
                    destinationCity.ifBlank { "Buyer" },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isSatelliteMode) Color(0xFF81C784) else SuccessGreen
                )
            }
        }

        // Human-readable Location Place Name readout
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Outlined.Place,
                    contentDescription = "Courier Place Name",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Live Place: $resolvedPlaceName",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.testTag("map_place_name_text")
                    )
                    Text(
                        text = "Courier Position • Stage ${stage12.coerceIn(1, 12)}/12",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showGoogleSatelliteDialog) {
        AlertDialog(
            onDismissRequest = { showGoogleSatelliteDialog = false },
            title = { Text("Google Satellite Tracking") },
            text = {
                Column(
                    modifier = Modifier.testTag("google_satellite_dialog"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Location Place: $resolvedPlaceName",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "GPS: ${String.format(java.util.Locale.US, "%.4f", liveLat)}, ${String.format(java.util.Locale.US, "%.4f", liveLng)}",
                        style = MaterialTheme.typography.labelSmall
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF182C22))
                    ) {
                        val embedUrl = remember(liveLat, liveLng) {
                            ShareAndExportUtils.googleSatelliteEmbedUrl(liveLat, liveLng)
                        }
                        AndroidView(
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    webViewClient = WebViewClient()
                                    loadUrl(embedUrl)
                                }
                            },
                            update = { wv -> wv.loadUrl(embedUrl) },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        ShareAndExportUtils.openGoogleSatelliteMap(context, liveLat, liveLng, resolvedPlaceName)
                    },
                    modifier = Modifier.testTag("launch_external_google_maps_btn")
                ) {
                    Text("Open Google Maps")
                }
            },
            dismissButton = {
                TextButton(onClick = { showGoogleSatelliteDialog = false }) { Text("Close") }
            }
        )
    }
}
