package com.kteee.triply.core.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navDeepLink
import com.kteee.triply.feature.auth.presentation.LoginScreen
import com.kteee.triply.feature.profile.presentation.ProfileEditScreen
import com.kteee.triply.feature.trip.presentation.create.CreateTripScreen
import com.kteee.triply.feature.trip.presentation.detail.TripDetailScreen
import com.kteee.triply.feature.trip.presentation.home.HomeScreen
import com.kteee.triply.feature.trip.presentation.join.JoinTripScreen

private const val KEY_TRIPS_DIRTY = "trips_dirty"
private const val KEY_PROFILE_DIRTY = "profile_dirty"
private const val KEY_TRIP_DETAIL_DIRTY = "trip_detail_dirty"

@Composable
fun TriplyNavGraph(
    navController: NavHostController,
    startDestination: Screen,
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { ExitTransition.None },
    ) {
        composable<Screen.Login> {
            LoginScreen()
        }
        composable<Screen.Home> { backStackEntry ->
            val tripsDirty by backStackEntry.savedStateHandle
                .getStateFlow(KEY_TRIPS_DIRTY, false)
                .collectAsState()
            val profileDirty by backStackEntry.savedStateHandle
                .getStateFlow(KEY_PROFILE_DIRTY, false)
                .collectAsState()

            HomeScreen(
                onCreateTrip = { navController.navigate(Screen.CreateTrip) },
                onTripClick = { tripId -> navController.navigate(Screen.TripDetail(tripId)) },
                onOpenMyPage = { navController.navigate(Screen.MyPage) },
                refreshSignal = tripsDirty,
                onRefreshConsumed = { backStackEntry.savedStateHandle[KEY_TRIPS_DIRTY] = false },
                profileDirtySignal = profileDirty,
                onProfileDirtyConsumed = { backStackEntry.savedStateHandle[KEY_PROFILE_DIRTY] = false },
            )
        }
        composable<Screen.CreateTrip> {
            CreateTripScreen(
                onBack = { navController.popBackStack() },
                onTripCreated = {
                    navController.previousBackStackEntry
                        ?.savedStateHandle?.set(KEY_TRIPS_DIRTY, true)
                    navController.popBackStack()
                },
            )
        }
        composable<Screen.EditTrip> {
            CreateTripScreen(
                onBack = { navController.popBackStack() },
                onTripCreated = {
                    // 상세 화면(이전 backstack) 갱신 신호
                    navController.previousBackStackEntry
                        ?.savedStateHandle?.set(KEY_TRIP_DETAIL_DIRTY, true)
                    // 홈도 같이 갱신해야 트립 카드 정보가 최신화됨
                    runCatching {
                        navController.getBackStackEntry(Screen.Home)
                            .savedStateHandle.set(KEY_TRIPS_DIRTY, true)
                    }
                    navController.popBackStack()
                },
            )
        }
        composable<Screen.TripDetail> { backStackEntry ->
            val detailDirty by backStackEntry.savedStateHandle
                .getStateFlow(KEY_TRIP_DETAIL_DIRTY, false)
                .collectAsState()

            TripDetailScreen(
                onBack = { navController.popBackStack() },
                onEditTrip = { tripId -> navController.navigate(Screen.EditTrip(tripId)) },
                refreshSignal = detailDirty,
                onRefreshConsumed = { backStackEntry.savedStateHandle[KEY_TRIP_DETAIL_DIRTY] = false },
            )
        }
        composable<Screen.JoinTrip>(
            deepLinks = listOf(
                navDeepLink { uriPattern = "triply://join?token={token}" },
                navDeepLink { uriPattern = "https://triply-fcbb8.web.app/join?token={token}" },
            ),
        ) {
            JoinTripScreen(
                onJoined = { tripId ->
                    navController.navigate(Screen.TripDetail(tripId)) {
                        popUpTo<Screen.Home> { inclusive = false }
                    }
                    // 홈 trips 목록 갱신 신호 (새 trip이 members에 추가됐으니)
                    runCatching {
                        navController.getBackStackEntry(Screen.Home)
                            .savedStateHandle.set(KEY_TRIPS_DIRTY, true)
                    }
                },
                onBack = {
                    if (!navController.popBackStack()) {
                        navController.navigate(Screen.Home) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                },
            )
        }
        composable<Screen.MyPage> {
            ProfileEditScreen(
                onBack = { navController.popBackStack() },
                onProfileSaved = {
                    navController.previousBackStackEntry
                        ?.savedStateHandle?.set(KEY_PROFILE_DIRTY, true)
                    navController.popBackStack()
                },
                onAccountDeleted = {
                    navController.navigate(Screen.Login) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onSignedOut = {
                    navController.navigate(Screen.Login) {
                        popUpTo(0) { inclusive = true }
                    }
                },
            )
        }
    }
}
