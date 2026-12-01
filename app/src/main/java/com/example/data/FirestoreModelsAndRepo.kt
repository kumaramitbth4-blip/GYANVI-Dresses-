package com.example.data

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

object FirebaseAuthManager {

    fun isFirebaseAvailable(context: Context): Boolean {
        return runCatching {
            if (FirebaseApp.getApps(context.applicationContext).isEmpty()) {
                FirebaseApp.initializeApp(context.applicationContext) != null
            } else {
                true
            }
        }.getOrDefault(false)
    }

    fun authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
        val auth = Firebase.auth
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        trySend(auth.currentUser)
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    fun attemptAutoSignIn(
        context: Context,
        credentialManager: CredentialManager,
        onAuthSuccess: (FirebaseUser) -> Unit,
        onUnauthenticated: () -> Unit,
        scope: CoroutineScope
    ) {
        if (!isFirebaseAvailable(context)) {
            onUnauthenticated()
            return
        }
        val existing = Firebase.auth.currentUser
        if (existing != null) {
            onAuthSuccess(existing)
            return
        }
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            onUnauthenticated()
            return
        }
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()
        scope.launch {
            try {
                val cred = credentialManager.getCredential(context, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    val result = Firebase.auth.signInWithCredential(
                        GoogleAuthProvider.getCredential(token, null)
                    ).await()
                    val signedIn = result.user
                    if (signedIn != null) onAuthSuccess(signedIn) else onUnauthenticated()
                } else {
                    onUnauthenticated()
                }
            } catch (_: Exception) {
                onUnauthenticated()
            }
        }
    }

    fun onGoogleSignInClicked(
        context: Context,
        credentialManager: CredentialManager,
        onAuthSuccess: (FirebaseUser) -> Unit,
        onAuthError: (String) -> Unit,
        scope: CoroutineScope,
        onAuthCancelled: () -> Unit = {}
    ) {
        if (!isFirebaseAvailable(context)) {
            onAuthError("Firebase is not initialized on this device.")
            return
        }
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            onAuthError("Google Sign-In configuration missing: default_web_client_id not found")
            return
        }
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()
        scope.launch {
            try {
                val activity = context as? Activity
                val cred = if (activity != null) {
                    credentialManager.getCredential(activity, request).credential
                } else {
                    credentialManager.getCredential(context, request).credential
                }
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    val result = Firebase.auth.signInWithCredential(
                        GoogleAuthProvider.getCredential(token, null)
                    ).await()
                    val user = result.user
                    if (user != null) onAuthSuccess(user) else onAuthError("Google authentication failed")
                } else {
                    onAuthError("Unexpected credential type")
                }
            } catch (e: GetCredentialCancellationException) {
                Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
                onAuthCancelled()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("Auth", "Google Sign-In failed", e)
                onAuthError(e.localizedMessage ?: "Sign in failed")
            }
        }
    }

    fun signOut(
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onSignOutComplete: () -> Unit = {}
    ) {
        scope.launch {
            withContext(NonCancellable) {
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w("Auth", "Failed to clear credential state: ${e.message}")
                } finally {
                    runCatching { Firebase.auth.signOut() }
                    onSignOutComplete()
                }
            }
        }
    }
}

// ---- Type-Safe Cloud Firestore Models (No @DocumentId `id` in write maps, no `is`-prefixed Booleans) ----

@Keep
@IgnoreExtraProperties
data class FsUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val role: String = "CUSTOMER",
    val staffRole: String = "",
    val walletBalance: Double = 0.0,
    val commissionBalance: Double = 0.0,
    val dob: String = "",
    val gender: String = "Female",
    val preferredLanguage: String = "English",
    val blockedAccount: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsDeliveryAddress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val label: String = "Home",
    val recipientName: String = "",
    val phone: String = "",
    val street: String = "",
    val city: String = "",
    val state: String = "",
    val pincode: String = "",
    val defaultAddress: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsPaymentMethod(
    @DocumentId val id: String = "",
    val userId: String = "",
    val methodType: String = "UPI",
    val label: String = "",
    val maskedHandle: String = "",
    val brand: String = "UPI",
    val defaultMethod: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsOrderRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderCode: String = "",
    val sellerUid: String = "",
    val deliveryUid: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val addressLine: String = "",
    val itemsSummary: String = "",
    val totalQty: Long = 1L,
    val subtotal: Double = 0.0,
    val gstAmount: Double = 0.0,
    val totalPayable: Double = 0.0,
    val paymentMode: String = "PREPAID",
    val orderStatus: String = "PENDING",
    val trackingStage12: Long = 1L,
    val courierName: String = "Shiprocket Express",
    val awbNumber: String = "",
    val deliveryOtp: String = "",
    val liveLat: Double = 21.1702,
    val liveLng: Double = 72.8311,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsSupportMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val senderName: String = "",
    val senderRole: String = "BUYER",
    val subject: String = "",
    val message: String = "",
    val ticketStatus: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsProductItem(
    @DocumentId val id: String = "",
    val sellerUid: String = "",
    val sellerName: String = "",
    val name: String = "",
    val categoryName: String = "",
    val subcategoryName: String = "",
    val collectionName: String = "",
    val description: String = "",
    val sku: String = "",
    val hsnCode: String = "6204",
    val price: Double = 0.0,
    val strikePrice: Double = 0.0,
    val costPrice: Double = 0.0,
    val gstPercent: Double = 5.0,
    val stockQty: Long = 0L,
    val approvalStatus: String = "PENDING",
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsSellerProfile(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val sellerName: String = "",
    val storeName: String = "",
    val phone: String = "",
    val email: String = "",
    val gstNumber: String = "",
    val panNumber: String = "",
    val city: String = "",
    val upiId: String = "",
    val bankAccountLast4: String = "",
    val commissionPercent: Double = 8.0,
    val kycStatus: String = "PENDING",
    val availableBalance: Double = 0.0,
    val pendingPayout: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsPriceHistory(
    @DocumentId val id: String = "",
    val sellerUid: String = "",
    val productId: String = "",
    val productName: String = "",
    val oldPrice: Double = 0.0,
    val newPrice: Double = 0.0,
    val oldStrikePrice: Double = 0.0,
    val newStrikePrice: Double = 0.0,
    val reason: String = "",
    val changedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsExpenseEntry(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = "",
    val amount: Double = 0.0,
    val gstInputCredit: Double = 0.0,
    val note: String = "",
    val recordedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsStoreConfig(
    @DocumentId val id: String = "",
    val storeName: String = "GYANVI DRESSES",
    val ownerName: String = "",
    val tagline: String = "",
    val phone: String = "",
    val whatsappNumber: String = "",
    val email: String = "",
    val address: String = "",
    val gstNumber: String = "",
    val panNumber: String = "",
    val regNumber: String = "",
    val workingHours: String = "",
    val returnAddress: String = "",
    val socialLinks: String = "",
    val maintenanceMode: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsDeliveryTask(
    @DocumentId val id: String = "",
    val orderCode: String = "",
    val buyerUid: String = "",
    val deliveryUid: String = "",
    val customerName: String = "",
    val city: String = "",
    val pincode: String = "",
    val orderStatus: String = "PENDING",
    val trackingStage12: Long = 1L,
    val liveLat: Double = 21.1702,
    val liveLng: Double = 72.8311,
    val deliveryOtp: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

class FirestoreSyncRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    private fun <T> Flow<T>.unwrapFirestoreError(operationType: OperationType, path: String, expectedUid: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val ex = firestoreError ?: (error as? Exception)
            if (ex != null && auth.currentUser?.uid == expectedUid) {
                handleFirestoreError(ex, operationType, path)
            }
            throw error
        }

    fun observeProducts(): Flow<List<FsProductItem>> = flow {
        val uid = requireUserId()
        val path = "products"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap -> snap.toObjects(FsProductItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .unwrapFirestoreError(OperationType.LIST, path, uid)
        )
    }

    fun observeUserOrders(userId: String): Flow<List<FsOrderRecord>> = flow {
        val uid = requireUserId()
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId/orders"
        emitAll(
            db.collection("users").document(userId).collection("orders")
                .snapshots()
                .map { snap -> snap.toObjects(FsOrderRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .unwrapFirestoreError(OperationType.LIST, path, uid)
        )
    }

    fun observeUserAddresses(userId: String): Flow<List<FsDeliveryAddress>> = flow {
        val uid = requireUserId()
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId/addresses"
        emitAll(
            db.collection("users").document(userId).collection("addresses")
                .snapshots()
                .map { snap -> snap.toObjects(FsDeliveryAddress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .unwrapFirestoreError(OperationType.LIST, path, uid)
        )
    }

    fun observeSupportMessages(userId: String): Flow<List<FsSupportMessage>> = flow {
        val uid = requireUserId()
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId/support_messages"
        emitAll(
            db.collection("users").document(userId).collection("support_messages")
                .snapshots()
                .map { snap -> snap.toObjects(FsSupportMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .unwrapFirestoreError(OperationType.LIST, path, uid)
        )
    }

    fun observeMySellerProfiles(): Flow<List<FsSellerProfile>> = flow {
        val uid = requireUserId()
        val path = "seller_profiles"
        emitAll(
            db.collection(path)
                .whereEqualTo("ownerUid", uid)
                .snapshots()
                .map { snap -> snap.toObjects(FsSellerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .unwrapFirestoreError(OperationType.LIST, path, uid)
        )
    }

    fun observeMyDeliveryTasks(): Flow<List<FsDeliveryTask>> = flow {
        val uid = requireUserId()
        val path = "delivery_tasks"
        emitAll(
            db.collection(path)
                .whereEqualTo("deliveryUid", uid)
                .snapshots()
                .map { snap -> snap.toObjects(FsDeliveryTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .unwrapFirestoreError(OperationType.LIST, path, uid)
        )
    }

    suspend fun upsertUserProfile(user: UserEntity): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "name" to user.name.ifBlank { "Gyanvi User" }.take(80),
                    "phone" to user.phone.take(20),
                    "email" to user.email.take(120),
                    "role" to "CUSTOMER",
                    "staffRole" to "",
                    "walletBalance" to user.walletBalance.coerceAtLeast(0.0),
                    "commissionBalance" to user.commissionBalance.coerceAtLeast(0.0),
                    "dob" to user.dob.take(30),
                    "gender" to user.gender.take(20),
                    "preferredLanguage" to user.preferredLanguage.take(40),
                    "blockedAccount" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "name" to user.name.ifBlank { "Gyanvi User" }.take(80),
                        "phone" to user.phone.take(20),
                        "email" to user.email.take(120),
                        "dob" to user.dob.take(30),
                        "gender" to user.gender.take(20),
                        "preferredLanguage" to user.preferredLanguage.take(40),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncAddress(address: DeliveryAddressEntity): Result<Unit> {
        var docPath = "users/unauthenticated/addresses"
        return try {
            val uid = requireUserId()
            val docId = "addr_${address.id}"
            val docRef = db.collection("users").document(uid).collection("addresses").document(docId)
            docPath = docRef.path
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "label" to address.label.ifBlank { "Home" }.take(40),
                    "recipientName" to address.recipientName.ifBlank { "Buyer" }.take(80),
                    "phone" to address.phone.ifBlank { "9800000000" }.take(20),
                    "street" to address.street.ifBlank { "Address" }.take(250),
                    "city" to address.city.ifBlank { "Surat" }.take(60),
                    "state" to address.state.ifBlank { "Gujarat" }.take(60),
                    "pincode" to address.pincode.ifBlank { "395002" }.take(12),
                    "defaultAddress" to address.isDefault,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "label" to address.label.ifBlank { "Home" }.take(40),
                        "recipientName" to address.recipientName.ifBlank { "Buyer" }.take(80),
                        "phone" to address.phone.ifBlank { "9800000000" }.take(20),
                        "street" to address.street.ifBlank { "Address" }.take(250),
                        "city" to address.city.ifBlank { "Surat" }.take(60),
                        "state" to address.state.ifBlank { "Gujarat" }.take(60),
                        "pincode" to address.pincode.ifBlank { "395002" }.take(12),
                        "defaultAddress" to address.isDefault,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncPaymentMethod(method: SavedPaymentMethodEntity): Result<Unit> {
        var docPath = "users/unauthenticated/payment_methods"
        return try {
            val uid = requireUserId()
            val docId = "pm_${method.id}"
            val docRef = db.collection("users").document(uid).collection("payment_methods").document(docId)
            docPath = docRef.path
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "methodType" to if (method.methodType == "CARD") "CARD" else "UPI",
                        "label" to method.label.ifBlank { "Payment" }.take(50),
                        "maskedHandle" to method.maskedHandle.ifBlank { "upi@bank" }.take(50),
                        "brand" to method.brand.take(30),
                        "defaultMethod" to method.isDefault,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "label" to method.label.ifBlank { "Payment" }.take(50),
                        "maskedHandle" to method.maskedHandle.ifBlank { "upi@bank" }.take(50),
                        "brand" to method.brand.take(30),
                        "defaultMethod" to method.isDefault,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncOrder(order: OrderEntity): Result<Unit> {
        var docPath = "users/unauthenticated/orders"
        return try {
            val uid = requireUserId()
            val docId = order.orderCode.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            val docRef = db.collection("users").document(uid).collection("orders").document(docId)
            docPath = docRef.path
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "orderCode" to order.orderCode.take(40),
                        "sellerUid" to uid,
                        "deliveryUid" to uid,
                        "customerName" to order.customerName.ifBlank { "Customer" }.take(80),
                        "customerPhone" to order.customerPhone.ifBlank { "9800000000" }.take(20),
                        "addressLine" to "${order.address}, ${order.city}, ${order.state} - ${order.pincode}".take(300),
                        "itemsSummary" to order.itemsSummary.ifBlank { "Dress Order" }.take(1000),
                        "totalQty" to order.totalQty.coerceAtLeast(1).toLong(),
                        "subtotal" to order.subtotal.coerceAtLeast(0.0),
                        "gstAmount" to order.gstAmount.coerceAtLeast(0.0),
                        "totalPayable" to order.totalPayable.coerceAtLeast(0.0),
                        "paymentMode" to order.paymentMode.take(20),
                        "orderStatus" to "PENDING",
                        "trackingStage12" to 1L,
                        "courierName" to order.courierName.take(80),
                        "awbNumber" to order.awbNumber.take(60),
                        "deliveryOtp" to order.deliveryOtp.take(10),
                        "liveLat" to order.liveLat.coerceIn(-90.0, 90.0),
                        "liveLng" to order.liveLng.coerceIn(-180.0, 180.0),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncSupportMessage(msg: ChatMessageEntity): Result<Unit> {
        var docPath = "users/unauthenticated/support_messages"
        return try {
            val uid = requireUserId()
            val docId = "msg_${msg.id.coerceAtLeast(1L)}_${msg.createdAt}"
            val docRef = db.collection("users").document(uid).collection("support_messages").document(docId)
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "senderName" to msg.senderName.ifBlank { "Buyer" }.take(80),
                    "senderRole" to msg.senderRole.ifBlank { "BUYER" }.take(30),
                    "subject" to msg.subject.ifBlank { "Support" }.take(120),
                    "message" to msg.message.ifBlank { "Message" }.take(1500),
                    "ticketStatus" to msg.ticketStatus.take(20),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncSellerProfile(seller: SellerProfileEntity): Result<Unit> {
        var docPath = "seller_profiles/unauthenticated"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("seller_profiles").document(uid)
            docPath = docRef.path
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "ownerUid" to uid,
                        "sellerName" to seller.sellerName.ifBlank { "Seller" }.take(80),
                        "storeName" to seller.storeName.ifBlank { "Seller Store" }.take(100),
                        "phone" to seller.phone.ifBlank { "9800000000" }.take(20),
                        "email" to seller.email.take(120),
                        "gstNumber" to seller.gstNumber.take(30),
                        "panNumber" to seller.panNumber.take(20),
                        "city" to seller.city.take(80),
                        "upiId" to seller.upiId.take(80),
                        "bankAccountLast4" to seller.bankAccountNo.takeLast(4),
                        "commissionPercent" to seller.commissionPercent.coerceIn(0.0, 50.0),
                        "kycStatus" to "PENDING",
                        "availableBalance" to 0.0,
                        "pendingPayout" to 0.0,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "sellerName" to seller.sellerName.ifBlank { "Seller" }.take(80),
                        "storeName" to seller.storeName.ifBlank { "Seller Store" }.take(100),
                        "phone" to seller.phone.ifBlank { "9800000000" }.take(20),
                        "email" to seller.email.take(120),
                        "gstNumber" to seller.gstNumber.take(30),
                        "panNumber" to seller.panNumber.take(20),
                        "city" to seller.city.take(80),
                        "upiId" to seller.upiId.take(80),
                        "bankAccountLast4" to seller.bankAccountNo.takeLast(4),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncProduct(product: ProductEntity): Result<Unit> {
        var docPath = "products"
        return try {
            val uid = requireUserId()
            val docId = "prod_${product.id.coerceAtLeast(1L)}"
            val docRef = db.collection("products").document(docId)
            docPath = docRef.path
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "sellerUid" to uid,
                        "sellerName" to product.sellerName.ifBlank { "GYANVI DRESSES" }.take(100),
                        "name" to product.name.ifBlank { "Product" }.take(150),
                        "categoryName" to product.categoryName.ifBlank { "WOMEN" }.take(80),
                        "subcategoryName" to product.subcategoryName.take(80),
                        "collectionName" to product.collectionName.take(80),
                        "description" to product.description.take(2000),
                        "sku" to product.sku.take(60),
                        "hsnCode" to product.hsnCode.take(30),
                        "price" to product.price.coerceAtLeast(0.0),
                        "strikePrice" to product.strikePrice.coerceAtLeast(0.0),
                        "costPrice" to product.costPrice.coerceAtLeast(0.0),
                        "gstPercent" to product.gstPercent.coerceIn(0.0, 28.0),
                        "stockQty" to product.stockQty.coerceAtLeast(0).toLong(),
                        "approvalStatus" to "PENDING",
                        "status" to product.status.ifBlank { "ACTIVE" },
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "name" to product.name.ifBlank { "Product" }.take(150),
                        "categoryName" to product.categoryName.ifBlank { "WOMEN" }.take(80),
                        "subcategoryName" to product.subcategoryName.take(80),
                        "collectionName" to product.collectionName.take(80),
                        "description" to product.description.take(2000),
                        "sku" to product.sku.take(60),
                        "hsnCode" to product.hsnCode.take(30),
                        "price" to product.price.coerceAtLeast(0.0),
                        "strikePrice" to product.strikePrice.coerceAtLeast(0.0),
                        "costPrice" to product.costPrice.coerceAtLeast(0.0),
                        "gstPercent" to product.gstPercent.coerceIn(0.0, 28.0),
                        "stockQty" to product.stockQty.coerceAtLeast(0).toLong(),
                        "status" to product.status.ifBlank { "ACTIVE" },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncPriceHistory(entry: PriceHistoryEntity): Result<Unit> {
        var docPath = "price_history"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("price_history").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "sellerUid" to uid,
                    "productId" to "prod_${entry.productId}",
                    "productName" to entry.productName.ifBlank { "Product" }.take(150),
                    "oldPrice" to entry.oldPrice.coerceAtLeast(0.0),
                    "newPrice" to entry.newPrice.coerceAtLeast(0.0),
                    "oldStrikePrice" to entry.oldStrikePrice.coerceAtLeast(0.0),
                    "newStrikePrice" to entry.newStrikePrice.coerceAtLeast(0.0),
                    "reason" to entry.reason.ifBlank { "Price Edit" }.take(120),
                    "changedBy" to entry.changedBy.ifBlank { "Admin" }.take(80),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncExpense(expense: ExpenseEntryEntity): Result<Unit> {
        var docPath = "expenses"
        return try {
            val uid = requireUserId()
            val docId = "exp_${expense.id.coerceAtLeast(1L)}"
            val docRef = db.collection("expenses").document(docId)
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "title" to expense.title.ifBlank { "Expense" }.take(120),
                    "category" to expense.category.ifBlank { "OPERATIONS" }.take(60),
                    "amount" to expense.amount.coerceAtLeast(0.0),
                    "gstInputCredit" to expense.gstInputCredit.coerceAtLeast(0.0),
                    "note" to expense.note.take(400),
                    "recordedByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncStoreConfig(settings: StoreSettingsEntity): Result<Unit> {
        var docPath = "store_config/primary"
        return try {
            requireUserId()
            val docRef = db.collection("store_config").document("primary")
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "storeName" to settings.storeName.ifBlank { "GYANVI DRESSES" }.take(100),
                    "ownerName" to settings.ownerName.ifBlank { "Amit Kumar Patwa" }.take(100),
                    "tagline" to settings.tagline.take(200),
                    "phone" to settings.phone.ifBlank { "+91 98765 43210" }.take(30),
                    "whatsappNumber" to settings.whatsappNumber.take(30),
                    "email" to settings.email.take(120),
                    "address" to settings.address.take(300),
                    "gstNumber" to settings.gstNumber.take(30),
                    "panNumber" to settings.panNumber.take(20),
                    "regNumber" to settings.regNumber.take(50),
                    "workingHours" to settings.workingHours.take(100),
                    "returnAddress" to settings.returnAddress.take(300),
                    "socialLinks" to settings.socialLinks.take(400),
                    "maintenanceMode" to settings.maintenanceMode,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
