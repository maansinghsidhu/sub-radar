package io.appfactory.subradar.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        SubscriptionEntity::class,
        PriceHistoryEntity::class,
        PaymentLogEntity::class,
        SeatAllocationEntity::class,
        FxRateEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(SubRadarTypeConverters::class)
abstract class SubRadarDatabase : RoomDatabase() {
    abstract fun subscriptionDao(): SubscriptionDao

    abstract fun priceHistoryDao(): PriceHistoryDao

    abstract fun paymentLogDao(): PaymentLogDao

    abstract fun seatAllocationDao(): SeatAllocationDao

    abstract fun fxRateDao(): FxRateDao

    companion object {
        private const val DB_NAME = "subradar.db"

        @Volatile
        private var instance: SubRadarDatabase? = null

        fun getInstance(context: Context): SubRadarDatabase = instance ?: synchronized(this) {
            instance ?: Room
                .databaseBuilder(
                    context.applicationContext,
                    SubRadarDatabase::class.java,
                    DB_NAME,
                )
                .build()
                .also { instance = it }
        }
    }
}
