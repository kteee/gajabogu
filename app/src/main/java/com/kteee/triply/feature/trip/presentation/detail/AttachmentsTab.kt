package com.kteee.triply.feature.trip.presentation.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kteee.triply.feature.trip.domain.model.Attachment
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val dateFormatter = DateTimeFormatter.ofPattern("yyyy.MM.dd")

private val CATEGORY_ORDER = listOf("항공권", "숙소", "액티비티", "식당/카페", "교통", "기타")

@Composable
fun AttachmentsTab(
    attachments: List<Attachment>,
    loading: Boolean,
    uploading: Boolean,
    onDelete: (Attachment) -> Unit,
    onOpen: (Attachment) -> Unit,
    onReorder: (List<Attachment>) -> Unit,
) {
    var localItems by remember(attachments) { mutableStateOf(attachments) }

    val lazyListState = rememberLazyListState()
    val reorderState = rememberReorderableLazyListState(lazyListState) { from, to ->
        val fromKey = from.key
        val toKey = to.key
        // 헤더는 이동 불가
        if ((fromKey as? String)?.startsWith("header_") == true) return@rememberReorderableLazyListState
        if ((toKey as? String)?.startsWith("header_") == true) return@rememberReorderableLazyListState
        val fromItem = localItems.find { it.id == fromKey } ?: return@rememberReorderableLazyListState
        val toItem = localItems.find { it.id == toKey } ?: return@rememberReorderableLazyListState
        // 같은 카테고리 내에서만 이동
        if (fromItem.category != toItem.category) return@rememberReorderableLazyListState
        val fromIdx = localItems.indexOf(fromItem)
        val toIdx = localItems.indexOf(toItem)
        localItems = localItems.toMutableList().apply { add(toIdx, removeAt(fromIdx)) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            loading -> {
                CircularProgressIndicator(
                    color = Color(0xFF3CC8A1),
                    modifier = Modifier.size(32.dp).align(Alignment.Center),
                )
            }
            localItems.isEmpty() -> EmptyAttachments()
            else -> {
                val grouped = localItems.groupBy { it.category }
                val sortedGroups = grouped.entries.sortedBy { (cat, _) ->
                    val idx = CATEGORY_ORDER.indexOf(cat)
                    if (idx < 0) Int.MAX_VALUE else idx
                }
                LazyColumn(
                    state = lazyListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 80.dp),
                ) {
                    sortedGroups.forEach { (category, items) ->
                        item(key = "header_$category") {
                            Text(
                                text = category,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF1A1A1A),
                                modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
                            )
                        }
                        items(items, key = { it.id }) { attachment ->
                            ReorderableItem(reorderState, key = attachment.id) { isDragging ->
                                AttachmentRow(
                                    attachment = attachment,
                                    isDragging = isDragging,
                                    onTap = { onOpen(attachment) },
                                    onDelete = { onDelete(attachment) },
                                    dragHandleModifier = Modifier.draggableHandle(
                                        onDragStopped = { onReorder(localItems) },
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }

        if (uploading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.35f)),
                contentAlignment = Alignment.Center,
            ) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 32.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(color = Color(0xFF3CC8A1), modifier = Modifier.size(36.dp))
                        Text("업로드 중...", fontSize = 14.sp, color = Color(0xFF555555))
                    }
                }
            }
        }
    }
}

@Composable
private fun AttachmentRow(
    attachment: Attachment,
    isDragging: Boolean,
    onTap: () -> Unit,
    onDelete: () -> Unit,
    dragHandleModifier: Modifier,
) {
    var showDeleteDialog by remember { mutableStateOf(false) }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = Color.White,
            title = { Text("파일 삭제", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1A1A1A)) },
            text = { Text("'${attachment.name}'을(를) 삭제하시겠습니까?", fontSize = 14.sp, color = Color(0xFF555555)) },
            confirmButton = {
                TextButton(onClick = { onDelete(); showDeleteDialog = false }) {
                    Text("삭제", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("취소", color = Color(0xFF888888))
                }
            },
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (isDragging) 0.7f else 1f)
            .background(if (isDragging) Color(0xFFF8F8F8) else Color.White),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 클릭 가능 영역
        Row(
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onTap)
                .padding(top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FilePreview(attachment = attachment, modifier = Modifier.size(48.dp))

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = attachment.name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF1A1A1A),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(formatFileSize(attachment.size), fontSize = 12.sp, color = Color(0xFF888888))
                    if (attachment.uploadedAt > 0L) {
                        Text(formatDate(attachment.uploadedAt), fontSize = 12.sp, color = Color(0xFFAAAAAA))
                    }
                }
            }
        }

        // 휴지통 — 클릭 영역 밖
        IconButton(onClick = { showDeleteDialog = true }, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Default.Delete, contentDescription = "삭제", tint = Color(0xFFDDDDDD), modifier = Modifier.size(20.dp))
        }

        // 드래그 핸들
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(40.dp)
                .then(dragHandleModifier),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Default.DragHandle,
                contentDescription = "드래그로 순서 변경",
                tint = Color(0xFFCCCCCC),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun FilePreview(attachment: Attachment, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xFFF5F5F5)),
        contentAlignment = Alignment.Center,
    ) {
        if (attachment.mimeType.startsWith("image/") && attachment.url.isNotBlank()) {
            AsyncImage(
                model = attachment.url,
                contentDescription = attachment.name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            val (icon, tint) = fileIconAndTint(attachment.mimeType)
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(28.dp))
        }
    }
}

private fun fileIconAndTint(mimeType: String): Pair<ImageVector, Color> = when {
    mimeType.startsWith("image/") -> Icons.Default.Image to Color(0xFF4CAF50)
    mimeType == "application/pdf" -> Icons.Default.PictureAsPdf to Color(0xFFF44336)
    mimeType.startsWith("text/") -> Icons.Default.Description to Color(0xFF2196F3)
    else -> Icons.Default.InsertDriveFile to Color(0xFF9E9E9E)
}

private fun formatFileSize(bytes: Long): String = when {
    bytes <= 0L -> ""
    bytes < 1024L -> "$bytes B"
    bytes < 1024L * 1024L -> "${bytes / 1024} KB"
    else -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
}

private fun formatDate(epochMillis: Long): String = runCatching {
    Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).format(dateFormatter)
}.getOrDefault("")

@Composable
private fun EmptyAttachments() {
    Column(
        modifier = Modifier.fillMaxSize().padding(top = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = "📎", fontSize = 40.sp)
        Spacer(Modifier.height(12.dp))
        Text("첨부파일이 없어요", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color(0xFF555555))
        Spacer(Modifier.height(4.dp))
        Text("+ 버튼으로 티켓, 예약확인서를 올려보세요", fontSize = 12.sp, color = Color(0xFF888888))
    }
}
