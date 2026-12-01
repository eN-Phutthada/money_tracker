package com.phutthada.moneytracker.core.di

import com.phutthada.moneytracker.data.repository.BudgetRepositoryImpl
import com.phutthada.moneytracker.data.repository.ScheduledPaymentRepositoryImpl
import com.phutthada.moneytracker.data.repository.SecurityRepositoryImpl
import com.phutthada.moneytracker.data.repository.SettingsRepositoryImpl
import com.phutthada.moneytracker.data.repository.TransactionRepositoryImpl
import com.phutthada.moneytracker.domain.repository.BudgetRepository
import com.phutthada.moneytracker.domain.repository.ScheduledPaymentRepository
import com.phutthada.moneytracker.domain.repository.SecurityRepository
import com.phutthada.moneytracker.domain.repository.SettingsRepository
import com.phutthada.moneytracker.domain.repository.TransactionRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun bindTransactionRepository(impl: TransactionRepositoryImpl): TransactionRepository

    @Binds
    @Singleton
    abstract fun bindScheduledPaymentRepository(
        impl: ScheduledPaymentRepositoryImpl,
    ): ScheduledPaymentRepository

    @Binds
    @Singleton
    abstract fun bindBudgetRepository(impl: BudgetRepositoryImpl): BudgetRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository

    @Binds
    @Singleton
    abstract fun bindSecurityRepository(impl: SecurityRepositoryImpl): SecurityRepository
}
