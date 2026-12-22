package com.kteee.triply.feature.trip.domain

import android.net.Uri
import com.kteee.triply.feature.trip.domain.model.MemberProfile
import com.kteee.triply.feature.trip.domain.model.Trip

interface TripRepository {
    suspend fun createTrip(
        name: String,
        destination: String,
        startDate: String,
        endDate: String,
        coverImageUri: Uri?,
        description: String?,
    ): Result<String>

    suspend fun updateTrip(
        id: String,
        name: String,
        destination: String,
        startDate: String,
        endDate: String,
        newCoverImageUri: Uri?,
        removeCover: Boolean,
        description: String?,
    ): Result<Unit>

    suspend fun getTrips(): Result<List<Trip>>

    suspend fun getTripById(id: String): Result<Trip>

    suspend fun deleteTrip(id: String): Result<Unit>

    suspend fun getMemberProfiles(uids: List<String>): List<MemberProfile>

    suspend fun removeMember(tripId: String, memberId: String): Result<Unit>
}
