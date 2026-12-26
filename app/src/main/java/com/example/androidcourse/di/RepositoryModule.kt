package com.example.androidcourse.di

import com.example.androidcourse.data.ReactorRepository
import com.example.androidcourse.data.ReactorRepositoryImpl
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
    abstract fun bindReactorRepository(impl: ReactorRepositoryImpl): ReactorRepository
}