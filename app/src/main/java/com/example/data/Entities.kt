package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

const val DEFAULT_SHARED_APP_URL = "gyanvidresses://shop"

fun String.isCustomHostedHttpUrl(): Boolean {
    val lower = trim().lowercase()
    return (lower.startsWith("http://") || lower.startsWith("https://")) &&
        !lower.contains(".run.app") &&
        !lower.contains("gyanvidresses.shop")
}

fun StoreSettingsEntity.effectiveAppUrl(): String =
    appUrlLink.trim().takeIf { it.isCustomHostedHttpUrl() } ?: appDeepLink.ifBlank { DEFAULT_SHARED_APP_URL }

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String,
    val email: String,
    val password: String = "123456",
    val role: String = "CUSTOMER", // CUSTOMER or ADMIN
    val walletBalance: Double = 500.0,
    val commissionBalance: Double = 250.0,
    val shareCount: Int = 0,
    val referralCode: String = "GYANVI10",
    val bankHolderName: String = "",
    val bankAccountNo: String = "",
    val bankIfsc: String = "",
    val bankName: String = "",
    val upiId: String = "",
    val primaryAddress: String = "",
    val city: String = "",
    val state: String = "",
    val country: String = "India",
    val pincode: String = "",
    val customCollectionsNote: String = "",
    val avatarUri: String = "",
    val preferredLanguage: String = "English",
    val referredByCode: String = "",
    val notificationsEnabled: Boolean = true,
    val appRating: Int = 0,
    val appReviewText: String = "",
    val gender: String = "Female",
    val languagesSpoken: String = "English, Hindi",
    val businessName: String = "",
    val bio: String = "",
    val includeTextAsImage: Boolean = true,
    val referralInvitesSent: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val dob: String = "",
    val staffRole: String = "",
    val isBlocked: Boolean = false,
    val firebaseUid: String = ""
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val imageUri: String = "drawable:img_cat_ethnic",
    val collectionTag: String = "Signature",
    val sortOrder: Int = 0
)

@Entity(tableName = "subcategories")
data class SubcategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryId: Long,
    val categoryName: String,
    val name: String,
    val imageUri: String = "drawable:img_cat_ethnic"
)

@Entity(tableName = "collections")
data class CollectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val imageUri: String = "drawable:img_hero_festive",
    val productCount: Int = 0,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val categoryName: String,
    val subcategoryName: String,
    val collectionName: String = "Festive Edit",
    val description: String,
    val sizeName: String = "S, M, L, XL, XXL",
    val sizeNumber: String = "36, 38, 40, 42, 44",
    val age: String = "18-40",
    val years: String = "Adult",
    val colourName: String = "Royal Maroon",
    val packerName: String = "Gyanvi Dresses Boutique Pvt Ltd",
    val packerAddress: String = "Plot 42, Textile Market, Ring Road, Surat",
    val packerPincode: String = "395002",
    val price: Double,
    val strikePrice: Double,
    val shippingType: String = "Free Shipping", // Free Shipping, Flat Rate, Express
    val shippingPrice: Double = 0.0,
    val videoLink: String = "", // YouTube video URL
    val shortVideoUri: String = "", // Local uploaded short video URI
    val rating: Double = 4.7,
    val codEligible: Boolean = true,
    val showPrice: Boolean = true,
    val enquiryEnabled: Boolean = true,
    val returnAllowed: Boolean = true,
    val returnDays: Int = 7,
    val imageUri: String = "drawable:img_cat_ethnic",
    val extraMediaUris: String = "",
    val status: String = "ACTIVE", // ACTIVE, INACTIVE, OUT_OF_STOCK
    val stockQty: Int = 25,
    val ordersCount: Int = 0,
    val returnsCount: Int = 0,
    val revenueTotal: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis(),
    val sellerId: Long = 1L,
    val sellerName: String = "GYANVI DRESSES",
    val costPrice: Double = 0.0,
    val gstPercent: Double = 5.0,
    val approvalStatus: String = "APPROVED", // PENDING, APPROVED, REJECTED
    val hsnCode: String = "6204",
    val sku: String = "",
    val brandName: String = "GYANVI DRESSES",
    val fabricMaterial: String = "Pure Silk & Cotton Blend",
    val weightGrams: Int = 450,
    val dimensionsText: String = "34 x 26 x 5 cm",
    val barcode: String = "",
    val variantGroupId: String = "",
    val sizePriceOverrides: String = "",
    val upiOfferPrice: Double = 0.0,
    val codPrice: Double = 0.0,
    val isPromotedAd: Boolean = false
)

fun ProductEntity.parseSizePriceMap(): Map<String, Double> {
    if (sizePriceOverrides.isBlank()) return emptyMap()
    return sizePriceOverrides.split("|", ",").mapNotNull { entry ->
        val parts = entry.split(":").map { it.trim() }
        val sz = parts.getOrNull(0).orEmpty()
        val p = parts.getOrNull(1)?.toDoubleOrNull()
        if (sz.isNotBlank() && p != null && p > 0.0) sz.uppercase() to p else null
    }.toMap()
}

fun ProductEntity.effectivePriceForSize(sizeName: String): Double {
    val map = parseSizePriceMap()
    return map[sizeName.trim().uppercase()] ?: price
}

fun ProductEntity.effectiveUpiPrice(sizeName: String = ""): Double {
    val sizePrice = if (sizeName.isNotBlank()) effectivePriceForSize(sizeName) else price
    return if (upiOfferPrice > 0.0 && sizePrice == price) upiOfferPrice else sizePrice
}

fun ProductEntity.effectiveCodPrice(sizeName: String = ""): Double {
    val base = if (sizeName.isNotBlank()) effectivePriceForSize(sizeName) else price
    return when {
        codPrice > 0.0 && base == price -> codPrice
        strikePrice > base -> minOf(strikePrice, kotlin.math.round(base * 1.07))
        else -> base
    }
}

fun ProductEntity.allGalleryImages(): List<String> {
    return (listOf(imageUri) + extraMediaUris.split("|", ","))
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .distinct()
}

@Entity(tableName = "banners")
data class BannerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val subtitle: String = "",
    val imageUri: String = "drawable:img_hero_festive",
    val mobileImageUri: String = "",
    val bannerType: String = "SLIDER", // HEADER, SLIDER, SEPARATOR, DESKTOP, MOBILE, COLLECTION, TOP_PICKS
    val redirectType: String = "COLLECTION", // CATEGORY, COLLECTION, PRODUCT, URL
    val redirectTarget: String = "Festive Edit",
    val isActive: Boolean = true
)

fun BannerEntity.resolvedMobileImage(): String = mobileImageUri.ifBlank { imageUri }

@Entity(tableName = "coupons")
data class CouponEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val code: String,
    val collectionName: String = "ALL",
    val discountType: String = "PERCENT", // PERCENT or AMOUNT
    val discountValue: Double,
    val startDate: String = "2026-01-01",
    val validTo: String = "2026-12-31",
    val message: String = "Special Boutique Offer",
    val isActive: Boolean = true
)

@Entity(tableName = "cart_items")
data class CartItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val productId: Long,
    val selectedSizeName: String,
    val selectedSizeNumber: String,
    val selectedColour: String,
    val quantity: Int = 1,
    val customerNote: String = "",
    val attachedMediaUri: String = "",
    val youtubeBucketLink: String = "",
    val unitPrice: Double = 0.0
)

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderCode: String,
    val userId: Long,
    val customerName: String,
    val customerPhone: String,
    val address: String,
    val city: String,
    val state: String,
    val country: String = "India",
    val pincode: String,
    val itemsSummary: String,
    val totalQty: Int,
    val subtotal: Double,
    val discountAmount: Double,
    val couponCode: String = "",
    val prepaidDiscount: Double = 0.0,
    val shippingCharge: Double = 0.0,
    val codAdvancePaid: Double = 0.0,
    val totalPayable: Double,
    val paymentMode: String, // COD, PREPAID, WALLET
    val orderStatus: String = "PENDING", // PENDING, ACCEPTED, PROCESSING, TRANSIT, DELIVERED, REJECTED
    val courierName: String = "Shiprocket Express",
    val awbNumber: String = "",
    val qrPayload: String = "",
    val customerNote: String = "",
    val attachedMediaUri: String = "",
    val youtubeVideoLink: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val trackingStage12: Int = 1,
    val gstAmount: Double = 0.0,
    val sellerId: Long = 1L,
    val deliveryPartnerName: String = "Rohan Express Rider",
    val deliveryPartnerPhone: String = "9825099887",
    val deliveryOtp: String = "4821",
    val liveLat: Double = 21.1702,
    val liveLng: Double = 72.8311,
    val returnReason: String = "",
    val exchangeSize: String = "",
    val estimatedDeliveryDays: Int = 4
)

@Entity(tableName = "reviews")
data class ReviewEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val productId: Long,
    val productName: String,
    val reviewerName: String,
    val rating: Int = 5,
    val title: String,
    val message: String,
    val imageUri: String = "",
    val dateText: String = "25 Nov 2026",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "leads")
data class LeadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerName: String,
    val phoneNumber: String,
    val productId: Long = 0,
    val productName: String,
    val message: String,
    val status: String = "NEW", // NEW, CONTACTED, CONVERTED
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "couriers")
data class CourierEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val trackingUrlPrefix: String = "https://shiprocket.co/tracking/",
    val contactPhone: String = "",
    val isDefault: Boolean = false,
    val isActive: Boolean = true
)

@Entity(tableName = "suppliers")
data class SupplierEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String,
    val city: String,
    val gstNumber: String = "",
    val notes: String = ""
)

@Entity(tableName = "wallet_transactions")
data class WalletTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val userName: String,
    val type: String, // CREDIT, DEBIT, COMMISSION, WITHDRAWAL, ORDER_PAY
    val amount: Double,
    val note: String,
    val status: String = "SUCCESS", // SUCCESS, PENDING
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "campaign_notifications")
data class CampaignNotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val discountOffer: String = "",
    val type: String = "PRODUCT", // PRODUCT or COLLECTION
    val targetName: String = "",
    val imageUri: String = "",
    val webNotificationOn: Boolean = true,
    val appNotificationOn: Boolean = true,
    val groupName: String = "",
    val groupUrl: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "campaign_groups")
data class CampaignGroupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val urlLink: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "activity_logs")
data class ActivityLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val detail: String,
    val category: String = "BUSINESS",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "store_settings")
data class StoreSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val storeName: String = "GYANVI DRESSES",
    val tagline: String = "Royal Ethnic, Designer Kurtis & Kids Couture",
    val phone: String = "+91 98765 43210",
    val whatsappNumber: String = "+91 98765 43210",
    val email: String = "care@gyanvidresses.shop",
    val address: String = "42 Textile Arcade, Ring Road, Surat, Gujarat 395002",
    val marqueeText: String = "FESTIVE SALE LIVE • Extra 20% OFF with code GYANVI20 • Free Shipping on Prepaid Orders • COD Available Across India",
    val testimonialsText: String = "\"Stunning zari embroidery and super fast delivery!\" - Priya S. | \"Best boutique collection for weddings.\" - Ananya M.",
    val storyTitle: String = "Bridal & Festive Runway 2026",
    val storyVideoLink: String = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
    val storyProductName: String = "Royal Crimson Banarasi Anarkali",
    val promotionText: String = "FLAT 20% OFF + FREE GIFT ON ORDERS ABOVE ₹1,999",
    val promotionActive: Boolean = true,
    val footerText: String = "© 2026 GYANVI DRESSES • Surat Textile Hub • Pan-India Express Delivery • 7-Day Easy Returns",
    // Order & Wallet Rules
    val codAllowed: Boolean = true,
    val codAdvanceType: String = "AMOUNT", // AMOUNT or PERCENT
    val codAdvanceValue: Double = 150.0,
    val prepaidDiscountType: String = "PERCENT", // AMOUNT or PERCENT
    val prepaidDiscountValue: Double = 5.0,
    val minWithdrawalLimit: Double = 200.0,
    val commissionPercent: Double = 8.0,
    // Payment Gateway
    val paymentGateway: String = "RAZORPAY", // RAZORPAY or PHONEPE
    val razorpayKey: String = "rzp_live_gyanvi_demo_key",
    val razorpaySecret: String = "rzp_secret_masked",
    val phonePeMerchantId: String = "GYANVIDRESSES_ONLINE",
    val merchantAccountNumber: String = "39481000284910",
    val accountType: String = "CURRENT", // CURRENT or SAVINGS
    // Step 1: Shipping
    val shiprocketUsername: String = "dispatch@gyanvidresses.shop",
    val shiprocketPassword: String = "••••••••",
    val shipmentType: String = "SHIPROCKET", // SHIPROCKET or CUSTOM_COURIER
    val defaultCourierName: String = "Shiprocket Express",
    // Step 2: Theme
    val themePreset: String = "ROYAL_MAROON", // ROYAL_MAROON, EMERALD_SILK, MIDNIGHT_NAVY, ROSE_TERRACOTTA
    val darkModeEnabled: Boolean = false,
    val compactCards: Boolean = false,
    // Step 3: Notification
    val authNotificationOn: Boolean = true,
    val smsServiceOn: Boolean = true,
    val verificationProvider: String = "MSG91", // FIREBASE, MSG91, INTERAKT, MSGSSA
    val interaktConnected: Boolean = true,
    val interaktApiKey: String = "interakt_live_9921_gyanvi",
    // Step 4: SMS Service
    val smsBalance: Int = 2500,
    val smsUnitPrice: Double = 0.25,
    // Step 5: Marketing
    val facebookPixelCode: String = "<!-- Facebook Pixel Code -->\n<script>fbq('init', '149283746501928'); fbq('track', 'PageView');</script>",
    // App & Website Separate Links
    val appUrlLink: String = DEFAULT_SHARED_APP_URL,
    val appDeepLink: String = "gyanvidresses://shop",
    val websiteUrl: String = "https://gyanvidresses.shop",
    val adminPortalUrl: String = "https://admin.gyanvidresses.shop",
    // Business Biodata, Policies & CMS Extensions
    val ownerName: String = "Amit Kumar Patwa",
    val gstNumber: String = "24AABCG1234F1Z5",
    val panNumber: String = "AABCG1234F",
    val regNumber: String = "UDYAM-GJ-22-0048192",
    val workingHours: String = "Mon-Sat 9:30 AM - 8:30 PM IST",
    val returnAddress: String = "Return Desk, 42 Textile Arcade, Ring Road, Surat 395002",
    val socialLinks: String = "Instagram: @gyanvidresses | Facebook: /gyanvidresses | YouTube: @gyanvidresses",
    val termsPolicy: String = "Orders are dispatched within 24 hours. Custom stitched items follow boutique guidelines.",
    val privacyPolicy: String = "Buyer PII, phone, and addresses are encrypted and isolated per account.",
    val refundPolicy: String = "7-day easy return and instant wallet/source refund within 48 business hours.",
    val shippingPolicy: String = "Free shipping on prepaid orders. COD advance applies on select items.",
    val logoUri: String = "drawable:img_gyanvi_logo",
    val maintenanceMode: Boolean = false,
    val district: String = "Surat",
    val businessCategory: String = "Multi-Vendor Fashion & Ethnic Wear Marketplace",
    val websiteTitle: String = "GYANVI DRESSES — India's Multi-Vendor Fashion Store",
    val aboutUsText: String = "GYANVI DRESSES connects boutique artisans and sellers across India with verified quality, GST invoicing, and pan-India courier tracking.",
    val seoDescription: String = "Shop Women, Men, Girls, Boys, Kids Couture, Footwear & Accessories at GYANVI DRESSES."
)

@Entity(tableName = "wishlists")
data class WishlistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val productId: Long,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "shared_products")
data class SharedProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val productId: Long,
    val productName: String,
    val productImageUri: String,
    val productPrice: Double,
    val channel: String = "WhatsApp",
    val sharedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "followed_shops")
data class FollowedShopEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val shopName: String,
    val city: String,
    val specialty: String,
    val rating: Double = 4.8,
    val followersCount: Int = 120,
    val isFollowing: Boolean = false,
    val entryType: String = "SHOP", // SHOP, PROFILE, FOLLOWER
    val followedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "refund_requests")
data class RefundRequestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val orderId: Long,
    val orderCode: String,
    val amount: Double,
    val reason: String,
    val status: String = "PROCESSED",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "viewed_products")
data class ViewedProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val productId: Long,
    val productName: String,
    val productImageUri: String,
    val productPrice: Double,
    val viewedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "invite_contacts")
data class InviteContactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val contactName: String,
    val phoneNumber: String,
    val invited: Boolean = false,
    val invitedAt: Long = 0L
)

@Entity(tableName = "price_history")
data class PriceHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val productId: Long,
    val productName: String,
    val oldPrice: Double,
    val newPrice: Double,
    val oldStrikePrice: Double,
    val newStrikePrice: Double,
    val reason: String,
    val changedBy: String = "Admin",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "delivery_addresses")
data class DeliveryAddressEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val label: String = "Home",
    val recipientName: String,
    val phone: String,
    val street: String,
    val city: String,
    val state: String,
    val pincode: String,
    val isDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_payment_methods")
data class SavedPaymentMethodEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val methodType: String = "UPI", // UPI or CARD (masked last4 only)
    val label: String,
    val maskedHandle: String,
    val brand: String = "UPI",
    val isDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "seller_profiles")
data class SellerProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long = 0L,
    val sellerName: String,
    val storeName: String,
    val phone: String,
    val email: String = "",
    val gstNumber: String = "",
    val panNumber: String = "",
    val address: String = "",
    val city: String = "Surat",
    val bankAccountNo: String = "",
    val bankIfsc: String = "",
    val upiId: String = "",
    val commissionPercent: Double = 8.0,
    val kycStatus: String = "PENDING", // PENDING, APPROVED, REJECTED
    val availableBalance: Double = 0.0,
    val pendingPayout: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "expense_entries")
data class ExpenseEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String = "LOGISTICS", // LOGISTICS, PACKAGING, MARKETING, SALARIES, INVENTORY
    val amount: Double,
    val gstInputCredit: Double = 0.0,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "support_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val senderName: String,
    val senderRole: String = "BUYER", // BUYER or SUPPORT
    val subject: String = "Order Help",
    val message: String,
    val ticketStatus: String = "OPEN", // OPEN, REPLIED, RESOLVED
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "order_tracking_events")
data class OrderTrackingEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderId: Long,
    val stageNumber: Int,
    val stageTitle: String,
    val locationText: String,
    val lat: Double = 21.1702,
    val lng: Double = 72.8311,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "product_return_tickets")
data class ProductReturnTicketEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ticketNumber: String,
    val userId: Long,
    val customerName: String,
    val customerPhone: String,
    val orderId: Long = 0L,
    val orderCode: String = "OTHER",
    val productSummary: String,
    val serviceType: String = "RETURN_REFUND", // RETURN_REFUND, CUSTOMER_RETURN_SERVICE, SIZE_EXCHANGE, DEFECTIVE_ITEM, OTHER
    val returnReason: String,
    val otherOptionDetails: String = "",
    val trackingNumber: String = "",
    val awbNumber: String = "",
    val courierName: String = "Shiprocket Reverse",
    val pickupAddress: String = "",
    val imageUris: String = "", // pipe-separated persisted image URIs
    val videoUris: String = "", // pipe-separated persisted video URIs / URLs
    val ticketStatus: String = "OPEN", // OPEN, PICKUP_SCHEDULED, IN_TRANSIT, QC_PASSED, RESOLVED, REJECTED
    val supportReply: String = "",
    val refundAmount: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "seller_return_claims")
data class SellerReturnClaimEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val claimNumber: String,
    val sellerId: Long = 1L,
    val userId: Long,
    val issueCategory: String = "Returns/RTO & Exchange",
    val issueTitle: String,
    val description: String,
    val callbackPhone: String,
    val orderId: Long = 0L,
    val orderCode: String = "OTHER",
    val productName: String = "",
    val categoryName: String = "",
    val trackingNumber: String = "",
    val awbNumber: String = "",
    val courierName: String = "Shiprocket Express",
    val returnType: String = "CUSTOMER_RETURN", // CUSTOMER_RETURN, RTO, EXCHANGE, RETURNLESS_REFUND
    val rtoStatus: String = "IN_TRANSIT", // IN_TRANSIT, OUT_FOR_DELIVERY, DELIVERED, LOST, NO_RETURN_NO_CHARGE, DISPOSED
    val weightGrams: Int = 450,
    val reverseShippingCharge: Double = 157.0,
    val otherDetails: String = "",
    val imageUris: String = "",
    val videoUris: String = "",
    val claimStatus: String = "OPEN", // OPEN, UNDER_REVIEW, APPROVED, COMPENSATED, REJECTED
    val compensationAmount: Double = 0.0,
    val adminReply: String = "",
    val helpfulVote: String = "", // "", "YES", "NO"
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class ReverseShippingSlab(
    val weightLabel: String,
    val minGrams: Int,
    val maxGrams: Int,
    val chargeInr: Int,
    val gstIncludedNote: String = "Incl. GST & Logistics Fee"
)

val REVERSE_SHIPPING_RATE_CARD = listOf(
    ReverseShippingSlab("Upto 500gm", 0, 500, 157),
    ReverseShippingSlab("501-1000gm", 501, 1000, 175),
    ReverseShippingSlab("1001-1500gm", 1001, 1500, 218),
    ReverseShippingSlab("1501-2000gm", 1501, 2000, 260),
    ReverseShippingSlab("2001-2500gm", 2001, 2500, 305),
    ReverseShippingSlab("2500gm+", 2501, Int.MAX_VALUE, 350, "₹350 + ₹45 per extra 500gm (Incl. GST)")
)

fun calculateReverseShippingCharge(weightGrams: Int): Double {
    val g = weightGrams.coerceAtLeast(100)
    return when {
        g <= 500 -> 157.0
        g <= 1000 -> 175.0
        g <= 1500 -> 218.0
        g <= 2000 -> 260.0
        g <= 2500 -> 305.0
        else -> {
            val extraSlabs = ((g - 2500 + 499) / 500)
            350.0 + extraSlabs * 45.0
        }
    }
}


