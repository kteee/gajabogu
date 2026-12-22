package com.kteee.triply.core.navigation

import kotlinx.serialization.Serializable

sealed interface Screen {
    @Serializable
    data object Login : Screen

    @Serializable
    data object Home : Screen

    @Serializable
    data object CreateTrip : Screen

    @Serializable
    data class EditTrip(val tripId: String) : Screen

    @Serializable
    data class TripDetail(val tripId: String) : Screen

    @Serializable
    data class JoinTrip(val token: String) : Screen

    @Serializable
    data object MyPage : Screen
}
