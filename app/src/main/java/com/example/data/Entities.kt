package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "components",
    indices = [Index(value = ["normalizedKey"]), Index(value = ["category"])]
)
data class ComponentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val partNumber: String,
    val normalizedKey: String,
    val title: String,
    val category: String,
    val packageType: String,
    val specs: String,
    val equivalentPart: String,
    val qualityTag: String,
    val pricePkr: Int,
    val inStock: Boolean = true,
    val stockQty: Int = 50,
    val keywords: String = "",
    val approvalStatus: String = ApprovalStatus.APPROVED.name,
    val submittedBy: String = "Main Mart",
    val soldCount: Int = 0,
    val photoUri: String = ""
)

@Entity(tableName = "partners")
data class PartnerEntity(
    @PrimaryKey val partnerId: String,
    val shopName: String,
    val ownerName: String,
    val city: String,
    val phone: String,
    val passwordHash: String,
    val rating: Float = 4.9f,
    val strikes: Int = 0,
    val isActive: Boolean = true,
    val canAcceptOrders: Boolean = true,
    val canBookRestock: Boolean = true,
    val canAddItems: Boolean = true,
    val totalCommissionOwedPkr: Double = 0.0,
    val totalOrdersAccepted: Int = 0,
    val totalSalesPkr: Int = 0
)

@Entity(tableName = "staff")
data class StaffEntity(
    @PrimaryKey val staffId: String,
    val name: String,
    val passwordHash: String,
    val isActive: Boolean = true,
    val canManageOrders: Boolean = true,
    val canManageRestocks: Boolean = false,
    val canAddItems: Boolean = false,
    val canEditRates: Boolean = false
)

@Entity(tableName = "customer_orders")
data class CustomerOrderEntity(
    @PrimaryKey val orderCode: String,
    val customerName: String,
    val customerPhone: String,
    val city: String,
    val area: String,
    val fullAddress: String,
    val paymentMethod: String,
    val itemsJson: String,
    val itemCount: Int,
    val subtotalPkr: Int,
    val deliveryFeePkr: Int,
    val totalPkr: Int,
    val commissionPercentSnapshot: Double = 0.0,
    val commissionAmountPkr: Double = 0.0,
    val mughalCoinsEarned: Int = 0,
    val status: String = OrderStatus.PENDING.name,
    val acceptedByPartnerId: String? = null,
    val acceptedByPartnerName: String? = null,
    val acceptedAtMillis: Long = 0L,
    val slaDeadlineMillis: Long = 0L,
    val isParchaOrder: Boolean = false,
    val parchaPhotoUri: String? = null,
    val parchaRawText: String? = null,
    val policyAccepted: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val martDispatchedBy: String? = null,
    val dispatchStatus: String = DispatchStatus.BROADCAST_OPEN.name,
    val deliveryNote: String = "",
    val ignoredByPartnerIds: String = ""
)

@Entity(tableName = "restock_orders")
data class RestockOrderEntity(
    @PrimaryKey val restockCode: String,
    val partnerId: String,
    val partnerShopName: String,
    val partnerCity: String,
    val partnerPhone: String,
    val itemsJson: String,
    val subtotalPkr: Int,
    val discountPercent: Double,
    val discountAmountPkr: Double,
    val totalPkr: Int,
    val status: String = RestockStatus.PENDING.name,
    val courierName: String = "",
    val bilteeTracking: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "missing_part_requests")
data class MissingPartRequestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val queryText: String,
    val requestedByRole: String,
    val requestedByName: String,
    val city: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val resolved: Boolean = false
)

@Entity(tableName = "business_rules")
data class BusinessRulesEntity(
    @PrimaryKey val id: Int = 1,
    val minOrderPkr: Int = 500,
    val maxRetailQty: Int = 50,
    val sameCityDeliveryPkr: Int = 150,
    val interCityDeliveryPkr: Int = 250,
    val partnerWholesaleDiscountPercent: Double = 12.0,
    val globalCommissionPercent: Double = 0.0,
    val ownerPinHash: String = "",
    val mughalCoinsPer100Pkr: Int = 5,
    val totalCustomerMughalCoins: Int = 240,
    val fallbackTimeoutMinutes: Int = 15
)

@Entity(tableName = "pos_sale_balances")
data class PosSaleBalanceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val invoiceCode: String,
    val customerName: String,
    val customerPhone: String,
    val totalPkr: Int,
    val paidPkr: Int,
    val balancePkr: Int,
    val note: String = "",
    val collectedBy: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)
