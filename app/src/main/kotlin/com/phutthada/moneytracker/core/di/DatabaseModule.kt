package com.phutthada.moneytracker.core.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import com.phutthada.moneytracker.data.local.db.MoneyTrackerDatabase
import com.phutthada.moneytracker.data.local.db.ScheduledPaymentDao
import com.phutthada.moneytracker.data.local.db.TransactionDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.serialization.json.Json

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "money_tracker_prefs",
)

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideMoneyTrackerDatabase(
        @ApplicationContext context: Context,
    ): MoneyTrackerDatabase = Room.databaseBuilder(
        context,
        MoneyTrackerDatabase::class.java,
        "money_tracker.db",
    ).build()

    @Provides
    fun provideTransactionDao(db: MoneyTrackerDatabase): TransactionDao = db.transactionDao()

    @Provides
    fun provideScheduledPaymentDao(db: MoneyTrackerDatabase): ScheduledPaymentDao =
        db.scheduledPaymentDao()

    @Provides
    @Singleton
    fun providePreferencesDataStore(
        @ApplicationContext context: Context,
    ): DataStore<Preferences> = context.userPreferencesDataStore

    @Provides
    @Singleton
    fun provideBackupJson(): Json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }
}
