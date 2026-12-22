package com.kteee.triply.feature.trip.presentation.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kteee.triply.core.util.AvatarColors
import com.kteee.triply.feature.trip.domain.model.MemberProfile
import com.kteee.triply.feature.trip.domain.model.Trip
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

internal val overviewDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy.MM.dd")
internal val overviewDayOfWeek = mapOf(
    DayOfWeek.MONDAY to "월",
    DayOfWeek.TUESDAY to "화",
    DayOfWeek.WEDNESDAY to "수",
    DayOfWeek.THURSDAY to "목",
    DayOfWeek.FRIDAY to "금",
    DayOfWeek.SATURDAY to "토",
    DayOfWeek.SUNDAY to "일",
)

internal fun parseOverviewDate(text: String): LocalDate? = try {
    LocalDate.parse(text, overviewDateFormatter)
} catch (e: Exception) {
    null
}

private val coverFullDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

internal fun formatCoverDateRange(
    startDate: LocalDate?,
    endDate: LocalDate?,
    fallbackStart: String,
    fallbackEnd: String,
): String {
    if (startDate == null || endDate == null) return "$fallbackStart ~ $fallbackEnd"
    val startStr = "${startDate.format(coverFullDateFormatter)}(${overviewDayOfWeek[startDate.dayOfWeek] ?: ""})"
    val endStr = "${endDate.format(coverFullDateFormatter)}(${overviewDayOfWeek[endDate.dayOfWeek] ?: ""})"
    return "$startStr ~ $endStr"
}

@Composable
internal fun OverviewTab(
    trip: Trip,
    members: List<MemberProfile>,
    currentUserId: String?,
    onInvite: () -> Unit,
    onRemoveMember: (String) -> Unit,
) {
    val startDate = remember(trip.startDate) { parseOverviewDate(trip.startDate) }
    val endDate = remember(trip.endDate) { parseOverviewDate(trip.endDate) }
    val durationLabel = if (startDate != null && endDate != null) {
        val today = LocalDate.now()
        when {
            today < startDate -> {
                val daysLeft = ChronoUnit.DAYS.between(today, startDate)
                "D-$daysLeft"
            }
            today <= endDate -> "여행중"
            else -> "여행종료"
        }
    } else null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        val dateRangeLabel = formatCoverDateRange(
            startDate = startDate,
            endDate = endDate,
            fallbackStart = trip.startDate,
            fallbackEnd = trip.endDate,
        )
        CoverHero(
            tripName = trip.name,
            destination = trip.destination,
            memberCount = trip.members.size.coerceAtLeast(1),
            dateRangeLabel = dateRangeLabel,
            durationLabel = durationLabel,
            coverImageUrl = trip.coverImageUrl,
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 22.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(25.dp),
        ) {
            ScheduleBox(
                startDate = startDate,
                endDate = endDate,
                startFallback = trip.startDate,
                endFallback = trip.endDate,
            )
            if (!trip.description.isNullOrBlank()) {
                DescriptionBox(description = trip.description)
            }
            ParticipantsBox(
                members = members,
                currentUserId = currentUserId,
                isCurrentUserCreator = currentUserId != null && currentUserId == trip.createdBy,
                onInvite = onInvite,
                onRemoveMember = onRemoveMember,
            )
            Spacer(Modifier.height(64.dp))
        }
    }
}

@Composable
private fun CoverHero(
    tripName: String,
    destination: String,
    memberCount: Int,
    dateRangeLabel: String,
    durationLabel: String?,
    coverImageUrl: String?,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(280.dp)
            .background(Color(0xFFEFEFEF)),
    ) {
        if (coverImageUrl != null) {
            AsyncImage(
                model = coverImageUrl,
                contentDescription = tripName,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = "✈️", fontSize = 48.sp)
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f)),
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (durationLabel != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .border(1.dp, Color.White, RoundedCornerShape(20.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = durationLabel,
                        fontSize = 11.sp,
                        lineHeight = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                    )
                }
            }
            Text(
                text = tripName,
                fontSize = 24.sp,
                lineHeight = 30.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.LocationOn, null, tint = Color.White.copy(alpha = 0.92f), modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text(text = destination, fontSize = 13.sp, lineHeight = 17.sp, color = Color.White.copy(alpha = 0.95f))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CalendarToday, null, tint = Color.White.copy(alpha = 0.92f), modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(text = dateRangeLabel, fontSize = 13.sp, lineHeight = 17.sp, color = Color.White.copy(alpha = 0.95f))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Person, null, tint = Color.White.copy(alpha = 0.92f), modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text(text = "${memberCount}명", fontSize = 13.sp, lineHeight = 17.sp, color = Color.White.copy(alpha = 0.95f))
            }
        }
    }
}

@Composable
private fun ScheduleBox(
    startDate: LocalDate?,
    endDate: LocalDate?,
    startFallback: String,
    endFallback: String,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(0.7.dp, Color(0xFFE0E0E0)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 36.dp, vertical = 28.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DateColumn(label = "시작일", date = startDate, fallback = startFallback)
            Box(
                modifier = Modifier.size(30.dp).clip(CircleShape).background(Color(0xFFE6F7F2)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = Color(0xFF3CC8A1), modifier = Modifier.size(16.dp))
            }
            DateColumn(label = "종료일", date = endDate, fallback = endFallback)
        }
    }
}

@Composable
private fun DateColumn(
    label: String,
    date: LocalDate?,
    fallback: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(text = label, fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, color = Color(0xFF888888))
        if (date != null) {
            Text(text = date.format(overviewDateFormatter), fontSize = 20.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1A1A1A))
            Text(text = "${overviewDayOfWeek[date.dayOfWeek] ?: ""}요일", fontSize = 12.sp, lineHeight = 14.sp, color = Color(0xFF888888))
        } else {
            Text(text = fallback, fontSize = 20.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1A1A1A))
        }
    }
}

@Composable
private fun DescriptionBox(description: String) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "여행 소개",
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF555555),
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFF5F5F5))
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Text(
                text = description,
                fontSize = 14.sp,
                lineHeight = 21.sp,
                color = Color(0xFF444444),
            )
        }
    }
}

@Composable
private fun ParticipantsBox(
    members: List<MemberProfile>,
    currentUserId: String?,
    isCurrentUserCreator: Boolean,
    onInvite: () -> Unit,
    onRemoveMember: (String) -> Unit,
) {
    var confirmRemoveUid by remember { mutableStateOf<String?>(null) }
    val confirmMember = members.find { it.uid == confirmRemoveUid }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(text = "참여자", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color(0xFF555555))
                if (members.isNotEmpty()) {
                    Text(text = "${members.size}명 참여중", fontSize = 12.sp, color = Color(0xFF3CC8A1), fontWeight = FontWeight.Medium)
                }
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .border(0.8.dp, Color(0xFF3CC8A1), RoundedCornerShape(20.dp))
                    .clickable(onClick = onInvite)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Default.Add, null, tint = Color(0xFF3CC8A1), modifier = Modifier.size(12.dp))
                Spacer(Modifier.width(2.dp))
                Text(text = "초대하기", fontSize = 12.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF3CC8A1))
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            border = BorderStroke(0.7.dp, Color(0xFFE0E0E0)),
        ) {
            if (members.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 22.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color(0xFF3CC8A1), strokeWidth = 2.dp)
                }
            } else {
                Column {
                    members.forEachIndexed { index, member ->
                        val isMe = member.uid == currentUserId
                        val canRemove = isCurrentUserCreator && !isMe
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 8.dp, top = 13.dp, bottom = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ParticipantAvatar(name = member.name, avatarColor = member.avatarColor, photoUrl = member.photoUrl, size = 32)
                            Spacer(Modifier.width(12.dp))
                            Text(text = member.name, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color(0xFF1A1A1A), modifier = Modifier.weight(1f))
                            when {
                                isMe -> Text(text = "나", fontSize = 12.sp, color = Color(0xFF888888), modifier = Modifier.padding(end = 8.dp))
                                canRemove -> Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(20.dp))
                                        .border(0.8.dp, Color(0xFFE03A3A), RoundedCornerShape(20.dp))
                                        .clickable { confirmRemoveUid = member.uid }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    Text(text = "삭제", fontSize = 12.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFE03A3A))
                                }
                                else -> Spacer(Modifier.width(36.dp))
                            }
                        }
                        if (index < members.size - 1) {
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.5.dp, color = Color(0xFFF0F0F0))
                        }
                    }
                }
            }
        }
    }

    if (confirmMember != null) {
        AlertDialog(
            onDismissRequest = { confirmRemoveUid = null },
            title = { Text(text = "참여자 제거", fontSize = 16.sp, fontWeight = FontWeight.SemiBold) },
            text = { Text(text = "${confirmMember.name}을(를) 여행에서 제거하시겠어요?", fontSize = 14.sp, color = Color(0xFF555555)) },
            confirmButton = {
                TextButton(onClick = { onRemoveMember(confirmMember.uid); confirmRemoveUid = null }) {
                    Text(text = "제거", color = Color(0xFFE53935), fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmRemoveUid = null }) { Text("취소", color = Color(0xFF888888)) }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(16.dp),
        )
    }
}

@Composable
internal fun ParticipantAvatar(
    name: String,
    avatarColor: String?,
    photoUrl: String?,
    size: Int = 36,
) {
    val initial = name.firstOrNull()?.uppercaseChar()?.toString() ?: "?"
    val bgColor = avatarColor?.let { AvatarColors.parse(it) } ?: Color(0xFFEFEFEF)
    Box(
        modifier = Modifier.size(size.dp).clip(CircleShape).background(bgColor),
        contentAlignment = Alignment.Center,
    ) {
        if (avatarColor != null) {
            Text(text = initial, fontSize = (size * 0.42f).sp, fontWeight = FontWeight.SemiBold, color = Color.White)
        }
        if (!photoUrl.isNullOrBlank()) {
            AsyncImage(model = photoUrl, contentDescription = name, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
    }
}
