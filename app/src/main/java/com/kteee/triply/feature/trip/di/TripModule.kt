package com.kteee.triply.feature.trip.di

import com.kteee.triply.feature.trip.data.AttachmentRepositoryImpl
import com.kteee.triply.feature.trip.data.ExpenseRepositoryImpl
import com.kteee.triply.feature.trip.data.InviteRepositoryImpl
import com.kteee.triply.feature.trip.data.PackingRepositoryImpl
import com.kteee.triply.feature.trip.data.RouteRepositoryImpl
import com.kteee.triply.feature.trip.data.ScheduleRepositoryImpl
import com.kteee.triply.feature.trip.data.TripRepositoryImpl
import com.kteee.triply.feature.trip.domain.AttachmentRepository
import com.kteee.triply.feature.trip.domain.ExpenseRepository
import com.kteee.triply.feature.trip.domain.InviteRepository
import com.kteee.triply.feature.trip.domain.PackingRepository
import com.kteee.triply.feature.trip.domain.RouteRepository
import com.kteee.triply.feature.trip.domain.ScheduleRepository
import com.kteee.triply.feature.trip.domain.TripRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class TripModule {

    @Binds
    @Singleton
    abstract fun bindTripRepository(impl: TripRepositoryImpl): TripRepository

    @Binds
    @Singleton
    abstract fun bindInviteRepository(impl: InviteRepositoryImpl): InviteRepository

    @Binds
    @Singleton
    abstract fun bindScheduleRepository(impl: ScheduleRepositoryImpl): ScheduleRepository

    @Binds
    @Singleton
    abstract fun bindPackingRepository(impl: PackingRepositoryImpl): PackingRepository

    @Binds
    @Singleton
    abstract fun bindAttachmentRepository(impl: AttachmentRepositoryImpl): AttachmentRepository

    @Binds
    @Singleton
    abstract fun bindRouteRepository(impl: RouteRepositoryImpl): RouteRepository

    @Binds
    @Singleton
    abstract fun bindExpenseRepository(impl: ExpenseRepositoryImpl): ExpenseRepository
}
