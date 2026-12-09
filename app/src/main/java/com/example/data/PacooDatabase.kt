package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface PacooDao {
    @Query("SELECT * FROM shops")
    fun observeShops(): Flow<List<ShopEntity>>

    @Query("SELECT * FROM shops")
    suspend fun getShopsOnce(): List<ShopEntity>

    @Query("SELECT * FROM shops WHERE id = :shopId LIMIT 1")
    suspend fun getShopById(shopId: String): ShopEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShops(shops: List<ShopEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShop(shop: ShopEntity)

    @Query("DELETE FROM shops")
    suspend fun clearShops()

    @Query("SELECT * FROM products ORDER BY createdAt DESC")
    fun observeProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE isOfferActive = 1 AND isBait = 0 AND isAvailable = 1 AND offerExpiresAt IS NOT NULL AND offerExpiresAt <= :nowMs")
    suspend fun getExpiredActiveOffers(nowMs: Long): List<ProductEntity>

    @Query("SELECT COUNT(*) FROM products WHERE shopId = :shopId")
    suspend fun countProductsForShop(shopId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducts(products: List<ProductEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProduct(product: ProductEntity)

    @Query("DELETE FROM products WHERE id = :productId")
    suspend fun deleteProductById(productId: String)

    @Query("DELETE FROM products")
    suspend fun clearProducts()

    @Query("SELECT * FROM session_state WHERE `key` = 'active_merchant' LIMIT 1")
    fun observeSession(): Flow<SessionEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSession(session: SessionEntity)
}

@Database(
    entities = [ShopEntity::class, ProductEntity::class, SessionEntity::class],
    version = 1,
    exportSchema = false
)
abstract class PacooDatabase : RoomDatabase() {
    abstract fun dao(): PacooDao

    companion object {
        @Volatile
        private var INSTANCE: PacooDatabase? = null

        fun getInstance(context: Context): PacooDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PacooDatabase::class.java,
                    "pacoo_local_shopping.db"
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
