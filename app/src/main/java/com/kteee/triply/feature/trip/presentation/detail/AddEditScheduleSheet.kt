package com.kteee.triply.feature.trip.presentation.detail

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kteee.triply.feature.trip.domain.model.PlaceDetail
import com.kteee.triply.feature.trip.domain.model.PlacePrediction
import com.kteee.triply.feature.trip.domain.model.ScheduleItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditScheduleSheet(
    editItem: ScheduleItem?,
    placePredictions: List<PlacePrediction>,
    selectedPlace: PlaceDetail?,
    photoUrl: String?,
    photoUploading: Boolean,
    onSelectPhoto: (Uri) -> Unit,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        placeName: String?, placeId: String?, placeSyncedAt: Long?, lat: Double?, lng: Double?,
        startTime: String?, endTime: String?,
        content: String?, photoUrl: String?,
    ) -> Unit,
    onDelete: (() -> Unit)?,
    onSearchPlaces: (String) -> Unit,
    onSelectPlace: (placeId: String) -> Unit,
    onClearPredictions: () -> Unit,
) {
    var title           by remember { mutableStateOf(editItem?.title ?: "") }
    var startTime       by remember { mutableStateOf(editItem?.startTime) }
    var endTime         by remember { mutableStateOf(editItem?.endTime) }
    var content         by remember { mutableStateOf(editItem?.content ?: "") }
    var currentPhotoUrl by remember { mutableStateOf(editItem?.photoUrl) }

    var placeName by remember { mutableStateOf(editItem?.placeName) }
    var placeId       by remember { mutableStateOf(editItem?.placeId) }
    var placeSyncedAt by remember { mutableStateOf(editItem?.placeSyncedAt) }
    var lat       by remember { mutableStateOf(editItem?.latitude) }
    var lng       by remember { mutableStateOf(editItem?.longitude) }
    var query     by remember { mutableStateOf(editItem?.placeName ?: "") }

    var showPlaceSearch    by remember { mutableStateOf(false) }
    var showDeleteDialog   by remember { mutableStateOf(false) }
    var showMapPicker      by remember { mutableStateOf(false) }
    var showStartTimePicker by remember { mutableStateOf(false) }
    var showEndTimePicker   by remember { mutableStateOf(false) }
    var showPhotoPreview   by remember { mutableStateOf(false) }

    LaunchedEffect(photoUrl) { if (photoUrl != null) currentPhotoUrl = photoUrl }

    LaunchedEffect(selectedPlace) {
        selectedPlace?.let { detail ->
            placeName = detail.name
            placeId = detail.placeId
            placeSyncedAt = System.currentTimeMillis()
            lat = detail.latitude
            lng = detail.longitude
            query = detail.name
            onClearPredictions()
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onSelectPhoto(uri)
    }

    if (showDeleteDialog && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = Color.White,
            title = { Text("일정 삭제", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1A1A1A)) },
            text = { Text("이 일정을 삭제하시겠습니까?", fontSize = 14.sp, color = Color(0xFF555555)) },
            confirmButton = {
                TextButton(onClick = { onDelete(); showDeleteDialog = false; onDismiss() }) {
                    Text("삭제", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text("취소", color = Color(0xFF888888)) } },
        )
    }

    if (showPhotoPreview && currentPhotoUrl != null) {
        Dialog(
            onDismissRequest = { showPhotoPreview = false },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.92f))
                    .clickable { showPhotoPreview = false },
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model = currentPhotoUrl,
                    contentDescription = null,
                    modifier = Modifier.fillMaxWidth(),
                    contentScale = ContentScale.Fit,
                )
                IconButton(
                    onClick = { showPhotoPreview = false },
                    modifier = Modifier.align(Alignment.TopEnd).padding(12.dp).statusBarsPadding(),
                ) {
                    Icon(Icons.Default.Close, contentDescription = "닫기", tint = Color.White, modifier = Modifier.size(24.dp))
                }
            }
        }
    }

    if (showMapPicker) {
        MapPickerSheet(
            onDismiss = { showMapPicker = false },
            onLocationSelected = { name, pickedLat, pickedLng ->
                placeName = name; lat = pickedLat; lng = pickedLng; query = name
                placeId = null; placeSyncedAt = null   // 지도에서 직접 고른 위치는 장소 ID가 없음
                onClearPredictions()
                showMapPicker = false
                showPlaceSearch = false
            },
        )
    }

    if (showStartTimePicker) {
        ScheduleTimePickerDialog(initialTime = startTime, onDismiss = { showStartTimePicker = false },
            onConfirm = { h, m -> startTime = "%02d:%02d".format(h, m); showStartTimePicker = false })
    }
    if (showEndTimePicker) {
        ScheduleTimePickerDialog(initialTime = endTime, onDismiss = { showEndTimePicker = false },
            onConfirm = { h, m -> endTime = "%02d:%02d".format(h, m); showEndTimePicker = false })
    }

    if (showPlaceSearch) {
        PlaceSearchOverlay(
            initialQuery = query,
            predictions = placePredictions,
            onSearch = onSearchPlaces,
            onSelectPlace = { placeId, primaryText ->
                placeName = primaryText
                query = primaryText
                onSelectPlace(placeId)
                showPlaceSearch = false
            },
            onMapPick = { showMapPicker = true },
            onClearPredictions = onClearPredictions,
            onDismiss = { showPlaceSearch = false; onClearPredictions() },
        )
    }

    Dialog(
        onDismissRequest = { onClearPredictions(); onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().statusBarsPadding().background(Color.White),
        ) {
            // 헤더
            Row(
                modifier = Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { onClearPredictions(); onDismiss() }) {
                    Icon(Icons.Default.Close, contentDescription = "닫기", tint = Color(0xFF555555), modifier = Modifier.size(22.dp))
                }
                Text(
                    text = if (editItem == null) "일정 추가" else "일정 수정",
                    fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1A1A1A),
                    modifier = Modifier.weight(1f),
                )
                if (onDelete != null) {
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "삭제", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = Color(0xFFF0F0F0))

            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp).padding(top = 20.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                SheetInputField("제목", title, { title = it }, "예: 경복궁 관람")

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TimePickerField("시작 시간", startTime, { showStartTimePicker = true }, { startTime = null }, Modifier.weight(1f))
                    TimePickerField("종료 시간", endTime, { showEndTimePicker = true }, { endTime = null }, Modifier.weight(1f))
                }

                // 단일 장소
                PlacePickerRow(
                    label = "장소",
                    placeName = placeName,
                    icon = Icons.Default.LocationOn,
                    onClick = { showPlaceSearch = true },
                    onClear = { placeName = null; placeId = null; placeSyncedAt = null; lat = null; lng = null; query = "" },
                )

                SheetInputField("메모", content, { content = it }, "메모를 입력하세요", singleLine = false)

                // 사진
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("사진", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Color(0xFF555555), modifier = Modifier.padding(start = 4.dp))
                    if (currentPhotoUrl != null) {
                        Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))) {
                            AsyncImage(model = currentPhotoUrl, contentDescription = null, modifier = Modifier.fillMaxWidth().clickable { showPhotoPreview = true }, contentScale = ContentScale.FillWidth)
                            if (photoUploading) {
                                Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(32.dp), strokeWidth = 2.5.dp)
                                }
                            }
                            IconButton(onClick = { currentPhotoUrl = null },
                                modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(30.dp).background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(15.dp))) {
                                Icon(Icons.Default.Close, contentDescription = "사진 삭제", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                            Box(modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp).clip(RoundedCornerShape(8.dp))
                                .background(Color.Black.copy(alpha = 0.5f))
                                .clickable { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)) {
                                Text("변경", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Medium)
                            }
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxWidth().height(100.dp).clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFF5F5F5)).border(0.7.dp, Color(0xFFE0E0E0), RoundedCornerShape(10.dp))
                            .clickable { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            contentAlignment = Alignment.Center) {
                            if (photoUploading) {
                                CircularProgressIndicator(color = Color(0xFF3CC8A1), modifier = Modifier.size(28.dp), strokeWidth = 2.dp)
                            } else {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.CameraAlt, contentDescription = null, tint = Color(0xFFAAAAAA), modifier = Modifier.size(28.dp))
                                    Text("사진 추가", fontSize = 13.sp, color = Color(0xFFAAAAAA))
                                }
                            }
                        }
                    }
                }
            }

            Surface(modifier = Modifier.windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars)), color = Color.White) {
                Button(
                    onClick = {
                        onSave(
                            title.trim(),
                            placeName?.takeIf { it.isNotBlank() },
                            placeId, placeSyncedAt,
                            lat, lng,
                            startTime, endTime,
                            content.trim().takeIf { it.isNotBlank() },
                            currentPhotoUrl,
                        )
                    },
                    enabled = title.isNotBlank() && startTime != null,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp).height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3CC8A1), disabledContainerColor = Color(0xFFCCCCCC), disabledContentColor = Color.White),
                ) {
                    Text("저장", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun PlacePickerRow(label: String, placeName: String?, icon: ImageVector, onClick: () -> Unit, onClear: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Color(0xFF555555), modifier = Modifier.padding(start = 4.dp))
        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color.White)
                .border(0.7.dp, if (placeName != null) Color(0xFF3CC8A1) else Color(0xFFE0E0E0), RoundedCornerShape(10.dp))
                .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                Icon(icon, contentDescription = null, tint = if (placeName != null) Color(0xFF3CC8A1) else Color(0xFFCCCCCC), modifier = Modifier.size(16.dp))
                Text(
                    text = placeName ?: "장소 선택",
                    fontSize = 14.sp, color = if (placeName != null) Color(0xFF1A1A1A) else Color(0xFFCCCCCC),
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            if (placeName != null) {
                Icon(Icons.Default.Close, contentDescription = "지우기", tint = Color(0xFFCCCCCC),
                    modifier = Modifier.size(15.dp).clickable(onClick = onClear))
            } else {
                Icon(Icons.Default.Search, contentDescription = null, tint = Color(0xFFCCCCCC), modifier = Modifier.size(15.dp))
            }
        }
    }
}

@Composable
private fun PlaceSearchOverlay(
    initialQuery: String,
    predictions: List<PlacePrediction>,
    onSearch: (String) -> Unit,
    onSelectPlace: (placeId: String, primaryText: String) -> Unit,
    onMapPick: () -> Unit,
    onClearPredictions: () -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf(initialQuery) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(query) {
        if (query.isBlank()) { onClearPredictions(); return@LaunchedEffect }
        delay(300)
        onSearch(query)
    }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Dialog(onDismissRequest = { onClearPredictions(); onDismiss() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(modifier = Modifier.fillMaxSize().background(Color.White)) {
            Row(modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 12.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onClearPredictions(); onDismiss() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "뒤로", tint = Color(0xFF555555), modifier = Modifier.size(22.dp))
                }
                BasicTextField(
                    value = query, onValueChange = { query = it },
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(Color(0xFFF5F5F5))
                        .padding(horizontal = 14.dp, vertical = 12.dp).focusRequester(focusRequester),
                    textStyle = TextStyle(fontSize = 15.sp, color = Color(0xFF1A1A1A)),
                    cursorBrush = SolidColor(Color(0xFF3CC8A1)), singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (query.isEmpty()) Text("장소 이름 검색...", fontSize = 15.sp, color = Color(0xFFCCCCCC))
                            inner()
                        }
                    },
                )
                if (query.isNotEmpty()) {
                    Spacer(Modifier.width(4.dp))
                    IconButton(onClick = { query = ""; onClearPredictions() }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "지우기", tint = Color(0xFF888888), modifier = Modifier.size(18.dp))
                    }
                }
            }
            HorizontalDivider(color = Color(0xFFF0F0F0))
            Row(modifier = Modifier.fillMaxWidth().clickable { onMapPick() }.padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Default.Map, contentDescription = null, tint = Color(0xFF3CC8A1), modifier = Modifier.size(20.dp))
                Text("지도에서 직접 선택", fontSize = 14.sp, color = Color(0xFF3CC8A1), fontWeight = FontWeight.Medium)
            }
            if (predictions.isNotEmpty()) {
                HorizontalDivider(color = Color(0xFFF0F0F0))
                LazyColumn {
                    items(predictions, key = { it.placeId }) { prediction ->
                        Row(modifier = Modifier.fillMaxWidth().clickable { onSelectPlace(prediction.placeId, prediction.primaryText) }
                            .padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color(0xFF3CC8A1), modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(prediction.primaryText, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color(0xFF1A1A1A))
                                if (prediction.secondaryText.isNotBlank()) Text(prediction.secondaryText, fontSize = 12.sp, color = Color(0xFF888888))
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(start = 50.dp), color = Color(0xFFF5F5F5))
                    }
                }
            }
        }
    }
}

@Composable
private fun TimePickerField(label: String, time: String?, onClick: () -> Unit, onClear: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Color(0xFF555555), modifier = Modifier.padding(start = 4.dp))
        Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color.White)
            .border(0.7.dp, if (time != null) Color(0xFF3CC8A1) else Color(0xFFE0E0E0), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.AccessTime, contentDescription = null, tint = if (time != null) Color(0xFF3CC8A1) else Color(0xFFCCCCCC), modifier = Modifier.size(16.dp))
                Text(text = time ?: "선택", fontSize = 14.sp, color = if (time != null) Color(0xFF1A1A1A) else Color(0xFFCCCCCC))
            }
            if (time != null) Icon(Icons.Default.Close, contentDescription = "지우기", tint = Color(0xFFCCCCCC), modifier = Modifier.size(15.dp).clickable(onClick = onClear))
        }
    }
}

@Composable
private fun ScheduleTimePickerDialog(initialTime: String?, onDismiss: () -> Unit, onConfirm: (Int, Int) -> Unit) {
    val (initHour, initMinute) = parseTimeOrDefault(initialTime)
    var selectedHour by remember { mutableIntStateOf(initHour) }
    var selectedMinute by remember { mutableIntStateOf(initMinute) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = Color.White, shadowElevation = 8.dp, modifier = Modifier.width(280.dp)) {
            Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("시간 선택", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1A1A1A), modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    TimeWheelColumn(24, initHour) { selectedHour = it }
                    Text(":", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1A1A1A), modifier = Modifier.padding(horizontal = 16.dp).offset(y = (-4).dp))
                    TimeWheelColumn(60, initMinute) { selectedMinute = it }
                }
                Row(modifier = Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onDismiss) { Text("취소", color = Color(0xFF888888), fontWeight = FontWeight.Medium) }
                    Spacer(Modifier.width(4.dp))
                    TextButton(onClick = { onConfirm(selectedHour, selectedMinute) }) { Text("확인", color = Color(0xFF3CC8A1), fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TimeWheelColumn(count: Int, initial: Int, onValueChange: (Int) -> Unit) {
    val itemHeight = 52.dp
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initial)
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)
    val selectedIndex by remember { derivedStateOf { listState.firstVisibleItemIndex } }
    LaunchedEffect(listState) { snapshotFlow { listState.firstVisibleItemIndex }.distinctUntilChanged().collect { onValueChange(it) } }
    Box(modifier = Modifier.height(itemHeight * 3).width(64.dp)) {
        Box(modifier = Modifier.align(Alignment.Center).fillMaxWidth().height(itemHeight).background(Color(0xFFE6F7F2), RoundedCornerShape(10.dp)))
        LazyColumn(state = listState, flingBehavior = flingBehavior, modifier = Modifier.fillMaxSize()) {
            item(key = "top") { Spacer(Modifier.height(itemHeight)) }
            items(count, key = { it }) { index ->
                val isSelected = index == selectedIndex
                Box(modifier = Modifier.fillMaxWidth().height(itemHeight), contentAlignment = Alignment.Center) {
                    Text("%02d".format(index), fontSize = if (isSelected) 22.sp else 17.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) Color(0xFF1A1A1A) else Color(0xFFCCCCCC))
                }
            }
            item(key = "bottom") { Spacer(Modifier.height(itemHeight)) }
        }
    }
}

private fun parseTimeOrDefault(time: String?): Pair<Int, Int> {
    if (time == null) return Pair(9, 0)
    val parts = time.split(":")
    return Pair(parts.getOrNull(0)?.toIntOrNull() ?: 9, parts.getOrNull(1)?.toIntOrNull() ?: 0)
}


@Composable
private fun SheetInputField(label: String, value: String, onValueChange: (String) -> Unit, placeholder: String, singleLine: Boolean = true) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Color(0xFF555555), modifier = Modifier.padding(start = 4.dp))
        val fieldStyle = TextStyle(fontSize = 15.sp, color = Color(0xFF1A1A1A))
        BasicTextField(
            value = value, onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth().then(if (singleLine) Modifier.height(52.dp) else Modifier.heightIn(min = 100.dp))
                .clip(RoundedCornerShape(10.dp)).background(Color.White).border(0.7.dp, Color(0xFFE0E0E0), RoundedCornerShape(10.dp))
                .padding(horizontal = 15.dp, vertical = 13.dp),
            textStyle = fieldStyle, cursorBrush = SolidColor(Color(0xFF3CC8A1)),
            singleLine = singleLine, minLines = if (singleLine) 1 else 3,
            decorationBox = { inner ->
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart) {
                    if (value.isEmpty()) BasicText(text = placeholder, style = fieldStyle.copy(color = Color(0xFFCCCCCC)))
                    inner()
                }
            },
        )
    }
}
