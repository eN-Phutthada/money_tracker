package com.phutthada.moneytracker.data.local.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY dateIso DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY dateIso DESC")
    suspend fun getAll(): List<TransactionEntity>

    @Upsert
    suspend fun upsert(item: TransactionEntity)

    @Upsert
    suspend fun upsertAll(items: List<TransactionEntity>)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(items: List<TransactionEntity>) {
        deleteAll()
        upsertAll(items)
    }
}

@Dao
interface ScheduledPaymentDao {
    @Query("SELECT * FROM scheduled_payments ORDER BY nextDueDateIso ASC")
    fun observeAll(): Flow<List<ScheduledPaymentEntity>>

    @Query("SELECT * FROM scheduled_payments ORDER BY nextDueDateIso ASC")
    suspend fun getAll(): List<ScheduledPaymentEntity>

    @Query("SELECT * FROM scheduled_payments WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ScheduledPaymentEntity?

    @Upsert
    suspend fun upsert(item: ScheduledPaymentEntity)

    @Upsert
    suspend fun upsertAll(items: List<ScheduledPaymentEntity>)

    @Query("DELETE FROM scheduled_payments WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM scheduled_payments")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(items: List<ScheduledPaymentEntity>) {
        deleteAll()
        upsertAll(items)
    }
}
