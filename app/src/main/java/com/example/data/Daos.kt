package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ComponentDao {
    @Query("SELECT * FROM components ORDER BY soldCount DESC, partNumber ASC")
    fun observeAll(): Flow<List<ComponentEntity>>

    @Query("SELECT * FROM components WHERE approvalStatus = 'APPROVED' ORDER BY soldCount DESC, partNumber ASC")
    fun observeApproved(): Flow<List<ComponentEntity>>

    @Query("SELECT * FROM components WHERE approvalStatus = 'PENDING' ORDER BY id DESC")
    fun observePending(): Flow<List<ComponentEntity>>

    @Query("SELECT * FROM components")
    suspend fun getAllOnce(): List<ComponentEntity>

    @Query("SELECT COUNT(*) FROM components")
    suspend fun count(): Int

    @Query("SELECT * FROM components WHERE normalizedKey = :key LIMIT 1")
    suspend fun findByNormalizedKey(key: String): ComponentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ComponentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ComponentEntity>)

    @Update
    suspend fun update(item: ComponentEntity)

    @Query("UPDATE components SET pricePkr = :price WHERE id = :id")
    suspend fun updatePrice(id: Long, price: Int)

    @Query("UPDATE components SET inStock = :inStock WHERE id = :id")
    suspend fun updateStock(id: Long, inStock: Boolean)

    @Query("UPDATE components SET photoUri = :photoUri WHERE id = :id")
    suspend fun updatePhoto(id: Long, photoUri: String)

    @Query("UPDATE components SET approvalStatus = :status WHERE id = :id")
    suspend fun updateApproval(id: Long, status: String)

    @Query("UPDATE components SET pricePkr = MAX(1, CAST(ROUND(pricePkr * (1.0 + :percent / 100.0)) AS INTEGER)) WHERE category = :category AND approvalStatus = 'APPROVED'")
    suspend fun applyCategoryPercentChange(category: String, percent: Double)

    @Query("UPDATE components SET soldCount = soldCount + :qty WHERE id = :id")
    suspend fun incrementSoldCount(id: Long, qty: Int)

    @Query("DELETE FROM components WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM components")
    suspend fun clearAll()

    @Query("UPDATE components SET packageType = 'Axial 2W' WHERE normalizedKey = '22R2W' AND packageType = 'Axial 1W'")
    suspend fun fix22R2WPackage()

    @Query("UPDATE components SET packageType = 'Bridge-4' WHERE normalizedKey = 'GBU808' AND packageType = 'KBPC-4'")
    suspend fun fixGbu808Package()

    @Query("UPDATE components SET packageType = 'Toroid' WHERE normalizedKey = '100UHTOROID' AND packageType = 'Module'")
    suspend fun fixToroidPackage()

    @Query("UPDATE components SET packageType = 'Relay' WHERE (partNumber LIKE 'RELAY-%' OR partNumber LIKE 'SLA-%' OR partNumber LIKE 'SRD-%') AND packageType = 'Module'")
    suspend fun fixRelayPackages()

    @Query("UPDATE components SET packageType = 'Disc' WHERE (partNumber LIKE 'NTC-%' OR partNumber LIKE 'MOV-%') AND packageType = 'Module'")
    suspend fun fixNtcMovPackages()

    @Query("UPDATE components SET packageType = 'HC-49S' WHERE partNumber LIKE 'XTAL-%' AND packageType = 'Module'")
    suspend fun fixCrystalPackages()

    @Query("UPDATE components SET packageType = '5x20mm' WHERE partNumber LIKE 'FUSE-%' AND partNumber NOT LIKE 'FUSE-HOLDER-%' AND packageType = 'Module'")
    suspend fun fixFusePackages()

    @Query("UPDATE components SET packageType = 'Holder' WHERE partNumber LIKE 'FUSE-HOLDER-%' AND packageType = 'Module'")
    suspend fun fixFuseHolderPackages()

    @Query("UPDATE components SET packageType = 'Heatsink' WHERE partNumber LIKE 'HEATSINK-%' AND packageType = 'Module'")
    suspend fun fixHeatsinkPackages()

    @Query("UPDATE components SET packageType = 'Tube' WHERE partNumber LIKE 'THERMAL-%' AND packageType = 'Module'")
    suspend fun fixThermalPackages()

    @Query("UPDATE components SET packageType = 'DIP-4' WHERE (partNumber LIKE 'PC817-%' OR partNumber LIKE 'EL817-%') AND packageType = 'Module'")
    suspend fun fixOptoPackages()
}

@Dao
interface PartnerDao {
    @Query("SELECT * FROM partners ORDER BY city ASC, shopName ASC")
    fun observeAll(): Flow<List<PartnerEntity>>

    @Query("SELECT * FROM partners")
    suspend fun getAllOnce(): List<PartnerEntity>

    @Query("SELECT * FROM partners WHERE partnerId = :partnerId LIMIT 1")
    suspend fun findById(partnerId: String): PartnerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(partner: PartnerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(partners: List<PartnerEntity>)

    @Update
    suspend fun update(partner: PartnerEntity)

    @Query("UPDATE partners SET totalOrdersAccepted = totalOrdersAccepted + 1, totalSalesPkr = totalSalesPkr + :orderTotal, totalCommissionOwedPkr = totalCommissionOwedPkr + :commission WHERE partnerId = :partnerId")
    suspend fun recordOrderAccepted(partnerId: String, orderTotal: Int, commission: Double)

    @Query("DELETE FROM partners WHERE partnerId = :partnerId")
    suspend fun deleteById(partnerId: String)

    @Query("DELETE FROM partners")
    suspend fun clearAll()
}

@Dao
interface StaffDao {
    @Query("SELECT * FROM staff ORDER BY name ASC")
    fun observeAll(): Flow<List<StaffEntity>>

    @Query("SELECT * FROM staff")
    suspend fun getAllOnce(): List<StaffEntity>

    @Query("SELECT * FROM staff WHERE staffId = :staffId LIMIT 1")
    suspend fun findById(staffId: String): StaffEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(staff: StaffEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(staffList: List<StaffEntity>)

    @Update
    suspend fun update(staff: StaffEntity)

    @Query("DELETE FROM staff WHERE staffId = :staffId")
    suspend fun deleteById(staffId: String)

    @Query("DELETE FROM staff")
    suspend fun clearAll()
}

@Dao
interface CustomerOrderDao {
    @Query("SELECT * FROM customer_orders ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<CustomerOrderEntity>>

    @Query("SELECT * FROM customer_orders")
    suspend fun getAllOnce(): List<CustomerOrderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(order: CustomerOrderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(orders: List<CustomerOrderEntity>)

    @Update
    suspend fun update(order: CustomerOrderEntity)

    // Atomic Lock: only succeeds if status is still PENDING
    @Query(
        """
        UPDATE customer_orders
        SET status = 'ACCEPTED',
            acceptedByPartnerId = :partnerId,
            acceptedByPartnerName = :partnerName,
            acceptedAtMillis = :nowMillis,
            slaDeadlineMillis = :slaDeadlineMillis,
            commissionPercentSnapshot = :commissionPct,
            commissionAmountPkr = :commissionAmount
        WHERE orderCode = :orderCode AND status = 'PENDING'
        """
    )
    suspend fun atomicPartnerAccept(
        orderCode: String,
        partnerId: String,
        partnerName: String,
        nowMillis: Long,
        slaDeadlineMillis: Long,
        commissionPct: Double,
        commissionAmount: Double
    ): Int

    @Query(
        """
        UPDATE customer_orders
        SET status = 'MART_DISPATCHED',
            martDispatchedBy = :dispatchedBy,
            acceptedAtMillis = :nowMillis,
            slaDeadlineMillis = :slaDeadlineMillis
        WHERE orderCode = :orderCode AND status = 'PENDING'
        """
    )
    suspend fun markMartDispatched(
        orderCode: String,
        dispatchedBy: String,
        nowMillis: Long,
        slaDeadlineMillis: Long
    ): Int

    @Query("UPDATE customer_orders SET status = 'DELIVERED', dispatchStatus = 'DELIVERED' WHERE orderCode = :orderCode")
    suspend fun markDelivered(orderCode: String)

    // Atomic broadcast claim by partner (only succeeds when BROADCAST_OPEN)
    @Query(
        """
        UPDATE customer_orders
        SET status = 'ACCEPTED',
            dispatchStatus = 'CLAIMED_BY_PARTNER',
            acceptedByPartnerId = :partnerId,
            acceptedByPartnerName = :partnerName,
            acceptedAtMillis = :nowMillis,
            slaDeadlineMillis = :slaDeadlineMillis,
            commissionPercentSnapshot = :commissionPct,
            commissionAmountPkr = :commissionAmount
        WHERE orderCode = :orderCode AND dispatchStatus = 'BROADCAST_OPEN'
        """
    )
    suspend fun atomicClaimByPartner(
        orderCode: String,
        partnerId: String,
        partnerName: String,
        nowMillis: Long,
        slaDeadlineMillis: Long,
        commissionPct: Double,
        commissionAmount: Double
    ): Int

    // Atomic release by claiming partner (only allowed before packing)
    @Query(
        """
        UPDATE customer_orders
        SET status = 'PENDING',
            dispatchStatus = 'BROADCAST_OPEN',
            acceptedByPartnerId = NULL,
            acceptedByPartnerName = NULL,
            acceptedAtMillis = 0,
            slaDeadlineMillis = 0,
            commissionAmountPkr = 0.0
        WHERE orderCode = :orderCode
          AND dispatchStatus = 'CLAIMED_BY_PARTNER'
          AND acceptedByPartnerId = :partnerId
        """
    )
    suspend fun atomicReleaseByPartner(orderCode: String, partnerId: String): Int

    // Atomic fallback claim by Main Mughal Mart (locks from partners)
    @Query(
        """
        UPDATE customer_orders
        SET status = 'MART_DISPATCHED',
            dispatchStatus = 'CLAIMED_BY_MART',
            acceptedByPartnerId = NULL,
            acceptedByPartnerName = NULL,
            martDispatchedBy = :martLabel,
            acceptedAtMillis = :nowMillis,
            slaDeadlineMillis = :slaDeadlineMillis
        WHERE orderCode = :orderCode AND dispatchStatus = 'BROADCAST_OPEN'
        """
    )
    suspend fun atomicClaimByMainMart(
        orderCode: String,
        martLabel: String,
        nowMillis: Long,
        slaDeadlineMillis: Long
    ): Int

    @Query(
        """
        UPDATE customer_orders
        SET dispatchStatus = :dispatchStatus,
            status = :legacyStatus,
            deliveryNote = :deliveryNote
        WHERE orderCode = :orderCode
        """
    )
    suspend fun updateDeliveryProgress(
        orderCode: String,
        dispatchStatus: String,
        legacyStatus: String,
        deliveryNote: String
    )

    @Query("UPDATE customer_orders SET ignoredByPartnerIds = :ignoredCsv WHERE orderCode = :orderCode")
    suspend fun updateIgnoredPartners(orderCode: String, ignoredCsv: String)

    @Query("SELECT * FROM customer_orders WHERE orderCode = :orderCode LIMIT 1")
    suspend fun findByCode(orderCode: String): CustomerOrderEntity?

    @Query("DELETE FROM customer_orders WHERE orderCode = :orderCode")
    suspend fun deleteByCode(orderCode: String)

    @Query("DELETE FROM customer_orders")
    suspend fun clearAll()
}

@Dao
interface RestockOrderDao {
    @Query("SELECT * FROM restock_orders ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<RestockOrderEntity>>

    @Query("SELECT * FROM restock_orders")
    suspend fun getAllOnce(): List<RestockOrderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(order: RestockOrderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(orders: List<RestockOrderEntity>)

    @Update
    suspend fun update(order: RestockOrderEntity)

    @Query("DELETE FROM restock_orders")
    suspend fun clearAll()
}

@Dao
interface MissingPartRequestDao {
    @Query("SELECT * FROM missing_part_requests ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<MissingPartRequestEntity>>

    @Query("SELECT * FROM missing_part_requests")
    suspend fun getAllOnce(): List<MissingPartRequestEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(request: MissingPartRequestEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(requests: List<MissingPartRequestEntity>)

    @Query("UPDATE missing_part_requests SET resolved = :resolved WHERE id = :id")
    suspend fun setResolved(id: Long, resolved: Boolean)

    @Query("DELETE FROM missing_part_requests")
    suspend fun clearAll()
}

@Dao
interface BusinessRulesDao {
    @Query("SELECT * FROM business_rules WHERE id = 1 LIMIT 1")
    fun observe(): Flow<BusinessRulesEntity?>

    @Query("SELECT * FROM business_rules WHERE id = 1 LIMIT 1")
    suspend fun getOnce(): BusinessRulesEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(rules: BusinessRulesEntity)
}

@Dao
interface PosSaleBalanceDao {
    @Query("SELECT * FROM pos_sale_balances ORDER BY updatedAtMillis DESC")
    fun observeAll(): Flow<List<PosSaleBalanceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: PosSaleBalanceEntity): Long

    @Query(
        """
        UPDATE pos_sale_balances
        SET paidPkr = paidPkr + :amountPkr,
            balancePkr = MAX(0, totalPkr - (paidPkr + :amountPkr)),
            updatedAtMillis = :nowMillis
        WHERE id = :id AND balancePkr >= :amountPkr
        """
    )
    suspend fun collectPayment(id: Long, amountPkr: Int, nowMillis: Long): Int
}
