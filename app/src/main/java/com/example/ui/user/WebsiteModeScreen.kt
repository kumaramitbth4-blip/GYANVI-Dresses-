package com.example.ui.user

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CartItemEntity
import com.example.data.CouponEntity
import com.example.data.DEFAULT_SHARED_APP_URL
import com.example.data.ProductEntity
import com.example.data.effectiveAppUrl
import com.example.data.effectivePriceForSize
import com.example.data.isCustomHostedHttpUrl
import com.example.ui.AppMode
import com.example.ui.GyanviViewModel
import com.example.util.ShareAndExportUtils
import com.example.util.WebsiteStorefrontGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebsiteModeScreen(
    viewModel: GyanviViewModel
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val storeSettings by viewModel.storeSettings.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val coupons by viewModel.coupons.collectAsStateWithLifecycle()
    val banners by viewModel.banners.collectAsStateWithLifecycle()
    val campaigns by viewModel.campaigns.collectAsStateWithLifecycle()
    val collections by viewModel.collections.collectAsStateWithLifecycle()
    val subcategories by viewModel.subcategories.collectAsStateWithLifecycle()
    val reviews by viewModel.reviews.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val userOrders by viewModel.userOrders.collectAsStateWithLifecycle()
    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val wishlistedIds by viewModel.wishlistedProductIds.collectAsStateWithLifecycle()

    var reloadNonce by remember { mutableIntStateOf(0) }
    var showLinksDialog by remember { mutableStateOf(false) }

    val latestProducts by rememberUpdatedState(products)
    val latestCoupons by rememberUpdatedState(coupons)
    val latestUser by rememberUpdatedState(currentUser)

    val bridge = remember(viewModel, context) {
        GyanviWebBridge(
            context = context,
            viewModel = viewModel,
            productsProvider = { latestProducts },
            couponsProvider = { latestCoupons }
        )
    }

    val htmlContent by produceState(
        initialValue = "",
        storeSettings,
        products,
        categories,
        coupons,
        banners,
        campaigns,
        collections,
        subcategories,
        reviews,
        currentUser?.id,
        userOrders.size,
        reloadNonce
    ) {
        value = withContext(Dispatchers.Default) {
            WebsiteStorefrontGenerator.generateWebsiteHtml(
                settings = storeSettings,
                products = products,
                categories = categories,
                coupons = coupons,
                embedImagesContext = null,
                currentUser = currentUser,
                orders = userOrders,
                initialCartItems = cartItems,
                wishlistedIds = wishlistedIds,
                banners = banners,
                campaigns = campaigns,
                collections = collections,
                subcategories = subcategories,
                reviews = reviews
            )
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Compact Browser Chrome Toolbar (maximizes WebView viewport like a mobile site)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { showLinksDialog = true }
                        .testTag("web_address_pill")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = "Secure Storefront URL",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = storeSettings.websiteUrl.ifBlank { "https://gyanvidresses.shop" },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "LIVE",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = { reloadNonce += 1 },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("web_refresh_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "Refresh Website"
                    )
                }

                IconButton(
                    onClick = {
                        coroutineScope.launch {
                            ShareAndExportUtils.openWebsiteHtmlInBrowserAsync(
                                context = context,
                                settings = storeSettings,
                                products = products,
                                categories = categories,
                                coupons = coupons,
                                currentUser = latestUser,
                                orders = userOrders,
                                banners = banners,
                                campaigns = campaigns,
                                collections = collections,
                                subcategories = subcategories,
                                reviews = reviews
                            )
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("web_open_browser_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.OpenInBrowser,
                        contentDescription = "Open Website in External Browser"
                    )
                }

                IconButton(
                    onClick = { showLinksDialog = true },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("web_links_share_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = "Website Links and Share"
                    )
                }
            }
        }

        // Full-Height Interactive Web Storefront
        if (htmlContent.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            var webViewInstance by remember { mutableStateOf<WebView?>(null) }
            DisposableEffect(Unit) {
                onDispose {
                    webViewInstance?.apply {
                        removeJavascriptInterface("GyanviWeb")
                        stopLoading()
                        destroy()
                    }
                    webViewInstance = null
                }
            }

            AndroidView(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("website_webview"),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.allowFileAccess = false
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        isNestedScrollingEnabled = true
                        addJavascriptInterface(bridge, "GyanviWeb")
                        webChromeClient = WebChromeClient()
                        webViewClient = object : WebViewClient() {
                            override fun shouldInterceptRequest(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): WebResourceResponse? {
                                val uri = request?.url ?: return null
                                if (uri.host == "gyanvi.local" && uri.path == "/media") {
                                    val rawMedia = uri.getQueryParameter("uri").orEmpty()
                                    val resolved = WebsiteStorefrontGenerator.resolveWebMediaStream(ctx, rawMedia)
                                    if (resolved != null) {
                                        return WebResourceResponse(resolved.first, "UTF-8", resolved.second)
                                    }
                                }
                                return super.shouldInterceptRequest(view, request)
                            }

                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val uri = request?.url ?: return false
                                val urlStr = uri.toString()
                                if (uri.host == "gyanvi.local") {
                                    return false
                                }
                                if (uri.scheme == "gyanvidresses") {
                                    val pid = uri.getQueryParameter("product")?.toLongOrNull()
                                    if (pid != null) {
                                        viewModel.selectedProductId.value = pid
                                    }
                                    viewModel.setAppMode(AppMode.USER_APP)
                                    return true
                                }
                                if (urlStr.startsWith("https://wa.me/") ||
                                    urlStr.startsWith("http://") ||
                                    urlStr.startsWith("https://") ||
                                    urlStr.startsWith("tel:") ||
                                    urlStr.startsWith("mailto:")
                                ) {
                                    ShareAndExportUtils.openExternalUrl(context, urlStr)
                                    return true
                                }
                                return false
                            }
                        }
                        tag = htmlContent
                        loadDataWithBaseURL(
                            WebsiteStorefrontGenerator.VIRTUAL_BASE_URL,
                            htmlContent,
                            "text/html",
                            "UTF-8",
                            null
                        )
                        webViewInstance = this
                    }
                },
                update = { webView ->
                    if (webView.tag != htmlContent) {
                        webView.tag = htmlContent
                        webView.loadDataWithBaseURL(
                            WebsiteStorefrontGenerator.VIRTUAL_BASE_URL,
                            htmlContent,
                            "text/html",
                            "UTF-8",
                            null
                        )
                    }
                }
            )
        }
    }

    if (showLinksDialog) {
        val rawWebsiteUrl = storeSettings.websiteUrl.trim().ifBlank { "https://gyanvidresses.shop" }
        val isDemoDomain = rawWebsiteUrl.contains("gyanvidresses.shop", ignoreCase = true)

        AlertDialog(
            onDismissRequest = { showLinksDialog = false },
            title = {
                Text("Website Links & Controls", fontWeight = FontWeight.Bold)
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .testTag("web_links_dialog"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (isDemoDomain) {
                            "Built-in live Web Storefront runs directly inside the app and exports as a full standalone HTML site."
                        } else {
                            "Launch your configured live domain, switch to Mobile App / Admin, or export the offline standalone HTML storefront."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    LinkActionRow(
                        label = "Website Storefront Link",
                        value = rawWebsiteUrl,
                        actionLabel = if (isDemoDomain) "Open HTML" else "Launch",
                        onCopy = { ShareAndExportUtils.copyToClipboard(context, "Website URL", rawWebsiteUrl) },
                        onAction = {
                            showLinksDialog = false
                            if (isDemoDomain) {
                                coroutineScope.launch {
                                    ShareAndExportUtils.openWebsiteHtmlInBrowserAsync(
                                        context, storeSettings, products, categories, coupons, latestUser, userOrders,
                                        banners, campaigns, collections, subcategories, reviews
                                    )
                                }
                            } else {
                                ShareAndExportUtils.openExternalUrl(context, rawWebsiteUrl)
                            }
                        }
                    )

                    val resolvedAppUrl = storeSettings.effectiveAppUrl()
                    val hasCustomAppHttp = storeSettings.appUrlLink.isCustomHostedHttpUrl()

                    LinkActionRow(
                        label = if (hasCustomAppHttp) "Hosted App / Play Store URL" else "Live App Link (Deep Link)",
                        value = resolvedAppUrl,
                        actionLabel = "Open App",
                        onCopy = { ShareAndExportUtils.copyToClipboard(context, "App Link", resolvedAppUrl) },
                        onAction = {
                            showLinksDialog = false
                            if (hasCustomAppHttp) {
                                ShareAndExportUtils.openExternalUrl(context, resolvedAppUrl)
                            } else {
                                ShareAndExportUtils.openExternalUrl(context, storeSettings.appDeepLink.ifBlank { DEFAULT_SHARED_APP_URL })
                                viewModel.setAppMode(AppMode.USER_APP)
                            }
                        }
                    )

                    LinkActionRow(
                        label = "Mobile App Deep Link",
                        value = storeSettings.appDeepLink,
                        actionLabel = "Open App",
                        onCopy = { ShareAndExportUtils.copyToClipboard(context, "App Deep Link", storeSettings.appDeepLink) },
                        onAction = {
                            showLinksDialog = false
                            viewModel.setAppMode(AppMode.USER_APP)
                        }
                    )

                    LinkActionRow(
                        label = "Admin Panel URL",
                        value = storeSettings.adminPortalUrl,
                        actionLabel = "Open Admin",
                        onCopy = { ShareAndExportUtils.copyToClipboard(context, "Admin URL", storeSettings.adminPortalUrl) },
                        onAction = {
                            showLinksDialog = false
                            viewModel.setAppMode(AppMode.ADMIN_PANEL)
                        }
                    )

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                showLinksDialog = false
                                coroutineScope.launch {
                                    ShareAndExportUtils.openWebsiteHtmlInBrowserAsync(
                                        context, storeSettings, products, categories, coupons, latestUser, userOrders,
                                        banners, campaigns, collections, subcategories, reviews
                                    )
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Outlined.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Browser View")
                        }
                        Button(
                            onClick = {
                                showLinksDialog = false
                                coroutineScope.launch {
                                    ShareAndExportUtils.exportAndShareWebsiteHtmlAsync(
                                        context, storeSettings, products, categories, coupons, latestUser, userOrders,
                                        banners, campaigns, collections, subcategories, reviews
                                    )
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("dialog_export_html_btn")
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Share HTML")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val appUrl = storeSettings.effectiveAppUrl()
                                ShareAndExportUtils.sharePlainText(
                                    context,
                                    "Share ${storeSettings.storeName} App Link",
                                    "Shop on ${storeSettings.storeName} App:\n$appUrl\nWebsite: $rawWebsiteUrl"
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("dialog_share_app_url_btn")
                        ) {
                            Icon(Icons.Outlined.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Share Link")
                        }
                        OutlinedButton(
                            onClick = {
                                showLinksDialog = false
                                coroutineScope.launch {
                                    ShareAndExportUtils.shareAppApkAsync(context, storeSettings)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("dialog_share_app_apk_btn")
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Share APK")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showLinksDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun LinkActionRow(
    label: String,
    value: String,
    actionLabel: String,
    onCopy: () -> Unit,
    onAction: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onCopy,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy $label", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Copy", style = MaterialTheme.typography.labelSmall)
                }
                Button(
                    onClick = onAction,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(actionLabel, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

private class GyanviWebBridge(
    private val context: Context,
    private val viewModel: GyanviViewModel,
    private val productsProvider: () -> List<ProductEntity>,
    private val couponsProvider: () -> List<CouponEntity>
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun openExternal(url: String) {
        val clean = url.trim()
        if (clean.startsWith("https://", ignoreCase = true) ||
            clean.startsWith("http://", ignoreCase = true) ||
            clean.startsWith("tel:", ignoreCase = true) ||
            clean.startsWith("mailto:", ignoreCase = true)
        ) {
            mainHandler.post {
                ShareAndExportUtils.openExternalUrl(context, clean)
            }
        }
    }

    @JavascriptInterface
    fun openAppSection(modeName: String) {
        mainHandler.post {
            val target = runCatching { AppMode.valueOf(modeName.trim()) }.getOrDefault(AppMode.USER_APP)
            viewModel.setAppMode(target)
        }
    }

    @JavascriptInterface
    fun openProductInApp(productIdStr: String) {
        val pid = productIdStr.trim().toLongOrNull()
        mainHandler.post {
            if (pid != null) {
                viewModel.selectedProductId.value = pid
            }
            viewModel.setAppMode(AppMode.USER_APP)
        }
    }

    @JavascriptInterface
    fun updateLocation(city: String, pincode: String) {
        mainHandler.post {
            viewModel.updateDeliveryLocation(city.trim(), pincode.trim())
        }
    }

    @JavascriptInterface
    fun toggleWishlist(productIdStr: String) {
        val pid = productIdStr.trim().toLongOrNull() ?: return
        mainHandler.post {
            val product = productsProvider().firstOrNull { it.id == pid } ?: return@post
            viewModel.toggleWishlist(product)
        }
    }

    @JavascriptInterface
    fun copyText(label: String, text: String) {
        mainHandler.post {
            ShareAndExportUtils.copyToClipboard(context, label, text)
        }
    }

    @JavascriptInterface
    fun addToCart(
        productIdStr: String,
        sizeName: String,
        sizeNumber: String,
        colour: String,
        qty: Int
    ) {
        val pid = productIdStr.trim().toLongOrNull() ?: return
        mainHandler.post {
            val product = productsProvider().firstOrNull { it.id == pid } ?: return@post
            viewModel.addToCart(
                product = product,
                sizeName = sizeName.ifBlank { product.sizeName },
                sizeNumber = sizeNumber.ifBlank { product.sizeNumber },
                colour = colour.ifBlank { product.colourName },
                quantity = qty.coerceAtLeast(1),
                note = "Ordered from Live Web Storefront",
                mediaUri = "",
                youtubeBucketLink = ""
            )
        }
    }

    @JavascriptInterface
    fun submitLeadJson(jsonStr: String) {
        mainHandler.post {
            val obj = runCatching { JSONObject(jsonStr) }.getOrNull() ?: return@post
            val pid = obj.optLong("productId", -1L)
            val product = productsProvider().firstOrNull { it.id == pid }
            val name = obj.optString("name").ifBlank { "Web Visitor" }
            val phone = obj.optString("phone")
            val message = obj.optString("message").ifBlank { "Website product enquiry" }
            if (phone.isNotBlank()) {
                viewModel.submitLead(name, phone, product, message)
            }
        }
    }

    @JavascriptInterface
    fun placeOrderJson(jsonStr: String) {
        mainHandler.post {
            val obj = runCatching { JSONObject(jsonStr) }.getOrNull() ?: return@post
            val allProds = productsProvider().associateBy { it.id }
            val name = obj.optString("name").ifBlank { "Web Customer" }
            val phone = obj.optString("phone")
            val address = obj.optString("address")
            val city = obj.optString("city").ifBlank { "Surat" }
            val pincode = obj.optString("pincode").ifBlank { "395002" }
            val paymentMode = obj.optString("paymentMode").ifBlank { "PREPAID" }
            val couponCode = obj.optString("couponCode").trim()
            val coupon = couponsProvider().firstOrNull { it.isActive && it.code.equals(couponCode, ignoreCase = true) }

            val itemsArr = obj.optJSONArray("items")
            if (itemsArr != null && itemsArr.length() > 0) {
                val cartList = buildList {
                    for (i in 0 until itemsArr.length()) {
                        val itemObj = itemsArr.optJSONObject(i) ?: continue
                        val prod = allProds[itemObj.optLong("productId", -1L)] ?: continue
                        val sz = itemObj.optString("sizeName").ifBlank { prod.sizeName }
                        val szNum = itemObj.optString("sizeNumber").ifBlank { prod.sizeNumber }
                        val col = itemObj.optString("colour").ifBlank { prod.colourName }
                        val q = itemObj.optInt("qty", 1).coerceAtLeast(1)
                        add(
                            CartItemEntity(
                                userId = 0L,
                                productId = prod.id,
                                selectedSizeName = sz,
                                selectedSizeNumber = szNum,
                                selectedColour = col,
                                quantity = q,
                                customerNote = "Website Storefront Checkout",
                                unitPrice = prod.effectivePriceForSize(sz)
                            )
                        )
                    }
                }
                if (cartList.isNotEmpty()) {
                    viewModel.placeWebCartOrder(
                        items = cartList,
                        customerName = name,
                        customerPhone = phone,
                        address = address,
                        city = city,
                        state = "Gujarat",
                        country = "India",
                        pincode = pincode,
                        paymentMode = paymentMode,
                        coupon = coupon
                    )
                    return@post
                }
            }

            val pid = obj.optLong("productId", -1L)
            val product = allProds[pid] ?: return@post
            val sizeName = obj.optString("sizeName").ifBlank { product.sizeName }
            val colour = obj.optString("colour").ifBlank { product.colourName }
            val qty = obj.optInt("qty", 1).coerceAtLeast(1)

            viewModel.placeDirectOrder(
                product = product,
                sizeName = sizeName,
                sizeNumber = product.sizeNumber,
                colour = colour,
                quantity = qty,
                note = "Website Storefront Checkout",
                mediaUri = "",
                youtubeBucketLink = "",
                customerName = name,
                customerPhone = phone,
                address = address,
                city = city,
                state = "Gujarat",
                country = "India",
                pincode = pincode,
                paymentMode = paymentMode,
                coupon = coupon,
                onResult = { }
            )
        }
    }
}
