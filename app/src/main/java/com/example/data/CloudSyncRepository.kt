package com.example.data

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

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
    if (com.example.BuildConfig.DEBUG) {
        Log.e("FirestoreError", "Firestore Error: $jsonString")
    }
    return jsonString
}

@Keep
@IgnoreExtraProperties
data class CloudCatalogItem(
    @DocumentId val docId: String = "",
    val ownerId: String = "",
    val partNumber: String = "",
    val normalizedKey: String = "",
    val title: String = "",
    val category: String = "",
    val packageType: String = "",
    val specs: String = "",
    val equivalentPart: String = "",
    val qualityTag: String = "",
    val pricePkr: Long = 0L,
    val stockQty: Long = 0L,
    val stockAvailable: Boolean = true,
    val keywords: String = "",
    val approvalStatus: String = ApprovalStatus.PENDING.name,
    val submittedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudOrderSummary(
    @DocumentId val docId: String = "",
    val orderCode: String = "",
    val ownerId: String = "",
    val city: String = "",
    val area: String = "",
    val paymentMethod: String = "",
    val itemCount: Long = 0L,
    val subtotalPkr: Long = 0L,
    val deliveryFeePkr: Long = 0L,
    val totalPkr: Long = 0L,
    val mughalCoinsEarned: Long = 0L,
    val status: String = OrderStatus.PENDING.name,
    val parchaOrder: Boolean = false,
    val acceptedByUid: String = "",
    val acceptedByPartnerName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudUserProfile(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val displayName: String = "",
    val preferredCity: String = "Karachi",
    val mughalCoins: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudStoreConfig(
    @DocumentId val docId: String = "public",
    val partnerCommissionPercent: Long = 0L,
    val fallbackTimeoutMinutes: Long = 15L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudStoreOrder(
    @DocumentId val docId: String = "",
    val orderCode: String = "",
    val ownerId: String = "",
    val customerName: String = "",
    val city: String = "",
    val area: String = "",
    val addressSummary: String = "",
    val paymentMethod: String = "",
    val itemsJson: String = "[]",
    val itemCount: Long = 0L,
    val subtotalPkr: Long = 0L,
    val deliveryFeePkr: Long = 0L,
    val totalPkr: Long = 0L,
    val commissionPercent: Long = 0L,
    val dispatchStatus: String = DispatchStatus.BROADCAST_OPEN.name,
    val assignedPartnerId: String? = null,
    val assignedPartnerName: String? = null,
    val deliveryNote: String = "",
    val ignoredByPartnerIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudPartnerRestockOrder(
    @DocumentId val docId: String = "",
    val restockCode: String = "",
    val partnerUid: String = "",
    val partnerId: String = "",
    val partnerShopName: String = "",
    val partnerCity: String = "",
    val itemsJson: String = "[]",
    val subtotalPkr: Long = 0L,
    val discountPercent: Long = 0L,
    val totalPkr: Long = 0L,
    val status: String = RestockStatus.PENDING.name,
    val courierName: String = "",
    val bilteeTracking: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudPartnerAccount(
    @DocumentId val docId: String = "",
    val partnerId: String = "",
    val shopName: String = "",
    val ownerName: String = "",
    val city: String = "Karachi",
    val phone: String = "",
    val passwordHash: String = "",
    val rating: Double = 4.9,
    val strikes: Long = 0L,
    val isActive: Boolean = true,
    val canAcceptOrders: Boolean = true,
    val canBookRestock: Boolean = true,
    val totalCommissionOwedPkr: Double = 0.0,
    val totalOrdersAccepted: Long = 0L,
    val totalSalesPkr: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

class CloudSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "User must be signed in with Google before accessing cloud data." }
        return uid
    }

    private fun safeDocId(raw: String): String {
        return raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(100).ifBlank { "doc_item" }
    }

    suspend fun ensureUserProfile(displayName: String, city: String, localCoins: Int): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val cleanName = SecurityHelper.sanitizeText(displayName, 80).ifBlank { "Mart User" }
                val cleanCity = SecurityHelper.sanitizeText(city, 50).ifBlank { "Karachi" }
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to cleanName,
                        "preferredCity" to cleanCity,
                        "mughalCoins" to localCoins.coerceAtLeast(0).toLong(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePreferredCity(city: String): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "preferredCity" to SecurityHelper.sanitizeText(city, 50).ifBlank { "Karachi" },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /** Aligned with firestore.rules: queries only APPROVED public catalog items. */
    fun observeApprovedCatalogItems(): Flow<List<CloudCatalogItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("catalog_items")
                .whereEqualTo("approvalStatus", ApprovalStatus.APPROVED.name)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CloudCatalogItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, "catalog_items")
                    }
                    throw error
                }
        )
    }

    /** Aligned with firestore.rules: queries only the signed-in user's own orders. */
    fun observeMyOrders(): Flow<List<CloudOrderSummary>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("orders")
                .whereEqualTo("ownerId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CloudOrderSummary::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, "orders")
                    }
                    throw error
                }
        )
    }

    suspend fun syncCatalogItem(component: ComponentEntity, approveImmediately: Boolean): Result<String> {
        var path = "catalog_items"
        return try {
            val uid = requireUserId()
            val docId = safeDocId(component.normalizedKey)
            val docRef = db.collection("catalog_items").document(docId)
            path = docRef.path
            val status = if (approveImmediately) ApprovalStatus.APPROVED.name else ApprovalStatus.PENDING.name
            val payload = mapOf(
                "ownerId" to uid,
                "partNumber" to SecurityHelper.sanitizeText(component.partNumber, 60).ifBlank { "PART" },
                "normalizedKey" to SecurityHelper.sanitizeText(component.normalizedKey, 60).ifBlank { docId },
                "title" to SecurityHelper.sanitizeText(component.title, 120).ifBlank { component.partNumber.take(120) },
                "category" to SecurityHelper.sanitizeText(component.category, 60).ifBlank { MartConstants.CATEGORIES.first() },
                "packageType" to SecurityHelper.sanitizeText(component.packageType, 40).ifBlank { "Standard" },
                "specs" to SecurityHelper.sanitizeText(component.specs, 200),
                "equivalentPart" to SecurityHelper.sanitizeText(component.equivalentPart, 120),
                "qualityTag" to SecurityHelper.sanitizeText(component.qualityTag, 40).ifBlank { "Brand New Original" },
                "pricePkr" to component.pricePkr.coerceIn(1, 10_000_000).toLong(),
                "stockQty" to component.stockQty.coerceIn(0, 1_000_000).toLong(),
                "stockAvailable" to component.inStock,
                "keywords" to SecurityHelper.sanitizeText(component.keywords, 250),
                "approvalStatus" to status,
                "submittedBy" to SecurityHelper.sanitizeText(component.submittedBy, 100).ifBlank { "Mart User" },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /** Syncs Owner price, stock, or approval changes immediately to Firestore (creates doc if missing). */
    suspend fun syncCatalogItemUpdate(component: ComponentEntity): Result<Unit> {
        val docId = safeDocId(component.normalizedKey.ifBlank { SecurityHelper.normalizePartKey(component.partNumber) })
        val path = "catalog_items/$docId"
        return try {
            requireUserId()
            val ref = db.collection("catalog_items").document(docId)
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "pricePkr" to component.pricePkr.coerceIn(1, 10_000_000).toLong(),
                        "stockQty" to component.stockQty.coerceIn(0, 1_000_000).toLong(),
                        "stockAvailable" to component.inStock,
                        "approvalStatus" to component.approvalStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                syncCatalogItem(
                    component = component,
                    approveImmediately = component.approvalStatus == ApprovalStatus.APPROVED.name
                ).getOrThrow()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /** Deletes a catalog item from Firestore (Owner/Admin only per firestore.rules). */
    suspend fun deleteCatalogItem(component: ComponentEntity): Result<Unit> {
        val docId = safeDocId(component.normalizedKey.ifBlank { SecurityHelper.normalizePartKey(component.partNumber) })
        val path = "catalog_items/$docId"
        return try {
            requireUserId()
            db.collection("catalog_items").document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun syncOrderWithPrivateContact(order: CustomerOrderEntity): Result<Unit> {
        var path = "orders/${order.orderCode}"
        return try {
            val uid = requireUserId()
            val docId = safeDocId(order.orderCode)
            val orderRef = db.collection("orders").document(docId)
            val contactRef = orderRef.collection("private").document("contact")
            path = orderRef.path

            val summaryPayload = mapOf(
                "orderCode" to SecurityHelper.sanitizeText(order.orderCode, 32),
                "ownerId" to uid,
                "city" to SecurityHelper.sanitizeText(order.city, 50).ifBlank { "Karachi" },
                "area" to SecurityHelper.sanitizeText(order.area, 100).ifBlank { order.city },
                "paymentMethod" to SecurityHelper.sanitizeText(order.paymentMethod, 40).ifBlank { "Cash on Delivery" },
                "itemCount" to order.itemCount.coerceIn(1, 10_000).toLong(),
                "subtotalPkr" to order.subtotalPkr.coerceIn(0, 50_000_000).toLong(),
                "deliveryFeePkr" to order.deliveryFeePkr.coerceIn(0, 100_000).toLong(),
                "totalPkr" to order.totalPkr.coerceIn(0, 50_100_000).toLong(),
                "mughalCoinsEarned" to order.mughalCoinsEarned.coerceIn(0, 100_000).toLong(),
                "status" to OrderStatus.PENDING.name,
                "parchaOrder" to order.isParchaOrder,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val contactPayload = mapOf(
                "ownerId" to uid,
                "customerName" to SecurityHelper.sanitizeText(order.customerName, 100).ifBlank { "Customer" },
                "customerPhone" to SecurityHelper.sanitizeText(order.customerPhone, 20),
                "fullAddress" to SecurityHelper.sanitizeText(order.fullAddress, 300).ifBlank { order.city },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            db.runBatch { batch ->
                batch.set(orderRef, summaryPayload)
                batch.set(contactRef, contactPayload)
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun syncMissingPartRequest(req: MissingPartRequestEntity): Result<Unit> {
        var path = "missing_parts"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("missing_parts").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "ownerId" to uid,
                    "queryText" to SecurityHelper.sanitizeText(req.queryText, 120).ifBlank { "Unknown Part" },
                    "requestedByRole" to SecurityHelper.sanitizeText(req.requestedByRole, 40).ifBlank { "Customer" },
                    "requestedByName" to SecurityHelper.sanitizeText(req.requestedByName, 100).ifBlank { "Customer" },
                    "city" to SecurityHelper.sanitizeText(req.city, 50).ifBlank { "Karachi" },
                    "resolved" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Stage 2: Store Config (Configurable Commission Default 0% + Timeout) ---
    fun observeStoreConfig(): Flow<CloudStoreConfig> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("store_config").document("public")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(CloudStoreConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: CloudStoreConfig()
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, "store_config/public")
                    }
                    emit(CloudStoreConfig())
                }
        )
    }

    suspend fun updateStoreConfig(commissionPercent: Int, fallbackTimeoutMinutes: Int): Result<Unit> {
        val path = "store_config/public"
        return try {
            requireUserId()
            db.collection("store_config").document("public").set(
                mapOf(
                    "partnerCommissionPercent" to commissionPercent.coerceIn(0, 100).toLong(),
                    "fallbackTimeoutMinutes" to fallbackTimeoutMinutes.coerceIn(1, 240).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Stage 2: Real-Time Order Broadcast & Atomic Fulfillment Transactions ---
    fun observeStoreOrders(): Flow<List<CloudStoreOrder>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("store_orders")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CloudStoreOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, "store_orders")
                    }
                    throw error
                }
        )
    }

    suspend fun publishStoreOrder(order: CustomerOrderEntity, commissionPercent: Int): Result<Unit> {
        val docId = safeDocId(order.orderCode)
        val path = "store_orders/$docId"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "orderCode" to SecurityHelper.sanitizeText(order.orderCode, 32),
                "ownerId" to uid,
                "customerName" to SecurityHelper.sanitizeText(order.customerName, 100).ifBlank { "Customer" },
                "city" to SecurityHelper.sanitizeText(order.city, 50).ifBlank { "Karachi" },
                "area" to SecurityHelper.sanitizeText(order.area, 100).ifBlank { order.city },
                "addressSummary" to SecurityHelper.sanitizeText(order.fullAddress, 300).ifBlank { order.city },
                "paymentMethod" to SecurityHelper.sanitizeText(order.paymentMethod, 40).ifBlank { "Cash on Delivery" },
                "itemsJson" to order.itemsJson.take(4000),
                "itemCount" to order.itemCount.coerceIn(1, 10_000).toLong(),
                "subtotalPkr" to order.subtotalPkr.coerceIn(0, 50_000_000).toLong(),
                "deliveryFeePkr" to order.deliveryFeePkr.coerceIn(0, 100_000).toLong(),
                "totalPkr" to order.totalPkr.coerceIn(0, 50_100_000).toLong(),
                "commissionPercent" to commissionPercent.coerceIn(0, 100).toLong(),
                "dispatchStatus" to DispatchStatus.BROADCAST_OPEN.name,
                "assignedPartnerId" to null,
                "assignedPartnerName" to null,
                "deliveryNote" to "",
                "ignoredByPartnerIds" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("store_orders").document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /** Atomic Firestore Transaction: claims an order only if BROADCAST_OPEN. */
    suspend fun acceptOrderByPartner(
        orderCode: String,
        partnerUid: String,
        partnerName: String
    ): Result<Boolean> {
        val docId = safeDocId(orderCode)
        val path = "store_orders/$docId"
        return try {
            val uid = requireUserId()
            val effectiveUid = partnerUid.ifBlank { uid }
            val ref = db.collection("store_orders").document(docId)
            val won = db.runTransaction { txn ->
                val snap = txn.get(ref)
                if (!snap.exists()) return@runTransaction false
                val currentStatus = snap.getString("dispatchStatus") ?: return@runTransaction false
                if (currentStatus != DispatchStatus.BROADCAST_OPEN.name) return@runTransaction false
                txn.update(
                    ref,
                    mapOf(
                        "dispatchStatus" to DispatchStatus.CLAIMED_BY_PARTNER.name,
                        "assignedPartnerId" to effectiveUid,
                        "assignedPartnerName" to SecurityHelper.sanitizeText(partnerName, 100).ifBlank { "Partner" },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                true
            }.await()
            Result.success(won)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /** Hides the order strictly for the ignoring partner without affecting other partners. */
    suspend fun ignoreOrderByPartner(orderCode: String, partnerId: String): Result<Unit> {
        val docId = safeDocId(orderCode)
        val path = "store_orders/$docId"
        return try {
            requireUserId()
            val cleanId = SecurityHelper.sanitizeText(partnerId, 128)
            if (cleanId.isBlank()) return Result.success(Unit)
            db.collection("store_orders").document(docId).update(
                mapOf(
                    "ignoredByPartnerIds" to FieldValue.arrayUnion(cleanId),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /** Atomic Firestore Transaction: releases an accidentally accepted order back to BROADCAST_OPEN before packing. */
    suspend fun releaseOrderByPartner(orderCode: String, partnerUid: String): Result<Boolean> {
        val docId = safeDocId(orderCode)
        val path = "store_orders/$docId"
        return try {
            val uid = requireUserId()
            val effectiveUid = partnerUid.ifBlank { uid }
            val ref = db.collection("store_orders").document(docId)
            val released = db.runTransaction { txn ->
                val snap = txn.get(ref)
                if (!snap.exists()) return@runTransaction false
                val currentStatus = snap.getString("dispatchStatus") ?: return@runTransaction false
                val assignedId = snap.getString("assignedPartnerId") ?: return@runTransaction false
                if (currentStatus != DispatchStatus.CLAIMED_BY_PARTNER.name || assignedId != effectiveUid) {
                    return@runTransaction false
                }
                txn.update(
                    ref,
                    mapOf(
                        "dispatchStatus" to DispatchStatus.BROADCAST_OPEN.name,
                        "assignedPartnerId" to null,
                        "assignedPartnerName" to null,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                true
            }.await()
            Result.success(released)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /** Atomic progression for claiming partner: CLAIMED_BY_PARTNER -> PACKED -> OUT_FOR_DELIVERY -> DELIVERED. */
    suspend fun updatePartnerDeliveryStatus(
        orderCode: String,
        partnerUid: String,
        nextStatus: DispatchStatus,
        deliveryNote: String
    ): Result<Boolean> {
        val docId = safeDocId(orderCode)
        val path = "store_orders/$docId"
        return try {
            val uid = requireUserId()
            val effectiveUid = partnerUid.ifBlank { uid }
            val ref = db.collection("store_orders").document(docId)
            val updated = db.runTransaction { txn ->
                val snap = txn.get(ref)
                if (!snap.exists()) return@runTransaction false
                val currentStatus = snap.getString("dispatchStatus") ?: return@runTransaction false
                val assignedId = snap.getString("assignedPartnerId")
                val validTransition = when (currentStatus) {
                    DispatchStatus.CLAIMED_BY_PARTNER.name -> nextStatus == DispatchStatus.PACKED
                    DispatchStatus.PACKED.name -> nextStatus == DispatchStatus.OUT_FOR_DELIVERY
                    DispatchStatus.OUT_FOR_DELIVERY.name -> nextStatus == DispatchStatus.DELIVERED
                    else -> false
                }
                if (!validTransition || assignedId != effectiveUid) return@runTransaction false
                txn.update(
                    ref,
                    mapOf(
                        "dispatchStatus" to nextStatus.name,
                        "deliveryNote" to SecurityHelper.sanitizeText(deliveryNote, 200),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                true
            }.await()
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /** Atomic Owner/Main Mart fallback lock: claims an unclaimed order directly for Main Mughal Mart. */
    suspend fun acceptOrderByMainMart(orderCode: String, martLabel: String): Result<Boolean> {
        val docId = safeDocId(orderCode)
        val path = "store_orders/$docId"
        return try {
            requireUserId()
            val ref = db.collection("store_orders").document(docId)
            val won = db.runTransaction { txn ->
                val snap = txn.get(ref)
                if (!snap.exists()) return@runTransaction false
                val currentStatus = snap.getString("dispatchStatus") ?: return@runTransaction false
                if (currentStatus != DispatchStatus.BROADCAST_OPEN.name) return@runTransaction false
                txn.update(
                    ref,
                    mapOf(
                        "dispatchStatus" to DispatchStatus.CLAIMED_BY_MART.name,
                        "assignedPartnerId" to null,
                        "assignedPartnerName" to SecurityHelper.sanitizeText(martLabel, 100).ifBlank { "Main Mughal Mart" },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                true
            }.await()
            Result.success(won)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /** Atomic progression for Main Mughal Mart claimed orders. */
    suspend fun updateMartDeliveryStatus(
        orderCode: String,
        nextStatus: DispatchStatus,
        deliveryNote: String
    ): Result<Boolean> {
        val docId = safeDocId(orderCode)
        val path = "store_orders/$docId"
        return try {
            requireUserId()
            val ref = db.collection("store_orders").document(docId)
            val updated = db.runTransaction { txn ->
                val snap = txn.get(ref)
                if (!snap.exists()) return@runTransaction false
                val currentStatus = snap.getString("dispatchStatus") ?: return@runTransaction false
                val validTransition = when (currentStatus) {
                    DispatchStatus.CLAIMED_BY_MART.name -> nextStatus == DispatchStatus.PACKED
                    DispatchStatus.PACKED.name -> nextStatus == DispatchStatus.OUT_FOR_DELIVERY
                    DispatchStatus.OUT_FOR_DELIVERY.name -> nextStatus == DispatchStatus.DELIVERED
                    else -> false
                }
                if (!validTransition) return@runTransaction false
                txn.update(
                    ref,
                    mapOf(
                        "dispatchStatus" to nextStatus.name,
                        "deliveryNote" to SecurityHelper.sanitizeText(deliveryNote, 200),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                true
            }.await()
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /** Submits a B2B partner wholesale restock request directly to Mughal Electronic Mart. */
    suspend fun submitPartnerRestockOrder(restock: RestockOrderEntity): Result<Unit> {
        val docId = safeDocId(restock.restockCode)
        val path = "partner_restock_orders/$docId"
        return try {
            val uid = requireUserId()
            db.collection("partner_restock_orders").document(docId).set(
                mapOf(
                    "restockCode" to SecurityHelper.sanitizeText(restock.restockCode, 32),
                    "partnerUid" to uid,
                    "partnerId" to SecurityHelper.sanitizeText(restock.partnerId, 40),
                    "partnerShopName" to SecurityHelper.sanitizeText(restock.partnerShopName, 100),
                    "partnerCity" to SecurityHelper.sanitizeText(restock.partnerCity, 50),
                    "itemsJson" to restock.itemsJson.take(4000),
                    "subtotalPkr" to restock.subtotalPkr.coerceIn(0, 100_000_000).toLong(),
                    "discountPercent" to restock.discountPercent.toInt().coerceIn(0, 100).toLong(),
                    "totalPkr" to restock.totalPkr.coerceIn(0, 100_000_000).toLong(),
                    "status" to RestockStatus.PENDING.name,
                    "courierName" to "",
                    "bilteeTracking" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /** Real-time listener for B2B restock orders (Owner sees all; Partner sees strictly own). */
    fun observePartnerRestockOrders(isOwner: Boolean): Flow<List<CloudPartnerRestockOrder>> = flow {
        val uid = requireUserId()
        val query = if (isOwner) {
            db.collection("partner_restock_orders")
        } else {
            db.collection("partner_restock_orders").whereEqualTo("partnerUid", uid)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CloudPartnerRestockOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, "partner_restock_orders")
                    }
                    throw error
                }
        )
    }

    /** Owner updates B2B restock status (INVOICED, DISPATCHED, COMPLETED) + courier/biltee tracking. */
    suspend fun updatePartnerRestockOrder(
        restockCode: String,
        status: RestockStatus,
        courierName: String,
        bilteeTracking: String
    ): Result<Unit> {
        val docId = safeDocId(restockCode)
        val path = "partner_restock_orders/$docId"
        return try {
            requireUserId()
            db.collection("partner_restock_orders").document(docId).update(
                mapOf(
                    "status" to status.name,
                    "courierName" to SecurityHelper.sanitizeText(courierName, 100),
                    "bilteeTracking" to SecurityHelper.sanitizeText(bilteeTracking, 100),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /** Real-time listener for Partner accounts (Owner controls create/approve/block/strikes). */
    fun observePartners(): Flow<List<CloudPartnerAccount>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("partners")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CloudPartnerAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, "partners")
                    }
                    throw error
                }
        )
    }

    /** Owner creates, approves, blocks, or updates strikes/permissions on a Partner account. */
    suspend fun upsertPartnerAccount(partner: PartnerEntity): Result<Unit> {
        val docId = safeDocId(partner.partnerId)
        val path = "partners/$docId"
        return try {
            requireUserId()
            db.collection("partners").document(docId).set(
                mapOf(
                    "partnerId" to SecurityHelper.sanitizeText(partner.partnerId, 40),
                    "shopName" to SecurityHelper.sanitizeText(partner.shopName, 100),
                    "ownerName" to SecurityHelper.sanitizeText(partner.ownerName, 100),
                    "city" to SecurityHelper.sanitizeText(partner.city, 50),
                    "phone" to SecurityHelper.sanitizeText(partner.phone, 20),
                    "passwordHash" to partner.passwordHash,
                    "rating" to partner.rating.toDouble().coerceIn(0.0, 5.0),
                    "strikes" to partner.strikes.coerceIn(0, 10).toLong(),
                    "isActive" to partner.isActive,
                    "canAcceptOrders" to partner.canAcceptOrders,
                    "canBookRestock" to partner.canBookRestock,
                    "totalCommissionOwedPkr" to partner.totalCommissionOwedPkr.coerceAtLeast(0.0),
                    "totalOrdersAccepted" to partner.totalOrdersAccepted.coerceAtLeast(0).toLong(),
                    "totalSalesPkr" to partner.totalSalesPkr.coerceAtLeast(0).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /** Owner deletes a Partner account from Firestore. */
    suspend fun deletePartnerAccount(partnerId: String): Result<Unit> {
        val docId = safeDocId(partnerId)
        val path = "partners/$docId"
        return try {
            requireUserId()
            db.collection("partners").document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    /**
     * Fetches the protected customer phone number from orders/{orderCode}/private/contact.
     * Allowed by firestore.rules ONLY for the customer, Owner/Admin, or the claiming partner!
     */
    suspend fun fetchOrderContactPhone(orderCode: String): Result<String> {
        val docId = safeDocId(orderCode)
        val path = "orders/$docId/private/contact"
        return try {
            requireUserId()
            val snap = db.collection("orders").document(docId)
                .collection("private").document("contact")
                .get()
                .await()
            val phone = snap.getString("customerPhone").orEmpty()
            Result.success(phone)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }
}
