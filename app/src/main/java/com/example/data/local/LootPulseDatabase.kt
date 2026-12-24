package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "cached_giveaways")
data class CachedGiveawayEntity(
    @PrimaryKey val giveawayId: String,
    val title: String,
    val worth: String,
    val worthUsd: Double,
    val thumbnail: String,
    val image: String,
    val description: String,
    val instructions: String,
    val openGiveawayUrl: String,
    val type: String,
    val platforms: String,
    val endDate: String,
    val usersCount: Int,
    val status: String,
    val fetchedAt: Long,
)

@Entity(tableName = "cached_deals")
data class CachedDealEntity(
    @PrimaryKey val gameId: String,
    val dealId: String,
    val storeId: String,
    val storeName: String,
    val title: String,
    val salePrice: Double,
    val normalPrice: Double,
    val savingsPct: Double,
    val dealRating: Double,
    val metacriticScore: Int,
    val steamRatingPct: Int,
    val steamRatingText: String,
    val steamRatingCount: Int,
    val steamAppId: String,
    val thumbUrl: String,
    val dealUrl: String,
    val releaseDateEpoch: Long,
    val fetchedAt: Long,
)

@Entity(tableName = "cached_wishlist")
data class CachedWishlistEntity(
    @PrimaryKey val gameId: String,
    val userId: String,
    val title: String,
    val storeName: String,
    val platform: String,
    val salePrice: Double,
    val normalPrice: Double,
    val cheapestEver: Double,
    val savingsPct: Double,
    val metacriticScore: Int,
    val steamRatingPct: Int,
    val thumbUrl: String,
    val dealUrl: String,
    val personalNote: String,
    val updatedAtEpoch: Long,
)

@Entity(
    tableName = "cached_price_snapshots",
    primaryKeys = ["gameId", "timestampEpoch"],
)
data class CachedPriceSnapshotEntity(
    val gameId: String,
    val timestampEpoch: Long,
    val priceUsd: Double,
    val storeName: String,
)

@Dao
interface LootPulseDao {
    @Query("SELECT * FROM cached_giveaways ORDER BY usersCount DESC")
    fun observeGiveaways(): Flow<List<CachedGiveawayEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGiveaways(items: List<CachedGiveawayEntity>)

    @Query("DELETE FROM cached_giveaways")
    suspend fun clearGiveaways()

    @Query("SELECT * FROM cached_deals ORDER BY dealRating DESC")
    fun observeDeals(): Flow<List<CachedDealEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDeals(items: List<CachedDealEntity>)

    @Query("SELECT * FROM cached_wishlist WHERE userId = :userId ORDER BY updatedAtEpoch DESC")
    fun observeWishlistForUser(userId: String): Flow<List<CachedWishlistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWishlist(items: List<CachedWishlistEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWishlistItem(item: CachedWishlistEntity)

    @Query("DELETE FROM cached_wishlist WHERE userId = :userId AND gameId = :gameId")
    suspend fun deleteWishlistItem(userId: String, gameId: String)

    @Query("SELECT * FROM cached_price_snapshots WHERE gameId = :gameId ORDER BY timestampEpoch ASC")
    suspend fun getSnapshotsForGame(gameId: String): List<CachedPriceSnapshotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSnapshot(snapshot: CachedPriceSnapshotEntity)
}

@Database(
    entities = [
        CachedGiveawayEntity::class,
        CachedDealEntity::class,
        CachedWishlistEntity::class,
        CachedPriceSnapshotEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class LootPulseDatabase : RoomDatabase() {
    abstract fun dao(): LootPulseDao

    companion object {
        @Volatile
        private var instance: LootPulseDatabase? = null

        fun getInstance(context: Context): LootPulseDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    LootPulseDatabase::class.java,
                    "lootpulse_offline_cache.db",
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
