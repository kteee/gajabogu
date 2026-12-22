package com.kteee.triply.feature.trip.presentation.detail

import android.content.Context
import android.location.Geocoder
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun MapPickerSheet(
    onDismiss: () -> Unit,
    onLocationSelected: (name: String, lat: Double, lng: Double) -> Unit,
) {
    var selectedLatLng by remember { mutableStateOf<LatLng?>(null) }
    var locationName by remember { mutableStateOf("") }
    var isGeocoding by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(37.5665, 126.9780), 12f)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White),
        ) {
            // 헤더
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "닫기",
                        tint = Color(0xFF555555),
                        modifier = Modifier.size(22.dp),
                    )
                }
                Text(
                    text = "지도에서 위치 선택",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF1A1A1A),
                    modifier = Modifier.weight(1f),
                )
            }

            HorizontalDivider(thickness = 1.dp, color = Color(0xFFF0F0F0))

            // 지도 — 나머지 공간 전부 사용
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                GoogleMap(
                    modifier = Modifier.fillMaxSize(),
                    cameraPositionState = cameraPositionState,
                    uiSettings = MapUiSettings(
                        zoomControlsEnabled = true,
                        myLocationButtonEnabled = false,
                    ),
                    properties = MapProperties(),
                    onMapClick = { latLng ->
                        selectedLatLng = latLng
                        locationName = ""
                        isGeocoding = true
                        scope.launch {
                            locationName = reverseGeocode(context, latLng.latitude, latLng.longitude)
                            isGeocoding = false
                        }
                    },
                ) {
                    selectedLatLng?.let { pos ->
                        Marker(
                            state = MarkerState(position = pos),
                            title = locationName.takeIf { it.isNotBlank() },
                        )
                    }
                }

                if (selectedLatLng == null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 16.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.Black.copy(alpha = 0.6f))
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = "지도를 탭해서 위치를 선택하세요",
                            fontSize = 13.sp,
                            color = Color.White,
                        )
                    }
                }
            }

            // 하단 선택 정보 + 버튼
            HorizontalDivider(thickness = 1.dp, color = Color(0xFFF0F0F0))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 14.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (selectedLatLng != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = Color(0xFF3CC8A1),
                            modifier = Modifier.size(18.dp),
                        )
                        if (isGeocoding) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Color(0xFF3CC8A1),
                            )
                        } else {
                            Text(
                                text = locationName.ifBlank { "위치 확인 중..." },
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF1A1A1A),
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        val pos = selectedLatLng ?: return@Button
                        val name = locationName.ifBlank {
                            String.format("%.5f, %.5f", pos.latitude, pos.longitude)
                        }
                        onLocationSelected(name, pos.latitude, pos.longitude)
                        onDismiss()
                    },
                    enabled = selectedLatLng != null && !isGeocoding,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF3CC8A1),
                        disabledContainerColor = Color(0xFFCCCCCC),
                        disabledContentColor = Color.White,
                    ),
                ) {
                    Text(
                        text = "이 위치 선택",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                    )
                }
            }
        }
    }
}

private suspend fun reverseGeocode(context: Context, lat: Double, lng: Double): String =
    withContext(Dispatchers.IO) {
        try {
            @Suppress("DEPRECATION")
            val addresses = Geocoder(context, Locale.getDefault()).getFromLocation(lat, lng, 1)
            addresses?.firstOrNull()?.let { addr ->
                listOfNotNull(
                    addr.featureName?.takeIf { it.isNotBlank() && !it.all(Char::isDigit) },
                    addr.thoroughfare,
                    addr.subLocality ?: addr.locality,
                ).firstOrNull()
            } ?: String.format("%.5f, %.5f", lat, lng)
        } catch (_: Exception) {
            String.format("%.5f, %.5f", lat, lng)
        }
    }
