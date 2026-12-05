package dev.arya.investmenttracker.data.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.arya.investmenttracker.data.repository.WealthRepository
import dev.arya.investmenttracker.data.repository.WealthRepositoryImpl
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {

    @Binds
    @Singleton
    abstract fun bindWealthRepository(impl: WealthRepositoryImpl): WealthRepository
}
