package com.kteee.triply.feature.trip.presentation.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import android.content.Intent
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import com.kteee.triply.R
import com.kteee.triply.core.util.AvatarColors
import com.kteee.triply.feature.trip.domain.model.Trip
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onCreateTrip: () -> Unit,
    onTripClick: (String) -> Unit = {},
    onOpenMyPage: () -> Unit = {},
    refreshSignal: Boolean = false,
    onRefreshConsumed: () -> Unit = {},
    profileDirtySignal: Boolean = false,
    onProfileDirtyConsumed: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val userInitial by viewModel.userInitial.collectAsState()
    val avatarColor by viewModel.avatarColor.collectAsState()
    val photoUrl by viewModel.photoUrl.collectAsState()

    val filters = remember { TripFilter.entries }
    val pagerState = rememberPagerState(pageCount = { filters.size })
    val coroutineScope = rememberCoroutineScope()
    val currentFilter = filters[pagerState.currentPage]

    // BottomSheet (공유/삭제) 상태
    val context = LocalContext.current
    var sheetTrip by remember { mutableStateOf<Trip?>(null) }
    var deleteTarget by remember { mutableStateOf<Trip?>(null) }

    // 새 여행 생성 등 trips 변경 시 silent reload
    LaunchedEffect(refreshSignal) {
        if (refreshSignal) {
            viewModel.refreshTrips()
            onRefreshConsumed()
        }
    }

    // 프로필(닉네임/사진) 변경 시 우상단 아바타 즉시 갱신
    LaunchedEffect(profileDirtySignal) {
        if (profileDirtySignal) {
            viewModel.reloadProfile()
            onProfileDirtyConsumed()
        }
    }

    Scaffold(
        topBar = {
            Surface(color = Color.White) {
                Row(
                    modifier = Modifier
                        .statusBarsPadding()
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(top = 16.dp, bottom = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.gajabogu_logo),
                        contentDescription = "가자보구",
                        modifier = Modifier.height(24.dp),
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    UserAvatar(
                        initial = userInitial,
                        backgroundColor = avatarColor?.let { AvatarColors.parse(it) },
                        photoUrl = photoUrl,
                        onClick = onOpenMyPage,
                    )
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCreateTrip,
                containerColor = Color(0xFF3CC8A1),
                contentColor = Color.White,
                shape = CircleShape,
                elevation = FloatingActionButtonDefaults.elevation(
                    defaultElevation = 4.dp,
                    pressedElevation = 6.dp,
                ),
                modifier = Modifier.size(56.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "새 여행",
                    modifier = Modifier.size(24.dp),
                )
            }
        },
        containerColor = Color.White,
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when (val state = uiState) {
                is HomeUiState.Loading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = Color(0xFF3CC8A1),
                    )
                }
                is HomeUiState.Error -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = state.message,
                            fontSize = 14.sp,
                            color = Color(0xFF888888),
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        TextButton(onClick = viewModel::loadTrips) {
                            Text(
                                "다시 시도",
                                color = Color(0xFF3CC8A1),
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
                is HomeUiState.Success -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        FilterTabsRow(
                            selected = currentFilter,
                            onSelect = { target ->
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(filters.indexOf(target))
                                }
                            },
                        )
                        if (state.trips.isEmpty()) {
                            EmptyTrips()
                        } else {
                            HorizontalPager(
                                state = pagerState,
                                modifier = Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.Top,
                            ) { page ->
                                TripList(
                                    trips = state.trips,
                                    filter = filters[page],
                                    onTripClick = onTripClick,
                                    onMore = { trip -> sheetTrip = trip },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    sheetTrip?.let { trip ->
        TripActionsSheet(
            onDismiss = { sheetTrip = null },
            onShare = {
                sheetTrip = null
                shareTrip(context, trip)
            },
            onDelete = {
                sheetTrip = null
                deleteTarget = trip
            },
        )
    }

    deleteTarget?.let { trip ->
        DeleteTripDialog(
            tripName = trip.name,
            onConfirm = {
                viewModel.deleteTrip(trip.id)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null },
        )
    }
}

private fun shareTrip(context: android.content.Context, trip: Trip) {
    val text = buildString {
        append("✈️ ${trip.name}\n")
        append("📍 ${trip.destination}\n")
        append("📅 ${trip.startDate} ~ ${trip.endDate}")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, trip.name)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "여행 공유"))
}

@Composable
private fun UserAvatar(
    initial: String,
    backgroundColor: Color?,
    photoUrl: String?,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(33.dp)
            .clip(CircleShape)
            .background(backgroundColor ?: Color(0xFFEFEFEF))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        // 1. 색+이니셜 placeholder — 사진 로딩 중에도 항상 보이게
        if (backgroundColor != null) {
            Text(
                text = initial,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
            )
        }
        // 2. 사진이 있으면 로드 후 그 위를 덮음
        if (!photoUrl.isNullOrBlank()) {
            AsyncImage(
                model = photoUrl,
                contentDescription = "프로필",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
    }
}

@Composable
private fun TripList(
    trips: List<Trip>,
    filter: TripFilter,
    onTripClick: (String) -> Unit,
    onMore: (Trip) -> Unit,
) {
    val today = remember { LocalDate.now() }
    val sorted = remember(trips, today, filter) {
        trips.mapNotNull { trip ->
            val status = statusOf(trip.startDate, trip.endDate, today) ?: return@mapNotNull null
            trip to status
        }.filter { (_, status) -> filter.matches(status) }
            .sortedWith(
                compareBy<Pair<Trip, TripStatus>> { it.second.ordinal }
                    .thenBy { it.first.startDate }
            )
    }

    if (sorted.isEmpty()) {
        EmptyFilterResult(filter)
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 16.dp),
    ) {
        itemsIndexed(sorted, key = { _, item -> item.first.id }) { index, (trip, status) ->
            TripRow(
                trip = trip,
                status = status,
                today = today,
                onClick = { onTripClick(trip.id) },
                onMore = { onMore(trip) },
            )
            if (index < sorted.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 1.dp,
                    color = Color(0xFFF0F0F0),
                )
            }
        }
    }
}

@Composable
private fun TripRow(
    trip: Trip,
    status: TripStatus,
    today: LocalDate,
    onClick: () -> Unit,
    onMore: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .height(IntrinsicSize.Min)
            .padding(start = 16.dp, end = 4.dp, top = 20.dp, bottom = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(width = 104.dp, height = 100.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFFE8E8E8)),
            contentAlignment = Alignment.Center,
        ) {
            if (trip.coverImageUrl != null) {
                AsyncImage(
                    model = trip.coverImageUrl,
                    contentDescription = trip.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Text(text = "✈️", fontSize = 24.sp)
            }
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StatusBadge(status = status, label = badgeLabelOf(trip, status, today))
            Text(
                text = trip.name,
                fontSize = 16.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1A1A1A),
                maxLines = 1,
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(16.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = Color(0xFF888888),
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = trip.destination,
                        fontSize = 12.sp,
                        lineHeight = 14.sp,
                        color = Color(0xFF888888),
                        maxLines = 1,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(16.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = null,
                            tint = Color(0xFF888888),
                            modifier = Modifier.size(13.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = formatDateRange(trip.startDate, trip.endDate),
                        fontSize = 12.sp,
                        lineHeight = 14.sp,
                        color = Color(0xFF888888),
                        maxLines = 1,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(16.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = Color(0xFF888888),
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${trip.members.size}명",
                        fontSize = 12.sp,
                        lineHeight = 14.sp,
                        color = Color(0xFF888888),
                    )
                }
            }
        }
        IconButton(
            onClick = onMore,
            modifier = Modifier
                .align(Alignment.Top)
                .size(32.dp),
        ) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = "더보기",
                tint = Color(0xFF888888),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun StatusBadge(status: TripStatus, label: String) {
    val (bg, fg) = when (status) {
        TripStatus.ONGOING -> Color(0xFFE6F7F2) to Color(0xFF3CC8A1)
        TripStatus.UPCOMING -> Color(0xFFFFEFDF) to Color(0xFFEC8B3D)
        TripStatus.COMPLETED -> Color(0xFFEFEFEF) to Color(0xFF888888)
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(bg)
            .padding(horizontal = 6.dp, vertical = 0.dp),
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = fg,
        )
    }
}

private fun badgeLabelOf(trip: Trip, status: TripStatus, today: LocalDate): String {
    return when (status) {
        TripStatus.UPCOMING -> {
            val days = try {
                val start = LocalDate.parse(trip.startDate, cardDateFormatter)
                ChronoUnit.DAYS.between(today, start).toInt()
            } catch (e: Exception) {
                null
            }
            when {
                days == null -> status.label
                days == 0 -> "D-DAY"
                days > 0 -> "D-$days"
                else -> status.label
            }
        }
        else -> status.label
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TripActionsSheet(
    onDismiss: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        dragHandle = { BottomSheetDefaults.DragHandle(color = Color(0xFFE0E0E0)) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
        ) {
            SheetActionRow(
                label = "공유",
                color = Color(0xFF1A1A1A),
                onClick = onShare,
            )
            HorizontalDivider(thickness = 1.dp, color = Color(0xFFF0F0F0))
            SheetActionRow(
                label = "삭제",
                color = Color(0xFFE03A3A),
                onClick = onDelete,
            )
        }
    }
}

@Composable
private fun SheetActionRow(
    label: String,
    color: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 18.dp),
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            color = color,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun DeleteTripDialog(
    tripName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Text(
                "여행 삭제",
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF1A1A1A),
            )
        },
        text = {
            Text(
                "'$tripName' 여행을 정말 삭제하시겠어요?\n복구할 수 없습니다.",
                fontSize = 14.sp,
                color = Color(0xFF555555),
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    "삭제",
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    "취소",
                    color = Color(0xFF888888),
                    fontWeight = FontWeight.Medium,
                )
            }
        },
    )
}

@Composable
private fun EmptyTrips() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = "✈️", fontSize = 48.sp)
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "아직 여행이 없어요",
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF1A1A1A),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "+ 버튼으로 첫 여행을 만들어보세요",
                fontSize = 14.sp,
                color = Color(0xFF888888),
            )
        }
    }
}

private enum class TripStatus(val label: String) {
    ONGOING("여행중"),
    UPCOMING("여행예정"),
    COMPLETED("여행완료"),
}

private enum class TripFilter(val label: String) {
    ALL("전체"),
    UPCOMING("여행예정"),
    ONGOING("여행중"),
    COMPLETED("여행완료"),
}

private fun TripFilter.matches(status: TripStatus): Boolean = when (this) {
    TripFilter.ALL -> true
    TripFilter.UPCOMING -> status == TripStatus.UPCOMING
    TripFilter.ONGOING -> status == TripStatus.ONGOING
    TripFilter.COMPLETED -> status == TripStatus.COMPLETED
}

@Composable
private fun FilterTabsRow(
    selected: TripFilter,
    onSelect: (TripFilter) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White),
    ) {
        HorizontalDivider(
            modifier = Modifier.align(Alignment.BottomCenter),
            thickness = 1.dp,
            color = Color(0xFFE5E5E5),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            TripFilter.entries.forEach { item ->
                UnderlineTab(
                    label = item.label,
                    selected = selected == item,
                    onClick = { onSelect(item) },
                )
            }
        }
    }
}

@Composable
private fun UnderlineTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(IntrinsicSize.Max)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) Color(0xFF3CC8A1) else Color(0xFF888888),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(if (selected) Color(0xFF3CC8A1) else Color.Transparent),
        )
    }
}

@Composable
private fun EmptyFilterResult(filter: TripFilter) {
    val message = when (filter) {
        TripFilter.UPCOMING -> "예정된 여행이 없어요"
        TripFilter.ONGOING -> "진행 중인 여행이 없어요"
        TripFilter.COMPLETED -> "완료된 여행이 없어요"
        TripFilter.ALL -> "여행이 없어요"
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 80.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = message,
            fontSize = 14.sp,
            color = Color(0xFF888888),
        )
    }
}

private val cardDateFormatter = DateTimeFormatter.ofPattern("yyyy.MM.dd")

private fun statusOf(startDate: String, endDate: String, today: LocalDate): TripStatus? {
    return try {
        val start = LocalDate.parse(startDate, cardDateFormatter)
        val end = LocalDate.parse(endDate, cardDateFormatter)
        when {
            today.isBefore(start) -> TripStatus.UPCOMING
            today.isAfter(end) -> TripStatus.COMPLETED
            else -> TripStatus.ONGOING
        }
    } catch (e: Exception) {
        null
    }
}

private val fullDateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
private val koreanDayOfWeek = mapOf(
    java.time.DayOfWeek.MONDAY to "월",
    java.time.DayOfWeek.TUESDAY to "화",
    java.time.DayOfWeek.WEDNESDAY to "수",
    java.time.DayOfWeek.THURSDAY to "목",
    java.time.DayOfWeek.FRIDAY to "금",
    java.time.DayOfWeek.SATURDAY to "토",
    java.time.DayOfWeek.SUNDAY to "일",
)

private fun formatDateRange(startDate: String, endDate: String): String {
    return try {
        val start = LocalDate.parse(startDate, cardDateFormatter)
        val end = LocalDate.parse(endDate, cardDateFormatter)
        val startStr = "${start.format(fullDateFormatter)}(${koreanDayOfWeek[start.dayOfWeek]})"
        val endStr = "${end.format(fullDateFormatter)}(${koreanDayOfWeek[end.dayOfWeek]})"
        "$startStr ~ $endStr"
    } catch (e: Exception) {
        "$startDate ~ $endDate"
    }
}
