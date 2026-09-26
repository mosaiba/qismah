package com.example.qismah.di

import com.example.qismah.data.repository.AuthRepositoryImpl
import com.example.qismah.data.repository.ExpenseRepositoryImpl
import com.example.qismah.data.repository.FriendRepositoryImpl
import com.example.qismah.data.repository.GroupRepositoryImpl
import com.example.qismah.data.repository.SettingsRepositoryImpl
import com.example.qismah.data.repository.SettlementRepositoryImpl
import com.example.qismah.data.repository.UserRepositoryImpl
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
    abstract fun bindUserRepository(impl: UserRepositoryImpl): UserRepository

    @Singleton
    @Binds
    abstract fun bindGroupRepository(impl: GroupRepositoryImpl): GroupRepository

    @Singleton
    @Binds
    abstract fun bindExpenseRepository(impl: ExpenseRepositoryImpl): ExpenseRepository

    @Singleton
    @Binds
    abstract fun bindSettlementRepository(impl: SettlementRepositoryImpl): SettlementRepository

    @Singleton
    @Binds
    abstract fun bindFriendRepository(impl: FriendRepositoryImpl): FriendRepository

    @Singleton
    @Binds
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository
}
