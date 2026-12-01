package com.example.util

import android.Manifest
import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.print.PrintAttributes
import android.print.PrintManager
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Base64
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.BannerEntity
import com.example.data.CampaignNotificationEntity
import com.example.data.CategoryEntity
import com.example.data.CollectionEntity
import com.example.data.CouponEntity
import com.example.data.DEFAULT_SHARED_APP_URL
import com.example.data.ExpenseEntryEntity
import com.example.data.OrderEntity
import com.example.data.ProductEntity
import com.example.data.ProductReturnTicketEntity
import com.example.data.ReviewEntity
import com.example.data.SubcategoryEntity
import com.example.data.REVERSE_SHIPPING_RATE_CARD
import com.example.data.SellerProfileEntity
import com.example.data.SellerReturnClaimEntity
import com.example.data.StoreSettingsEntity
import com.example.data.UserEntity
import com.example.data.effectiveAppUrl
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.location.Address
import android.location.Geocoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.math.abs

object ShareAndExportUtils {
    private const val CHANNEL_ID = "gyanvi_updates"

    private val fullDateFormatter = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US)
    }
    private val shortDateFormatter = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat("dd MMM, hh:mm a", Locale.US)
    }

    fun formatDateTime(millis: Long): String =
        fullDateFormatter.get()?.format(Date(millis)).orEmpty()

    fun formatShortDateTime(millis: Long): String =
        shortDateFormatter.get()?.format(Date(millis)).orEmpty()

    fun resolveImageModel(imageUri: String): Any {
        return when (imageUri) {
            "drawable:img_gyanvi_logo" -> R.drawable.img_gyanvi_logo
            "drawable:img_hero_festive" -> R.drawable.img_hero_festive
            "drawable:img_hero_kurti" -> R.drawable.img_hero_kurti
            "drawable:img_cat_ethnic" -> R.drawable.img_cat_ethnic
            "drawable:img_cat_kids" -> R.drawable.img_cat_kids
            else -> if (imageUri.isBlank()) R.drawable.img_cat_ethnic else Uri.parse(imageUri)
        }
    }

    fun persistPickedMedia(context: Context, sourceUri: Uri, prefix: String, extension: String = "bin"): String {
        return try {
            val mime = context.contentResolver.getType(sourceUri).orEmpty()
            val resolvedExt = when {
                mime.contains("mp4") -> "mp4"
                mime.contains("video") -> "mp4"
                mime.contains("png") -> "png"
                mime.contains("webp") -> "webp"
                mime.contains("jpeg") || mime.contains("jpg") -> "jpg"
                else -> extension
            }
            val dir = File(context.filesDir, "media").apply { mkdirs() }
            val destFile = File(dir, "${prefix}_${System.currentTimeMillis()}.$resolvedExt")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return sourceUri.toString()
            Uri.fromFile(destFile).toString()
        } catch (_: Exception) {
            sourceUri.toString()
        }
    }

    private fun findActivity(context: Context): Activity? {
        var current: Context? = context
        while (current is ContextWrapper) {
            if (current is Activity) return current
            current = current.baseContext
        }
        return null
    }

    private fun decodeSampledResource(context: Context, resId: Int, maxDim: Int = 900): Bitmap {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, resId, boundsOpts)
        var sampleSize = 1
        while (boundsOpts.outWidth / sampleSize > maxDim || boundsOpts.outHeight / sampleSize > maxDim) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return BitmapFactory.decodeResource(context.resources, resId, decodeOpts)
    }

    private fun loadProductBitmap(context: Context, imageUri: String): Bitmap {
        return try {
            when (val model = resolveImageModel(imageUri)) {
                is Int -> decodeSampledResource(context, model, 900)
                is Uri -> {
                    val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    context.contentResolver.openInputStream(model)?.use {
                        BitmapFactory.decodeStream(it, null, boundsOpts)
                    }
                    var sampleSize = 1
                    while (boundsOpts.outWidth / sampleSize > 900 || boundsOpts.outHeight / sampleSize > 900) {
                        sampleSize *= 2
                    }
                    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                    context.contentResolver.openInputStream(model)?.use {
                        BitmapFactory.decodeStream(it, null, decodeOpts)
                    } ?: decodeSampledResource(context, R.drawable.img_cat_ethnic, 900)
                }
                else -> decodeSampledResource(context, R.drawable.img_cat_ethnic, 900)
            }
        } catch (_: Exception) {
            decodeSampledResource(context, R.drawable.img_cat_ethnic, 900)
        }
    }

    suspend fun createLongCatalogBitmapAsync(context: Context, product: ProductEntity): Bitmap =
        withContext(Dispatchers.Default) {
            createLongCatalogBitmap(context.applicationContext, product)
        }

    suspend fun saveBitmapToGalleryAsync(context: Context, bitmap: Bitmap, filePrefix: String): Uri? =
        withContext(Dispatchers.IO) {
            saveBitmapToGallery(context.applicationContext, bitmap, filePrefix)
        }

    /**
     * Generates a vertical "Long Image" catalog sheet containing product artwork, name,
     * description, pricing, size/age/colour specs, packer details, and QR code.
     */
    fun createLongCatalogBitmap(context: Context, product: ProductEntity): Bitmap {
        val width = 900
        val height = 1650
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.parseColor("#FDF9F5"))

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#7B1E3A") }
        canvas.drawRect(0f, 0f, width.toFloat(), 150f, headerPaint)

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F6E3B4")
            textSize = 44f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        canvas.drawText("GYANVI DRESSES", 48f, 76f, brandPaint)

        val subBrandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 24f
        }
        canvas.drawText("${product.categoryName} • ${product.subcategoryName}", 48f, 118f, subBrandPaint)

        val productImg = loadProductBitmap(context, product.imageUri)
        val destRect = RectF(48f, 185f, width - 48f, 880f)
        canvas.drawBitmap(productImg, null, destRect, Paint(Paint.FILTER_BITMAP_FLAG))

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#23191B")
            textSize = 38f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val titleLayout = StaticLayout.Builder.obtain(product.name, 0, product.name.length, titlePaint, width - 96).build()
        canvas.save()
        canvas.translate(48f, 915f)
        titleLayout.draw(canvas)
        canvas.restore()

        val priceY = 915f + titleLayout.height + 55f
        val pricePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7B1E3A")
            textSize = 46f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val priceStr = if (product.showPrice) "₹${product.price.toInt()}  (MRP ₹${product.strikePrice.toInt()})" else "Enquire for Best Price"
        canvas.drawText(priceStr, 48f, priceY, pricePaint)

        val descPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4D3B3F")
            textSize = 26f
        }
        val descLayout = StaticLayout.Builder.obtain(product.description, 0, product.description.length, descPaint, width - 96).build()
        canvas.save()
        canvas.translate(48f, priceY + 30f)
        descLayout.draw(canvas)
        canvas.restore()

        val specY = priceY + descLayout.height + 70f
        val specPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#23191B")
            textSize = 25f
        }
        val specs = listOf(
            "Size Name: ${product.sizeName}  |  Size No: ${product.sizeNumber}",
            "Age: ${product.age}  |  Years: ${product.years}  |  Colour: ${product.colourName}",
            "Packer: ${product.packerName}",
            "Address: ${product.packerAddress} - ${product.packerPincode}"
        )
        specs.forEachIndexed { idx, line ->
            canvas.drawText(line, 48f, specY + idx * 38f, specPaint)
        }

        val qrBmp = QrCodeUtils.generateQrBitmap(
            "GYANVI_PRODUCT:${product.id}|${product.name}|PRICE:${product.price}|PACKER:${product.packerName}",
            220
        )
        canvas.drawBitmap(qrBmp, width - 270f, height - 270f, null)
        canvas.drawText("Scan QR to View / Order", 48f, height - 110f, brandPaint.apply {
            color = Color.parseColor("#7B1E3A")
            textSize = 28f
        })
        canvas.drawText("gyanvidresses://shop?product=${product.id}", 48f, height - 68f, descPaint)

        return bmp
    }

    fun saveBitmapToGallery(context: Context, bitmap: Bitmap, filePrefix: String): Uri? {
        return try {
            val fileName = "${filePrefix}_${System.currentTimeMillis()}.png"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/GyanviDresses")
                }
                val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                uri?.let {
                    context.contentResolver.openOutputStream(it)?.use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
                    }
                }
                uri
            } else {
                val sharedDir = File(context.cacheDir, "shared").apply { mkdirs() }
                val file = File(sharedDir, fileName)
                FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 95, it) }
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun saveTempBitmapForShare(context: Context, bitmap: Bitmap, name: String): Uri {
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(dir, "$name.png")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 95, it) }
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    suspend fun shareProductWithLongImageAsync(
        context: Context,
        product: ProductEntity,
        existingBitmap: Bitmap? = null,
        preferWhatsApp: Boolean = true,
        includeTextAsImage: Boolean = true
    ) {
        val (text, streamUri) = withContext(Dispatchers.IO) {
            val bmp = existingBitmap ?: if (includeTextAsImage) {
                createLongCatalogBitmap(context.applicationContext, product)
            } else {
                loadProductBitmap(context.applicationContext, product.imageUri)
            }
            val uri = saveTempBitmapForShare(context.applicationContext, bmp, "gyanvi_share_${product.id}")
            buildProductShareText(product) to uri
        }
        withContext(Dispatchers.Main) {
            launchProductShareIntent(context, product, text, streamUri, preferWhatsApp)
        }
    }

    private fun buildProductShareText(product: ProductEntity): String = buildString {
        append("*${product.name}* — GYANVI DRESSES\n")
        append("${product.description}\n")
        if (product.showPrice) {
            append("Offer Price: ₹${product.price.toInt()} (MRP ₹${product.strikePrice.toInt()})\n")
        }
        append("Sizes: ${product.sizeName} (${product.sizeNumber}) | Colour: ${product.colourName}\n")
        append("Open App: gyanvidresses://shop?product=${product.id}\n")
        append("Website: https://gyanvidresses.shop/product/${product.id}")
    }

    fun shareProductToWhatsApp(
        context: Context,
        product: ProductEntity,
        bitmap: Bitmap? = null,
        preferWhatsApp: Boolean = true
    ) {
        val text = buildProductShareText(product)
        val streamUri = bitmap?.let { saveTempBitmapForShare(context, it, "gyanvi_share_${product.id}") }
        launchProductShareIntent(context, product, text, streamUri, preferWhatsApp)
    }

    private fun launchProductShareIntent(
        context: Context,
        product: ProductEntity,
        text: String,
        streamUri: Uri?,
        preferWhatsApp: Boolean
    ) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            putExtra(Intent.EXTRA_TEXT, text)
            if (streamUri != null) {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, streamUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } else {
                type = "text/plain"
            }
        }

        if (preferWhatsApp) {
            val pm = context.packageManager
            val waInstalled = try {
                pm.getPackageInfo("com.whatsapp", 0)
                "com.whatsapp"
            } catch (_: Exception) {
                try {
                    pm.getPackageInfo("com.whatsapp.w4b", 0)
                    "com.whatsapp.w4b"
                } catch (_: Exception) {
                    null
                }
            }
            if (waInstalled != null) {
                shareIntent.setPackage(waInstalled)
            }
        }

        try {
            val chooser = Intent.createChooser(shareIntent, "Share ${product.name}")
            if (findActivity(context) == null) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        } catch (_: Exception) {
            try {
                shareIntent.setPackage(null)
                val fallback = Intent.createChooser(shareIntent, "Share ${product.name}")
                if (findActivity(context) == null) fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(fallback)
            } catch (_: Exception) {
                copyToClipboard(context, product.name, text)
                Toast.makeText(context, "Share caption copied to clipboard", Toast.LENGTH_SHORT).show()
            }
        }
    }

    suspend fun saveMultipleProductsToGalleryAsync(
        context: Context,
        products: List<ProductEntity>,
        includeTextAsImage: Boolean = true
    ): Int {
        if (products.isEmpty()) return 0
        return withContext(Dispatchers.IO) {
            var saved = 0
            products.forEach { product ->
                val bmp = if (includeTextAsImage) {
                    createLongCatalogBitmap(context.applicationContext, product)
                } else {
                    loadProductBitmap(context.applicationContext, product.imageUri)
                }
                val uri = saveBitmapToGallery(context.applicationContext, bmp, "gyanvi_dress_${product.id}")
                if (uri != null) saved++
            }
            saved
        }
    }

    fun buildBatchShareText(
        products: List<ProductEntity>,
        customHeader: String = ""
    ): String = buildString {
        if (customHeader.isNotBlank()) {
            append(customHeader.trim())
            append("\n\n")
        } else {
            append("*GYANVI DRESSES — Selected Collection (${products.size} Styles)*\n\n")
        }
        products.forEachIndexed { index, p ->
            append("${index + 1}. *${p.name}*")
            if (p.showPrice) append(" — ₹${p.price.toInt()} (MRP ₹${p.strikePrice.toInt()})")
            if (p.description.isNotBlank()) {
                append("\n${p.description.trim()}")
            }
            append("\nSizes: ${p.sizeName} | Colour: ${p.colourName}\n")
            append("Open App: gyanvidresses://shop?product=${p.id}\n\n")
        }
    }

    suspend fun shareMultipleProductsAsync(
        context: Context,
        products: List<ProductEntity>,
        preferWhatsApp: Boolean = true,
        includeTextAsImage: Boolean = true,
        customCaption: String? = null
    ) {
        if (products.isEmpty()) return
        if (products.size == 1 && customCaption.isNullOrBlank()) {
            shareProductWithLongImageAsync(
                context = context,
                product = products.first(),
                preferWhatsApp = preferWhatsApp,
                includeTextAsImage = includeTextAsImage
            )
            return
        }
        val (caption, streamUris) = withContext(Dispatchers.IO) {
            val uris = ArrayList<Uri>()
            products.forEach { p ->
                val bmp = if (includeTextAsImage) {
                    createLongCatalogBitmap(context.applicationContext, p)
                } else {
                    loadProductBitmap(context.applicationContext, p.imageUri)
                }
                uris.add(saveTempBitmapForShare(context.applicationContext, bmp, "gyanvi_batch_${p.id}"))
            }
            val resolvedCaption = customCaption?.takeIf { it.isNotBlank() } ?: buildBatchShareText(products)
            resolvedCaption to uris
        }
        withContext(Dispatchers.Main) {
            val shareIntent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "image/png"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, streamUris)
                putExtra(Intent.EXTRA_TEXT, caption)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            if (preferWhatsApp) {
                val pm = context.packageManager
                val waPkg = listOf("com.whatsapp", "com.whatsapp.w4b").firstOrNull { pkg ->
                    runCatching { pm.getPackageInfo(pkg, 0) }.isSuccess
                }
                if (waPkg != null) shareIntent.setPackage(waPkg)
            }
            try {
                val chooser = Intent.createChooser(shareIntent, "Share ${products.size} Dresses")
                if (findActivity(context) == null) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(chooser)
            } catch (_: Exception) {
                try {
                    shareIntent.setPackage(null)
                    val fallback = Intent.createChooser(shareIntent, "Share ${products.size} Dresses")
                    if (findActivity(context) == null) fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(fallback)
                } catch (_: Exception) {
                    copyToClipboard(context, "Selected Dresses Catalog", caption)
                }
            }
        }
    }

    fun openWhatsAppSupport(context: Context, phone: String, message: String) {
        val cleanPhone = phone.filter { it.isDigit() }
        val url = "https://wa.me/$cleanPhone?text=${Uri.encode(message)}"
        openExternalUrl(context, url)
    }

    fun openExternalUrl(context: Context, url: String) {
        val cleaned = url.trim()
        val safeUrl = when {
            cleaned.contains(".run.app", ignoreCase = true) -> DEFAULT_SHARED_APP_URL
            cleaned.startsWith("http://") || cleaned.startsWith("https://") || cleaned.startsWith("gyanvidresses://") -> cleaned
            else -> "https://$cleaned"
        }
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl))
            if (findActivity(context) == null) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "No app available to open link", Toast.LENGTH_SHORT).show()
        }
    }

    suspend fun shareAppApkAsync(context: Context, settings: StoreSettingsEntity) {
        val apkUri = withContext(Dispatchers.IO) {
            runCatching {
                val srcPath = context.applicationInfo.sourceDir
                if (srcPath.isNullOrBlank()) return@runCatching null
                val srcFile = File(srcPath)
                if (!srcFile.exists()) return@runCatching null
                val outDir = File(context.applicationContext.cacheDir, "shared").apply { mkdirs() }
                val outFile = File(outDir, "GyanviDresses.apk")
                srcFile.copyTo(outFile, overwrite = true)
                FileProvider.getUriForFile(context.applicationContext, "${context.packageName}.fileprovider", outFile)
            }.getOrNull()
        }
        withContext(Dispatchers.Main) {
            if (apkUri != null) {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/vnd.android.package-archive"
                    putExtra(Intent.EXTRA_STREAM, apkUri)
                    putExtra(Intent.EXTRA_SUBJECT, "${settings.storeName} Android App")
                    putExtra(
                        Intent.EXTRA_TEXT,
                        "Install ${settings.storeName} App or open ${settings.effectiveAppUrl()}"
                    )
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(intent, "Share ${settings.storeName} App APK")
                if (findActivity(context) == null) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(chooser)
            } else {
                sharePlainText(
                    context,
                    "Share ${settings.storeName} App Link",
                    "Open ${settings.storeName} App: ${settings.effectiveAppUrl()}"
                )
            }
        }
    }

    fun sharePlainText(context: Context, title: String, text: String) {
        try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_TEXT, text)
            }
            val chooser = Intent.createChooser(intent, title)
            if (findActivity(context) == null) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        } catch (_: Exception) {
            copyToClipboard(context, title, text)
        }
    }

    fun resolveFallbackPlaceName(
        lat: Double,
        lng: Double,
        fallbackHub: String = "",
        city: String = "",
        state: String = "",
        pincode: String = ""
    ): String {
        val knownHub = when {
            abs(lat - 21.1702) < 0.08 && abs(lng - 72.8311) < 0.08 -> "Ring Road Textile Hub, Surat, Gujarat"
            abs(lat - 21.7051) < 0.08 && abs(lng - 72.9959) < 0.08 -> "Bharuch NH-48 Express Hub, Gujarat"
            abs(lat - 22.3072) < 0.08 && abs(lng - 73.1812) < 0.08 -> "Alkapuri Transit Hub, Vadodara, Gujarat"
            abs(lat - 23.0365) < 0.12 && abs(lng - 72.5611) < 0.12 -> "Navrangpura Hub, Ahmedabad, Gujarat"
            abs(lat - 19.0760) < 0.15 && abs(lng - 72.8777) < 0.15 -> "Bhiwandi-Andheri Hub, Mumbai, Maharashtra"
            abs(lat - 28.6139) < 0.15 && abs(lng - 77.2090) < 0.15 -> "Okhla Logistics Hub, New Delhi"
            abs(lat - 26.9124) < 0.12 && abs(lng - 75.7873) < 0.12 -> "MI Road Hub, Jaipur, Rajasthan"
            else -> ""
        }
        if (fallbackHub.isNotBlank() && !fallbackHub.contains("Transit Checkpoint", ignoreCase = true)) {
            return fallbackHub.trim()
        }
        if (knownHub.isNotBlank()) return knownHub
        val parts = listOfNotNull(
            city.takeIf { it.isNotBlank() },
            state.takeIf { it.isNotBlank() }
        ).joinToString(", ")
        val pinSuffix = if (pincode.isNotBlank()) " - $pincode" else ""
        return if (parts.isNotBlank()) "$parts$pinSuffix" else String.format(Locale.US, "GPS %.4f, %.4f", lat, lng)
    }

    suspend fun resolveLocationPlaceNameAsync(
        context: Context,
        lat: Double,
        lng: Double,
        fallbackHub: String = "",
        city: String = "",
        state: String = "",
        pincode: String = ""
    ): String {
        val fallback = resolveFallbackPlaceName(lat, lng, fallbackHub, city, state, pincode)
        if (!Geocoder.isPresent()) return fallback
        val geocoded = withTimeoutOrNull(1800L) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val geocoder = Geocoder(context.applicationContext, Locale.getDefault())
                    val addresses: List<Address>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        suspendCancellableCoroutine { cont ->
                            geocoder.getFromLocation(lat, lng, 1, object : Geocoder.GeocodeListener {
                                override fun onGeocode(addrs: MutableList<Address>) {
                                    if (cont.isActive) cont.resume(addrs)
                                }

                                override fun onError(errorMessage: String?) {
                                    if (cont.isActive) cont.resume(null)
                                }
                            })
                        }
                    } else {
                        @Suppress("DEPRECATION")
                        geocoder.getFromLocation(lat, lng, 1)
                    }
                    val addr = addresses?.firstOrNull() ?: return@runCatching null
                    val segments = listOfNotNull(
                        addr.subLocality?.takeIf { it.isNotBlank() } ?: addr.thoroughfare?.takeIf { it.isNotBlank() },
                        addr.locality?.takeIf { it.isNotBlank() } ?: addr.subAdminArea?.takeIf { it.isNotBlank() },
                        addr.adminArea?.takeIf { it.isNotBlank() },
                        addr.postalCode?.takeIf { it.isNotBlank() }
                    ).distinct()
                    if (segments.isNotEmpty()) segments.joinToString(", ") else addr.getAddressLine(0)
                }.getOrNull()
            }
        }
        return geocoded?.takeIf { it.isNotBlank() } ?: fallback
    }

    fun googleSatelliteEmbedUrl(lat: Double, lng: Double): String =
        String.format(Locale.US, "https://maps.google.com/maps?q=%.6f,%.6f&t=k&z=16&output=embed", lat, lng)

    fun openGoogleSatelliteMap(context: Context, lat: Double, lng: Double, placeLabel: String) {
        val label = Uri.encode(placeLabel.ifBlank { "Courier Location" })
        val url = String.format(Locale.US, "https://maps.google.com/maps?q=%.6f,%.6f(%s)&t=k&z=16", lat, lng, label)
        openExternalUrl(context, url)
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cb.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
    }

    suspend fun shareBitmapOnlyAsync(context: Context, bitmap: Bitmap, title: String, caption: String): Boolean {
        val uri = withContext(Dispatchers.IO) {
            try {
                saveTempBitmapForShare(context.applicationContext, bitmap, "gyanvi_qr_${System.currentTimeMillis()}")
            } catch (_: Exception) {
                null
            }
        }
        return withContext(Dispatchers.Main) {
            if (uri == null) {
                copyToClipboard(context, title, caption)
                false
            } else {
                try {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "image/png"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_TEXT, caption)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    val chooser = Intent.createChooser(intent, title)
                    if (findActivity(context) == null) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(chooser)
                    true
                } catch (_: Exception) {
                    copyToClipboard(context, title, caption)
                    false
                }
            }
        }
    }

    fun shareBitmapOnly(context: Context, bitmap: Bitmap, title: String, caption: String): Boolean {
        return try {
            val uri = saveTempBitmapForShare(context, bitmap, "gyanvi_qr_${System.currentTimeMillis()}")
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, caption)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, title)
            if (findActivity(context) == null) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            copyToClipboard(context, title, caption)
            false
        }
    }

    private fun buildShippingSlipHtml(
        title: String,
        customerName: String,
        mobile: String,
        address: String,
        city: String,
        state: String,
        country: String,
        pincode: String,
        awbNumber: String,
        courierName: String,
        priceText: String,
        itemsSummary: String,
        paymentMode: String,
        qrPayload: String
    ): String {
        val qrBitmap = QrCodeUtils.generateQrBitmap(qrPayload, 320)
        val baos = ByteArrayOutputStream()
        qrBitmap.compress(Bitmap.CompressFormat.PNG, 100, baos)
        val qrBase64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)

        val dateStr = formatDateTime(System.currentTimeMillis())
        return """
            <html><body style="font-family: sans-serif; padding: 24px; color: #222;">
              <div style="border: 2px solid #7B1E3A; border-radius: 12px; padding: 20px;">
                <h2 style="margin:0; color:#7B1E3A;">GYANVI DRESSES — SHIPPING & ORDER SLIP</h2>
                <p style="margin:4px 0 14px 0; color:#666;">$title • $dateStr</p>
                <hr/>
                <table style="width:100%; border-collapse: collapse;">
                  <tr>
                    <td style="vertical-align:top; width:65%;">
                      <p><b>Customer:</b> $customerName</p>
                      <p><b>Mobile:</b> $mobile</p>
                      <p><b>Address:</b> $address, $city, $state, $country - $pincode</p>
                      <p><b>Courier:</b> $courierName</p>
                      <p><b>AWB Number:</b> $awbNumber</p>
                      <p><b>Payment Mode:</b> $paymentMode</p>
                      <p><b>Total Amount:</b> ₹$priceText</p>
                      <p><b>Items:</b> $itemsSummary</p>
                    </td>
                    <td style="text-align:center; vertical-align:middle;">
                      <img src="data:image/png;base64,$qrBase64" width="170" height="170"/>
                      <div style="font-size:11px; color:#555;">Scan AWB / Customer QR</div>
                    </td>
                  </tr>
                </table>
              </div>
            </body></html>
        """.trimIndent()
    }

    private fun launchPrintWebView(context: Context, awbNumber: String, html: String) {
        val hostContext = findActivity(context) ?: context
        try {
            val webView = WebView(hostContext)
            var activePrintRef: WebView? = webView
            webView.webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    try {
                        val printManager = hostContext.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                        if (printManager != null) {
                            val printAdapter = webView.createPrintDocumentAdapter("Gyanvi_Slip_${awbNumber.ifBlank { "Label" }}")
                            printManager.print("Gyanvi Dresses Order Slip", printAdapter, PrintAttributes.Builder().build())
                        }
                    } catch (_: Exception) {
                        Toast.makeText(hostContext, "Print service unavailable on this device", Toast.LENGTH_SHORT).show()
                    } finally {
                        activePrintRef = null
                    }
                }
            }
            webView.loadDataWithBaseURL(null, html, "text/HTML", "UTF-8", null)
            @Suppress("UNUSED_EXPRESSION")
            activePrintRef
        } catch (_: Exception) {
            Toast.makeText(hostContext, "Unable to open print preview", Toast.LENGTH_SHORT).show()
        }
    }

    suspend fun printShippingSlipAsync(
        context: Context,
        title: String,
        customerName: String,
        mobile: String,
        address: String,
        city: String,
        state: String,
        country: String,
        pincode: String,
        awbNumber: String,
        courierName: String,
        priceText: String,
        itemsSummary: String,
        paymentMode: String,
        qrPayload: String
    ) {
        val html = withContext(Dispatchers.Default) {
            buildShippingSlipHtml(
                title = title,
                customerName = customerName,
                mobile = mobile,
                address = address,
                city = city,
                state = state,
                country = country,
                pincode = pincode,
                awbNumber = awbNumber,
                courierName = courierName,
                priceText = priceText,
                itemsSummary = itemsSummary,
                paymentMode = paymentMode,
                qrPayload = qrPayload
            )
        }
        withContext(Dispatchers.Main) {
            launchPrintWebView(context, awbNumber, html)
        }
    }

    fun printShippingSlip(
        context: Context,
        title: String,
        customerName: String,
        mobile: String,
        address: String,
        city: String,
        state: String,
        country: String,
        pincode: String,
        awbNumber: String,
        courierName: String,
        priceText: String,
        itemsSummary: String,
        paymentMode: String,
        qrPayload: String
    ) {
        val html = buildShippingSlipHtml(
            title, customerName, mobile, address, city, state, country,
            pincode, awbNumber, courierName, priceText, itemsSummary, paymentMode, qrPayload
        )
        launchPrintWebView(context, awbNumber, html)
    }

    suspend fun printOrderEntityAsync(context: Context, order: OrderEntity) {
        printShippingSlipAsync(
            context = context,
            title = "Order ${order.orderCode} (${order.orderStatus})",
            customerName = order.customerName,
            mobile = order.customerPhone,
            address = order.address,
            city = order.city,
            state = order.state,
            country = order.country,
            pincode = order.pincode,
            awbNumber = order.awbNumber,
            courierName = order.courierName,
            priceText = order.totalPayable.toInt().toString(),
            itemsSummary = order.itemsSummary,
            paymentMode = order.paymentMode,
            qrPayload = order.qrPayload.ifBlank { order.orderCode }
        )
    }

    fun printOrderEntity(context: Context, order: OrderEntity) {
        printShippingSlip(
            context = context,
            title = "Order ${order.orderCode} (${order.orderStatus})",
            customerName = order.customerName,
            mobile = order.customerPhone,
            address = order.address,
            city = order.city,
            state = order.state,
            country = order.country,
            pincode = order.pincode,
            awbNumber = order.awbNumber,
            courierName = order.courierName,
            priceText = order.totalPayable.toInt().toString(),
            itemsSummary = order.itemsSummary,
            paymentMode = order.paymentMode,
            qrPayload = order.qrPayload.ifBlank { order.orderCode }
        )
    }

    suspend fun printGstInvoiceAsync(context: Context, order: OrderEntity, settings: StoreSettingsEntity) {
        val html = withContext(Dispatchers.Default) {
            val qrBmp = QrCodeUtils.generateQrBitmap(order.qrPayload.ifBlank { order.orderCode }, 260)
            val baos = ByteArrayOutputStream()
            qrBmp.compress(Bitmap.CompressFormat.PNG, 100, baos)
            val qrBase64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
            val gstTotal = if (order.gstAmount > 0.0) order.gstAmount else (order.totalPayable * 5.0 / 105.0)
            val taxable = (order.totalPayable - gstTotal).coerceAtLeast(0.0)
            val cgst = gstTotal / 2.0
            val sgst = gstTotal / 2.0
            val dateStr = formatDateTime(order.createdAt)
            """
            <html><body style="font-family: sans-serif; padding: 24px; color: #222;">
              <div style="border: 2px solid #7B1E3A; border-radius: 12px; padding: 20px;">
                <div style="display:flex; justify-content:space-between; align-items:center;">
                  <div>
                    <h2 style="margin:0; color:#7B1E3A;">TAX INVOICE — ${settings.storeName}</h2>
                    <div style="font-size:12px; color:#555;">GSTIN: ${settings.gstNumber} | PAN: ${settings.panNumber}</div>
                    <div style="font-size:12px; color:#555;">${settings.address}</div>
                  </div>
                  <img src="data:image/png;base64,$qrBase64" width="100" height="100"/>
                </div>
                <hr/>
                <p><b>Invoice No:</b> INV-${order.orderCode} &nbsp;|&nbsp; <b>Date:</b> $dateStr</p>
                <p><b>Bill To / Ship To:</b> ${order.customerName} (${order.customerPhone})<br/>
                ${order.address}, ${order.city}, ${order.state}, ${order.country} - ${order.pincode}</p>
                <table style="width:100%; border-collapse:collapse; margin-top:12px;" border="1" cellpadding="8">
                  <tr style="background:#F5ECE3;">
                    <th>Items Description</th><th>HSN</th><th>Qty</th><th>Taxable</th><th>CGST (2.5%)</th><th>SGST (2.5%)</th><th>Total</th>
                  </tr>
                  <tr>
                    <td>${order.itemsSummary}</td>
                    <td>6204</td>
                    <td>${order.totalQty}</td>
                    <td>₹${String.format(Locale.US, "%.2f", taxable)}</td>
                    <td>₹${String.format(Locale.US, "%.2f", cgst)}</td>
                    <td>₹${String.format(Locale.US, "%.2f", sgst)}</td>
                    <td><b>₹${String.format(Locale.US, "%.2f", order.totalPayable)}</b></td>
                  </tr>
                </table>
                <p style="margin-top:12px; font-size:12px;">
                  <b>Payment Mode:</b> ${order.paymentMode} | <b>AWB:</b> ${order.awbNumber} (${order.courierName})<br/>
                  <b>Return Policy:</b> ${settings.refundPolicy}
                </p>
              </div>
            </body></html>
            """.trimIndent()
        }
        withContext(Dispatchers.Main) {
            launchPrintWebView(context, "INV_${order.orderCode}", html)
        }
    }

    suspend fun exportFinancialCsvAsync(
        context: Context,
        orders: List<OrderEntity>,
        expenses: List<ExpenseEntryEntity>
    ) {
        val intent = withContext(Dispatchers.IO) {
            val sb = StringBuilder()
            sb.appendLine("Type,Reference,CategoryOrMode,AmountINR,GSTINR,Status,Timestamp")
            orders.forEach { o ->
                val gst = if (o.gstAmount > 0) o.gstAmount else (o.totalPayable * 5.0 / 105.0)
                sb.appendLine("ORDER,${o.orderCode},${o.paymentMode},${String.format(Locale.US, "%.2f", o.totalPayable)},${String.format(Locale.US, "%.2f", gst)},${o.orderStatus},${formatDateTime(o.createdAt).replace(",", "")}")
            }
            expenses.forEach { e ->
                sb.appendLine("EXPENSE,${e.title.replace(",", " ")},${e.category},${String.format(Locale.US, "%.2f", e.amount)},${String.format(Locale.US, "%.2f", e.gstInputCredit)},RECORDED,${formatDateTime(e.createdAt).replace(",", "")}")
            }
            val dir = File(context.applicationContext.filesDir, "reports").apply { mkdirs() }
            val file = File(dir, "gyanvi_finance_ledger_${System.currentTimeMillis()}.csv")
            file.writeText(sb.toString())
            val uri = FileProvider.getUriForFile(context.applicationContext, "${context.packageName}.fileprovider", file)
            Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Gyanvi Dresses Financial & GST Ledger CSV")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        withContext(Dispatchers.Main) {
            val chooser = Intent.createChooser(intent, "Export Financial Ledger CSV")
            if (findActivity(context) == null) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        }
    }

    suspend fun exportReturnRtoCsvAsync(
        context: Context,
        orders: List<OrderEntity>,
        returnTickets: List<ProductReturnTicketEntity>,
        claims: List<SellerReturnClaimEntity>
    ) {
        val intent = withContext(Dispatchers.IO) {
            val sb = StringBuilder()
            sb.appendLine("RecordType,ReferenceCode,OrderCode,ProductOrIssue,Courier,AWBNumber,TrackingNumber,Status,ReverseChargeOrAmountINR,Timestamp")
            orders.forEach { o ->
                sb.appendLine("ORDER_RTO,${o.orderCode},${o.orderCode},${o.itemsSummary.replace(",", " ")},${o.courierName.replace(",", " ")},${o.awbNumber},${o.awbNumber},${o.orderStatus},${String.format(Locale.US, "%.2f", o.totalPayable)},${formatDateTime(o.updatedAt).replace(",", "")}")
            }
            returnTickets.forEach { t ->
                sb.appendLine("CUSTOMER_RETURN,${t.ticketNumber},${t.orderCode},${t.productSummary.replace(",", " ")},${t.courierName.replace(",", " ")},${t.awbNumber},${t.trackingNumber},${t.ticketStatus},${String.format(Locale.US, "%.2f", t.refundAmount)},${formatDateTime(t.updatedAt).replace(",", "")}")
            }
            claims.forEach { c ->
                sb.appendLine("SELLER_CLAIM,${c.claimNumber},${c.orderCode},${c.issueTitle.replace(",", " ")},${c.courierName.replace(",", " ")},${c.awbNumber},${c.trackingNumber},${c.rtoStatus}/${c.claimStatus},${String.format(Locale.US, "%.2f", c.reverseShippingCharge)},${formatDateTime(c.updatedAt).replace(",", "")}")
            }
            val dir = File(context.applicationContext.filesDir, "reports").apply { mkdirs() }
            val file = File(dir, "gyanvi_return_rto_table_${System.currentTimeMillis()}.csv")
            file.writeText(sb.toString())
            val uri = FileProvider.getUriForFile(context.applicationContext, "${context.packageName}.fileprovider", file)
            Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Gyanvi Dresses Return/RTO & Claim Table Data")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        withContext(Dispatchers.Main) {
            val chooser = Intent.createChooser(intent, "Export Return/RTO Table Data")
            if (findActivity(context) == null) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        }
    }

    suspend fun exportRateCardCsvAsync(context: Context) {
        val intent = withContext(Dispatchers.IO) {
            val sb = StringBuilder()
            sb.appendLine("ParcelWeightSlab,ReverseShippingChargeINR,GSTNote")
            REVERSE_SHIPPING_RATE_CARD.forEach { slab ->
                sb.appendLine("${slab.weightLabel},₹${slab.chargeInr},${slab.gstIncludedNote}")
            }
            val dir = File(context.applicationContext.filesDir, "reports").apply { mkdirs() }
            val file = File(dir, "gyanvi_reverse_shipping_rate_card.csv")
            file.writeText(sb.toString())
            val uri = FileProvider.getUriForFile(context.applicationContext, "${context.packageName}.fileprovider", file)
            Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Gyanvi Dresses Reverse Shipping Rate Card (Incl. GST)")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        withContext(Dispatchers.Main) {
            val chooser = Intent.createChooser(intent, "Download / Share Reverse Shipping Rate Card")
            if (findActivity(context) == null) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        }
    }

    suspend fun printFinancialReportPdfAsync(
        context: Context,
        periodLabel: String,
        settings: StoreSettingsEntity,
        orders: List<OrderEntity>,
        expenses: List<ExpenseEntryEntity>
    ) {
        val html = withContext(Dispatchers.Default) {
            val validOrders = orders.filter { it.orderStatus != "REJECTED" }
            val revenue = validOrders.sumOf { it.totalPayable }
            val outputGst = validOrders.sumOf { if (it.gstAmount > 0.0) it.gstAmount else it.totalPayable * 5.0 / 105.0 }
            val totalExp = expenses.sumOf { it.amount }
            val inputGst = expenses.sumOf { it.gstInputCredit }
            val netGst = (outputGst - inputGst).coerceAtLeast(0.0)
            val estProfit = revenue * 0.45 - totalExp
            val rows = validOrders.take(40).joinToString("") { o ->
                "<tr><td>${o.orderCode}</td><td>${o.customerName}</td><td>${o.paymentMode}</td><td>${o.orderStatus}</td><td>₹${o.totalPayable.toInt()}</td></tr>"
            }
            val expRows = expenses.take(30).joinToString("") { e ->
                "<tr><td>${e.title}</td><td>${e.category}</td><td>₹${e.amount.toInt()}</td><td>₹${e.gstInputCredit.toInt()}</td></tr>"
            }
            """
            <html><body style="font-family:sans-serif; padding:24px; color:#222;">
              <h2 style="color:#7B1E3A; margin:0;">${settings.storeName} — Financial & GST Report ($periodLabel)</h2>
              <p style="font-size:12px; color:#555;">Owner: ${settings.ownerName} | GSTIN: ${settings.gstNumber} | Generated: ${formatDateTime(System.currentTimeMillis())}</p>
              <hr/>
              <table style="width:100%; border-collapse:collapse; margin-bottom:16px;" border="1" cellpadding="8">
                <tr style="background:#F5ECE3;"><th>Valid Orders</th><th>Gross Revenue</th><th>Output GST</th><th>Input GST Credit</th><th>Net GST Payable</th><th>Expenses</th><th>Est. Net Profit</th></tr>
                <tr><td>${validOrders.size}</td><td>₹${revenue.toInt()}</td><td>₹${outputGst.toInt()}</td><td>₹${inputGst.toInt()}</td><td>₹${netGst.toInt()}</td><td>₹${totalExp.toInt()}</td><td><b>₹${estProfit.toInt()}</b></td></tr>
              </table>
              <h3>Orders Summary</h3>
              <table style="width:100%; border-collapse:collapse; font-size:12px;" border="1" cellpadding="6">
                <tr style="background:#F5ECE3;"><th>Order</th><th>Customer</th><th>Mode</th><th>Status</th><th>Amount</th></tr>
                $rows
              </table>
              <h3>Expense Ledger</h3>
              <table style="width:100%; border-collapse:collapse; font-size:12px;" border="1" cellpadding="6">
                <tr style="background:#F5ECE3;"><th>Title</th><th>Category</th><th>Amount</th><th>Input GST</th></tr>
                $expRows
              </table>
            </body></html>
            """.trimIndent()
        }
        withContext(Dispatchers.Main) {
            launchPrintWebView(context, "Finance_${periodLabel.replace(" ", "_")}", html)
        }
    }

    suspend fun exportJsonBackupAsync(
        context: Context,
        settings: StoreSettingsEntity,
        products: List<ProductEntity>,
        orders: List<OrderEntity>,
        sellers: List<SellerProfileEntity>,
        expenses: List<ExpenseEntryEntity>
    ) {
        val intent = withContext(Dispatchers.IO) {
            val root = JSONObject().apply {
                put("exportedAt", System.currentTimeMillis())
                put("storeName", settings.storeName)
                put("ownerName", settings.ownerName)
                put("gstNumber", settings.gstNumber)
                put("panNumber", settings.panNumber)
                put("productsCount", products.size)
                put("ordersCount", orders.size)
                put("sellersCount", sellers.size)
                put("expensesCount", expenses.size)
                put("products", JSONArray(products.map { p ->
                    JSONObject().apply {
                        put("id", p.id); put("name", p.name); put("category", p.categoryName)
                        put("price", p.price); put("costPrice", p.costPrice); put("stock", p.stockQty)
                    }
                }))
                put("orders", JSONArray(orders.map { o ->
                    JSONObject().apply {
                        put("orderCode", o.orderCode); put("customer", o.customerName)
                        put("totalPayable", o.totalPayable); put("status", o.orderStatus); put("stage12", o.trackingStage12)
                    }
                }))
            }
            val dir = File(context.applicationContext.filesDir, "backups").apply { mkdirs() }
            val file = File(dir, "gyanvi_backup_${System.currentTimeMillis()}.json")
            file.writeText(root.toString(2))
            val uri = FileProvider.getUriForFile(context.applicationContext, "${context.packageName}.fileprovider", file)
            Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Gyanvi Dresses Full Store JSON Backup")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        withContext(Dispatchers.Main) {
            val chooser = Intent.createChooser(intent, "Share Store JSON Backup")
            if (findActivity(context) == null) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        }
    }

    fun showLocalNotification(context: Context, title: String, body: String) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Gyanvi Dresses Alerts",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            manager.createNotificationChannel(channel)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                return
            }
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify((System.currentTimeMillis() % 10000).toInt(), notification)
    }

    fun generateWebsiteHtml(
        settings: StoreSettingsEntity,
        products: List<ProductEntity>,
        categories: List<CategoryEntity>,
        coupons: List<CouponEntity>,
        banners: List<BannerEntity> = emptyList(),
        campaigns: List<CampaignNotificationEntity> = emptyList(),
        collections: List<CollectionEntity> = emptyList(),
        subcategories: List<SubcategoryEntity> = emptyList(),
        reviews: List<ReviewEntity> = emptyList()
    ): String = WebsiteStorefrontGenerator.generateWebsiteHtml(
        settings = settings,
        products = products,
        categories = categories,
        coupons = coupons,
        banners = banners,
        campaigns = campaigns,
        collections = collections,
        subcategories = subcategories,
        reviews = reviews
    )

    suspend fun exportAndShareWebsiteHtmlAsync(
        context: Context,
        settings: StoreSettingsEntity,
        products: List<ProductEntity>,
        categories: List<CategoryEntity>,
        coupons: List<CouponEntity>,
        currentUser: UserEntity? = null,
        orders: List<OrderEntity> = emptyList(),
        banners: List<BannerEntity> = emptyList(),
        campaigns: List<CampaignNotificationEntity> = emptyList(),
        collections: List<CollectionEntity> = emptyList(),
        subcategories: List<SubcategoryEntity> = emptyList(),
        reviews: List<ReviewEntity> = emptyList()
    ) {
        val intent = withContext(Dispatchers.IO) {
            val html = WebsiteStorefrontGenerator.generateWebsiteHtml(
                settings = settings,
                products = products,
                categories = categories,
                coupons = coupons,
                embedImagesContext = context.applicationContext,
                currentUser = currentUser,
                orders = orders,
                banners = banners,
                campaigns = campaigns,
                collections = collections,
                subcategories = subcategories,
                reviews = reviews
            )
            val dir = File(context.applicationContext.filesDir, "web").apply { mkdirs() }
            val file = File(dir, "gyanvi_dresses_website.html")
            file.writeText(html)
            val uri = FileProvider.getUriForFile(context.applicationContext, "${context.packageName}.fileprovider", file)
            Intent(Intent.ACTION_SEND).apply {
                type = "text/html"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "${settings.storeName} Standalone Website")
                putExtra(Intent.EXTRA_TEXT, "App Link: ${settings.effectiveAppUrl()}\nWebsite URL: ${settings.websiteUrl}\nAdmin Portal: ${settings.adminPortalUrl}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        withContext(Dispatchers.Main) {
            val chooser = Intent.createChooser(intent, "Share Gyanvi Dresses Website")
            if (findActivity(context) == null) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        }
    }

    suspend fun openWebsiteHtmlInBrowserAsync(
        context: Context,
        settings: StoreSettingsEntity,
        products: List<ProductEntity>,
        categories: List<CategoryEntity>,
        coupons: List<CouponEntity>,
        currentUser: UserEntity? = null,
        orders: List<OrderEntity> = emptyList(),
        banners: List<BannerEntity> = emptyList(),
        campaigns: List<CampaignNotificationEntity> = emptyList(),
        collections: List<CollectionEntity> = emptyList(),
        subcategories: List<SubcategoryEntity> = emptyList(),
        reviews: List<ReviewEntity> = emptyList()
    ) {
        val uri = withContext(Dispatchers.IO) {
            val html = WebsiteStorefrontGenerator.generateWebsiteHtml(
                settings = settings,
                products = products,
                categories = categories,
                coupons = coupons,
                embedImagesContext = context.applicationContext,
                currentUser = currentUser,
                orders = orders,
                banners = banners,
                campaigns = campaigns,
                collections = collections,
                subcategories = subcategories,
                reviews = reviews
            )
            val dir = File(context.applicationContext.filesDir, "web").apply { mkdirs() }
            val file = File(dir, "gyanvi_dresses_website.html")
            file.writeText(html)
            FileProvider.getUriForFile(context.applicationContext, "${context.packageName}.fileprovider", file)
        }
        withContext(Dispatchers.Main) {
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "text/html")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (findActivity(context) == null) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(Intent.createChooser(viewIntent, "Open Website in Browser / Viewer"))
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(context, "No HTML viewer found — opening Share instead", Toast.LENGTH_SHORT).show()
                exportAndShareWebsiteHtmlAsync(context, settings, products, categories, coupons, currentUser, orders, banners, campaigns, collections, subcategories, reviews)
            } catch (_: Exception) {
                exportAndShareWebsiteHtmlAsync(context, settings, products, categories, coupons, currentUser, orders, banners, campaigns, collections, subcategories, reviews)
            }
        }
    }

    fun exportAndShareWebsiteHtml(
        context: Context,
        settings: StoreSettingsEntity,
        products: List<ProductEntity>,
        categories: List<CategoryEntity>,
        coupons: List<CouponEntity>,
        banners: List<BannerEntity> = emptyList(),
        campaigns: List<CampaignNotificationEntity> = emptyList(),
        collections: List<CollectionEntity> = emptyList(),
        subcategories: List<SubcategoryEntity> = emptyList(),
        reviews: List<ReviewEntity> = emptyList()
    ) {
        val html = WebsiteStorefrontGenerator.generateWebsiteHtml(
            settings = settings,
            products = products,
            categories = categories,
            coupons = coupons,
            embedImagesContext = context.applicationContext,
            banners = banners,
            campaigns = campaigns,
            collections = collections,
            subcategories = subcategories,
            reviews = reviews
        )
        val dir = File(context.filesDir, "web").apply { mkdirs() }
        val file = File(dir, "gyanvi_dresses_website.html")
        file.writeText(html)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/html"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "${settings.storeName} Standalone Website")
            putExtra(Intent.EXTRA_TEXT, "App Link: ${settings.effectiveAppUrl()}\nWebsite URL: ${settings.websiteUrl}\nAdmin Portal: ${settings.adminPortalUrl}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Gyanvi Dresses Website"))
    }
}
