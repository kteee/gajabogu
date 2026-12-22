package com.kteee.triply

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.*
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.flow.drop
import com.kteee.triply.core.navigation.Screen
import com.kteee.triply.core.navigation.TriplyNavGraph
import com.kteee.triply.feature.auth.presentation.AuthViewModel
import com.kteee.triply.ui.theme.TriplyTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val authViewModel: AuthViewModel by viewModels()

    // 앱 실행 중에 들어온 딥링크를 NavController로 전달하기 위한 Compose-aware state.
    // (앱 cold start 시점의 딥링크는 NavHost가 activity.intent를 읽어 자동 처리됨.)
    private var pendingDeepLink: Intent? by mutableStateOf(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TriplyTheme {
                val navController = rememberNavController()

                val startDestination: Screen = remember {
                    if (authViewModel.isLoggedIn.value) Screen.Home else Screen.Login
                }

                // 앱 실행 중에 새 딥링크 도착 시 NavController에 전달
                LaunchedEffect(pendingDeepLink) {
                    pendingDeepLink?.let { intent ->
                        navController.handleDeepLink(intent)
                        pendingDeepLink = null
                    }
                }

                LaunchedEffect(authViewModel) {
                    authViewModel.isLoggedIn
                        .drop(1)
                        .collect { loggedIn ->
                            val target = if (loggedIn) Screen.Home else Screen.Login
                            navController.navigate(target) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                }

                TriplyNavGraph(
                    navController = navController,
                    startDestination = startDestination,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // 딥링크가 있을 때만 디스패치 (다른 인텐트는 무시)
        if (intent.data != null) {
            pendingDeepLink = intent
        }
    }
}
