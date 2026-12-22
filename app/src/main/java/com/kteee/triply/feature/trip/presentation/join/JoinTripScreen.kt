package com.kteee.triply.feature.trip.presentation.join

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel

@Composable
fun JoinTripScreen(
    onJoined: (tripId: String) -> Unit,
    onBack: () -> Unit,
    viewModel: JoinTripViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(uiState) {
        val state = uiState
        if (state is JoinTripUiState.Success) {
            onJoined(state.tripId)
        }
    }

    Scaffold(containerColor = Color.White) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.Center,
        ) {
            when (val state = uiState) {
                is JoinTripUiState.Loading -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CircularProgressIndicator(color = Color(0xFF3CC8A1))
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = "초대를 확인하고 있어요...",
                            fontSize = 14.sp,
                            color = Color(0xFF555555),
                        )
                    }
                }
                is JoinTripUiState.Error -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(text = "🙁", fontSize = 40.sp)
                        Text(
                            text = state.message,
                            fontSize = 14.sp,
                            color = Color(0xFF555555),
                        )
                        TextButton(onClick = onBack) {
                            Text(
                                "돌아가기",
                                color = Color(0xFF3CC8A1),
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
                is JoinTripUiState.Success -> {
                    // onJoined handled by LaunchedEffect
                    CircularProgressIndicator(color = Color(0xFF3CC8A1))
                }
            }
        }
    }
}
