package com.phutthada.moneytracker.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        TransactionEntity::class,
        ScheduledPaymentEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class MoneyTrackerDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun scheduledPaymentDao(): ScheduledPaymentDao
}
