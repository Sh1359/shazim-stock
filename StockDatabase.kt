package com.shazim.stockmanagement.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "stock_items")
data class StockItem(
    @PrimaryKey val articleRaw: String,      // 7-digit e.g. "8146111"
    val articleCode: String,                 // Formatted e.g. "814-6111"
    val category: String,
    val unitPrice: Double,
    val systemStock: Int,
    val physicalStock: Int = 0
) {
    val difference: Int get() = physicalStock - systemStock
    val status: String get() = when {
        difference == 0 -> "MATCH"
        difference < 0 -> "SHORT"
        else -> "EXCESS"
    }
    val varianceValue: Double get() = difference * unitPrice
}

@Entity(tableName = "scan_logs")
data class ScanLog(
    @PrimaryKey(autoGenerate = true) val scanId: Long = 0,
    val fullBarcode: String?,
    val articleKey: String,
    val pairQty: Int,
    val scanStatus: String,                  // MATCHED, MANUAL_ENTRY, DUPLICATE, NOT_FOUND, INVALID
    val operatorName: String,
    val scanTimeMillis: Long = System.currentTimeMillis()
)

@Dao
interface StockDao {
    @Query("SELECT * FROM stock_items ORDER BY articleCode ASC")
    fun getAllStock(): Flow<List<StockItem>>

    @Query("SELECT * FROM stock_items WHERE articleRaw = :raw LIMIT 1")
    suspend fun findByRaw(raw: String): StockItem?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<StockItem>)

    @Query("UPDATE stock_items SET physicalStock = physicalStock + :qty WHERE articleRaw = :raw")
    suspend fun incrementPhysical(raw: String, qty: Int)

    @Query("DELETE FROM stock_items")
    suspend fun clearStock()

    @Query("SELECT * FROM scan_logs ORDER BY scanTimeMillis DESC")
    fun getAllLogs(): Flow<List<ScanLog>>

    @Query("SELECT EXISTS(SELECT 1 FROM scan_logs WHERE fullBarcode = :barcode AND scanStatus = 'MATCHED')")
    suspend fun isBarcodeAlreadyScanned(barcode: String): Boolean

    @Insert
    suspend fun insertLog(log: ScanLog)

    @Query("DELETE FROM scan_logs")
    suspend fun clearLogs()
}

@Database(entities = [StockItem::class, ScanLog::class], version = 1, exportSchema = false)
abstract class StockDatabase : RoomDatabase() {
    abstract fun stockDao(): StockDao

    companion object {
        @Volatile private var INSTANCE: StockDatabase? = null
        fun get(context: Context): StockDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StockDatabase::class.java,
                    "shazim_stock.db"
                ).build().also { INSTANCE = it }
            }
    }
}
