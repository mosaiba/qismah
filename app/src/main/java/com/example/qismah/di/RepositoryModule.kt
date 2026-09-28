package com.example.qismah.di

import com.example.qismah.data.repository.AuthRepositoryImpl
import com.example.qismah.data.repository.SettingsRepositoryImpl
import com.example.qismah.data.repository.SupabaseExpenseRepository
import com.example.qismah.data.repository.SupabaseFriendRepository
import com.example.qismah.data.repository.SupabaseGroupRepository
import com.example.qismah.data.repository.SupabaseSettlementRepository
import com.example.qismah.data.repository.SupabaseUserRepository
import com.example.qismah.domain.repository.AuthRepository
import com.example.qismah.domain.repository.ExpenseRepository
import com.example.qismah.domain.repository.FriendRepository
import com.example.qismah.domain.repository.GroupRepository
import com.example.qismah.domain.repository.SettingsRepository
import com.example.qismah.domain.repository.SettlementRepository
import com.example.qismah.domain.repository.UserRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * ربط Interfaces الـ Domain بتنفيذات Firebase.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Singleton
    @Binds
    abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    @Singleton
    @Binds
    abstract fun bindUserRepository(impl: SupabaseUserRepository): UserRepository

    @Singleton
    @Binds
    abstract fun bindGroupRepository(impl: SupabaseGroupRepository): GroupRepository

    @Singleton
    @Binds
    abstract fun bindExpenseRepository(impl: SupabaseExpenseRepository): ExpenseRepository

    @Singleton
    @Binds
    abstract fun bindSettlementRepository(impl: SupabaseSettlementRepository): SettlementRepository

    @Singleton
    @Binds
    abstract fun bindFriendRepository(impl: SupabaseFriendRepository): FriendRepository

    @Singleton
    @Binds
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository
}
