package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.example.R
import com.example.data.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.InputStream

object WebsiteStorefrontGenerator {

    const val VIRTUAL_BASE_URL = "https://gyanvi.local/"

    fun resolveWebMediaStream(context: Context, rawUri: String): Pair<String, InputStream>? {
        return try {
            val cleaned = rawUri.trim()
            val drawableRes = when (cleaned) {
                "drawable:img_gyanvi_logo" -> R.drawable.img_gyanvi_logo
                "drawable:img_hero_festive" -> R.drawable.img_hero_festive
                "drawable:img_hero_kurti" -> R.drawable.img_hero_kurti
                "drawable:img_cat_ethnic" -> R.drawable.img_cat_ethnic
                "drawable:img_cat_kids" -> R.drawable.img_cat_kids
                else -> if (cleaned.isBlank()) R.drawable.img_cat_ethnic else null
            }
            if (drawableRes != null) {
                return "image/jpeg" to context.resources.openRawResource(drawableRes)
            }
            val parsed = Uri.parse(cleaned)
            when (parsed.scheme?.lowercase()) {
                "file" -> {
                    val path = parsed.path ?: return null
                    val file = File(path)
                    if (!file.exists()) return null
                    val mime = guessMime(path)
                    mime to FileInputStream(file)
                }
                "content" -> {
                    val mime = context.contentResolver.getType(parsed) ?: "image/jpeg"
                    val stream = context.contentResolver.openInputStream(parsed) ?: return null
                    mime to stream
                }
                else -> {
                    val file = File(cleaned)
                    if (file.exists()) {
                        guessMime(cleaned) to FileInputStream(file)
                    } else {
                        "image/jpeg" to context.resources.openRawResource(R.drawable.img_cat_ethnic)
                    }
                }
            }
        } catch (_: Exception) {
            runCatching {
                "image/jpeg" to context.resources.openRawResource(R.drawable.img_cat_ethnic)
            }.getOrNull()
        }
    }

    private fun guessMime(path: String): String = when {
        path.endsWith(".png", ignoreCase = true) -> "image/png"
        path.endsWith(".webp", ignoreCase = true) -> "image/webp"
        else -> "image/jpeg"
    }

    private fun resolveImageSrcForWeb(
        imageUri: String,
        embedContext: Context?,
        embedCache: MutableMap<String, String>
    ): String {
        val raw = imageUri.trim().ifBlank { "drawable:img_cat_ethnic" }
        if (raw.startsWith("http://", ignoreCase = true) || raw.startsWith("https://", ignoreCase = true)) {
            return raw
        }
        if (embedContext == null) {
            return "${VIRTUAL_BASE_URL}media?uri=${Uri.encode(raw)}"
        }
        return embedCache.getOrPut(raw) {
            encodeStreamToDataUri(embedContext, raw) ?: ""
        }
    }

    private fun encodeStreamToDataUri(context: Context, rawUri: String): String? {
        val (mime, stream) = resolveWebMediaStream(context, rawUri) ?: return null
        return stream.use { input ->
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            val bytes = input.readBytes()
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
            val sample = (maxDim / 360).coerceAtLeast(1)
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
                ?: return@use "data:$mime;base64,${Base64.encodeToString(bytes, Base64.NO_WRAP)}"
            val out = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 76, out)
            bmp.recycle()
            "data:image/jpeg;base64,${Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)}"
        }
    }

    private fun escHtml(raw: String): String =
        raw.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")

    fun generateWebsiteHtml(
        settings: StoreSettingsEntity,
        products: List<ProductEntity>,
        categories: List<CategoryEntity>,
        coupons: List<CouponEntity>,
        embedImagesContext: Context? = null,
        currentUser: UserEntity? = null,
        orders: List<OrderEntity> = emptyList(),
        initialCartItems: List<CartItemEntity> = emptyList(),
        wishlistedIds: Set<Long> = emptySet(),
        banners: List<BannerEntity> = emptyList(),
        campaigns: List<CampaignNotificationEntity> = emptyList(),
        collections: List<CollectionEntity> = emptyList(),
        subcategories: List<SubcategoryEntity> = emptyList(),
        reviews: List<ReviewEntity> = emptyList()
    ): String {
        val embedCache = mutableMapOf<String, String>()
        val activeProducts = products.filter { it.status == "ACTIVE" }
        val waDigits = settings.whatsappNumber.filter { it.isDigit() }.ifBlank { "919876543210" }
        val resolvedAppUrl = settings.effectiveAppUrl()

        val logoUrl = resolveImageSrcForWeb(settings.logoUri, embedImagesContext, embedCache)
        val heroUrl = resolveImageSrcForWeb("drawable:img_hero_festive", embedImagesContext, embedCache)

        val productsJson = JSONArray().apply {
            activeProducts.forEach { p ->
                val gallery = p.allGalleryImages().map { uri ->
                    resolveImageSrcForWeb(uri, embedImagesContext, embedCache)
                }.filter { it.isNotBlank() }
                val primaryImg = gallery.firstOrNull() ?: resolveImageSrcForWeb("drawable:img_cat_ethnic", embedImagesContext, embedCache)
                val sizePrices = JSONObject().apply {
                    p.parseSizePriceMap().forEach { (k, v) -> put(k, v.toInt()) }
                }
                put(JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("category", p.categoryName)
                    put("subcategory", p.subcategoryName)
                    put("collection", p.collectionName)
                    put("description", p.description)
                    put("sizes", p.sizeName.ifBlank { "Free Size" })
                    put("sizeNumbers", p.sizeNumber.ifBlank { "38" })
                    put("colour", p.colourName.ifBlank { "Classic" })
                    put("fabric", p.fabricMaterial.ifBlank { "Rayon" })
                    put("price", p.effectiveUpiPrice().toInt())
                    put("strikePrice", maxOf(p.strikePrice, p.effectiveCodPrice()).toInt())
                    put("codPrice", p.effectiveCodPrice().toInt())
                    put("sizePrices", sizePrices)
                    put("rating", p.rating)
                    put("reviewsCount", (p.ordersCount / 3).coerceAtLeast(35))
                    put("sellerName", p.sellerName)
                    put("sku", p.sku.ifBlank { "s-${p.id}" })
                    put("variantGroupId", p.variantGroupId)
                    put("videoLink", p.videoLink.ifBlank { p.shortVideoUri })
                    put("showPrice", p.showPrice)
                    put("codEligible", p.codEligible)
                    put("enquiryEnabled", p.enquiryEnabled)
                    put("returnDays", if (p.returnAllowed) p.returnDays else 0)
                    put("image", primaryImg)
                    put("gallery", JSONArray(gallery))
                    put("wished", p.id in wishlistedIds)
                })
            }
        }.toString().replace("</", "<\\/")

        val couponsJson = JSONArray().apply {
            coupons.filter { it.isActive }.forEach { c ->
                put(JSONObject().apply {
                    put("code", c.code)
                    put("collection", c.collectionName)
                    put("type", c.discountType)
                    put("value", c.discountValue)
                    put("startDate", c.startDate)
                    put("validTo", c.validTo)
                    put("message", c.message)
                })
            }
        }.toString().replace("</", "<\\/")

        val ordersJson = JSONArray().apply {
            orders.take(12).forEach { o ->
                put(JSONObject().apply {
                    put("orderCode", o.orderCode)
                    put("status", o.orderStatus)
                    put("itemsSummary", o.itemsSummary)
                    put("total", o.totalPayable.toInt())
                    put("paymentMode", o.paymentMode)
                    put("courier", o.courierName)
                    put("awb", o.awbNumber)
                })
            }
        }.toString().replace("</", "<\\/")

        val initialCartJson = JSONArray().apply {
            val prodMap = products.associateBy { it.id }
            initialCartItems.forEach { ci ->
                val p = prodMap[ci.productId]
                if (p != null) {
                    val unitP = if (ci.unitPrice > 0.0) ci.unitPrice else p.effectivePriceForSize(ci.selectedSizeName)
                    put(JSONObject().apply {
                        put("productId", p.id)
                        put("name", p.name)
                        put("category", p.categoryName)
                        put("collection", p.collectionName)
                        put("size", ci.selectedSizeName)
                        put("sizeNumber", ci.selectedSizeNumber)
                        put("colour", ci.selectedColour)
                        put("qty", ci.quantity)
                        put("price", unitP.toInt())
                        put("image", resolveImageSrcForWeb(p.imageUri, embedImagesContext, embedCache))
                    })
                }
            }
        }.toString().replace("</", "<\\/")

        val reviewsJson = JSONArray().apply {
            reviews.forEach { r ->
                put(JSONObject().apply {
                    put("productId", r.productId)
                    put("reviewerName", r.reviewerName)
                    put("rating", r.rating)
                    put("title", r.title)
                    put("message", r.message)
                    put("dateText", r.dateText)
                    put("image", if (r.imageUri.isNotBlank()) resolveImageSrcForWeb(r.imageUri, embedImagesContext, embedCache) else "")
                })
            }
        }.toString().replace("</", "<\\/")

        val subcategoriesJson = JSONArray().apply {
            subcategories.forEach { sub ->
                put(JSONObject().apply {
                    put("category", sub.categoryName)
                    put("name", sub.name)
                })
            }
        }.toString().replace("</", "<\\/")

        val webCfgJson = JSONObject().apply {
            put("codAllowed", settings.codAllowed)
            put("codAdvType", settings.codAdvanceType)
            put("codAdvVal", settings.codAdvanceValue)
            put("prepaidDiscType", settings.prepaidDiscountType)
            put("prepaidDiscVal", settings.prepaidDiscountValue)
        }.toString().replace("</", "<\\/")

        val activeBannersHtml = banners.filter { it.isActive }.joinToString("") { b ->
            val deskSrc = resolveImageSrcForWeb(b.imageUri, embedImagesContext, embedCache)
            val mobSrc = resolveImageSrcForWeb(b.resolvedMobileImage(), embedImagesContext, embedCache)
            val rTypeEsc = escHtml(b.redirectType).replace("'", "\\'")
            val rTargetEsc = escHtml(b.redirectTarget).replace("'", "\\'")
            """
            <div class='dyn-banner' onclick="openBannerRedirect('$rTypeEsc', '$rTargetEsc')">
              <img class='banner-desk' src='$deskSrc' alt='${escHtml(b.title)}'/>
              <img class='banner-mob' src='$mobSrc' alt='${escHtml(b.title)}'/>
              <div class='dyn-banner-ov'>
                <span class='dyn-tag'>${escHtml(b.bannerType)}</span>
                <h3>${escHtml(b.title)}</h3>
                ${if (b.subtitle.isNotBlank()) "<p>${escHtml(b.subtitle)}</p>" else ""}
              </div>
            </div>
            """.trimIndent()
        }

        val activeWebCampaign = campaigns.firstOrNull { it.webNotificationOn }
        val webCampaignHtml = activeWebCampaign?.let { cmp ->
            val cType = escHtml(cmp.type).replace("'", "\\'")
            val cTarget = escHtml(cmp.targetName).replace("'", "\\'")
            val cImg = if (cmp.imageUri.isNotBlank()) resolveImageSrcForWeb(cmp.imageUri, embedImagesContext, embedCache) else ""
            """
            <div class='web-campaign' onclick="openBannerRedirect('$cType', '$cTarget')">
              ${if (cImg.isNotBlank()) "<img src='$cImg' alt='${escHtml(cmp.title)}'/>" else ""}
              <div style='flex:1;min-width:0;'>
                <div style='display:flex;align-items:center;gap:6px;flex-wrap:wrap;'>
                  <b>${escHtml(cmp.title)}</b>
                  ${if (cmp.discountOffer.isNotBlank()) "<span class='cmp-badge'>${escHtml(cmp.discountOffer)}</span>" else ""}
                </div>
                <div style='font-size:11px;opacity:0.9;'>${escHtml(cmp.body)}</div>
              </div>
            </div>
            """.trimIndent()
        }.orEmpty()

        val categoryChips = categories.joinToString("") { c ->
            val catEsc = escHtml(c.name)
            "<button class='chip' data-cat-chip='${escHtml(c.name.lowercase())}' onclick=\"filterCat('${escHtml(c.name.lowercase())}', this)\">$catEsc</button>"
        }

        val collectionNames = (collections.filter { it.isActive }.map { it.name } +
            activeProducts.map { it.collectionName }.filter { it.isNotBlank() }).distinct()
        val collectionChips = collectionNames.joinToString("") { col ->
            val colEsc = escHtml(col)
            "<button class='chip' data-col-chip='${escHtml(col.lowercase())}' onclick=\"filterCol('${escHtml(col.lowercase())}', this)\">$colEsc</button>"
        }

        val categoryCards = categories.joinToString("") { c ->
            val cImg = resolveImageSrcForWeb(c.imageUri, embedImagesContext, embedCache)
            """
            <div class='cat-card' onclick="filterCat('${escHtml(c.name.lowercase())}', null); showTab('home');">
              <img src='$cImg' alt='${escHtml(c.name)}'/>
              <div class='cat-info'>
                <h4>${escHtml(c.name)}</h4>
                <p>${escHtml(c.collectionTag)}</p>
              </div>
            </div>
            """.trimIndent()
        }

        val couponLine = coupons.filter { it.isActive }.joinToString(" • ") {
            "${escHtml(it.code)} (${escHtml(it.collectionName)}): ${escHtml(it.message)}"
        }
        val userCity = escHtml(currentUser?.city?.ifBlank { "Surat" } ?: "Surat")
        val userPin = escHtml(currentUser?.pincode?.ifBlank { "395002" } ?: "395002")
        val userName = escHtml(currentUser?.name ?: "")
        val userPhone = escHtml(currentUser?.phone ?: "")
        val userAddress = escHtml(currentUser?.primaryAddress ?: "")

        return """
        <!DOCTYPE html>
        <html lang="en">
        <head>
          <meta charset="UTF-8"/>
          <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no"/>
          <meta name="description" content="${escHtml(settings.seoDescription)}"/>
          <title>${escHtml(settings.websiteTitle.ifBlank { settings.storeName })}</title>
          <style>
            * { box-sizing: border-box; -webkit-tap-highlight-color: transparent; }
            body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; margin: 0; background: #FAF6F3; color: #23191B; padding-bottom: 72px; }
            .marquee { background: #23191B; color: #F6E3B4; padding: 6px 12px; font-size: 11px; text-align: center; font-weight: 500; }
            .topbar { position: sticky; top: 0; z-index: 40; background: #FFFDFB; border-bottom: 1px solid #EAE0D8; padding: 10px 12px; display: flex; align-items: center; gap: 8px; }
            .brand-logo { width: 34px; height: 34px; border-radius: 50%; object-fit: cover; border: 1.5px solid #7B1E3A; }
            .brand-text { flex: 1; min-width: 0; }
            .brand-text h1 { margin: 0; font-size: 15px; color: #7B1E3A; font-family: Georgia, serif; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
            .brand-text small { display: block; font-size: 10px; color: #6E5B60; }
            .icon-btn { position: relative; background: #F6EFEA; border: 1px solid #E5D7CD; border-radius: 10px; padding: 7px 10px; font-size: 13px; font-weight: 600; color: #23191B; cursor: pointer; display: inline-flex; align-items: center; gap: 4px; }
            .badge-pill { background: #7B1E3A; color: #fff; font-size: 10px; padding: 1px 5px; border-radius: 99px; font-weight: 700; }
            .loc-bar { background: #FFF5F7; border-bottom: 1px solid #F0DCE1; padding: 8px 14px; font-size: 12px; display: flex; align-items: center; justify-content: space-between; cursor: pointer; }
            .loc-bar strong { color: #7B1E3A; }
            .promo { background: #F6E3B4; color: #3E0017; text-align: center; padding: 8px 12px; font-weight: 700; font-size: 12px; }
            .hero-wrap { margin: 10px 12px 0; border-radius: 14px; overflow: hidden; position: relative; height: 150px; background: #561025; }
            .hero-wrap img { width: 100%; height: 100%; object-fit: cover; opacity: 0.72; }
            .hero-overlay { position: absolute; inset: 0; background: linear-gradient(90deg, rgba(60,10,25,0.86), rgba(60,10,25,0.2)); color: #fff; padding: 16px; display: flex; flex-direction: column; justify-content: flex-end; }
            .hero-overlay h2 { margin: 0 0 4px; font-family: Georgia, serif; font-size: 18px; }
            .hero-overlay p { margin: 0; font-size: 11px; opacity: 0.92; }
            nav.tabs { display: flex; gap: 6px; overflow-x: auto; background: #FFFDFB; padding: 10px 12px; border-bottom: 1px solid #E6D9CE; scrollbar-width: none; }
            nav.tabs::-webkit-scrollbar { display: none; }
            .nav-btn { background: #F5ECE3; border: 1px solid #E6D9CE; color: #23191B; padding: 7px 13px; border-radius: 18px; font-size: 12px; font-weight: 600; cursor: pointer; white-space: nowrap; }
            .nav-btn.active { background: #7B1E3A; color: #fff; border-color: #7B1E3A; }
            .section { padding: 12px; max-width: 960px; margin: auto; }
            .tab-pane { display: none; }
            .tab-pane.active { display: block; }
            .search-row { display: flex; gap: 8px; margin-bottom: 10px; }
            .search-box { flex: 1; padding: 10px 12px; border-radius: 12px; border: 1px solid #D8C5C8; background: #fff; font-size: 13px; }
            .sort-select { padding: 8px 10px; border-radius: 12px; border: 1px solid #D8C5C8; background: #fff; font-size: 12px; color: #23191B; font-weight: 600; }
            .chips { display: flex; gap: 6px; overflow-x: auto; padding-bottom: 6px; margin-bottom: 10px; scrollbar-width: none; }
            .chips::-webkit-scrollbar { display: none; }
            .chip { background: #fff; border: 1px solid #E0D3C8; padding: 6px 12px; border-radius: 20px; font-size: 12px; font-weight: 600; cursor: pointer; white-space: nowrap; color: #3D2B2F; }
            .chip.active { background: #7B1E3A; color: #fff; border-color: #7B1E3A; }
            .grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 10px; }
            @media (min-width: 680px) { .grid { grid-template-columns: repeat(3, 1fr); gap: 14px; } }
            .prod-card { background: #fff; border: 1px solid #EAE0D8; border-radius: 14px; overflow: hidden; display: flex; flex-direction: column; box-shadow: 0 2px 6px rgba(0,0,0,0.03); }
            .img-box { position: relative; width: 100%; height: 175px; background: #F3ECE7; cursor: pointer; }
            .img-box img { width: 100%; height: 100%; object-fit: cover; display: block; }
            .disc-badge { position: absolute; top: 8px; left: 8px; background: #7B1E3A; color: #fff; font-size: 10px; font-weight: 700; padding: 3px 7px; border-radius: 6px; }
            .wish-fab { position: absolute; top: 8px; right: 8px; width: 30px; height: 30px; border-radius: 50%; border: none; background: rgba(255,255,255,0.92); font-size: 15px; cursor: pointer; display: flex; align-items: center; justify-content: center; box-shadow: 0 1px 4px rgba(0,0,0,0.15); }
            .rate-pill { position: absolute; bottom: 8px; left: 8px; background: #1B7A43; color: #fff; font-size: 10px; font-weight: 700; padding: 2px 7px; border-radius: 6px; }
            .prod-body { padding: 9px; display: flex; flex-direction: column; gap: 4px; flex: 1; }
            .prod-cat { font-size: 10px; color: #7B1E3A; font-weight: 700; text-transform: uppercase; letter-spacing: 0.3px; }
            .prod-title { font-size: 13px; font-weight: 600; color: #23191B; margin: 0; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; cursor: pointer; min-height: 34px; }
            .prod-meta { font-size: 11px; color: #6B565B; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
            .price-row { display: flex; align-items: baseline; gap: 6px; margin-top: 2px; }
            .price-now { font-size: 15px; font-weight: 800; color: #23191B; }
            .price-mrp { font-size: 11px; text-decoration: line-through; color: #8D7B80; }
            .upi-tag { font-size: 10px; color: #1B7A43; font-weight: 700; }
            .card-btns { display: flex; gap: 6px; margin-top: auto; padding-top: 6px; }
            .btn { background: #7B1E3A; color: #fff; text-decoration: none; padding: 7px 9px; border-radius: 8px; font-size: 11px; font-weight: 700; border: none; cursor: pointer; text-align: center; flex: 1; }
            .btn.outline { background: #fff; color: #7B1E3A; border: 1px solid #7B1E3A; }
            .btn.green { background: #1B7A43; color: #fff; }
            .cat-card { background: #fff; border: 1px solid #EAE0D8; border-radius: 12px; overflow: hidden; cursor: pointer; }
            .cat-card img { width: 100%; height: 110px; object-fit: cover; }
            .cat-info { padding: 10px; }
            .cat-info h4 { margin: 0 0 2px; font-size: 14px; }
            .cat-info p { margin: 0; font-size: 11px; color: #6B565B; }
            .info-card { background: #fff; border: 1px solid #EAE0D8; border-radius: 14px; padding: 14px; margin-bottom: 12px; }
            .info-card h3 { margin: 0 0 8px; font-family: Georgia, serif; color: #7B1E3A; }
            .testimonials { background: #F5ECE3; padding: 12px; border-radius: 12px; margin-top: 14px; font-size: 12px; line-height: 1.5; }
            footer { background: #23191B; color: #F6ECE8; text-align: center; padding: 16px; font-size: 11px; margin-top: 20px; border-radius: 12px 12px 0 0; }
            /* Modal & Drawer */
            .modal-backdrop { position: fixed; inset: 0; background: rgba(0,0,0,0.55); z-index: 90; display: none; align-items: flex-end; justify-content: center; }
            .modal-backdrop.open { display: flex; }
            .sheet { background: #fff; width: 100%; max-width: 600px; max-height: 92vh; overflow-y: auto; border-radius: 18px 18px 0 0; padding: 14px 16px 24px; }
            .sheet-head { display: flex; justify-content: space-between; align-items: center; padding-bottom: 8px; border-bottom: 1px solid #EEE3DB; position: sticky; top: 0; background: #fff; z-index: 5; }
            .close-x { background: #F5ECE3; border: none; border-radius: 50%; width: 34px; height: 34px; font-size: 16px; font-weight: 700; cursor: pointer; }
            .gallery-main { width: 100%; height: 270px; object-fit: cover; border-radius: 14px; margin-top: 10px; background: #F3ECE7; }
            .thumb-strip { display: flex; gap: 8px; overflow-x: auto; padding: 8px 0; }
            .thumb-item { width: 64px; flex-shrink: 0; border: 1.5px solid #E5D7CD; border-radius: 10px; padding: 3px; text-align: center; cursor: pointer; background: #fff; }
            .thumb-item.active { border-color: #7B1E3A; background: #FFF3F6; }
            .thumb-item img { width: 100%; height: 56px; object-fit: cover; border-radius: 7px; }
            .thumb-item span { display: block; font-size: 10px; font-weight: 600; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
            .size-chip { display: inline-block; border: 1px solid #D0BFC3; border-radius: 10px; padding: 6px 12px; font-size: 12px; font-weight: 600; margin: 4px 6px 4px 0; cursor: pointer; background: #fff; }
            .size-chip.active { background: #7B1E3A; color: #fff; border-color: #7B1E3A; }
            .offer-box { background: #E8F5E9; color: #1B5E20; padding: 7px 10px; border-radius: 8px; font-size: 12px; font-weight: 700; margin: 6px 0; display: inline-block; }
            .seller-box { border: 1px solid #EAE0D8; border-radius: 12px; padding: 10px; margin: 10px 0; display: flex; justify-content: space-between; align-items: center; }
            .hl-box { background: #FAF6F3; border-radius: 12px; padding: 10px; margin: 10px 0; font-size: 12px; }
            .input-f { width: 100%; padding: 9px 11px; border: 1px solid #D8C5C8; border-radius: 10px; font-size: 13px; margin-bottom: 8px; }
            .cart-row { display: flex; gap: 10px; padding: 10px 0; border-bottom: 1px solid #EFE5DD; align-items: center; }
            .cart-row img { width: 54px; height: 54px; object-fit: cover; border-radius: 8px; }
            .qty-btn { background: #F5ECE3; border: 1px solid #D8C5C8; border-radius: 6px; width: 26px; height: 26px; font-weight: 700; cursor: pointer; }
            .toast { position: fixed; bottom: 18px; left: 50%; transform: translateX(-50%); background: #23191B; color: #fff; padding: 9px 16px; border-radius: 24px; font-size: 12px; font-weight: 600; z-index: 120; display: none; box-shadow: 0 4px 12px rgba(0,0,0,0.25); }
            .toast.show { display: block; }
            .web-campaign { background: linear-gradient(90deg, #7B1E3A, #A62C4F); color: #fff; padding: 10px 14px; display: flex; align-items: center; gap: 10px; cursor: pointer; }
            .web-campaign img { width: 42px; height: 42px; border-radius: 8px; object-fit: cover; flex-shrink: 0; }
            .cmp-badge { background: #F6E3B4; color: #3E0017; font-size: 10px; font-weight: 800; padding: 2px 7px; border-radius: 99px; }
            .banner-strip { display: flex; gap: 10px; overflow-x: auto; padding-bottom: 4px; margin-bottom: 10px; scrollbar-width: none; }
            .banner-strip::-webkit-scrollbar { display: none; }
            .dyn-banner { position: relative; min-width: 82%; height: 132px; border-radius: 14px; overflow: hidden; cursor: pointer; flex-shrink: 0; background: #431222; }
            @media (min-width: 680px) { .dyn-banner { min-width: 48%; height: 165px; } }
            .dyn-banner img { width: 100%; height: 100%; object-fit: cover; display: block; }
            .banner-desk { display: none !important; }
            .banner-mob { display: block !important; }
            @media (min-width: 680px) {
              .banner-desk { display: block !important; }
              .banner-mob { display: none !important; }
            }
            .dyn-banner-ov { position: absolute; inset: 0; background: linear-gradient(180deg, transparent, rgba(0,0,0,0.72)); color: #fff; padding: 12px; display: flex; flex-direction: column; justify-content: flex-end; }
            .dyn-banner-ov h3 { margin: 2px 0; font-size: 14px; }
            .dyn-banner-ov p { margin: 0; font-size: 11px; opacity: 0.9; }
            .dyn-tag { align-self: flex-start; background: #F6E3B4; color: #2B1F00; font-size: 9px; font-weight: 800; padding: 2px 6px; border-radius: 6px; }
            .rev-card { border: 1px solid #EAE0D8; border-radius: 10px; padding: 9px; margin-top: 8px; background: #FFFDFB; display: flex; gap: 9px; align-items: flex-start; }
            .rev-card img { width: 46px; height: 46px; border-radius: 8px; object-fit: cover; flex-shrink: 0; }
          </style>
          ${if (settings.facebookPixelCode.isNotBlank()) settings.facebookPixelCode else ""}
        </head>
        <body>
          ${if (settings.maintenanceMode) "<div style='background:#B3261E;color:white;padding:10px;text-align:center;font-weight:bold;font-size:12px;'>STORE UNDER SCHEDULED MAINTENANCE</div>" else ""}
          <div class="marquee">${escHtml(settings.marqueeText)}</div>
          <div class="topbar">
            <img class="brand-logo" src="$logoUrl" alt="${escHtml(settings.storeName)}"/>
            <div class="brand-text">
              <h1>${escHtml(settings.storeName)}</h1>
              <small>${escHtml(settings.websiteUrl)}</small>
            </div>
            <button class="icon-btn" onclick="openAppMode('USER_APP')" title="Open Mobile App">App</button>
            <button class="icon-btn" onclick="openCartDrawer()">🛒 <span class="badge-pill" id="cartCountBadge">0</span></button>
          </div>

          <div class="loc-bar" onclick="promptLocation()">
            <span>📍 Delivering to <strong id="locLabel">$userCity - $userPin</strong></span>
            <span style="color:#7B1E3A;font-weight:700;">Change ›</span>
          </div>

          ${if (settings.promotionActive) "<div class='promo'>${escHtml(settings.promotionText)}</div>" else ""}
          $webCampaignHtml

          <nav class="tabs">
            <button id="nav-home" class="nav-btn active" onclick="showTab('home')">Home & Shop</button>
            <button id="nav-categories" class="nav-btn" onclick="showTab('categories')">Categories (${categories.size})</button>
            <button id="nav-orders" class="nav-btn" onclick="showTab('orders')">Orders (<span id="ordersCountBadge">${orders.size}</span>)</button>
            <button id="nav-about" class="nav-btn" onclick="showTab('about')">About Us</button>
            <button id="nav-contact" class="nav-btn" onclick="showTab('contact')">Contact Us</button>
            <button id="nav-faq" class="nav-btn" onclick="showTab('faq')">Help / FAQ</button>
            <button id="nav-policies" class="nav-btn" onclick="showTab('policies')">Policies</button>
          </nav>

          <div class="section">
            <div id="tab-home" class="tab-pane active">
              <div class="hero-wrap">
                <img src="$heroUrl" alt="Festive Collection"/>
                <div class="hero-overlay">
                  <h2>${escHtml(settings.storyTitle)}</h2>
                  <p>${escHtml(settings.tagline)}</p>
                </div>
              </div>
              <div style="height:10px;"></div>
              ${if (activeBannersHtml.isNotBlank()) "<div class='banner-strip'>$activeBannersHtml</div>" else ""}
              <div class="search-row">
                <input class="search-box" id="webSearch" placeholder="Search dresses, sarees, kurtis, colour..." oninput="renderProducts()"/>
                <select class="sort-select" id="webSort" onchange="renderProducts()">
                  <option value="NEWEST">Newest</option>
                  <option value="LOW">Price ↑</option>
                  <option value="HIGH">Price ↓</option>
                  <option value="RATE">Top ★</option>
                </select>
              </div>
              <div class="chips" id="catChips">
                <button class="chip active" data-cat-chip="all" onclick="filterCat('all', this)">All (${activeProducts.size})</button>
                $categoryChips
              </div>
              <div class="chips" id="subChips" style="display:none;"></div>
              ${if (collectionChips.isNotBlank()) "<div class='chips' id='colChips'><button class='chip active' data-col-chip='all' onclick=\"filterCol('all', this)\">All Collections</button>$collectionChips</div>" else ""}
              ${if (couponLine.isNotBlank()) "<p style='font-size:11px; color:#1B7A43; margin:0 0 10px;'><b>Offers:</b> $couponLine</p>" else ""}
              <div class="grid" id="prodGrid"></div>
              <div class="testimonials"><b>Customer Stories & Reviews:</b><br/>${escHtml(settings.testimonialsText)}</div>
            </div>

            <div id="tab-categories" class="tab-pane">
              <h3 style="margin:4px 0 10px; font-family:Georgia, serif;">All Marketplace Categories</h3>
              <div class="grid">$categoryCards</div>
            </div>

            <div id="tab-orders" class="tab-pane">
              <div class="info-card">
                <h3>Your Orders & Live Tracking</h3>
                <div id="ordersListContainer"></div>
              </div>
            </div>

            <div id="tab-about" class="tab-pane">
              <div class="info-card">
                <h3>About ${escHtml(settings.storeName)}</h3>
                <p style="font-size:13px;line-height:1.5;">${escHtml(settings.aboutUsText)}</p>
                <p style="font-size:12px;color:#5B474C;"><b>Founder / Owner:</b> ${escHtml(settings.ownerName)}<br/>
                <b>Category:</b> ${escHtml(settings.businessCategory)}<br/>
                <b>District & Address:</b> ${escHtml(settings.district)} — ${escHtml(settings.address)}<br/>
                <b>GSTIN:</b> ${escHtml(settings.gstNumber)} | <b>UDYAM:</b> ${escHtml(settings.regNumber)}</p>
              </div>
            </div>

            <div id="tab-contact" class="tab-pane">
              <div class="info-card">
                <h3>Contact & Support</h3>
                <p style="font-size:13px;line-height:1.5;"><b>Phone:</b> ${escHtml(settings.phone)}<br/>
                <b>WhatsApp:</b> ${escHtml(settings.whatsappNumber)}<br/>
                <b>Email:</b> ${escHtml(settings.email)}<br/>
                <b>Working Hours:</b> ${escHtml(settings.workingHours)}<br/>
                <b>Return Address:</b> ${escHtml(settings.returnAddress)}<br/>
                <b>Social:</b> ${escHtml(settings.socialLinks)}<br/>
                <b>App Link:</b> <a href="${escHtml(resolvedAppUrl)}" onclick="openAppMode('USER_APP');return false;">${escHtml(resolvedAppUrl)}</a></p>
                <div style="display:flex;gap:8px;flex-wrap:wrap;">
                  <button class="btn green" onclick="openExternal('https://wa.me/$waDigits')">Chat on WhatsApp</button>
                  <button class="btn outline" onclick="openAppMode('USER_APP')">Open Mobile App</button>
                  <button class="btn outline" onclick="copyLink('App Link','${escHtml(resolvedAppUrl)}')">Copy App Link</button>
                </div>
              </div>
            </div>

            <div id="tab-faq" class="tab-pane">
              <div class="info-card">
                <h3>Help Center & FAQs</h3>
                <p style="font-size:13px;"><b>1. How do I track my order?</b> Open the Orders tab here or inside the Gyanvi Dresses App for 12-stage courier GPS updates.</p>
                <p style="font-size:13px;"><b>2. Is Cash on Delivery (COD) available?</b> ${if (settings.codAllowed) "Yes, COD is available across serviceable Indian PIN codes." else "Prepaid UPI/Wallet checkout is enabled."}</p>
                <p style="font-size:13px;"><b>3. Return & Exchange policy:</b> ${escHtml(settings.refundPolicy)}</p>
              </div>
            </div>

            <div id="tab-policies" class="tab-pane">
              <div class="info-card">
                <h3>Terms, Privacy, Refund & Shipping Policies</h3>
                <p style="font-size:12px;"><b>Terms & Conditions:</b> ${escHtml(settings.termsPolicy)}</p>
                <p style="font-size:12px;"><b>Privacy Policy:</b> ${escHtml(settings.privacyPolicy)}</p>
                <p style="font-size:12px;"><b>Refund & Return Policy:</b> ${escHtml(settings.refundPolicy)}</p>
                <p style="font-size:12px;"><b>Shipping Policy:</b> ${escHtml(settings.shippingPolicy)}</p>
              </div>
            </div>
          </div>

          <footer>
            ${escHtml(settings.footerText)}
            <div style="margin-top:6px;font-size:11px;">App Link: <a href="${escHtml(resolvedAppUrl)}" style="color:#7B1E3A;font-weight:700;" onclick="openAppMode('USER_APP');return false;">${escHtml(resolvedAppUrl)}</a></div>
          </footer>

          <!-- Product Detail Modal -->
          <div class="modal-backdrop" id="detailModal" onclick="if(event.target===this) closeModal('detailModal')">
            <div class="sheet" id="detailSheetContent"></div>
          </div>

          <!-- Cart & Checkout Drawer -->
          <div class="modal-backdrop" id="cartModal" onclick="if(event.target===this) closeModal('cartModal')">
            <div class="sheet" id="cartSheetContent"></div>
          </div>

          <div class="toast" id="webToast"></div>

          <script>
            var PRODUCTS = $productsJson;
            var COUPONS = $couponsJson;
            var ORDERS = $ordersJson;
            var CART = $initialCartJson;
            var REVIEWS = $reviewsJson;
            var SUBCATEGORIES = $subcategoriesJson;
            var WEB_CFG = $webCfgJson;
            var USER_PREF = { name: "$userName", phone: "$userPhone", address: "$userAddress", city: "$userCity", pincode: "$userPin" };
            var WA_NUM = "$waDigits";
            var activeCat = 'all';
            var activeSub = 'all';
            var activeCol = 'all';
            var activeDetail = null;
            var activeSize = '';
            var activeColour = '';
            var appliedCoupon = null;

            function showToast(msg) {
              var t = document.getElementById('webToast');
              t.textContent = msg;
              t.classList.add('show');
              setTimeout(function(){ t.classList.remove('show'); }, 2400);
            }
            function hasBridge() { return typeof window.GyanviWeb !== 'undefined'; }
            function copyLink(label, txt) {
              if (hasBridge() && window.GyanviWeb.copyText) window.GyanviWeb.copyText(label, txt);
              else if (navigator.clipboard) navigator.clipboard.writeText(txt);
              showToast(label + ' copied');
            }
            function openExternal(url) {
              if (hasBridge() && window.GyanviWeb.openExternal) window.GyanviWeb.openExternal(url);
              else window.open(url, '_blank');
            }
            function openAppMode(mode) {
              if (hasBridge() && window.GyanviWeb.openAppSection) window.GyanviWeb.openAppSection(mode);
              else window.location.href = '${escHtml(settings.appDeepLink)}';
            }
            function openProductInApp(pid) {
              if (hasBridge() && window.GyanviWeb.openProductInApp) window.GyanviWeb.openProductInApp(String(pid));
              else window.location.href = '${escHtml(settings.appDeepLink)}?product=' + pid;
            }
            function openBannerRedirect(rType, rTarget) {
              var rt = (rType || '').toUpperCase();
              var tgt = (rTarget || '').trim();
              if (!tgt) return;
              if (rt === 'URL') { openExternal(tgt); return; }
              if (rt === 'CATEGORY') { filterCat(tgt.toLowerCase(), null); showTab('home'); return; }
              if (rt === 'COLLECTION') { filterCol(tgt.toLowerCase(), null); showTab('home'); return; }
              if (rt === 'PRODUCT') {
                var m = PRODUCTS.find(function(x){ return x.name.toLowerCase().indexOf(tgt.toLowerCase()) !== -1; });
                if (m) openDetail(m.id);
                else { document.getElementById('webSearch').value = tgt; renderProducts(); }
              }
            }
            function promptLocation() {
              var city = prompt('Enter Delivery City:', USER_PREF.city || 'Surat');
              if (!city) return;
              var pin = prompt('Enter 6-digit PIN Code:', USER_PREF.pincode || '395002') || USER_PREF.pincode;
              USER_PREF.city = city.trim();
              USER_PREF.pincode = pin.trim();
              document.getElementById('locLabel').textContent = USER_PREF.city + ' - ' + USER_PREF.pincode;
              if (hasBridge() && window.GyanviWeb.updateLocation) window.GyanviWeb.updateLocation(USER_PREF.city, USER_PREF.pincode);
              showToast('Delivering to ' + USER_PREF.city + ' - ' + USER_PREF.pincode);
            }
            function showTab(name) {
              document.querySelectorAll('.tab-pane').forEach(function(el){ el.classList.remove('active'); });
              document.querySelectorAll('.nav-btn').forEach(function(el){ el.classList.remove('active'); });
              var t = document.getElementById('tab-' + name);
              var n = document.getElementById('nav-' + name);
              if (t) t.classList.add('active');
              if (n) n.classList.add('active');
              if (name === 'orders') renderOrders();
            }
            function renderSubChips() {
              var box = document.getElementById('subChips');
              if (!box) return;
              var subs = SUBCATEGORIES.filter(function(s){
                return activeCat === 'all' || (s.category || '').toLowerCase() === activeCat;
              }).map(function(s){ return s.name; });
              PRODUCTS.forEach(function(p){
                if ((activeCat === 'all' || (p.category || '').toLowerCase() === activeCat) && p.subcategory && subs.indexOf(p.subcategory) === -1) {
                  subs.push(p.subcategory);
                }
              });
              if (!subs.length) { box.style.display = 'none'; box.innerHTML = ''; return; }
              box.style.display = 'flex';
              box.innerHTML = '<button class="chip ' + (activeSub === 'all' ? 'active' : '') + '" onclick="filterSub(\'all\')">All Subcategories</button>' +
                subs.map(function(s){
                  var sl = s.toLowerCase();
                  return '<button class="chip ' + (activeSub === sl ? 'active' : '') + '" onclick="filterSub(\'' + sl.replace(/'/g, "\\'") + '\')">' + s + '</button>';
                }).join('');
            }
            function filterCat(cat, btn) {
              activeCat = (cat || 'all').toLowerCase();
              activeSub = 'all';
              document.querySelectorAll('#catChips .chip').forEach(function(c){
                c.classList.toggle('active', (c.getAttribute('data-cat-chip') || '') === activeCat);
              });
              renderSubChips();
              renderProducts();
            }
            function filterSub(sub) {
              activeSub = (sub || 'all').toLowerCase();
              renderSubChips();
              renderProducts();
            }
            function filterCol(col, btn) {
              activeCol = (col || 'all').toLowerCase();
              document.querySelectorAll('#colChips .chip').forEach(function(c){
                c.classList.toggle('active', (c.getAttribute('data-col-chip') || '') === activeCol);
              });
              renderProducts();
            }
            function toggleWish(pid, ev) {
              if (ev) ev.stopPropagation();
              var p = PRODUCTS.find(function(x){ return x.id === pid; });
              if (!p) return;
              p.wished = !p.wished;
              if (hasBridge() && window.GyanviWeb.toggleWishlist) window.GyanviWeb.toggleWishlist(String(pid));
              renderProducts();
              showToast(p.wished ? 'Saved to Wishlist ♥' : 'Removed from Wishlist');
            }
            function renderProducts() {
              var q = (document.getElementById('webSearch').value || '').trim().toLowerCase();
              var sort = document.getElementById('webSort').value;
              var list = PRODUCTS.filter(function(p) {
                var catOk = activeCat === 'all' || (p.category || '').toLowerCase() === activeCat;
                var subOk = activeSub === 'all' || (p.subcategory || '').toLowerCase() === activeSub;
                var colOk = activeCol === 'all' || (p.collection || '').toLowerCase() === activeCol;
                var hay = (p.name + ' ' + p.category + ' ' + p.subcategory + ' ' + p.collection + ' ' + p.colour + ' ' + p.description).toLowerCase();
                return catOk && subOk && colOk && (!q || hay.indexOf(q) !== -1);
              });
              if (sort === 'LOW') list.sort(function(a,b){ return a.price - b.price; });
              else if (sort === 'HIGH') list.sort(function(a,b){ return b.price - a.price; });
              else if (sort === 'RATE') list.sort(function(a,b){ return b.rating - a.rating; });
              else list.sort(function(a,b){ return b.id - a.id; });

              var grid = document.getElementById('prodGrid');
              if (!list.length) {
                grid.innerHTML = '<div style="grid-column:1/-1;text-align:center;padding:24px;color:#6B565B;">No dresses match your filter.</div>';
                return;
              }
              grid.innerHTML = list.map(function(p) {
                var disc = p.strikePrice > p.price ? Math.round(((p.strikePrice - p.price) / p.strikePrice) * 100) : 0;
                return '<div class="prod-card">' +
                  '<div class="img-box" onclick="openDetail(' + p.id + ')">' +
                    '<img src="' + p.image + '" alt="' + p.name.replace(/"/g, '&quot;') + '"/>' +
                    (disc > 0 ? '<span class="disc-badge">' + disc + '% OFF</span>' : '') +
                    '<button class="wish-fab" onclick="toggleWish(' + p.id + ', event)">' + (p.wished ? '❤️' : '🤍') + '</button>' +
                    '<span class="rate-pill">' + p.rating + ' ★</span>' +
                  '</div>' +
                  '<div class="prod-body">' +
                    '<div class="prod-cat">' + p.category + (p.collection ? ' • ' + p.collection : '') + '</div>' +
                    '<div class="prod-title" onclick="openDetail(' + p.id + ')">' + p.name + '</div>' +
                    '<div class="prod-meta">' + p.colour + ' • ' + p.sizes + '</div>' +
                    '<div class="price-row">' +
                      '<span class="price-now">' + (p.showPrice ? '₹' + p.price : 'Enquire') + '</span>' +
                      (p.showPrice && p.strikePrice > p.price ? '<span class="price-mrp">₹' + p.strikePrice + '</span>' : '') +
                    '</div>' +
                    '<div class="upi-tag">UPI Offer • ' + (WEB_CFG.codAllowed && p.codEligible ? 'COD ₹' + p.codPrice : 'Prepaid Only') + '</div>' +
                    '<div class="card-btns">' +
                      '<button class="btn outline" onclick="quickAddCart(' + p.id + ')">+ Cart</button>' +
                      '<button class="btn" onclick="openDetail(' + p.id + ')">Buy / View</button>' +
                    '</div>' +
                  '</div>' +
                '</div>';
              }).join('');
            }
            function openDetail(pid) {
              var p = PRODUCTS.find(function(x){ return x.id === pid; });
              if (!p) return;
              activeDetail = p;
              var sizes = (p.sizes || 'Free Size').split(',').map(function(s){ return s.trim(); }).filter(Boolean);
              activeSize = sizes[0] || 'Free Size';
              activeColour = (p.colour || 'Classic').split(',')[0].trim();
              renderDetailSheet();
              document.getElementById('detailModal').classList.add('open');
            }
            function effectivePriceFor(p, sz) {
              var key = (sz || '').trim().toUpperCase();
              if (p.sizePrices && p.sizePrices[key]) return p.sizePrices[key];
              return p.price;
            }
            function renderDetailSheet() {
              var p = activeDetail;
              if (!p) return;
              var sizes = (p.sizes || 'Free Size').split(',').map(function(s){ return s.trim(); }).filter(Boolean);
              var curPrice = effectivePriceFor(p, activeSize);
              var mrp = Math.max(p.strikePrice, curPrice);
              var disc = mrp > curPrice ? Math.round(((mrp - curPrice) / mrp) * 100) : 0;
              var similars = p.variantGroupId
                ? PRODUCTS.filter(function(x){ return x.variantGroupId === p.variantGroupId; })
                : PRODUCTS.filter(function(x){ return x.category === p.category; }).slice(0, 6);

              var simHtml = similars.length > 1 ? (
                '<div style="margin-top:10px;"><b style="font-size:12px;">' + similars.length + ' Similar Products</b>' +
                '<div class="thumb-strip">' +
                similars.map(function(v){
                  return '<div class="thumb-item ' + (v.id === p.id ? 'active' : '') + '" onclick="openDetail(' + v.id + ')">' +
                    '<img src="' + v.image + '"/><span>' + v.colour + '</span><span>₹' + v.price + '</span></div>';
                }).join('') +
                '</div></div>'
              ) : '';

              var sizeHtml = sizes.map(function(sz){
                var sp = effectivePriceFor(p, sz);
                return '<button class="size-chip ' + (sz === activeSize ? 'active' : '') + '" onclick="selectDetailSize(\'' + sz.replace(/'/g, "\\'") + '\')">' + sz + (sp !== p.price ? ' • ₹' + sp : '') + '</button>';
              }).join('');

              var prodReviews = REVIEWS.filter(function(r){ return r.productId === p.id; });
              var reviewsHtml = '<div style="margin-top:12px;"><b style="font-size:13px;">Customer Reviews (' + prodReviews.length + ')</b>' +
                (!prodReviews.length
                  ? '<div style="font-size:12px;color:#6B565B;margin-top:4px;">Verified Gyanvi Boutique Rating: ' + p.rating + ' ★</div>'
                  : prodReviews.map(function(r){
                      return '<div class="rev-card">' +
                        (r.image ? '<img src="' + r.image + '" alt="Review photo"/>' : '') +
                        '<div style="flex:1;min-width:0;"><div style="font-size:12px;font-weight:700;color:#7B1E3A;">★ ' + r.rating + ' • ' + r.title + '</div>' +
                        '<div style="font-size:11px;color:#6B565B;">' + r.reviewerName + ' • ' + r.dateText + '</div>' +
                        '<div style="font-size:12px;margin-top:3px;">' + r.message + '</div></div>' +
                      '</div>';
                    }).join('')
                ) + '</div>';

              var enquiryHtml = p.enquiryEnabled ? (
                '<div style="margin-top:12px;border:1px solid #EAE0D8;border-radius:12px;padding:10px;background:#FFFDFB;">' +
                  '<b style="font-size:13px;">Quick Product Enquiry / Bulk Quote</b>' +
                  '<div style="height:6px;"></div>' +
                  '<input class="input-f" id="enqName" placeholder="Your Name" value="' + USER_PREF.name + '"/>' +
                  '<input class="input-f" id="enqPhone" placeholder="Mobile Number" value="' + USER_PREF.phone + '"/>' +
                  '<input class="input-f" id="enqMsg" placeholder="Size / Bulk Quantity Message" value="Interested in ' + p.name.replace(/"/g, '&quot;') + ' (' + activeSize + ')"/>' +
                  '<button class="btn outline" style="width:100%;" onclick="submitProductEnquiry(' + p.id + ')">Send Enquiry to Boutique</button>' +
                '</div>'
              ) : '';

              var fullWaCaption = 'Hi ${escHtml(settings.storeName)}, I want to order/share:\\n*' + p.name + '*\\nPrice: ₹' + curPrice + ' | Size: ' + activeSize + ' | Color: ' + activeColour + '\\nDescription: ' + (p.description || '');
              var waMsg = encodeURIComponent(fullWaCaption);
              document.getElementById('detailSheetContent').innerHTML =
                '<div class="sheet-head"><b style="font-size:14px;">Product Details</b><button class="close-x" onclick="closeModal(\'detailModal\')">✕</button></div>' +
                '<img class="gallery-main" id="detailHeroImg" src="' + p.image + '"/>' +
                (p.gallery && p.gallery.length > 1 ? '<div class="thumb-strip">' + p.gallery.map(function(g){ return '<div class="thumb-item" onclick="document.getElementById(\'detailHeroImg\').src=\'' + g + '\'"><img src="' + g + '"/></div>'; }).join('') + '</div>' : '') +
                simHtml +
                '<div style="margin-top:8px;font-size:11px;color:#7B1E3A;font-weight:700;">SKU: ' + p.sku + ' • ' + p.category + (p.collection ? ' • ' + p.collection : '') + '</div>' +
                '<h3 style="margin:4px 0 6px;font-size:16px;">' + p.name + '</h3>' +
                '<div class="price-row"><span class="price-now" style="font-size:22px;">' + (p.showPrice ? '₹' + curPrice : 'Enquire for Price') + '</span>' +
                (p.showPrice && mrp > curPrice ? '<span class="price-mrp" style="font-size:14px;">₹' + mrp + '</span><span style="color:#1B7A43;font-weight:700;font-size:13px;">' + disc + '% off</span>' : '') +
                '</div>' +
                '<div class="offer-box">✔ UPI Offer applied for you!!</div>' +
                '<div style="font-size:12px;color:#5B474C;margin-bottom:8px;">' + (WEB_CFG.codAllowed && p.codEligible ? '₹' + Math.max(curPrice, p.codPrice) + ' with COD' : 'Prepaid / UPI Checkout') + ' • <span style="background:#1B7A43;color:#fff;padding:1px 6px;border-radius:6px;font-weight:700;">' + p.rating + ' ★</span> (' + p.reviewsCount + ')</div>' +
                '<div style="margin:8px 0;"><b style="font-size:13px;">Select Size</b><div>' + sizeHtml + '</div></div>' +
                '<div class="seller-box"><div><small style="color:#6B565B;">Sold by</small><br/><b>' + p.sellerName + '</b></div><span style="border:1px solid #1B7A43;color:#1B7A43;padding:2px 8px;border-radius:10px;font-size:11px;font-weight:700;">' + p.rating + ' ★</span></div>' +
                '<div class="hl-box"><div style="display:flex;justify-content:space-between;"><b>Product Highlights & Description</b><button style="border:none;background:none;color:#7B1E3A;font-weight:700;cursor:pointer;" onclick="copyHighlights()">COPY DESC</button></div>' +
                '<div style="display:flex;gap:16px;margin-top:6px;"><div><small style="color:#6B565B;">Color</small><br/><b>' + activeColour + '</b></div><div><small style="color:#6B565B;">Fabric</small><br/><b>' + p.fabric + '</b></div><div><small style="color:#6B565B;">Return</small><br/><b>' + (p.returnDays > 0 ? p.returnDays + 'D Easy' : 'No Return') + '</b></div></div>' +
                '<p style="margin:8px 0 0;color:#5B474C;">' + p.description + '</p></div>' +
                (p.videoLink ? '<button class="btn outline" style="width:100%;margin-bottom:8px;" onclick="openExternal(\'' + p.videoLink.replace(/'/g, "\\'") + '\')">▶ Watch Product Video</button>' : '') +
                '<div style="display:flex;gap:8px;margin-top:8px;">' +
                  '<button class="btn outline" onclick="addDetailToCart(false)">Add to Cart</button>' +
                  '<button class="btn" onclick="addDetailToCart(true)">Buy Now • ₹' + curPrice + '</button>' +
                '</div>' +
                '<div style="display:flex;gap:8px;margin-top:8px;">' +
                  '<button class="btn green" onclick="openExternal(\'https://wa.me/' + WA_NUM + '?text=' + waMsg + '\')">Share WhatsApp (w/ Desc)</button>' +
                  '<button class="btn outline" onclick="openProductInApp(' + p.id + ')">Open in App</button>' +
                '</div>' +
                enquiryHtml +
                reviewsHtml;
            }
            function selectDetailSize(sz) { activeSize = sz; renderDetailSheet(); }
            function copyHighlights() {
              if (!activeDetail) return;
              var txt = activeDetail.name + ' | Color: ' + activeColour + ' | Fabric: ' + activeDetail.fabric + ' | Price: ₹' + effectivePriceFor(activeDetail, activeSize) + '\n' + (activeDetail.description || '');
              if (hasBridge() && window.GyanviWeb.copyText) window.GyanviWeb.copyText('Product Description', txt);
              else if (navigator.clipboard) navigator.clipboard.writeText(txt);
              showToast('Product & description copied!');
            }
            function submitProductEnquiry(pid) {
              var n = (document.getElementById('enqName').value || '').trim();
              var ph = (document.getElementById('enqPhone').value || '').trim();
              var msg = (document.getElementById('enqMsg').value || '').trim();
              if (!n || !ph) { showToast('Enter Name & Mobile for enquiry'); return; }
              if (hasBridge() && window.GyanviWeb.submitLeadJson) {
                window.GyanviWeb.submitLeadJson(JSON.stringify({ productId: pid, name: n, phone: ph, message: msg }));
              }
              showToast('Enquiry submitted to Gyanvi Boutique!');
            }
            function quickAddCart(pid) {
              var p = PRODUCTS.find(function(x){ return x.id === pid; });
              if (!p) return;
              var sz = (p.sizes || 'Free Size').split(',')[0].trim();
              var col = (p.colour || 'Classic').split(',')[0].trim();
              pushCartItem(p, sz, col, false);
            }
            function addDetailToCart(openCheckout) {
              if (!activeDetail) return;
              pushCartItem(activeDetail, activeSize, activeColour, openCheckout);
            }
            function pushCartItem(p, sz, col, openCheckout) {
              var priceNow = effectivePriceFor(p, sz);
              var existing = CART.find(function(c){ return c.productId === p.id && c.size === sz && c.colour === col; });
              if (existing) existing.qty += 1;
              else CART.push({ productId: p.id, name: p.name, category: p.category, collection: p.collection, size: sz, sizeNumber: '38', colour: col, qty: 1, price: priceNow, image: p.image });
              updateCartBadge();
              if (hasBridge() && window.GyanviWeb.addToCart) {
                window.GyanviWeb.addToCart(String(p.id), sz, '38', col, 1);
              }
              if (openCheckout) {
                closeModal('detailModal');
                openCartDrawer();
              } else {
                showToast('Added to Cart (' + sz + ')');
              }
            }
            function updateCartBadge() {
              var total = CART.reduce(function(acc, it){ return acc + it.qty; }, 0);
              document.getElementById('cartCountBadge').textContent = total;
            }
            function changeCartQty(idx, delta) {
              if (!CART[idx]) return;
              CART[idx].qty += delta;
              if (CART[idx].qty <= 0) CART.splice(idx, 1);
              updateCartBadge();
              renderCartDrawer();
            }
            function openCartDrawer() {
              renderCartDrawer();
              document.getElementById('cartModal').classList.add('open');
            }
            function computeWebCouponDiscount(c, cart, subtotal) {
              if (!c || subtotal <= 0) return 0;
              var today = new Date().toISOString().slice(0, 10);
              if (c.startDate && c.startDate.length === 10 && today < c.startDate) return 0;
              if (c.validTo && c.validTo.length === 10 && today > c.validTo) return 0;
              var scope = (c.collection || 'ALL').trim().toLowerCase();
              var eligible = (scope === '' || scope === 'all') ? subtotal : cart.reduce(function(acc, it){
                var colMatch = (it.collection || '').toLowerCase() === scope || (it.category || '').toLowerCase() === scope;
                return acc + (colMatch ? it.price * it.qty : 0);
              }, 0);
              if (eligible <= 0) return 0;
              return c.type === 'PERCENT' ? Math.round(eligible * (c.value / 100)) : Math.min(Math.round(c.value), eligible);
            }
            function calcWebCartTotals() {
              var subtotal = CART.reduce(function(acc, it){ return acc + it.price * it.qty; }, 0);
              var disc = computeWebCouponDiscount(appliedCoupon, CART, subtotal);
              var afterCoupon = Math.max(0, subtotal - disc);
              var payEl = document.getElementById('wPay');
              var pm = payEl ? payEl.value : 'PREPAID';
              var prepaidDisc = 0;
              if (pm === 'PREPAID' && WEB_CFG.prepaidDiscVal > 0) {
                prepaidDisc = WEB_CFG.prepaidDiscType === 'PERCENT' ? Math.round(afterCoupon * (WEB_CFG.prepaidDiscVal / 100)) : Math.round(WEB_CFG.prepaidDiscVal);
              }
              var total = Math.max(0, afterCoupon - prepaidDisc);
              var codAdv = 0;
              if (pm === 'COD' && WEB_CFG.codAdvVal > 0) {
                codAdv = WEB_CFG.codAdvType === 'PERCENT' ? Math.round(total * (WEB_CFG.codAdvVal / 100)) : Math.min(Math.round(WEB_CFG.codAdvVal), total);
              }
              return { subtotal: subtotal, disc: disc, prepaidDisc: prepaidDisc, total: total, codAdv: codAdv, pm: pm };
            }
            function refreshWebPricingSummary() {
              var box = document.getElementById('cartPriceSummary');
              var btn = document.getElementById('wSubmitBtn');
              if (!box) return;
              var t = calcWebCartTotals();
              box.innerHTML =
                '<div style="display:flex;justify-content:space-between;"><span>Subtotal</span><b>₹' + t.subtotal + '</b></div>' +
                (t.disc > 0 ? '<div style="display:flex;justify-content:space-between;color:#1B7A43;"><span>Coupon (' + appliedCoupon.code + ')</span><b>-₹' + t.disc + '</b></div>' : '') +
                (t.prepaidDisc > 0 ? '<div style="display:flex;justify-content:space-between;color:#1B7A43;"><span>Prepaid Discount</span><b>-₹' + t.prepaidDisc + '</b></div>' : '') +
                '<div style="display:flex;justify-content:space-between;font-size:15px;margin-top:4px;border-top:1px solid #E5D7CD;padding-top:4px;"><b>Total Payable</b><b style="color:#7B1E3A;">₹' + t.total + '</b></div>' +
                (t.pm === 'COD' && t.codAdv > 0 ? '<div style="display:flex;justify-content:space-between;color:#7B1E3A;margin-top:3px;"><span>COD Advance Now</span><b>₹' + t.codAdv + '</b></div>' : '');
              if (btn) btn.textContent = 'Confirm & Place Order • ₹' + t.total;
            }
            function renderCartDrawer() {
              var itemsHtml = !CART.length
                ? '<div style="text-align:center;padding:24px;color:#6B565B;">Your Website Cart is empty. Add dresses to checkout!</div>'
                : CART.map(function(it, i){
                    return '<div class="cart-row">' +
                      '<img src="' + it.image + '"/>' +
                      '<div style="flex:1;min-width:0;"><b style="font-size:13px;">' + it.name + '</b><br/><small style="color:#6B565B;">Size: ' + it.size + ' • ' + it.colour + '</small><br/><b style="color:#7B1E3A;">₹' + (it.price * it.qty) + '</b></div>' +
                      '<div style="display:flex;align-items:center;gap:6px;"><button class="qty-btn" onclick="changeCartQty(' + i + ',-1)">-</button><b>' + it.qty + '</b><button class="qty-btn" onclick="changeCartQty(' + i + ',1)">+</button></div>' +
                    '</div>';
                  }).join('');

              var codOpt = WEB_CFG.codAllowed ? '<option value="COD">Cash on Delivery (COD)</option>' : '';
              var checkoutHtml = !CART.length ? '' :
                '<div style="margin-top:12px;">' +
                  '<div style="display:flex;gap:6px;margin-bottom:8px;"><input class="input-f" id="wCoupon" style="margin:0;flex:1;" placeholder="Coupon (e.g. GYANVI20)" value="' + (appliedCoupon ? appliedCoupon.code : '') + '"/><button class="btn outline" style="flex:0 0 80px;" onclick="applyWebCoupon()">Apply</button></div>' +
                  '<div id="cartPriceSummary" style="background:#FAF6F3;padding:10px;border-radius:10px;margin-bottom:10px;font-size:12px;"></div>' +
                  '<input class="input-f" id="wName" placeholder="Full Name *" value="' + USER_PREF.name + '"/>' +
                  '<input class="input-f" id="wPhone" placeholder="10-digit Mobile *" value="' + USER_PREF.phone + '"/>' +
                  '<input class="input-f" id="wAddr" placeholder="Delivery Address *" value="' + USER_PREF.address + '"/>' +
                  '<div style="display:flex;gap:6px;"><input class="input-f" id="wCity" placeholder="City" value="' + USER_PREF.city + '"/><input class="input-f" id="wPin" placeholder="Pincode" value="' + USER_PREF.pincode + '"/></div>' +
                  '<select class="input-f" id="wPay" onchange="refreshWebPricingSummary()"><option value="PREPAID">UPI / Prepaid (Instant Offer)</option>' + codOpt + '<option value="WALLET">Gyanvi Wallet</option></select>' +
                  '<button id="wSubmitBtn" class="btn" style="width:100%;padding:12px;font-size:14px;" onclick="submitWebOrder()">Confirm & Place Order</button>' +
                '</div>';

              document.getElementById('cartSheetContent').innerHTML =
                '<div class="sheet-head"><b style="font-size:15px;">Website Cart (' + CART.reduce(function(a,b){return a+b.qty;},0) + ')</b><button class="close-x" onclick="closeModal(\'cartModal\')">✕</button></div>' +
                itemsHtml + checkoutHtml;
              if (CART.length) refreshWebPricingSummary();
            }
            function applyWebCoupon() {
              var code = (document.getElementById('wCoupon').value || '').trim().toUpperCase();
              var m = COUPONS.find(function(c){ return c.code.toUpperCase() === code; });
              if (!m) { showToast('Invalid coupon code'); return; }
              var sub = CART.reduce(function(acc, it){ return acc + it.price * it.qty; }, 0);
              var d = computeWebCouponDiscount(m, CART, sub);
              if (d > 0) {
                appliedCoupon = m;
                showToast('Coupon ' + m.code + ' applied (-₹' + d + ')!');
                refreshWebPricingSummary();
              } else {
                showToast('Coupon ' + m.code + ' applies only to ' + (m.collection || 'ALL') + ' (' + (m.startDate || '') + '..' + (m.validTo || '') + ')');
              }
            }
            function submitWebOrder() {
              var t = calcWebCartTotals();
              var n = (document.getElementById('wName').value || '').trim();
              var ph = (document.getElementById('wPhone').value || '').trim();
              var ad = (document.getElementById('wAddr').value || '').trim();
              var ct = (document.getElementById('wCity').value || 'Surat').trim();
              var pn = (document.getElementById('wPin').value || '395002').trim();
              var pm = (document.getElementById('wPay').value || 'PREPAID');
              if (!n || !ph || !ad) { showToast('Please fill Name, Mobile and Address'); return; }
              var summary = CART.map(function(i){ return i.name + ' (' + i.size + ', ' + i.colour + ') x' + i.qty; }).join(', ');
              var first = CART[0];
              if (hasBridge() && window.GyanviWeb.placeOrderJson) {
                window.GyanviWeb.placeOrderJson(JSON.stringify({
                  productId: first.productId,
                  sizeName: first.size,
                  colour: first.colour,
                  qty: first.qty,
                  items: CART.map(function(it){
                    return { productId: it.productId, sizeName: it.size, sizeNumber: it.sizeNumber || '38', colour: it.colour, qty: it.qty };
                  }),
                  name: n, phone: ph, address: ad, city: ct, pincode: pn,
                  paymentMode: pm,
                  couponCode: appliedCoupon ? appliedCoupon.code : ''
                }));
              }
              ORDERS.unshift({ orderCode: 'WEB-' + Math.floor(100000 + Math.random() * 899999), status: 'PENDING', itemsSummary: summary, total: t.total, paymentMode: pm, courier: 'Shiprocket Express', awb: 'Assigning...' });
              document.getElementById('ordersCountBadge').textContent = ORDERS.length;
              CART = [];
              appliedCoupon = null;
              updateCartBadge();
              closeModal('cartModal');
              showTab('orders');
              showToast('Order placed & synced with App!');
            }
            function renderOrders() {
              var box = document.getElementById('ordersListContainer');
              if (!ORDERS.length) { box.innerHTML = '<p style="font-size:13px;color:#6B565B;">No orders placed yet.</p>'; return; }
              box.innerHTML = ORDERS.map(function(o){
                return '<div style="border:1px solid #EAE0D8;border-radius:10px;padding:10px;margin-bottom:8px;">' +
                  '<div style="display:flex;justify-content:space-between;"><b>' + o.orderCode + '</b><span style="color:#1B7A43;font-weight:700;font-size:12px;">' + o.status + '</span></div>' +
                  '<div style="font-size:12px;color:#5B474C;margin:4px 0;">' + o.itemsSummary + '</div>' +
                  '<div style="font-size:11px;color:#6B565B;">₹' + o.total + ' • ' + o.paymentMode + ' • ' + o.courier + '</div>' +
                '</div>';
              }).join('');
            }
            function closeModal(id) { document.getElementById(id).classList.remove('open'); }
            updateCartBadge();
            renderSubChips();
            renderProducts();
          </script>
        </body>
        </html>
        """.trimIndent()
    }
}
