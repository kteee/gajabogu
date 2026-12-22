package com.kteee.triply.feature.trip.domain.usecase

import com.kteee.triply.feature.trip.domain.TripRepository
import com.kteee.triply.feature.trip.domain.model.MemberProfile
import javax.inject.Inject

class GetMemberProfilesUseCase @Inject constructor(
    private val repository: TripRepository,
) {
    suspend operator fun invoke(uids: List<String>): List<MemberProfile> =
        repository.getMemberProfiles(uids)
}
