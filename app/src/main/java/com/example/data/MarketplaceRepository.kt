package com.example.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream

class MarketplaceRepository(private val db: AppDatabase) {
    val allComponents: Flow<List<ComponentEntity>> = db.componentDao().observeAll()
    val approvedComponents: Flow<List<ComponentEntity>> = db.componentDao().observeApproved()
    val pendingComponents: Flow<List<ComponentEntity>> = db.componentDao().observePending()
    val allPartners: Flow<List<PartnerEntity>> = db.partnerDao().observeAll()
    val allStaff: Flow<List<StaffEntity>> = db.staffDao().observeAll()
    val allOrders: Flow<List<CustomerOrderEntity>> = db.customerOrderDao().observeAll()
    val allRestocks: Flow<List<RestockOrderEntity>> = db.restockOrderDao().observeAll()
    val allMissingRequests: Flow<List<MissingPartRequestEntity>> = db.missingPartRequestDao().observeAll()
    val businessRules: Flow<BusinessRulesEntity> = db.businessRulesDao().observe().map { it ?: BusinessRulesEntity() }
    val posSaleBalances: Flow<List<PosSaleBalanceEntity>> = db.posSaleBalanceDao().observeAll()

    suspend fun ensureSeeded() {
        AppDatabase.seedIfEmpty(db)
    }

    suspend fun insertComponent(component: ComponentEntity): Long = db.componentDao().insert(component)

    suspend fun insertComponents(items: List<ComponentEntity>) = db.componentDao().insertAll(items)

    suspend fun updateComponentPrice(id: Long, pricePkr: Int) = db.componentDao().updatePrice(id, pricePkr.coerceAtLeast(1))

    suspend fun updateComponentStock(id: Long, inStock: Boolean) = db.componentDao().updateStock(id, inStock)

    suspend fun updateComponentPhoto(id: Long, photoUri: String) = db.componentDao().updatePhoto(id, photoUri)

    suspend fun updateComponentApproval(id: Long, status: ApprovalStatus) =
        db.componentDao().updateApproval(id, status.name)

    suspend fun deleteComponent(id: Long) = db.componentDao().deleteById(id)

    suspend fun applyCategoryPercent(category: String, percent: Double) =
        db.componentDao().applyCategoryPercentChange(category, percent)

    suspend fun savePartner(partner: PartnerEntity) = db.partnerDao().insert(partner)

    suspend fun updatePartner(partner: PartnerEntity) = db.partnerDao().update(partner)

    suspend fun deletePartner(partnerId: String) = db.partnerDao().deleteById(partnerId)

    suspend fun saveStaff(staff: StaffEntity) = db.staffDao().insert(staff)

    suspend fun updateStaff(staff: StaffEntity) = db.staffDao().update(staff)

    suspend fun deleteStaff(staffId: String) = db.staffDao().deleteById(staffId)

    suspend fun placeCustomerOrder(order: CustomerOrderEntity) {
        db.customerOrderDao().insert(order)
        val items = order.itemsJson.parseOrderLineItems()
        items.forEach {
            if (it.componentId > 0L) db.componentDao().incrementSoldCount(it.componentId, it.quantity)
        }
        val rules = db.businessRulesDao().getOnce() ?: BusinessRulesEntity()
        db.businessRulesDao().save(
            rules.copy(totalCustomerMughalCoins = rules.totalCustomerMughalCoins + order.mughalCoinsEarned)
        )
    }

    /**
     * Atomic Lock: returns true only if this partner won the race to lock the PENDING order.
     */
    suspend fun atomicAcceptOrderByPartner(
        order: CustomerOrderEntity,
        partner: PartnerEntity,
        commissionPct: Double
    ): Boolean {
        val now = System.currentTimeMillis()
        val slaDeadline = now + 4L * 3600_000L
        val commissionAmt = order.subtotalPkr * (commissionPct / 100.0)
        val updatedRows = db.customerOrderDao().atomicPartnerAccept(
            orderCode = order.orderCode,
            partnerId = partner.partnerId,
            partnerName = partner.shopName,
            nowMillis = now,
            slaDeadlineMillis = slaDeadline,
            commissionPct = commissionPct,
            commissionAmount = commissionAmt
        )
        if (updatedRows > 0) {
            db.partnerDao().recordOrderAccepted(partner.partnerId, order.totalPkr, commissionAmt)
            return true
        }
        return false
    }

    suspend fun markOrderMartDispatched(orderCode: String, dispatchedBy: String): Boolean {
        val now = System.currentTimeMillis()
        val updatedRows = db.customerOrderDao().markMartDispatched(
            orderCode = orderCode,
            dispatchedBy = dispatchedBy,
            nowMillis = now,
            slaDeadlineMillis = now + 4L * 3600_000L
        )
        return updatedRows > 0
    }

    suspend fun markOrderDelivered(orderCode: String) = db.customerOrderDao().markDelivered(orderCode)

    suspend fun atomicClaimOrderByPartner(
        order: CustomerOrderEntity,
        partner: PartnerEntity,
        commissionPct: Double
    ): Boolean {
        val now = System.currentTimeMillis()
        val slaDeadline = now + 4L * 3600_000L
        val commissionAmt = order.subtotalPkr * (commissionPct / 100.0)
        val rows = db.customerOrderDao().atomicClaimByPartner(
            orderCode = order.orderCode,
            partnerId = partner.partnerId,
            partnerName = partner.shopName,
            nowMillis = now,
            slaDeadlineMillis = slaDeadline,
            commissionPct = commissionPct,
            commissionAmount = commissionAmt
        )
        if (rows > 0) {
            db.partnerDao().recordOrderAccepted(partner.partnerId, order.totalPkr, commissionAmt)
            return true
        }
        return false
    }

    suspend fun ignoreOrderByPartner(orderCode: String, partnerId: String) {
        val existing = db.customerOrderDao().findByCode(orderCode) ?: return
        val ids = existing.ignoredByPartnerIds
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toMutableSet()
        ids.add(partnerId.trim())
        db.customerOrderDao().updateIgnoredPartners(orderCode, ids.joinToString(","))
    }

    suspend fun releaseOrderByPartner(orderCode: String, partnerId: String): Boolean {
        val rows = db.customerOrderDao().atomicReleaseByPartner(orderCode, partnerId)
        return rows > 0
    }

    suspend fun acceptOrderByMainMart(orderCode: String, martLabel: String): Boolean {
        val now = System.currentTimeMillis()
        val rows = db.customerOrderDao().atomicClaimByMainMart(
            orderCode = orderCode,
            martLabel = martLabel,
            nowMillis = now,
            slaDeadlineMillis = now + 4L * 3600_000L
        )
        return rows > 0
    }

    suspend fun updateDeliveryProgress(
        orderCode: String,
        nextStatus: DispatchStatus,
        deliveryNote: String
    ) {
        val legacy = when (nextStatus) {
            DispatchStatus.BROADCAST_OPEN -> OrderStatus.PENDING.name
            DispatchStatus.CLAIMED_BY_PARTNER -> OrderStatus.ACCEPTED.name
            DispatchStatus.CLAIMED_BY_MART -> OrderStatus.MART_DISPATCHED.name
            DispatchStatus.PACKED, DispatchStatus.OUT_FOR_DELIVERY -> OrderStatus.ACCEPTED.name
            DispatchStatus.DELIVERED -> OrderStatus.DELIVERED.name
        }
        db.customerOrderDao().updateDeliveryProgress(
            orderCode = orderCode,
            dispatchStatus = nextStatus.name,
            legacyStatus = legacy,
            deliveryNote = SecurityHelper.sanitizeText(deliveryNote, 200)
        )
    }

    suspend fun findComponentByNormalizedKey(key: String): ComponentEntity? =
        db.componentDao().findByNormalizedKey(key)

    suspend fun findPartnerById(partnerId: String): PartnerEntity? =
        db.partnerDao().findById(partnerId)

    suspend fun findOrderByCode(orderCode: String): CustomerOrderEntity? =
        db.customerOrderDao().findByCode(orderCode)

    suspend fun insertPosSaleBalance(entry: PosSaleBalanceEntity): Long =
        db.posSaleBalanceDao().insert(entry)

    suspend fun collectPosBalancePayment(id: Long, amountPkr: Int): Boolean =
        db.posSaleBalanceDao().collectPayment(id, amountPkr.coerceAtLeast(1), System.currentTimeMillis()) > 0

    suspend fun updateOrder(order: CustomerOrderEntity) = db.customerOrderDao().update(order)

    suspend fun updateOrderOrInsert(order: CustomerOrderEntity) = db.customerOrderDao().insert(order)

    suspend fun placeRestockOrder(order: RestockOrderEntity) = db.restockOrderDao().insert(order)

    suspend fun updateRestockOrder(order: RestockOrderEntity) = db.restockOrderDao().update(order)

    suspend fun submitMissingPartRequest(req: MissingPartRequestEntity) = db.missingPartRequestDao().insert(req)

    suspend fun resolveMissingPartRequest(id: Long, resolved: Boolean) =
        db.missingPartRequestDao().setResolved(id, resolved)

    suspend fun saveBusinessRules(rules: BusinessRulesEntity) = db.businessRulesDao().save(rules)

    suspend fun getRulesOnce(): BusinessRulesEntity = db.businessRulesDao().getOnce() ?: BusinessRulesEntity()

    suspend fun buildFullBackupJson(): String {
        return BackupManager.exportFullBackupJson(
            components = db.componentDao().getAllOnce(),
            partners = db.partnerDao().getAllOnce(),
            staff = db.staffDao().getAllOnce(),
            orders = db.customerOrderDao().getAllOnce(),
            restocks = db.restockOrderDao().getAllOnce(),
            missingRequests = db.missingPartRequestDao().getAllOnce(),
            rules = getRulesOnce()
        )
    }

    suspend fun buildFullBackupJsonToStream(out: OutputStream) {
        BackupManager.exportFullBackupJsonToStream(
            components = db.componentDao().getAllOnce(),
            partners = db.partnerDao().getAllOnce(),
            staff = db.staffDao().getAllOnce(),
            orders = db.customerOrderDao().getAllOnce(),
            restocks = db.restockOrderDao().getAllOnce(),
            missingRequests = db.missingPartRequestDao().getAllOnce(),
            rules = getRulesOnce(),
            out = out
        )
    }

    suspend fun restoreFullBackupFromStream(input: InputStream): Result<String> {
        return runCatching {
            val text = BufferedReader(InputStreamReader(input, Charsets.UTF_8), 64 * 1024).use {
                it.readText()
            }
            restoreFullBackupJson(text).getOrThrow()
        }
    }

    suspend fun restoreFullBackupJson(jsonText: String): Result<String> {
        return runCatching {
            val root = JSONObject(jsonText)
            val existingRules = getRulesOnce()

            val newRules = root.optJSONObject("businessRules")?.let { r ->
                existingRules.copy(
                    minOrderPkr = r.optInt("minOrderPkr", 500),
                    maxRetailQty = r.optInt("maxRetailQty", 50),
                    sameCityDeliveryPkr = r.optInt("sameCityDeliveryPkr", 150),
                    interCityDeliveryPkr = r.optInt("interCityDeliveryPkr", 250),
                    partnerWholesaleDiscountPercent = r.optDouble("partnerWholesaleDiscountPercent", 12.0),
                    globalCommissionPercent = r.optDouble("globalCommissionPercent", 0.0),
                    mughalCoinsPer100Pkr = r.optInt("mughalCoinsPer100Pkr", 5),
                    totalCustomerMughalCoins = r.optInt("totalCustomerMughalCoins", 240)
                )
            }

            val compList = root.optJSONArray("components")?.let { arr ->
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val pn = o.optString("partNumber")
                        if (pn.isNotBlank()) {
                            add(
                                ComponentEntity(
                                    id = o.optLong("id", 0L),
                                    partNumber = pn,
                                    normalizedKey = o.optString("normalizedKey", SecurityHelper.normalizePartKey(pn)),
                                    title = o.optString("title", pn),
                                    category = o.optString("category", MartConstants.CATEGORIES.first()),
                                    packageType = o.optString("packageType", "DIP-8"),
                                    specs = o.optString("specs", ""),
                                    equivalentPart = o.optString("equivalentPart", "-"),
                                    qualityTag = o.optString("qualityTag", "Brand New Original"),
                                    pricePkr = o.optInt("pricePkr", 100),
                                    inStock = o.optBoolean("inStock", true),
                                    stockQty = o.optInt("stockQty", 50),
                                    keywords = o.optString("keywords", ""),
                                    approvalStatus = o.optString("approvalStatus", ApprovalStatus.APPROVED.name),
                                    submittedBy = o.optString("submittedBy", "Main Mart"),
                                    soldCount = o.optInt("soldCount", 0)
                                )
                            )
                        }
                    }
                }
            }

            val partnerList = root.optJSONArray("partners")?.let { arr ->
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val pid = o.optString("partnerId")
                        if (pid.isNotBlank()) {
                            add(
                                PartnerEntity(
                                    partnerId = pid,
                                    shopName = o.optString("shopName"),
                                    ownerName = o.optString("ownerName"),
                                    city = o.optString("city", "Lahore"),
                                    phone = o.optString("phone"),
                                    passwordHash = o.optString("passwordHash", ""),
                                    rating = o.optDouble("rating", 4.8).toFloat(),
                                    strikes = o.optInt("strikes", 0),
                                    isActive = o.optBoolean("isActive", true),
                                    canAcceptOrders = o.optBoolean("canAcceptOrders", true),
                                    canBookRestock = o.optBoolean("canBookRestock", true),
                                    canAddItems = o.optBoolean("canAddItems", true),
                                    totalCommissionOwedPkr = o.optDouble("totalCommissionOwedPkr", 0.0),
                                    totalOrdersAccepted = o.optInt("totalOrdersAccepted", 0),
                                    totalSalesPkr = o.optInt("totalSalesPkr", 0)
                                )
                            )
                        }
                    }
                }
            }

            val staffList = root.optJSONArray("staff")?.let { arr ->
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val sid = o.optString("staffId")
                        if (sid.isNotBlank()) {
                            add(
                                StaffEntity(
                                    staffId = sid,
                                    name = o.optString("name"),
                                    passwordHash = o.optString("passwordHash", SecurityHelper.hashSecret("staff123")),
                                    isActive = o.optBoolean("isActive", true),
                                    canManageOrders = o.optBoolean("canManageOrders", true),
                                    canManageRestocks = o.optBoolean("canManageRestocks", false),
                                    canAddItems = o.optBoolean("canAddItems", false),
                                    canEditRates = o.optBoolean("canEditRates", false)
                                )
                            )
                        }
                    }
                }
            }

            val orderList = root.optJSONArray("orders")?.let { arr ->
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val code = o.optString("orderCode")
                        if (code.isNotBlank()) {
                            add(
                                CustomerOrderEntity(
                                    orderCode = code,
                                    customerName = o.optString("customerName"),
                                    customerPhone = o.optString("customerPhone"),
                                    city = o.optString("city"),
                                    area = o.optString("area"),
                                    fullAddress = o.optString("fullAddress"),
                                    paymentMethod = o.optString("paymentMethod", PaymentMethod.COD.label),
                                    itemsJson = o.optString("itemsJson", "[]"),
                                    itemCount = o.optInt("itemCount", 0),
                                    subtotalPkr = o.optInt("subtotalPkr", 0),
                                    deliveryFeePkr = o.optInt("deliveryFeePkr", 150),
                                    totalPkr = o.optInt("totalPkr", 0),
                                    commissionPercentSnapshot = o.optDouble("commissionPercentSnapshot", 0.0),
                                    commissionAmountPkr = o.optDouble("commissionAmountPkr", 0.0),
                                    mughalCoinsEarned = o.optInt("mughalCoinsEarned", 0),
                                    status = o.optString("status", OrderStatus.PENDING.name),
                                    acceptedByPartnerId = if (o.isNull("acceptedByPartnerId")) null else o.optString("acceptedByPartnerId"),
                                    acceptedByPartnerName = if (o.isNull("acceptedByPartnerName")) null else o.optString("acceptedByPartnerName"),
                                    acceptedAtMillis = o.optLong("acceptedAtMillis", 0L),
                                    slaDeadlineMillis = o.optLong("slaDeadlineMillis", 0L),
                                    isParchaOrder = o.optBoolean("isParchaOrder", false),
                                    parchaPhotoUri = if (o.isNull("parchaPhotoUri")) null else o.optString("parchaPhotoUri"),
                                    parchaRawText = if (o.isNull("parchaRawText")) null else o.optString("parchaRawText"),
                                    policyAccepted = o.optBoolean("policyAccepted", true),
                                    createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                                    martDispatchedBy = if (o.isNull("martDispatchedBy")) null else o.optString("martDispatchedBy")
                                )
                            )
                        }
                    }
                }
            }

            val restockList = root.optJSONArray("restocks")?.let { arr ->
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val code = o.optString("restockCode")
                        if (code.isNotBlank()) {
                            add(
                                RestockOrderEntity(
                                    restockCode = code,
                                    partnerId = o.optString("partnerId"),
                                    partnerShopName = o.optString("partnerShopName"),
                                    partnerCity = o.optString("partnerCity"),
                                    partnerPhone = o.optString("partnerPhone"),
                                    itemsJson = o.optString("itemsJson", "[]"),
                                    subtotalPkr = o.optInt("subtotalPkr", 0),
                                    discountPercent = o.optDouble("discountPercent", 12.0),
                                    discountAmountPkr = o.optDouble("discountAmountPkr", 0.0),
                                    totalPkr = o.optInt("totalPkr", 0),
                                    status = o.optString("status", RestockStatus.PENDING.name),
                                    courierName = o.optString("courierName", ""),
                                    bilteeTracking = o.optString("bilteeTracking", ""),
                                    createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                                    updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis())
                                )
                            )
                        }
                    }
                }
            }

            val missingList = root.optJSONArray("missingPartRequests")?.let { arr ->
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val q = o.optString("queryText")
                        if (q.isNotBlank()) {
                            add(
                                MissingPartRequestEntity(
                                    queryText = q,
                                    requestedByRole = o.optString("requestedByRole", UserRole.CUSTOMER.label),
                                    requestedByName = o.optString("requestedByName", "Customer"),
                                    city = o.optString("city", "Lahore"),
                                    createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                                    resolved = o.optBoolean("resolved", false)
                                )
                            )
                        }
                    }
                }
            }

            var countComp = 0
            db.withTransaction {
                if (newRules != null) {
                    db.businessRulesDao().save(newRules)
                }
                if (!compList.isNullOrEmpty()) {
                    db.componentDao().clearAll()
                    compList.chunked(1000).forEach { chunk ->
                        db.componentDao().insertAll(chunk)
                    }
                    countComp = compList.size
                }
                if (!partnerList.isNullOrEmpty()) {
                    db.partnerDao().clearAll()
                    db.partnerDao().insertAll(partnerList)
                }
                if (!staffList.isNullOrEmpty()) {
                    db.staffDao().clearAll()
                    db.staffDao().insertAll(staffList)
                }
                if (!orderList.isNullOrEmpty()) {
                    db.customerOrderDao().clearAll()
                    db.customerOrderDao().insertAll(orderList)
                }
                if (!restockList.isNullOrEmpty()) {
                    db.restockOrderDao().clearAll()
                    db.restockOrderDao().insertAll(restockList)
                }
                if (missingList != null) {
                    db.missingPartRequestDao().clearAll()
                    if (missingList.isNotEmpty()) {
                        db.missingPartRequestDao().insertAll(missingList)
                    }
                }
            }

            "Restored $countComp components, ${missingList?.size ?: 0} missing requests & full system data!"
        }
    }
}
