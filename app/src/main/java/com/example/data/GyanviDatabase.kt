package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Database(
    entities = [
        UserEntity::class,
        CategoryEntity::class,
        SubcategoryEntity::class,
        CollectionEntity::class,
        ProductEntity::class,
        BannerEntity::class,
        CouponEntity::class,
        CartItemEntity::class,
        OrderEntity::class,
        ReviewEntity::class,
        LeadEntity::class,
        CourierEntity::class,
        SupplierEntity::class,
        WalletTransactionEntity::class,
        CampaignNotificationEntity::class,
        ActivityLogEntity::class,
        StoreSettingsEntity::class,
        WishlistEntity::class,
        SharedProductEntity::class,
        FollowedShopEntity::class,
        RefundRequestEntity::class,
        ViewedProductEntity::class,
        InviteContactEntity::class,
        PriceHistoryEntity::class,
        DeliveryAddressEntity::class,
        SavedPaymentMethodEntity::class,
        SellerProfileEntity::class,
        ExpenseEntryEntity::class,
        ChatMessageEntity::class,
        OrderTrackingEventEntity::class,
        ProductReturnTicketEntity::class,
        SellerReturnClaimEntity::class,
        CampaignGroupEntity::class
    ],
    version = 11,
    exportSchema = false
)
abstract class GyanviDatabase : RoomDatabase() {
    abstract fun gyanviDao(): GyanviDao

    companion object {
        @Volatile
        private var INSTANCE: GyanviDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE users ADD COLUMN avatarUri TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE users ADD COLUMN preferredLanguage TEXT NOT NULL DEFAULT 'English'")
                db.execSQL("ALTER TABLE users ADD COLUMN referredByCode TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE users ADD COLUMN notificationsEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE users ADD COLUMN appRating INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE users ADD COLUMN appReviewText TEXT NOT NULL DEFAULT ''")
                db.execSQL("CREATE TABLE IF NOT EXISTS `wishlists` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `userId` INTEGER NOT NULL, `productId` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `shared_products` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `userId` INTEGER NOT NULL, `productId` INTEGER NOT NULL, `productName` TEXT NOT NULL, `productImageUri` TEXT NOT NULL, `productPrice` REAL NOT NULL, `channel` TEXT NOT NULL, `sharedAt` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `followed_shops` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `userId` INTEGER NOT NULL, `shopName` TEXT NOT NULL, `city` TEXT NOT NULL, `specialty` TEXT NOT NULL, `rating` REAL NOT NULL, `followersCount` INTEGER NOT NULL, `isFollowing` INTEGER NOT NULL, `followedAt` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `refund_requests` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `userId` INTEGER NOT NULL, `orderId` INTEGER NOT NULL, `orderCode` TEXT NOT NULL, `amount` REAL NOT NULL, `reason` TEXT NOT NULL, `status` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE users ADD COLUMN gender TEXT NOT NULL DEFAULT 'Female'")
                db.execSQL("ALTER TABLE users ADD COLUMN languagesSpoken TEXT NOT NULL DEFAULT 'English, Hindi'")
                db.execSQL("ALTER TABLE users ADD COLUMN businessName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE users ADD COLUMN bio TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE users ADD COLUMN includeTextAsImage INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE users ADD COLUMN referralInvitesSent INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE followed_shops ADD COLUMN entryType TEXT NOT NULL DEFAULT 'SHOP'")
                db.execSQL("CREATE TABLE IF NOT EXISTS `viewed_products` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `userId` INTEGER NOT NULL, `productId` INTEGER NOT NULL, `productName` TEXT NOT NULL, `productImageUri` TEXT NOT NULL, `productPrice` REAL NOT NULL, `viewedAt` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `invite_contacts` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `userId` INTEGER NOT NULL, `contactName` TEXT NOT NULL, `phoneNumber` TEXT NOT NULL, `invited` INTEGER NOT NULL, `invitedAt` INTEGER NOT NULL)")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE users ADD COLUMN dob TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE users ADD COLUMN staffRole TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE users ADD COLUMN isBlocked INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE users ADD COLUMN firebaseUid TEXT NOT NULL DEFAULT ''")

                db.execSQL("ALTER TABLE products ADD COLUMN sellerId INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE products ADD COLUMN sellerName TEXT NOT NULL DEFAULT 'GYANVI DRESSES'")
                db.execSQL("ALTER TABLE products ADD COLUMN costPrice REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE products ADD COLUMN gstPercent REAL NOT NULL DEFAULT 5.0")
                db.execSQL("ALTER TABLE products ADD COLUMN approvalStatus TEXT NOT NULL DEFAULT 'APPROVED'")
                db.execSQL("ALTER TABLE products ADD COLUMN hsnCode TEXT NOT NULL DEFAULT '6204'")
                db.execSQL("ALTER TABLE products ADD COLUMN sku TEXT NOT NULL DEFAULT ''")

                db.execSQL("ALTER TABLE orders ADD COLUMN trackingStage12 INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE orders ADD COLUMN gstAmount REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE orders ADD COLUMN sellerId INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE orders ADD COLUMN deliveryPartnerName TEXT NOT NULL DEFAULT 'Rohan Express Rider'")
                db.execSQL("ALTER TABLE orders ADD COLUMN deliveryPartnerPhone TEXT NOT NULL DEFAULT '9825099887'")
                db.execSQL("ALTER TABLE orders ADD COLUMN deliveryOtp TEXT NOT NULL DEFAULT '4821'")
                db.execSQL("ALTER TABLE orders ADD COLUMN liveLat REAL NOT NULL DEFAULT 21.1702")
                db.execSQL("ALTER TABLE orders ADD COLUMN liveLng REAL NOT NULL DEFAULT 72.8311")

                db.execSQL("ALTER TABLE store_settings ADD COLUMN ownerName TEXT NOT NULL DEFAULT 'Amit Kumar Patwa'")
                db.execSQL("ALTER TABLE store_settings ADD COLUMN gstNumber TEXT NOT NULL DEFAULT '24AABCG1234F1Z5'")
                db.execSQL("ALTER TABLE store_settings ADD COLUMN panNumber TEXT NOT NULL DEFAULT 'AABCG1234F'")
                db.execSQL("ALTER TABLE store_settings ADD COLUMN regNumber TEXT NOT NULL DEFAULT 'UDYAM-GJ-22-0048192'")
                db.execSQL("ALTER TABLE store_settings ADD COLUMN workingHours TEXT NOT NULL DEFAULT 'Mon-Sat 9:30 AM - 8:30 PM IST'")
                db.execSQL("ALTER TABLE store_settings ADD COLUMN returnAddress TEXT NOT NULL DEFAULT 'Return Desk, 42 Textile Arcade, Ring Road, Surat 395002'")
                db.execSQL("ALTER TABLE store_settings ADD COLUMN socialLinks TEXT NOT NULL DEFAULT 'Instagram: @gyanvidresses | Facebook: /gyanvidresses | YouTube: @gyanvidresses'")
                db.execSQL("ALTER TABLE store_settings ADD COLUMN termsPolicy TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE store_settings ADD COLUMN privacyPolicy TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE store_settings ADD COLUMN refundPolicy TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE store_settings ADD COLUMN shippingPolicy TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE store_settings ADD COLUMN logoUri TEXT NOT NULL DEFAULT 'drawable:img_gyanvi_logo'")
                db.execSQL("ALTER TABLE store_settings ADD COLUMN maintenanceMode INTEGER NOT NULL DEFAULT 0")

                db.execSQL("CREATE TABLE IF NOT EXISTS `price_history` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `productId` INTEGER NOT NULL, `productName` TEXT NOT NULL, `oldPrice` REAL NOT NULL, `newPrice` REAL NOT NULL, `oldStrikePrice` REAL NOT NULL, `newStrikePrice` REAL NOT NULL, `reason` TEXT NOT NULL, `changedBy` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `delivery_addresses` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `userId` INTEGER NOT NULL, `label` TEXT NOT NULL, `recipientName` TEXT NOT NULL, `phone` TEXT NOT NULL, `street` TEXT NOT NULL, `city` TEXT NOT NULL, `state` TEXT NOT NULL, `pincode` TEXT NOT NULL, `isDefault` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `saved_payment_methods` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `userId` INTEGER NOT NULL, `methodType` TEXT NOT NULL, `label` TEXT NOT NULL, `maskedHandle` TEXT NOT NULL, `brand` TEXT NOT NULL, `isDefault` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `seller_profiles` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `userId` INTEGER NOT NULL, `sellerName` TEXT NOT NULL, `storeName` TEXT NOT NULL, `phone` TEXT NOT NULL, `email` TEXT NOT NULL, `gstNumber` TEXT NOT NULL, `panNumber` TEXT NOT NULL, `address` TEXT NOT NULL, `city` TEXT NOT NULL, `bankAccountNo` TEXT NOT NULL, `bankIfsc` TEXT NOT NULL, `upiId` TEXT NOT NULL, `commissionPercent` REAL NOT NULL, `kycStatus` TEXT NOT NULL, `availableBalance` REAL NOT NULL, `pendingPayout` REAL NOT NULL, `createdAt` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `expense_entries` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `category` TEXT NOT NULL, `amount` REAL NOT NULL, `gstInputCredit` REAL NOT NULL, `note` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `support_messages` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `userId` INTEGER NOT NULL, `senderName` TEXT NOT NULL, `senderRole` TEXT NOT NULL, `subject` TEXT NOT NULL, `message` TEXT NOT NULL, `ticketStatus` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `order_tracking_events` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `orderId` INTEGER NOT NULL, `stageNumber` INTEGER NOT NULL, `stageTitle` TEXT NOT NULL, `locationText` TEXT NOT NULL, `lat` REAL NOT NULL, `lng` REAL NOT NULL, `createdAt` INTEGER NOT NULL)")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE products ADD COLUMN brandName TEXT NOT NULL DEFAULT 'GYANVI DRESSES'")
                db.execSQL("ALTER TABLE products ADD COLUMN fabricMaterial TEXT NOT NULL DEFAULT 'Pure Silk & Cotton Blend'")
                db.execSQL("ALTER TABLE products ADD COLUMN weightGrams INTEGER NOT NULL DEFAULT 450")
                db.execSQL("ALTER TABLE products ADD COLUMN dimensionsText TEXT NOT NULL DEFAULT '34 x 26 x 5 cm'")
                db.execSQL("ALTER TABLE products ADD COLUMN barcode TEXT NOT NULL DEFAULT ''")

                db.execSQL("ALTER TABLE orders ADD COLUMN returnReason TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE orders ADD COLUMN exchangeSize TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE orders ADD COLUMN estimatedDeliveryDays INTEGER NOT NULL DEFAULT 4")

                db.execSQL("ALTER TABLE store_settings ADD COLUMN district TEXT NOT NULL DEFAULT 'Surat'")
                db.execSQL("ALTER TABLE store_settings ADD COLUMN businessCategory TEXT NOT NULL DEFAULT 'Multi-Vendor Fashion & Ethnic Wear Marketplace'")
                db.execSQL("ALTER TABLE store_settings ADD COLUMN websiteTitle TEXT NOT NULL DEFAULT 'GYANVI DRESSES — India''s Multi-Vendor Fashion Store'")
                db.execSQL("ALTER TABLE store_settings ADD COLUMN aboutUsText TEXT NOT NULL DEFAULT 'GYANVI DRESSES connects boutique artisans and sellers across India with verified quality, GST invoicing, and pan-India courier tracking.'")
                db.execSQL("ALTER TABLE store_settings ADD COLUMN seoDescription TEXT NOT NULL DEFAULT 'Shop Women, Men, Girls, Boys, Kids Couture, Footwear & Accessories at GYANVI DRESSES.'")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `product_return_tickets` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`ticketNumber` TEXT NOT NULL, " +
                        "`userId` INTEGER NOT NULL, " +
                        "`customerName` TEXT NOT NULL, " +
                        "`customerPhone` TEXT NOT NULL, " +
                        "`orderId` INTEGER NOT NULL, " +
                        "`orderCode` TEXT NOT NULL, " +
                        "`productSummary` TEXT NOT NULL, " +
                        "`serviceType` TEXT NOT NULL, " +
                        "`returnReason` TEXT NOT NULL, " +
                        "`otherOptionDetails` TEXT NOT NULL, " +
                        "`trackingNumber` TEXT NOT NULL, " +
                        "`awbNumber` TEXT NOT NULL, " +
                        "`courierName` TEXT NOT NULL, " +
                        "`pickupAddress` TEXT NOT NULL, " +
                        "`imageUris` TEXT NOT NULL, " +
                        "`videoUris` TEXT NOT NULL, " +
                        "`ticketStatus` TEXT NOT NULL, " +
                        "`supportReply` TEXT NOT NULL, " +
                        "`refundAmount` REAL NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL)"
                )
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `seller_return_claims` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`claimNumber` TEXT NOT NULL, " +
                        "`sellerId` INTEGER NOT NULL, " +
                        "`userId` INTEGER NOT NULL, " +
                        "`issueCategory` TEXT NOT NULL, " +
                        "`issueTitle` TEXT NOT NULL, " +
                        "`description` TEXT NOT NULL, " +
                        "`callbackPhone` TEXT NOT NULL, " +
                        "`orderId` INTEGER NOT NULL, " +
                        "`orderCode` TEXT NOT NULL, " +
                        "`productName` TEXT NOT NULL, " +
                        "`categoryName` TEXT NOT NULL, " +
                        "`trackingNumber` TEXT NOT NULL, " +
                        "`awbNumber` TEXT NOT NULL, " +
                        "`courierName` TEXT NOT NULL, " +
                        "`returnType` TEXT NOT NULL, " +
                        "`rtoStatus` TEXT NOT NULL, " +
                        "`weightGrams` INTEGER NOT NULL, " +
                        "`reverseShippingCharge` REAL NOT NULL, " +
                        "`otherDetails` TEXT NOT NULL, " +
                        "`imageUris` TEXT NOT NULL, " +
                        "`videoUris` TEXT NOT NULL, " +
                        "`claimStatus` TEXT NOT NULL, " +
                        "`compensationAmount` REAL NOT NULL, " +
                        "`adminReply` TEXT NOT NULL, " +
                        "`helpfulVote` TEXT NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL)"
                )
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE products ADD COLUMN variantGroupId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE products ADD COLUMN sizePriceOverrides TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE products ADD COLUMN upiOfferPrice REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE products ADD COLUMN codPrice REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE products ADD COLUMN isPromotedAd INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE cart_items ADD COLUMN unitPrice REAL NOT NULL DEFAULT 0.0")
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE banners ADD COLUMN mobileImageUri TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE campaign_notifications ADD COLUMN discountOffer TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `campaign_groups` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`urlLink` TEXT NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL)"
                )
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE store_settings ADD COLUMN appUrlLink TEXT NOT NULL DEFAULT '$DEFAULT_SHARED_APP_URL'")
            }
        }

        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("UPDATE store_settings SET appUrlLink = '$DEFAULT_SHARED_APP_URL' WHERE appUrlLink LIKE '%.run.app%' OR appUrlLink = ''")
            }
        }

        fun getInstance(context: Context): GyanviDatabase {
            return INSTANCE ?: synchronized(this) {
                val db = Room.databaseBuilder(
                    context.applicationContext,
                    GyanviDatabase::class.java,
                    "gyanvi_dresses_db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .addCallback(object : Callback() {
                        override fun onCreate(dbSql: SupportSQLiteDatabase) {
                            super.onCreate(dbSql)
                            CoroutineScope(Dispatchers.IO).launch {
                                runCatching {
                                    INSTANCE?.takeIf { it.isOpen }?.let { SeedData.populate(it) }
                                }
                            }
                        }
                    })
                    .build()
                INSTANCE = db
                db
            }
        }

        @androidx.annotation.VisibleForTesting
        internal fun resetForTesting(context: Context? = null) {
            synchronized(this) {
                runCatching { INSTANCE?.close() }
                INSTANCE = null
                if (context != null) {
                    runCatching { context.deleteDatabase("gyanvi_dresses_db") }
                }
            }
        }
    }
}

object SeedData {
    private val seedMutex = Mutex()

    suspend fun populate(db: GyanviDatabase) = seedMutex.withLock {
        val dao = db.gyanviDao()
        if (dao.getUserCount() == 0) {
            db.withTransaction {
                populateInternal(dao)
            }
        } else {
            db.withTransaction {
                ensureMarketplaceUpgradeSeeded(dao)
            }
        }
    }

    suspend fun populate(dao: GyanviDao) = seedMutex.withLock {
        if (dao.getUserCount() == 0) {
            populateInternal(dao)
        } else {
            ensureMarketplaceUpgradeSeeded(dao)
        }
    }

    private suspend fun ensureMarketplaceUpgradeSeeded(dao: GyanviDao) {
        if (dao.getStoreSettings() == null) {
            dao.saveStoreSettings(StoreSettingsEntity())
        }
        val existingCats = dao.observeCategories().first()
        val catIdByUpper = existingCats.associate { it.name.uppercase() to it.id }.toMutableMap()
        val requiredCategories = listOf(
            "WOMEN" to "drawable:img_hero_festive",
            "MEN" to "drawable:img_cat_ethnic",
            "GIRLS" to "drawable:img_cat_kids",
            "BOYS" to "drawable:img_cat_kids",
            "KIDS" to "drawable:img_cat_kids",
            "FOOTWEAR" to "drawable:img_hero_kurti",
            "ACCESSORIES" to "drawable:img_hero_festive",
            "OTHER CATEGORIES" to "drawable:img_hero_kurti"
        )
        requiredCategories.forEachIndexed { idx, (catName, img) ->
            if (catName !in catIdByUpper) {
                val newId = dao.insertCategory(
                    CategoryEntity(
                        name = catName,
                        imageUri = img,
                        collectionTag = "Marketplace",
                        sortOrder = 5 + idx
                    )
                )
                catIdByUpper[catName] = newId
            }
        }
        val existingSubNames = dao.observeSubcategories().first().map { "${it.categoryName.uppercase()}::${it.name.uppercase()}" }.toSet()
        val requiredSubs = listOf(
            Triple("WOMEN", "Sarees & Lehengas", "drawable:img_hero_festive"),
            Triple("WOMEN", "Kurtis, Suits & Tops", "drawable:img_hero_kurti"),
            Triple("MEN", "Shirts, T-Shirts & Jeans", "drawable:img_cat_ethnic"),
            Triple("MEN", "Kurta Pajama & Blazers", "drawable:img_cat_ethnic"),
            Triple("GIRLS", "Frocks, Dresses & Lehengas", "drawable:img_cat_kids"),
            Triple("BOYS", "Shirts, T-Shirts & Kurta Sets", "drawable:img_cat_kids"),
            Triple("KIDS", "Baby Clothing & School Wear", "drawable:img_cat_kids"),
            Triple("FOOTWEAR", "Men, Women & Kids Footwear", "drawable:img_hero_kurti"),
            Triple("ACCESSORIES", "Bags, Watches & Jewellery", "drawable:img_hero_festive"),
            Triple("OTHER CATEGORIES", "Home, Kitchen & Beauty", "drawable:img_hero_kurti")
        )
        requiredSubs.forEach { (cat, sub, img) ->
            val key = "${cat.uppercase()}::${sub.uppercase()}"
            if (key !in existingSubNames) {
                val cid = catIdByUpper[cat.uppercase()] ?: 1L
                dao.insertSubcategory(
                    SubcategoryEntity(
                        categoryId = cid,
                        categoryName = cat,
                        name = sub,
                        imageUri = img
                    )
                )
            }
        }
        // Ensure sample order tracking stages stay aligned with their orderStatus
        val existingOrders = dao.observeAllOrders().first()
        existingOrders.forEach { ord ->
            if (ord.orderCode == "GYN-1042" && ord.orderStatus == "TRANSIT" && ord.trackingStage12 == 1) {
                dao.updateOrder(ord.copy(trackingStage12 = 8, liveLat = 21.7051, liveLng = 72.9959))
            } else if (ord.orderCode == "GYN-1039" && ord.orderStatus == "DELIVERED" && ord.trackingStage12 == 1) {
                dao.updateOrder(ord.copy(trackingStage12 = 12, liveLat = 23.0365, liveLng = 72.5611))
            }
        }
        seedVariantShowcaseIfMissing(dao)
    }

    private suspend fun seedVariantShowcaseIfMissing(dao: GyanviDao) {
        val existingProducts = dao.observeProducts().first()
        if (existingProducts.any { it.variantGroupId == "GRP-FLORAL-MIDI" }) return
        val showcaseVariants = listOf(
            ProductEntity(
                name = "Women's Pink Floral Printed Fit & Flare Midi Dress",
                categoryName = "WOMEN",
                subcategoryName = "Sarees, Kurtis & Western Wear",
                collectionName = "Daily Chic",
                description = "Casual A-Line fit & flare floral printed midi dress crafted in breathable Rayon fabric with square neckline and flared tiered hem.",
                sizeName = "S, M, L, XL, XXL, XXXL",
                sizeNumber = "36, 38, 40, 42, 44, 46",
                age = "18-40",
                years = "Adult",
                colourName = "Pink",
                fabricMaterial = "Rayon",
                price = 344.0,
                strikePrice = 369.0,
                upiOfferPrice = 344.0,
                codPrice = 369.0,
                sizePriceOverrides = "S:344|M:344|L:354|XL:369|XXL:379|XXXL:399",
                imageUri = "drawable:img_hero_kurti",
                extraMediaUris = "drawable:img_hero_festive|drawable:img_cat_ethnic",
                variantGroupId = "GRP-FLORAL-MIDI",
                sellerName = "Radhe Krishna Textile2025",
                rating = 3.8,
                stockQty = 48,
                ordersCount = 138,
                returnsCount = 4,
                isPromotedAd = true,
                sku = "s-1146740073",
                status = "ACTIVE"
            ),
            ProductEntity(
                name = "Women's Purple Floral Printed Fit & Flare Midi Dress",
                categoryName = "WOMEN",
                subcategoryName = "Sarees, Kurtis & Western Wear",
                collectionName = "Daily Chic",
                description = "Purple botanical print Rayon A-Line midi dress with puff sleeves and comfy flared hemline.",
                sizeName = "S, M, L, XL, XXL",
                sizeNumber = "36, 38, 40, 42, 44",
                colourName = "Purple",
                fabricMaterial = "Rayon",
                price = 338.0,
                strikePrice = 363.0,
                upiOfferPrice = 338.0,
                codPrice = 363.0,
                sizePriceOverrides = "S:338|M:338|L:348|XL:359|XXL:375",
                imageUri = "drawable:img_cat_ethnic",
                extraMediaUris = "drawable:img_hero_kurti",
                variantGroupId = "GRP-FLORAL-MIDI",
                sellerName = "Radhe Krishna Textile2025",
                rating = 4.2,
                stockQty = 35,
                ordersCount = 86,
                sku = "s-1146740074",
                status = "ACTIVE"
            ),
            ProductEntity(
                name = "Women's Maroon Floral Printed Fit & Flare Midi Dress",
                categoryName = "WOMEN",
                subcategoryName = "Sarees, Kurtis & Western Wear",
                collectionName = "Daily Chic",
                description = "Casual maroon leaf-print Rayon midi dress suitable for college, brunch, and festive outings.",
                sizeName = "S, M, L, XL, XXL, XXXL",
                sizeNumber = "36, 38, 40, 42, 44, 46",
                colourName = "Maroon",
                fabricMaterial = "Rayon",
                price = 331.0,
                strikePrice = 364.0,
                upiOfferPrice = 331.0,
                codPrice = 364.0,
                sizePriceOverrides = "S:331|M:331|L:345|XL:359|XXL:375|XXXL:389",
                imageUri = "drawable:img_hero_festive",
                extraMediaUris = "drawable:img_hero_kurti",
                variantGroupId = "GRP-FLORAL-MIDI",
                sellerName = "Radhe Krishna Textile2025",
                rating = 4.4,
                stockQty = 29,
                ordersCount = 42,
                isPromotedAd = true,
                sku = "s-997608425",
                status = "ACTIVE"
            ),
            ProductEntity(
                name = "Women's Wine Rose Floral A-Line Midi Dress",
                categoryName = "WOMEN",
                subcategoryName = "Sarees, Kurtis & Western Wear",
                collectionName = "Daily Chic",
                description = "Wine rose cotton-rayon flared midi dress with button-down yoke.",
                sizeName = "M, L, XL, XXL",
                sizeNumber = "38, 40, 42, 44",
                colourName = "Wine Rose",
                fabricMaterial = "Cotton Rayon",
                price = 293.0,
                strikePrice = 317.0,
                upiOfferPrice = 293.0,
                codPrice = 317.0,
                imageUri = "drawable:img_cat_kids",
                extraMediaUris = "drawable:img_hero_festive",
                variantGroupId = "GRP-FLORAL-MIDI",
                sellerName = "Adrika Alluring Kurtis",
                rating = 3.9,
                stockQty = 24,
                ordersCount = 28,
                sku = "s-1146740076",
                status = "ACTIVE"
            ),
            ProductEntity(
                name = "Women's Magenta Tiered Floral Midi Dress",
                categoryName = "WOMEN",
                subcategoryName = "Sarees, Kurtis & Western Wear",
                collectionName = "Daily Chic",
                description = "Vibrant magenta tiered floral printed midi dress with breathable soft lining.",
                sizeName = "S, M, L, XL",
                sizeNumber = "36, 38, 40, 42",
                colourName = "Magenta",
                fabricMaterial = "Rayon",
                price = 329.0,
                strikePrice = 365.0,
                upiOfferPrice = 329.0,
                codPrice = 365.0,
                imageUri = "drawable:img_hero_kurti",
                extraMediaUris = "drawable:img_cat_ethnic",
                variantGroupId = "GRP-FLORAL-MIDI",
                sellerName = "Radhe Krishna Textile2025",
                rating = 4.0,
                stockQty = 31,
                ordersCount = 54,
                sku = "s-1146740077",
                status = "ACTIVE"
            ),
            ProductEntity(
                name = "Women's Midnight Black Floral Midi Dress",
                categoryName = "WOMEN",
                subcategoryName = "Sarees, Kurtis & Western Wear",
                collectionName = "Daily Chic",
                description = "Classic black & ivory floral printed fit & flare Rayon midi dress.",
                sizeName = "S, M, L, XL, XXL",
                sizeNumber = "36, 38, 40, 42, 44",
                colourName = "Midnight Black",
                fabricMaterial = "Rayon",
                price = 285.0,
                strikePrice = 310.0,
                upiOfferPrice = 285.0,
                codPrice = 310.0,
                imageUri = "drawable:img_cat_ethnic",
                extraMediaUris = "drawable:img_hero_kurti",
                variantGroupId = "GRP-FLORAL-MIDI",
                sellerName = "Radhe Krishna Textile2025",
                rating = 4.1,
                stockQty = 40,
                ordersCount = 78,
                sku = "s-1158389774",
                status = "ACTIVE"
            )
        )
        showcaseVariants.forEach { dao.insertProduct(it) }
    }

    private suspend fun populateInternal(dao: GyanviDao) {
        if (dao.getStoreSettings() == null) {
            dao.saveStoreSettings(StoreSettingsEntity())
        }

        // Seed Users (Customer + Admin)
        val customerId = dao.insertUser(
            UserEntity(
                name = "Ananya Sharma",
                phone = "9876543210",
                email = "ananya@gyanvidresses.shop",
                password = "123456",
                role = "CUSTOMER",
                walletBalance = 1250.0,
                commissionBalance = 480.0,
                shareCount = 14,
                referralCode = "ANANYA20",
                bankHolderName = "Ananya Sharma",
                bankAccountNo = "50100293847102",
                bankIfsc = "HDFC0001204",
                bankName = "HDFC Bank",
                upiId = "ananya@okhdfcbank",
                primaryAddress = "B-204 Royal Residency, Ring Road",
                city = "Surat",
                state = "Gujarat",
                country = "India",
                pincode = "395002",
                customCollectionsNote = "Festive Wedding Wishlist"
            )
        )
        dao.insertUser(
            UserEntity(
                name = "Gyanvi Boutique Admin",
                phone = "9999988888",
                email = "admin@gyanvidresses.shop",
                password = "admin",
                role = "ADMIN",
                walletBalance = 5000.0,
                commissionBalance = 0.0,
                shareCount = 42,
                referralCode = "GYANVIADMIN",
                primaryAddress = "Plot 42 Textile Arcade, Ring Road",
                city = "Surat",
                state = "Gujarat",
                country = "India",
                pincode = "395002"
            )
        )

        // Categories & Subcategories (including MEN, WOMEN, GIRLS, BOYS, KIDS, FOOTWEAR, ACCESSORIES)
        val catEthnicId = dao.insertCategory(CategoryEntity(name = "Ethnic Wear", imageUri = "drawable:img_cat_ethnic", collectionTag = "Festive Edit", sortOrder = 1))
        val catKurtisId = dao.insertCategory(CategoryEntity(name = "Kurtis & Sets", imageUri = "drawable:img_hero_kurti", collectionTag = "Daily Chic", sortOrder = 2))
        val catKidsId = dao.insertCategory(CategoryEntity(name = "Kids Couture", imageUri = "drawable:img_cat_kids", collectionTag = "Little Royals", sortOrder = 3))
        val catBridalId = dao.insertCategory(CategoryEntity(name = "Bridal Lehenga", imageUri = "drawable:img_hero_festive", collectionTag = "Royal Bridal", sortOrder = 4))
        val catWomenId = dao.insertCategory(CategoryEntity(name = "WOMEN", imageUri = "drawable:img_hero_festive", collectionTag = "Festive Edit", sortOrder = 5))
        val catMenId = dao.insertCategory(CategoryEntity(name = "MEN", imageUri = "drawable:img_cat_ethnic", collectionTag = "Royal Menswear", sortOrder = 6))
        val catGirlsId = dao.insertCategory(CategoryEntity(name = "GIRLS", imageUri = "drawable:img_cat_kids", collectionTag = "Little Royals", sortOrder = 7))
        val catBoysId = dao.insertCategory(CategoryEntity(name = "BOYS", imageUri = "drawable:img_cat_kids", collectionTag = "Little Royals", sortOrder = 8))
        val catKidsAllId = dao.insertCategory(CategoryEntity(name = "KIDS", imageUri = "drawable:img_cat_kids", collectionTag = "Little Royals", sortOrder = 9))
        val catFootwearId = dao.insertCategory(CategoryEntity(name = "FOOTWEAR", imageUri = "drawable:img_hero_kurti", collectionTag = "Boutique Footwear", sortOrder = 10))
        val catAccessoriesId = dao.insertCategory(CategoryEntity(name = "ACCESSORIES", imageUri = "drawable:img_hero_festive", collectionTag = "Jewellery & Bags", sortOrder = 11))
        val catOtherId = dao.insertCategory(CategoryEntity(name = "OTHER CATEGORIES", imageUri = "drawable:img_hero_kurti", collectionTag = "Lifestyle & Beauty", sortOrder = 12))

        dao.insertSubcategory(SubcategoryEntity(categoryId = catEthnicId, categoryName = "Ethnic Wear", name = "Anarkali Gowns", imageUri = "drawable:img_cat_ethnic"))
        dao.insertSubcategory(SubcategoryEntity(categoryId = catEthnicId, categoryName = "Ethnic Wear", name = "Banarasi Silk", imageUri = "drawable:img_hero_festive"))
        dao.insertSubcategory(SubcategoryEntity(categoryId = catKurtisId, categoryName = "Kurtis & Sets", name = "Floral Palazzo Sets", imageUri = "drawable:img_hero_kurti"))
        dao.insertSubcategory(SubcategoryEntity(categoryId = catKurtisId, categoryName = "Kurtis & Sets", name = "Chikankari Kurtis", imageUri = "drawable:img_hero_kurti"))
        dao.insertSubcategory(SubcategoryEntity(categoryId = catKidsId, categoryName = "Kids Couture", name = "Girls Mirror Lehenga", imageUri = "drawable:img_cat_kids"))
        dao.insertSubcategory(SubcategoryEntity(categoryId = catKidsId, categoryName = "Kids Couture", name = "Festive Party Frock", imageUri = "drawable:img_cat_kids"))
        dao.insertSubcategory(SubcategoryEntity(categoryId = catBridalId, categoryName = "Bridal Lehenga", name = "Velvet Zari Lehenga", imageUri = "drawable:img_hero_festive"))
        dao.insertSubcategory(SubcategoryEntity(categoryId = catWomenId, categoryName = "WOMEN", name = "Sarees, Kurtis & Western Wear", imageUri = "drawable:img_hero_festive"))
        dao.insertSubcategory(SubcategoryEntity(categoryId = catMenId, categoryName = "MEN", name = "Shirts, Jeans & Kurta Pajama", imageUri = "drawable:img_cat_ethnic"))
        dao.insertSubcategory(SubcategoryEntity(categoryId = catGirlsId, categoryName = "GIRLS", name = "Frocks, Dresses & Ethnic Sets", imageUri = "drawable:img_cat_kids"))
        dao.insertSubcategory(SubcategoryEntity(categoryId = catBoysId, categoryName = "BOYS", name = "Nehru Jacket, Shirts & Shorts", imageUri = "drawable:img_cat_kids"))
        dao.insertSubcategory(SubcategoryEntity(categoryId = catKidsAllId, categoryName = "KIDS", name = "Baby Clothing, Winter & School", imageUri = "drawable:img_cat_kids"))
        dao.insertSubcategory(SubcategoryEntity(categoryId = catFootwearId, categoryName = "FOOTWEAR", name = "Casual Shoes, Sandals & Juttis", imageUri = "drawable:img_hero_kurti"))
        dao.insertSubcategory(SubcategoryEntity(categoryId = catAccessoriesId, categoryName = "ACCESSORIES", name = "Bags, Watches, Belts & Jewellery", imageUri = "drawable:img_hero_festive"))
        dao.insertSubcategory(SubcategoryEntity(categoryId = catOtherId, categoryName = "OTHER CATEGORIES", name = "Home, Kitchen & Beauty Products", imageUri = "drawable:img_hero_kurti"))

        // Collections
        dao.insertCollection(CollectionEntity(name = "Festive Edit", imageUri = "drawable:img_hero_festive", productCount = 3))
        dao.insertCollection(CollectionEntity(name = "Daily Chic", imageUri = "drawable:img_hero_kurti", productCount = 2))
        dao.insertCollection(CollectionEntity(name = "Little Royals", imageUri = "drawable:img_cat_kids", productCount = 2))
        dao.insertCollection(CollectionEntity(name = "Royal Bridal", imageUri = "drawable:img_cat_ethnic", productCount = 1))

        // Products
        val p1 = dao.insertProduct(
            ProductEntity(
                name = "Royal Crimson Banarasi Anarkali Gown",
                categoryName = "Ethnic Wear",
                subcategoryName = "Anarkali Gowns",
                collectionName = "Festive Edit",
                description = "Handwoven crimson Banarasi silk Anarkali with antique gold zari border, matching organza dupatta, and breathable pure cotton lining.",
                sizeName = "S, M, L, XL, XXL",
                sizeNumber = "36, 38, 40, 42, 44",
                age = "18-45",
                years = "Adult",
                colourName = "Royal Crimson Gold",
                packerName = "Gyanvi Dresses Boutique Pvt Ltd",
                packerAddress = "Plot 42, Textile Market, Ring Road, Surat",
                packerPincode = "395002",
                price = 2499.0,
                strikePrice = 3999.0,
                shippingType = "Free Shipping",
                shippingPrice = 0.0,
                videoLink = "https://www.youtube.com/results?search_query=gyanvi+dresses+ethnic+wear",
                rating = 4.9,
                codEligible = true,
                showPrice = true,
                enquiryEnabled = true,
                returnAllowed = true,
                returnDays = 7,
                imageUri = "drawable:img_hero_festive",
                status = "ACTIVE",
                stockQty = 34,
                ordersCount = 48,
                returnsCount = 2,
                revenueTotal = 119952.0
            )
        )
        val p2 = dao.insertProduct(
            ProductEntity(
                name = "Emerald Floral Kurti & Palazzo Set",
                categoryName = "Kurtis & Sets",
                subcategoryName = "Floral Palazzo Sets",
                collectionName = "Daily Chic",
                description = "Premium Chanderi modal kurti paired with flared palazzo pants and delicate gota patti neckline detailing for effortless elegance.",
                sizeName = "M, L, XL",
                sizeNumber = "38, 40, 42",
                age = "18-40",
                years = "Adult",
                colourName = "Emerald Ivory",
                packerName = "Gyanvi Dresses Boutique Pvt Ltd",
                packerAddress = "Plot 42, Textile Market, Ring Road, Surat",
                packerPincode = "395002",
                price = 1399.0,
                strikePrice = 2199.0,
                shippingType = "Free Shipping",
                shippingPrice = 0.0,
                videoLink = "https://www.youtube.com/results?search_query=gyanvi+dresses+ethnic+wear",
                rating = 4.7,
                codEligible = true,
                showPrice = true,
                enquiryEnabled = true,
                returnAllowed = true,
                returnDays = 7,
                imageUri = "drawable:img_hero_kurti",
                status = "ACTIVE",
                stockQty = 45,
                ordersCount = 62,
                returnsCount = 1,
                revenueTotal = 86738.0
            )
        )
        val p3 = dao.insertProduct(
            ProductEntity(
                name = "Little Princess Mirror-Work Kids Lehenga",
                categoryName = "Kids Couture",
                subcategoryName = "Girls Mirror Lehenga",
                collectionName = "Little Royals",
                description = "Lightweight festive chaniya choli with real mirror embroidery, soft mulmul inner lining, and comfortable elastic waistband for kids.",
                sizeName = "XS, S, M, L",
                sizeNumber = "24, 26, 28, 30",
                age = "4-10",
                years = "4-10 Years",
                colourName = "Rose Pink & Gold",
                packerName = "Gyanvi Kids Studio",
                packerAddress = "Unit 18, Fashion Hub, Surat",
                packerPincode = "395002",
                price = 1199.0,
                strikePrice = 1899.0,
                shippingType = "Flat Rate",
                shippingPrice = 60.0,
                rating = 4.8,
                codEligible = true,
                showPrice = true,
                enquiryEnabled = true,
                returnAllowed = true,
                returnDays = 7,
                imageUri = "drawable:img_cat_kids",
                status = "ACTIVE",
                stockQty = 28,
                ordersCount = 31,
                returnsCount = 0,
                revenueTotal = 37169.0
            )
        )
        dao.insertProduct(
            ProductEntity(
                name = "Pastel Silk Bridal Zari Lehenga",
                categoryName = "Bridal Lehenga",
                subcategoryName = "Velvet Zari Lehenga",
                collectionName = "Royal Bridal",
                description = "Heavy bridal silk lehenga crafted with intricate resham and zari work, double can-can flare, and scalloped pearl border.",
                sizeName = "Free Size, M, L",
                sizeNumber = "38, 40, 42",
                age = "20-38",
                years = "Adult",
                colourName = "Blush Rose Gold",
                packerName = "Gyanvi Couture Atelier",
                packerAddress = "Plot 42, Textile Market, Ring Road, Surat",
                packerPincode = "395002",
                price = 6499.0,
                strikePrice = 9999.0,
                shippingType = "Express",
                shippingPrice = 0.0,
                rating = 5.0,
                codEligible = false,
                showPrice = true,
                enquiryEnabled = true,
                returnAllowed = false,
                returnDays = 0,
                imageUri = "drawable:img_cat_ethnic",
                status = "ACTIVE",
                stockQty = 10,
                ordersCount = 12,
                returnsCount = 0,
                revenueTotal = 77988.0
            )
        )
        dao.insertProduct(
            ProductEntity(
                name = "Lucknowi Chikankari Georgette Kurti",
                categoryName = "Kurtis & Sets",
                subcategoryName = "Chikankari Kurtis",
                collectionName = "Daily Chic",
                description = "Authentic hand-embroidered Chikankari kurti with matching inner slip and pearl-finished sleeves.",
                sizeName = "S, M, L, XL",
                sizeNumber = "36, 38, 40, 42",
                age = "18-50",
                years = "Adult",
                colourName = "Ivory Pearl",
                packerName = "Gyanvi Dresses Boutique Pvt Ltd",
                packerAddress = "Plot 42, Textile Market, Ring Road, Surat",
                packerPincode = "395002",
                price = 999.0,
                strikePrice = 1599.0,
                shippingType = "Free Shipping",
                shippingPrice = 0.0,
                rating = 4.6,
                codEligible = true,
                showPrice = true,
                enquiryEnabled = true,
                returnAllowed = true,
                returnDays = 7,
                imageUri = "drawable:img_hero_kurti",
                status = "INACTIVE",
                stockQty = 15,
                ordersCount = 19,
                returnsCount = 1,
                revenueTotal = 18981.0
            )
        )
        dao.insertProduct(
            ProductEntity(
                name = "Festive Girls Embroidered Party Frock",
                categoryName = "Kids Couture",
                subcategoryName = "Festive Party Frock",
                collectionName = "Little Royals",
                description = "Net and satin layered party gown for girls with floral bodice and satin bow tie.",
                sizeName = "XS, S, M",
                sizeNumber = "22, 24, 26",
                age = "3-8",
                years = "3-8 Years",
                colourName = "Marigold Peach",
                packerName = "Gyanvi Kids Studio",
                packerAddress = "Unit 18, Fashion Hub, Surat",
                packerPincode = "395002",
                price = 899.0,
                strikePrice = 1499.0,
                shippingType = "Free Shipping",
                shippingPrice = 0.0,
                rating = 4.5,
                codEligible = true,
                showPrice = true,
                enquiryEnabled = true,
                returnAllowed = true,
                returnDays = 7,
                imageUri = "drawable:img_cat_kids",
                status = "OUT_OF_STOCK",
                stockQty = 0,
                ordersCount = 24,
                returnsCount = 0,
                revenueTotal = 21576.0
            )
        )
        seedVariantShowcaseIfMissing(dao)

        // Banners (Header, Slider, Separator, Top Picks, Collection)
        dao.insertBanner(BannerEntity(title = "Royal Festive Heritage 2026", subtitle = "Handwoven Banarasi Anarkalis & Zari Gowns", imageUri = "drawable:img_hero_festive", bannerType = "SLIDER", redirectType = "COLLECTION", redirectTarget = "Festive Edit"))
        dao.insertBanner(BannerEntity(title = "Everyday Chic Kurti Studio", subtitle = "Breathable Chanderi & Chikankari Sets", imageUri = "drawable:img_hero_kurti", bannerType = "SLIDER", redirectType = "COLLECTION", redirectTarget = "Daily Chic"))
        dao.insertBanner(BannerEntity(title = "Little Royals Kids Collection", subtitle = "Mirror-work Lehengas for 3–10 Years", imageUri = "drawable:img_cat_kids", bannerType = "TOP_PICKS", redirectType = "CATEGORY", redirectTarget = "Kids Couture"))
        dao.insertBanner(BannerEntity(title = "Bridal Couture Trunk Show", subtitle = "Book Custom Size & Priority Dispatch", imageUri = "drawable:img_cat_ethnic", bannerType = "SEPARATOR", redirectType = "COLLECTION", redirectTarget = "Royal Bridal"))

        // Coupons
        dao.insertCoupon(CouponEntity(code = "GYANVI20", collectionName = "ALL", discountType = "PERCENT", discountValue = 20.0, startDate = "2026-01-01", validTo = "2026-12-31", message = "20% Off Boutique Festive Offer"))
        dao.insertCoupon(CouponEntity(code = "FESTIVE500", collectionName = "Festive Edit", discountType = "AMOUNT", discountValue = 500.0, startDate = "2026-01-01", validTo = "2026-12-31", message = "Flat ₹500 Off on Festive Edit"))

        // Couriers
        dao.insertCourier(CourierEntity(name = "Shiprocket Express", trackingUrlPrefix = "https://shiprocket.co/tracking/", contactPhone = "1800-102-9910", isDefault = true))
        dao.insertCourier(CourierEntity(name = "Delhivery Air", trackingUrlPrefix = "https://www.delhivery.com/track/package/", contactPhone = "1800-103-6354", isDefault = false))
        dao.insertCourier(CourierEntity(name = "BlueDart Priority", trackingUrlPrefix = "https://www.bluedart.com/tracking/", contactPhone = "1860-233-1234", isDefault = false))

        // Suppliers
        dao.insertSupplier(SupplierEntity(name = "Kashi Weaves & Silk Mills", phone = "9825011223", city = "Varanasi", gstNumber = "09AABCK1234F1Z5", notes = "Banarasi & Organza fabrics"))
        dao.insertSupplier(SupplierEntity(name = "Surat Zari Creations", phone = "9825044556", city = "Surat", gstNumber = "24AAACS5678H1Z9", notes = "Bridal embroidery & kids couture"))

        // Sample Orders across stages
        val now = System.currentTimeMillis()
        val orderTransitId = dao.insertOrder(
            OrderEntity(
                orderCode = "GYN-1042",
                userId = customerId,
                customerName = "Ananya Sharma",
                customerPhone = "9876543210",
                address = "B-204 Royal Residency, Ring Road",
                city = "Surat",
                state = "Gujarat",
                country = "India",
                pincode = "395002",
                itemsSummary = "Royal Crimson Banarasi Anarkali Gown (M / 38, Royal Crimson Gold) x1",
                totalQty = 1,
                subtotal = 2499.0,
                discountAmount = 499.8,
                couponCode = "GYANVI20",
                prepaidDiscount = 99.96,
                shippingCharge = 0.0,
                codAdvancePaid = 0.0,
                totalPayable = 1899.24,
                paymentMode = "PREPAID",
                orderStatus = "TRANSIT",
                courierName = "Shiprocket Express",
                awbNumber = "SR99201847IN",
                qrPayload = "GYANVI|AWB:SR99201847IN|NAME:Ananya Sharma|PH:9876543210|ADDR:B-204 Royal Residency, Surat, Gujarat, India|PRICE:1899.24|COURIER:Shiprocket Express",
                customerNote = "Please pack in gift box",
                youtubeVideoLink = "https://www.youtube.com/results?search_query=gyanvi+dresses+ethnic+wear",
                trackingStage12 = 8,
                liveLat = 21.7051,
                liveLng = 72.9959,
                createdAt = now - 86_400_000L * 2
            )
        )
        dao.insertTrackingEvent(
            OrderTrackingEventEntity(
                orderId = orderTransitId,
                stageNumber = 8,
                stageTitle = "In Transit to Destination",
                locationText = "Bharuch NH-48 Express Hub, Gujarat",
                lat = 21.7051,
                lng = 72.9959,
                createdAt = now - 3_600_000L * 5
            )
        )
        val orderPendingId = dao.insertOrder(
            OrderEntity(
                orderCode = "GYN-1043",
                userId = customerId,
                customerName = "Ananya Sharma",
                customerPhone = "9876543210",
                address = "B-204 Royal Residency, Ring Road",
                city = "Surat",
                state = "Gujarat",
                country = "India",
                pincode = "395002",
                itemsSummary = "Little Princess Mirror-Work Kids Lehenga (S / 26, 4-10 Years) x2",
                totalQty = 2,
                subtotal = 2398.0,
                discountAmount = 0.0,
                shippingCharge = 60.0,
                codAdvancePaid = 150.0,
                totalPayable = 2458.0,
                paymentMode = "COD",
                orderStatus = "PENDING",
                courierName = "Delhivery Air",
                awbNumber = "PENDING-AWB",
                qrPayload = "GYANVI|ORDER:GYN-1043|NAME:Ananya Sharma|PH:9876543210|ADDR:B-204 Royal Residency, Surat, Gujarat, India|PRICE:2458.0|COURIER:Delhivery Air",
                customerNote = "Call before delivery",
                trackingStage12 = 1,
                liveLat = 21.1702,
                liveLng = 72.8311,
                createdAt = now - 3_600_000L * 3
            )
        )
        dao.insertTrackingEvent(
            OrderTrackingEventEntity(
                orderId = orderPendingId,
                stageNumber = 1,
                stageTitle = "Order Placed",
                locationText = "Ring Road Textile Hub, Surat, Gujarat",
                lat = 21.1702,
                lng = 72.8311,
                createdAt = now - 3_600_000L * 3
            )
        )
        val orderDeliveredId = dao.insertOrder(
            OrderEntity(
                orderCode = "GYN-1039",
                userId = customerId,
                customerName = "Meera Patel",
                customerPhone = "9724011229",
                address = "14 Navrangpura Society",
                city = "Ahmedabad",
                state = "Gujarat",
                country = "India",
                pincode = "380009",
                itemsSummary = "Emerald Floral Kurti & Palazzo Set (L / 40) x1",
                totalQty = 1,
                subtotal = 1399.0,
                discountAmount = 0.0,
                shippingCharge = 0.0,
                totalPayable = 1399.0,
                paymentMode = "WALLET",
                orderStatus = "DELIVERED",
                courierName = "BlueDart Priority",
                awbNumber = "BD77120394IN",
                qrPayload = "GYANVI|AWB:BD77120394IN|NAME:Meera Patel|PH:9724011229|ADDR:14 Navrangpura Society, Ahmedabad, Gujarat, India|PRICE:1399.0|COURIER:BlueDart Priority",
                trackingStage12 = 12,
                liveLat = 23.0365,
                liveLng = 72.5611,
                createdAt = now - 86_400_000L * 6
            )
        )
        dao.insertTrackingEvent(
            OrderTrackingEventEntity(
                orderId = orderDeliveredId,
                stageNumber = 12,
                stageTitle = "Delivered",
                locationText = "Navrangpura Hub, Ahmedabad, Gujarat",
                lat = 23.0365,
                lng = 72.5611,
                createdAt = now - 86_400_000L * 4
            )
        )

        // Reviews
        dao.insertReview(
            ReviewEntity(
                productId = p1,
                productName = "Royal Crimson Banarasi Anarkali Gown",
                reviewerName = "Priya Deshmukh",
                rating = 5,
                title = "Rich Silk & True Boutique Fit!",
                message = "The gold zari border looks royal in natural light. Fitting in Size M (38) was spot on.",
                dateText = "22 Nov 2026"
            )
        )
        dao.insertReview(
            ReviewEntity(
                productId = p2,
                productName = "Emerald Floral Kurti & Palazzo Set",
                reviewerName = "Kavita Joshi",
                rating = 5,
                title = "Super soft breathable fabric",
                message = "Wore it for a daytime family function, received so many compliments!",
                dateText = "24 Nov 2026"
            )
        )
        dao.insertReview(
            ReviewEntity(
                productId = p3,
                productName = "Little Princess Mirror-Work Kids Lehenga",
                reviewerName = "Ritu Verma",
                rating = 5,
                title = "Adorable and comfortable for kids",
                message = "My 6-year-old loved twirling in this lehenga. No itchy edges at all.",
                dateText = "25 Nov 2026"
            )
        )

        // Leads
        dao.insertLead(
            LeadEntity(
                customerName = "Sneha Kapoor",
                phoneNumber = "9811223344",
                productId = p1,
                productName = "Royal Crimson Banarasi Anarkali Gown",
                message = "Need 5 pieces in customized XXL (44) for bridesmaid group. Please share wholesale quote.",
                status = "NEW"
            )
        )

        // Transactions
        dao.insertTransaction(
            WalletTransactionEntity(
                userId = customerId,
                userName = "Ananya Sharma",
                type = "CREDIT",
                amount = 1250.0,
                note = "Admin Boutique Welcome Credit",
                status = "SUCCESS"
            )
        )
        dao.insertTransaction(
            WalletTransactionEntity(
                userId = customerId,
                userName = "Ananya Sharma",
                type = "COMMISSION",
                amount = 480.0,
                note = "Referral Share Commission (14 Shares)",
                status = "SUCCESS"
            )
        )

        // Campaigns
        dao.insertCampaign(
            CampaignNotificationEntity(
                title = "Heavy Discount — Festive Heritage Live!",
                body = "Use code GYANVI20 for flat 20% off on Banarasi Anarkalis & Kids Lehengas.",
                type = "COLLECTION",
                targetName = "Festive Edit",
                webNotificationOn = true,
                appNotificationOn = true,
                groupName = "VIP Bridal & Festive Buyers",
                groupUrl = "https://gyanvidresses.shop/vip-festive"
            )
        )

        // Activity Logs
        dao.insertActivityLog(ActivityLogEntity(title = "Storefront Initialized", detail = "GYANVI DRESSES catalog, banners, and Shiprocket courier synced.", category = "SYSTEM"))
        dao.insertActivityLog(ActivityLogEntity(title = "New Order #GYN-1043", detail = "COD order placed by Ananya Sharma (₹2,458)", category = "ORDER"))

        // Initial Wishlist, Shared Products, Viewed Products, Invite Contacts, and Followed Shops
        dao.insertWishlist(WishlistEntity(userId = customerId, productId = p1))
        dao.insertSharedProduct(
            SharedProductEntity(
                userId = customerId,
                productId = p2,
                productName = "Emerald Floral Kurti & Palazzo Set",
                productImageUri = "drawable:img_hero_kurti",
                productPrice = 1399.0,
                channel = "WhatsApp"
            )
        )
        dao.insertViewedProduct(
            ViewedProductEntity(
                userId = customerId,
                productId = p1,
                productName = "Royal Crimson Banarasi Anarkali Gown",
                productImageUri = "drawable:img_hero_festive",
                productPrice = 2499.0,
                viewedAt = now - 600_000L
            )
        )
        dao.insertViewedProduct(
            ViewedProductEntity(
                userId = customerId,
                productId = p3,
                productName = "Little Princess Mirror-Work Kids Lehenga",
                productImageUri = "drawable:img_cat_kids",
                productPrice = 1199.0,
                viewedAt = now - 86_400_000L
            )
        )
        dao.insertFollowedShops(defaultBoutiqueShops(customerId))
        dao.insertInviteContacts(defaultInviteContacts(customerId))

        // Seed Multi-Vendor Marketplace Data (Addresses, Masked Payment Methods, Seller Profiles, Price History, Expenses, Support Chat)
        dao.insertDeliveryAddress(
            DeliveryAddressEntity(
                userId = customerId,
                label = "Home",
                recipientName = "Ananya Sharma",
                phone = "9876543210",
                street = "B-204 Royal Residency, Ring Road",
                city = "Surat",
                state = "Gujarat",
                pincode = "395002",
                isDefault = true
            )
        )
        dao.insertDeliveryAddress(
            DeliveryAddressEntity(
                userId = customerId,
                label = "Boutique Studio",
                recipientName = "Ananya Sharma",
                phone = "9876543210",
                street = "Shop 12, Navrangpura Textile Plaza",
                city = "Ahmedabad",
                state = "Gujarat",
                pincode = "380009",
                isDefault = false
            )
        )
        dao.insertSavedPaymentMethod(
            SavedPaymentMethodEntity(
                userId = customerId,
                methodType = "UPI",
                label = "Primary GPay UPI",
                maskedHandle = "ananya@okhdfcbank",
                brand = "UPI",
                isDefault = true
            )
        )
        dao.insertSavedPaymentMethod(
            SavedPaymentMethodEntity(
                userId = customerId,
                methodType = "CARD",
                label = "HDFC Regalia Debit",
                maskedHandle = "XXXX-XXXX-XXXX-4242",
                brand = "VISA",
                isDefault = false
            )
        )
        dao.insertSellerProfile(
            SellerProfileEntity(
                userId = customerId,
                sellerName = "Amit Kumar Patwa",
                storeName = "Gyanvi Bridal Couture Atelier",
                phone = "9876543210",
                email = "seller@gyanvidresses.shop",
                gstNumber = "24AABCG1234F1Z5",
                panNumber = "AABCG1234F",
                address = "Plot 42 Textile Arcade, Ring Road",
                city = "Surat",
                bankAccountNo = "39481000284910",
                bankIfsc = "HDFC0001204",
                upiId = "gyanvi@okhdfcbank",
                commissionPercent = 8.0,
                kycStatus = "APPROVED",
                availableBalance = 42850.0,
                pendingPayout = 8900.0
            )
        )
        dao.insertPriceHistory(
            PriceHistoryEntity(
                productId = p1,
                productName = "Royal Crimson Banarasi Anarkali Gown",
                oldPrice = 2799.0,
                newPrice = 2499.0,
                oldStrikePrice = 4299.0,
                newStrikePrice = 3999.0,
                reason = "Festive Season Markdown",
                changedBy = "Admin"
            )
        )
        dao.insertExpenseEntry(
            ExpenseEntryEntity(
                title = "Shiprocket Express Dispatch Wallet",
                category = "LOGISTICS",
                amount = 4200.0,
                gstInputCredit = 756.0,
                note = "Monthly pan-India courier label settlement"
            )
        )
        dao.insertExpenseEntry(
            ExpenseEntryEntity(
                title = "Premium Silk Gift Packaging Boxes",
                category = "PACKAGING",
                amount = 1850.0,
                gstInputCredit = 333.0,
                note = "500 royal maroon embossed boutique boxes"
            )
        )
        dao.insertSupportMessage(
            ChatMessageEntity(
                userId = customerId,
                senderName = "Gyanvi Concierge",
                senderRole = "SUPPORT",
                subject = "Welcome to Gyanvi Dresses Help Desk",
                message = "Namaste! Ask us anything about sizes, bulk bridal orders, courier tracking, or refunds.",
                ticketStatus = "OPEN"
            )
        )
    }

    fun defaultBoutiqueShops(userId: Long): List<FollowedShopEntity> = listOf(
        FollowedShopEntity(
            userId = userId,
            shopName = "Gyanvi Bridal Couture Atelier",
            city = "Surat, Gujarat",
            specialty = "Banarasi Anarkalis & Zari Bridal Lehengas",
            rating = 4.9,
            followersCount = 1840,
            isFollowing = true,
            entryType = "SHOP"
        ),
        FollowedShopEntity(
            userId = userId,
            shopName = "Kashi Weaves & Silk Mills",
            city = "Varanasi, UP",
            specialty = "Pure Banarasi Silk & Organza Dupattas",
            rating = 4.8,
            followersCount = 920,
            isFollowing = true,
            entryType = "SHOP"
        ),
        FollowedShopEntity(
            userId = userId,
            shopName = "Surat Zari Creations",
            city = "Surat, Gujarat",
            specialty = "Party Kurtis, Palazzos & Mirror Lehengas",
            rating = 4.7,
            followersCount = 670,
            isFollowing = false,
            entryType = "SHOP"
        ),
        FollowedShopEntity(
            userId = userId,
            shopName = "Gyanvi Little Royals Studio",
            city = "Jaipur, Rajasthan",
            specialty = "Kids Ethnic Couture & Festive Frocks",
            rating = 4.9,
            followersCount = 540,
            isFollowing = false,
            entryType = "SHOP"
        ),
        FollowedShopEntity(
            userId = userId,
            shopName = "Riya Couture Curator",
            city = "Ahmedabad, Gujarat",
            specialty = "Festive Drape Styling & Reseller Guide",
            rating = 4.9,
            followersCount = 310,
            isFollowing = true,
            entryType = "PROFILE"
        ),
        FollowedShopEntity(
            userId = userId,
            shopName = "Meera Ethnic Studio",
            city = "Jaipur, Rajasthan",
            specialty = "Chikankari & Daily Chic Wardrobe",
            rating = 4.7,
            followersCount = 215,
            isFollowing = false,
            entryType = "PROFILE"
        ),
        FollowedShopEntity(
            userId = userId,
            shopName = "Kavita Boutique Follower",
            city = "Mumbai, Maharashtra",
            specialty = "Verified Festive Buyer & Collector",
            rating = 4.8,
            followersCount = 95,
            isFollowing = true,
            entryType = "FOLLOWER"
        ),
        FollowedShopEntity(
            userId = userId,
            shopName = "Neha Patel",
            city = "Vadodara, Gujarat",
            specialty = "Gyanvi Reseller & Lookbook Follower",
            rating = 4.8,
            followersCount = 64,
            isFollowing = false,
            entryType = "FOLLOWER"
        )
    )

    fun defaultInviteContacts(userId: Long): List<InviteContactEntity> = listOf(
        InviteContactEntity(userId = userId, contactName = "Aarti Patel", phoneNumber = "9825101122"),
        InviteContactEntity(userId = userId, contactName = "Pooja Verma", phoneNumber = "9811445566"),
        InviteContactEntity(userId = userId, contactName = "Sunita Sharma", phoneNumber = "9879223344"),
        InviteContactEntity(userId = userId, contactName = "Kavita Deshmukh", phoneNumber = "9820778899"),
        InviteContactEntity(userId = userId, contactName = "Nidhi Agrawal", phoneNumber = "9898334455")
    )
}
