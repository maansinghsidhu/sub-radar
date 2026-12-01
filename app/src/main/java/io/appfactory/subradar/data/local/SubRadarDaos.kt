package io.appfactory.subradar.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SubscriptionDao {
    @Query("SELECT * FROM subscriptions ORDER BY nextRenewalEpochDay ASC, name ASC")
    fun observeAll(): Flow<List<SubscriptionEntity>>

    @Query("SELECT * FROM subscriptions ORDER BY nextRenewalEpochDay ASC, name ASC")
    suspend fun getAll(): List<SubscriptionEntity>

    @Query("SELECT * FROM subscriptions WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SubscriptionEntity?

    @Query("SELECT COUNT(*) FROM subscriptions")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SubscriptionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<SubscriptionEntity>)

    @Query("DELETE FROM subscriptions WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM subscriptions")
    suspend fun deleteAll()
}

@Dao
interface PriceHistoryDao {
    @Query("SELECT * FROM price_history ORDER BY effectiveEpochDay ASC")
    fun observeAll(): Flow<List<PriceHistoryEntity>>

    @Query("SELECT * FROM price_history ORDER BY effectiveEpochDay ASC")
    suspend fun getAll(): List<PriceHistoryEntity>

    @Query("SELECT * FROM price_history WHERE subscriptionId = :subscriptionId ORDER BY effectiveEpochDay ASC")
    fun observeForSubscription(subscriptionId: String): Flow<List<PriceHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: PriceHistoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<PriceHistoryEntity>)

    @Query("DELETE FROM price_history")
    suspend fun deleteAll()
}

@Dao
interface PaymentLogDao {
    @Query("SELECT * FROM payment_logs ORDER BY paidEpochDay DESC")
    fun observeAll(): Flow<List<PaymentLogEntity>>

    @Query("SELECT * FROM payment_logs ORDER BY paidEpochDay DESC")
    suspend fun getAll(): List<PaymentLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: PaymentLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<PaymentLogEntity>)

    @Query("DELETE FROM payment_logs")
    suspend fun deleteAll()
}

@Dao
interface SeatAllocationDao {
    @Query("SELECT * FROM seat_allocations ORDER BY memberName ASC")
    fun observeAll(): Flow<List<SeatAllocationEntity>>

    @Query("SELECT * FROM seat_allocations ORDER BY memberName ASC")
    suspend fun getAll(): List<SeatAllocationEntity>

    @Query("SELECT * FROM seat_allocations WHERE subscriptionId = :subscriptionId ORDER BY memberName ASC")
    fun observeForSubscription(subscriptionId: String): Flow<List<SeatAllocationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SeatAllocationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<SeatAllocationEntity>)

    @Query("DELETE FROM seat_allocations WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE seat_allocations SET isSettledForCurrentCycle = 0 WHERE subscriptionId = :subscriptionId")
    suspend fun resetCycleSettlement(subscriptionId: String)

    @Query("DELETE FROM seat_allocations")
    suspend fun deleteAll()
}

@Dao
interface FxRateDao {
    @Query("SELECT * FROM fx_rates ORDER BY currencyCode ASC")
    fun observeAll(): Flow<List<FxRateEntity>>

    @Query("SELECT * FROM fx_rates ORDER BY currencyCode ASC")
    suspend fun getAll(): List<FxRateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: FxRateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<FxRateEntity>)

    @Query("DELETE FROM fx_rates")
    suspend fun deleteAll()
}
