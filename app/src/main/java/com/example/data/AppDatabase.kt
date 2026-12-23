package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

import androidx.room.migration.Migration

@Database(
    entities = [
        ComponentEntity::class,
        PartnerEntity::class,
        StaffEntity::class,
        CustomerOrderEntity::class,
        RestockOrderEntity::class,
        MissingPartRequestEntity::class,
        BusinessRulesEntity::class,
        PosSaleBalanceEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun componentDao(): ComponentDao
    abstract fun partnerDao(): PartnerDao
    abstract fun staffDao(): StaffDao
    abstract fun customerOrderDao(): CustomerOrderDao
    abstract fun restockOrderDao(): RestockOrderDao
    abstract fun missingPartRequestDao(): MissingPartRequestDao
    abstract fun businessRulesDao(): BusinessRulesDao
    abstract fun posSaleBalanceDao(): PosSaleBalanceDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null
        private val seedMutex = Mutex()

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE components ADD COLUMN photoUri TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE customer_orders ADD COLUMN dispatchStatus TEXT NOT NULL DEFAULT 'BROADCAST_OPEN'")
                db.execSQL("ALTER TABLE customer_orders ADD COLUMN deliveryNote TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE customer_orders ADD COLUMN ignoredByPartnerIds TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE business_rules ADD COLUMN fallbackTimeoutMinutes INTEGER NOT NULL DEFAULT 15")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS pos_sale_balances (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        invoiceCode TEXT NOT NULL,
                        customerName TEXT NOT NULL,
                        customerPhone TEXT NOT NULL,
                        totalPkr INTEGER NOT NULL,
                        paidPkr INTEGER NOT NULL,
                        balancePkr INTEGER NOT NULL,
                        note TEXT NOT NULL DEFAULT '',
                        collectedBy TEXT NOT NULL DEFAULT '',
                        createdAtMillis INTEGER NOT NULL,
                        updatedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                // Backfill dispatchStatus from existing order status so old orders remain consistent
                db.execSQL("UPDATE customer_orders SET dispatchStatus = 'DELIVERED' WHERE status = 'DELIVERED'")
                db.execSQL("UPDATE customer_orders SET dispatchStatus = 'CLAIMED_BY_PARTNER' WHERE status = 'ACCEPTED'")
                db.execSQL("UPDATE customer_orders SET dispatchStatus = 'CLAIMED_BY_MART' WHERE status = 'MART_DISPATCHED'")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "mughal_electronic_mart.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                INSTANCE?.let { seedIfEmpty(it) }
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }

        suspend fun seedIfEmpty(db: AppDatabase) = seedMutex.withLock {
            val currentCount = db.componentDao().count()
            val master = if (currentCount < 10_000) MasterCatalogGenerator.generateAll() else emptyList()
            db.withTransaction {
                if (db.businessRulesDao().getOnce() == null) {
                    db.businessRulesDao().save(BusinessRulesEntity())
                }
                val countInside = db.componentDao().count()
                if (countInside < 10_000 && master.isNotEmpty()) {
                    val existingKeys = if (countInside > 0) {
                        db.componentDao().getAllOnce().map { it.normalizedKey }.toHashSet()
                    } else {
                        HashSet()
                    }
                    val toInsert = if (existingKeys.isEmpty()) {
                        master
                    } else {
                        master.filter { it.normalizedKey !in existingKeys }
                    }
                    if (toInsert.isNotEmpty()) {
                        toInsert.chunked(1000).forEach { chunk ->
                            db.componentDao().insertAll(chunk)
                        }
                    }
                }
                if (db.partnerDao().getAllOnce().isEmpty()) {
                    db.partnerDao().insertAll(SeedData.initialPartners())
                }
                if (db.staffDao().getAllOnce().isEmpty()) {
                    db.staffDao().insertAll(SeedData.initialStaff())
                }
                if (db.customerOrderDao().getAllOnce().isEmpty()) {
                    db.customerOrderDao().insertAll(SeedData.initialOrders())
                }
                if (db.restockOrderDao().getAllOnce().isEmpty()) {
                    db.restockOrderDao().insertAll(SeedData.initialRestocks())
                }
                // Safe in-place cleanup for mis-tagged packageType values on existing installs
                val cDao = db.componentDao()
                cDao.fix22R2WPackage()
                cDao.fixGbu808Package()
                cDao.fixToroidPackage()
                cDao.fixRelayPackages()
                cDao.fixNtcMovPackages()
                cDao.fixCrystalPackages()
                cDao.fixFusePackages()
                cDao.fixFuseHolderPackages()
                cDao.fixHeatsinkPackages()
                cDao.fixThermalPackages()
                cDao.fixOptoPackages()
            }
        }
    }
}
