package com.example.martialartsroutine.di

import com.example.martialartsroutine.data.repository.OfflineRoutineRepository
import com.example.martialartsroutine.domain.repository.RoutineRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    abstract fun bindRoutineRepository(
        offlineRoutineRepository: OfflineRoutineRepository
    ): RoutineRepository
}
