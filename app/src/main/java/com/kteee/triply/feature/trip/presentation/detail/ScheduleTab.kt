package com.kteee.triply.feature.trip.presentation.detail

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.MarkerComposable
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.MapsComposeExperimentalApi
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.CameraPositionState
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.launch
import com.kteee.triply.feature.trip.domain.model.RouteSegment
import com.kteee.triply.feature.trip.domain.model.ScheduleItem
import com.kteee.triply.feature.trip.domain.model.Trip
import androidx.compose.foundation.lazy.rememberLazyListState
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

@Composable
fun ScheduleTab(
    trip: Trip,
    selectedDayIndex: Int,
    scheduleItems: List<ScheduleItem>,
    scheduleLoading: Boolean,
    routeSegments: Map<String, RouteSegment>,
    onDaySelected: (Int) -> Unit,
    onEditItem: (ScheduleItem) -> Unit,
    onDeleteItem: (String) -> Unit,
    onReorder: (List<ScheduleItem>) -> Unit,
    onMoveModeChange: (toItemId: String, mode: String) -> Unit,
) {
    val days = remember(trip.startDate, trip.endDate) { computeDays(trip.startDate, trip.endDate) }
    var localItems by remember(scheduleItems) { mutableStateOf(scheduleItems) }
    var mapHeight by remember { mutableStateOf(250.dp) }
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(37.5665, 126.9780), 10f)
    }
    val itemsWithCoords = remember(localItems) {
        localItems.filter { it.latitude != null && it.longitude != null }
    }
    LaunchedEffect(itemsWithCoords) {
        if (itemsWithCoords.isEmpty()) return@LaunchedEffect
        if (itemsWithCoords.size == 1) {
            cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(LatLng(itemsWithCoords[0].latitude!!, itemsWithCoords[0].longitude!!), 14f))
        } else {
            val boundsBuilder = LatLngBounds.Builder()
            itemsWithCoords.forEach { boundsBuilder.include(LatLng(it.latitude!!, it.longitude!!)) }
            try {
                cameraPositionState.animate(CameraUpdateFactory.newLatLngBounds(boundsBuilder.build(), 120))
            } catch (_: Exception) {
                val centerLat = itemsWithCoords.map { it.latitude!! }.average()
                val centerLng = itemsWithCoords.map { it.longitude!! }.average()
                cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(LatLng(centerLat, centerLng), 12f))
            }
        }
    }

    val lazyListState = rememberLazyListState()
    val reorderState = rememberReorderableLazyListState(lazyListState) { from, to ->
        localItems = localItems.toMutableList().apply { add(to.index, removeAt(from.index)) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScheduleMap(
            items = localItems,
            routeSegments = routeSegments,
            cameraPositionState = cameraPositionState,
            onMoveModeChange = onMoveModeChange,
            modifier = Modifier.fillMaxWidth().height(mapHeight),
        )

        Box(
            modifier = Modifier.fillMaxWidth().height(24.dp).draggable(
                orientation = Orientation.Vertical,
                state = rememberDraggableState { delta ->
                    with(density) { mapHeight = (mapHeight + delta.toDp()).coerceIn(0.dp, 460.dp) }
                },
            ),
            contentAlignment = Alignment.Center,
        ) {
            Box(modifier = Modifier.width(36.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFFDDDDDD)))
        }

        if (days.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("여행 기간을 확인할 수 없어요", fontSize = 14.sp, color = Color(0xFF888888))
            }
            return
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(days) { index, day ->
                DayChip(label = day.label, selected = index == selectedDayIndex, onClick = { onDaySelected(index) })
            }
        }

        HorizontalDivider(thickness = 1.dp, color = Color(0xFFF0F0F0))

        when {
            scheduleLoading -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color(0xFF3CC8A1), modifier = Modifier.size(32.dp))
            }
            localItems.isEmpty() -> EmptySchedule()
            else -> {
                LazyColumn(
                    state = lazyListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 80.dp),
                ) {
                    itemsIndexed(localItems, key = { _, item -> item.id }) { index, item ->
                        ReorderableItem(reorderState, key = item.id) { isDragging ->
                            ScheduleItemCard(
                                item = item,
                                isFirst = index == 0,
                                isLast = index == localItems.lastIndex,
                                isDragging = isDragging,
                                onTap = {
                                    if (item.latitude != null && item.longitude != null) {
                                        coroutineScope.launch {
                                            cameraPositionState.animate(
                                                CameraUpdateFactory.newLatLngZoom(LatLng(item.latitude, item.longitude), 16f)
                                            )
                                        }
                                    }
                                },
                                onEdit = { onEditItem(item) },
                                dragHandleModifier = Modifier.draggableHandle(onDragStopped = { onReorder(localItems) }),
                            )
                        }
                    }
                }
            }
        }
    }
}

private val SEGMENT_COLORS = listOf(
    Color(0xFF4A90E2),
    Color(0xFFE2844A),
    Color(0xFF9B59B6),
    Color(0xFFE74C3C),
    Color(0xFF27AE60),
    Color(0xFFF39C12),
)

@OptIn(MapsComposeExperimentalApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun ScheduleMap(
    items: List<ScheduleItem>,
    routeSegments: Map<String, RouteSegment>,
    cameraPositionState: CameraPositionState,
    onMoveModeChange: (toItemId: String, mode: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showSheet by remember { mutableStateOf(false) }
    var locationGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        locationGranted = granted
    }
    LaunchedEffect(Unit) {
        if (!locationGranted) permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
    }

    val itemsWithCoords = remember(items) {
        items.filter { it.latitude != null && it.longitude != null }
    }

    Box(modifier = modifier) {
    GoogleMap(
        modifier = Modifier.matchParentSize(),
        cameraPositionState = cameraPositionState,
        uiSettings = MapUiSettings(zoomControlsEnabled = false, myLocationButtonEnabled = locationGranted),
        properties = MapProperties(isMyLocationEnabled = locationGranted),
    ) {
        itemsWithCoords.forEachIndexed { index, item ->
            val segColor = SEGMENT_COLORS[index % SEGMENT_COLORS.size]

            if (index < itemsWithCoords.lastIndex) {
                val nextItem = itemsWithCoords[index + 1]
                val segment = routeSegments[item.id]
                val expectedMode = nextItem.moveMode ?: "driving"
                val isSegmentValid = segment != null && segment.points.size > 1 &&
                    segment.fetchedMode == expectedMode
                if (isSegmentValid) {
                    Polyline(points = segment!!.points, color = segColor, width = 9f)
                } else {
                    Polyline(
                        points = listOf(
                            LatLng(item.latitude!!, item.longitude!!),
                            LatLng(nextItem.latitude!!, nextItem.longitude!!),
                        ),
                        color = segColor.copy(alpha = 0.45f),
                        width = 6f,
                    )
                }
                val durationSeconds = if (isSegmentValid) segment?.durationSeconds else null
                if (durationSeconds != null && durationSeconds > 0 && segment != null) {
                    val modeName = when (segment.fetchedMode) {
                        "driving" -> "자동차"
                        "transit" -> "대중교통"
                        "walking" -> "도보"
                        "bicycling" -> "자전거"
                        else -> segment.fetchedMode
                    }
                    val durationText = " ${formatDuration(durationSeconds)}"
                    val midPoint = if (segment != null && segment.points.size > 1)
                        segment.points[segment.points.size / 2]
                    else
                        LatLng(
                            (item.latitude!! + nextItem.latitude!!) / 2,
                            (item.longitude!! + nextItem.longitude!!) / 2,
                        )
                    MarkerComposable(
                        state = MarkerState(position = midPoint),
                        anchor = Offset(0.5f, 0.5f),
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.White)
                                .border(0.8.dp, Color(0xFFDDDDDD), RoundedCornerShape(4.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = "$modeName$durationText",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF555555),
                                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                            )
                        }
                    }
                }
            }

            MarkerComposable(
                state = MarkerState(position = LatLng(item.latitude!!, item.longitude!!)),
                title = item.title,
                snippet = item.placeName,
            ) {
                Box(
                    modifier = Modifier.size(26.dp).clip(CircleShape).background(segColor),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "${index + 1}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                    )
                }
            }
        }
    }
    if (itemsWithCoords.size >= 2) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 58.dp, top = 15.dp)
                .border(1.dp, Color(0xFF3CC8A1), RoundedCornerShape(20.dp))
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White)
                .clickable { showSheet = true }
                .padding(horizontal = 12.dp, vertical = 4.dp),
        ) {
            Text("이동수단", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF3CC8A1))
        }
    }
    }
    if (showSheet) {
        RouteModeSheet(
            pairs = itemsWithCoords.zipWithNext(),
            routeSegments = routeSegments,
            onMoveModeChange = onMoveModeChange,
            onDismiss = { showSheet = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RouteModeSheet(
    pairs: List<Pair<ScheduleItem, ScheduleItem>>,
    routeSegments: Map<String, RouteSegment>,
    onMoveModeChange: (toItemId: String, mode: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
    ) {
        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 0.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Text(
                    "이동수단 설정",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF1C1C1E),
                )
            }
            itemsIndexed(pairs) { index, (from, to) ->
                val segment = routeSegments[from.id]
                val currentMode = to.moveMode ?: "driving"
                val isSegmentValid = segment != null && segment.fetchedMode == currentMode
                val durationSec = if (isSegmentValid) segment?.durationSeconds else null
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = from.placeName ?: from.title,
                            fontSize = 13.sp,
                            color = Color(0xFF666666),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Text(
                            text = " → ",
                            fontSize = 13.sp,
                            color = Color(0xFFAAAAAA),
                        )
                        Text(
                            text = to.placeName ?: to.title,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF1C1C1E),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (durationSec != null) {
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = formatDuration(durationSec),
                                fontSize = 12.sp,
                                color = Color(0xFF3CC8A1),
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                    ) {
                        val currentMode = to.moveMode ?: "driving"
                        listOf(
                            "driving" to "자동차",
                            "transit" to "대중교통",
                            "walking" to "도보",
                            "bicycling" to "자전거",
                        ).forEach { (modeVal, modeLabel) ->
                            val selected = currentMode == modeVal
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(if (selected) Color(0xFF3CC8A1) else Color(0xFFF2F2F2))
                                    .clickable { onMoveModeChange(to.id, modeVal) }
                                    .padding(horizontal = 14.dp, vertical = 5.dp),
                            ) {
                                Text(
                                    text = modeLabel,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selected) Color.White else Color(0xFF555555),
                                )
                            }
                        }
                    }
                }
                if (index < pairs.lastIndex) {
                    HorizontalDivider(color = Color(0xFFF0F0F0), modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
    }
}

@Composable
private fun ScheduleItemCard(
    item: ScheduleItem,
    isFirst: Boolean,
    isLast: Boolean,
    isDragging: Boolean,
    onTap: () -> Unit,
    onEdit: () -> Unit,
    dragHandleModifier: Modifier,
) {
    Box(modifier = Modifier.fillMaxWidth().alpha(if (isDragging) 0.7f else 1f)) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val lineX = 31.dp.toPx()
            val dotCenterY = 24.dp.toPx()
            val lineColor = Color(0xFFDDDDDD)
            val stroke = 1.dp.toPx()
            if (!isFirst) drawLine(lineColor, Offset(lineX, 0f), Offset(lineX, dotCenterY), stroke)
            if (!isLast) drawLine(lineColor, Offset(lineX, dotCenterY), Offset(lineX, size.height), stroke)
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                Row(
                    modifier = Modifier.weight(1f).clickable(onClick = onTap).padding(start = 20.dp, top = 14.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    // dot
                    Box(modifier = Modifier.size(22.dp), contentAlignment = Alignment.Center) {
                        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(Color(0xFFDDDDDD)))
                    }
                    Spacer(Modifier.width(8.dp))
                    // 시간 Column (시작·종료) — 제목 Column과 분리
                    if (item.startTime != null) {
                        Column(
                            modifier = Modifier.padding(top = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            TimeTag(item.startTime, isEnd = false)
                            if (item.endTime != null) TimeTag(item.endTime, isEnd = true)
                        }
                        Spacer(Modifier.width(15.dp))
                    }
                    // 제목 Column — 장소·메모·사진은 자연스럽게 제목 아래
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = item.title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF1C1C1E),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                        )
                        if (item.placeName != null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.LocationOn, null, Modifier.size(12.dp), tint = Color(0xFFCCCCCC))
                                Spacer(Modifier.width(3.dp))
                                Text(item.placeName, fontSize = 12.sp, color = Color(0xFFAAAAAA), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        if (item.content != null) {
                            Text(item.content, fontSize = 12.5.sp, color = Color(0xFF888888))
                        }
                        if (item.photoUrl != null) {
                            Spacer(Modifier.height(4.dp))
                            AsyncImage(
                                model = item.photoUrl,
                                contentDescription = null,
                                modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(8.dp)),
                                contentScale = ContentScale.Crop,
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier.padding(top = 10.dp).width(48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Box(
                        modifier = Modifier.width(48.dp).height(28.dp).then(dragHandleModifier),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.DragHandle, contentDescription = "드래그로 순서 변경", tint = Color(0xFFD0D0D0), modifier = Modifier.size(20.dp))
                    }
                    Box(
                        modifier = Modifier.size(28.dp).clip(CircleShape).clickable(onClick = onEdit),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "수정", tint = Color(0xFFCCCCCC), modifier = Modifier.size(15.dp))
                    }
                }
            }
            if (!isLast) {
                HorizontalDivider(
                    modifier = Modifier.padding(start = 50.dp, end = 20.dp, top = 4.dp, bottom = 4.dp),
                    thickness = 0.7.dp,
                    color = Color(0xFFF3F3F3),
                )
            }
        }
    }
}

@Composable
private fun TimeTag(time: String, isEnd: Boolean = false, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .border(0.7.dp, Color(0xFFDDDDDD), RoundedCornerShape(4.dp))
            .padding(horizontal = 7.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = time,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = if (isEnd) Color(0xFFAAAAAA) else Color(0xFF3CC8A1),
            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
        )
    }
}

@Composable
private fun DayChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(if (selected) Color(0xFF3CC8A1) else Color(0xFFF2F2F2)).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = if (selected) Color.White else Color(0xFF555555))
    }
}

@Composable
private fun EmptySchedule() {
    Column(modifier = Modifier.fillMaxSize().padding(top = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("🗓️", fontSize = 40.sp)
        Spacer(Modifier.height(12.dp))
        Text("이 날의 일정이 비어있어요", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color(0xFF555555))
        Spacer(Modifier.height(4.dp))
        Text("+ 버튼으로 일정을 추가해보세요", fontSize = 12.sp, color = Color(0xFF888888))
    }
}

internal data class DayInfo(val index: Int, val date: LocalDate, val label: String, val dateLabel: String)

private val tripDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy.MM.dd")
private val chipDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("M/d")

private fun java.time.DayOfWeek.toKorean() = when (this) {
    java.time.DayOfWeek.MONDAY -> "월"; java.time.DayOfWeek.TUESDAY -> "화"
    java.time.DayOfWeek.WEDNESDAY -> "수"; java.time.DayOfWeek.THURSDAY -> "목"
    java.time.DayOfWeek.FRIDAY -> "금"; java.time.DayOfWeek.SATURDAY -> "토"
    java.time.DayOfWeek.SUNDAY -> "일"
}

private fun formatDuration(seconds: Int): String {
    val minutes = (seconds + 59) / 60
    return if (minutes < 60) "${minutes}분"
    else {
        val h = minutes / 60
        val m = minutes % 60
        if (m == 0) "${h}시간" else "${h}시간 ${m}분"
    }
}

internal fun computeDays(startDate: String, endDate: String): List<DayInfo> {
    return try {
        val start = LocalDate.parse(startDate, tripDateFormatter)
        val end = LocalDate.parse(endDate, tripDateFormatter)
        val total = ChronoUnit.DAYS.between(start, end).toInt() + 1
        if (total <= 0) emptyList()
        else (0 until total).map { i ->
            val date = start.plusDays(i.toLong())
            DayInfo(i, date, "${date.format(chipDateFormatter)} (${date.dayOfWeek.toKorean()})", "")
        }
    } catch (_: Exception) { emptyList() }
}
