package com.kteee.triply.feature.trip.presentation.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kteee.triply.feature.trip.domain.model.PackingItem
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
fun ItemsTab(
    packingItems: List<PackingItem>,
    packingLoading: Boolean,
    onToggle: (itemId: String, isChecked: Boolean) -> Unit,
    onDelete: (itemId: String) -> Unit,
    onReorder: (List<PackingItem>) -> Unit,
) {
    var localItems by remember(packingItems) { mutableStateOf(packingItems) }

    val lazyListState = rememberLazyListState()
    val reorderState = rememberReorderableLazyListState(lazyListState) { from, to ->
        val fromKey = from.key
        val toKey = to.key
        // 헤더·스페이서는 이동 불가
        if ((fromKey as? String)?.startsWith("header_") == true) return@rememberReorderableLazyListState
        if ((toKey as? String)?.startsWith("header_") == true) return@rememberReorderableLazyListState
        if ((fromKey as? String)?.startsWith("spacer_") == true) return@rememberReorderableLazyListState
        if ((toKey as? String)?.startsWith("spacer_") == true) return@rememberReorderableLazyListState
        val fromItem = localItems.find { it.id == fromKey } ?: return@rememberReorderableLazyListState
        val toItem = localItems.find { it.id == toKey } ?: return@rememberReorderableLazyListState
        // 같은 카테고리 내에서만
        if (fromItem.category != toItem.category) return@rememberReorderableLazyListState
        val fromIdx = localItems.indexOf(fromItem)
        val toIdx = localItems.indexOf(toItem)
        localItems = localItems.toMutableList().apply { add(toIdx, removeAt(fromIdx)) }
    }

    when {
        packingLoading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color(0xFF3CC8A1), modifier = Modifier.size(32.dp))
            }
        }
        localItems.isEmpty() -> EmptyPackingList()
        else -> {
            val grouped = localItems.groupBy { it.category }
            LazyColumn(
                state = lazyListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 80.dp),
            ) {
                grouped.forEach { (category, items) ->
                    item(key = "header_$category") {
                        CategoryHeader(
                            category = category,
                            checkedCount = items.count { it.isChecked },
                            totalCount = items.size,
                        )
                    }
                    items(items, key = { it.id }) { item ->
                        ReorderableItem(reorderState, key = item.id) { isDragging ->
                            PackingItemRow(
                                item = item,
                                isDragging = isDragging,
                                onToggle = { onToggle(item.id, !item.isChecked) },
                                onDelete = { onDelete(item.id) },
                                dragHandleModifier = Modifier.draggableHandle(
                                    onDragStopped = { onReorder(localItems) },
                                ),
                            )
                        }
                    }
                    item(key = "spacer_$category") { Spacer(Modifier.height(8.dp)) }
                }
            }
        }
    }
}

@Composable
private fun CategoryHeader(
    category: String,
    checkedCount: Int,
    totalCount: Int,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = category,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF1A1A1A),
        )
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (checkedCount == totalCount) Color(0xFF3CC8A1) else Color(0xFFF0F0F0))
                .padding(horizontal = 8.dp, vertical = 2.dp),
        ) {
            Text(
                text = "$checkedCount / $totalCount",
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = if (checkedCount == totalCount) Color.White else Color(0xFF888888),
            )
        }
    }
}

@Composable
private fun PackingItemRow(
    item: PackingItem,
    isDragging: Boolean,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    dragHandleModifier: Modifier,
) {
    var showDeleteDialog by remember { mutableStateOf(false) }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = Color.White,
            title = { Text("준비물 삭제", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1A1A1A)) },
            text = { Text("'${item.name}'을(를) 삭제하시겠습니까?", fontSize = 14.sp, color = Color(0xFF555555)) },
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
            .alpha(if (isDragging) 0.7f else 1f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = item.isChecked,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(
                checkedColor = Color(0xFF3CC8A1),
                uncheckedColor = Color(0xFFCCCCCC),
                checkmarkColor = Color.White,
            ),
        )
        Text(
            text = item.name,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = if (item.isChecked) Color(0xFFBBBBBB) else Color(0xFF1A1A1A),
            textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        IconButton(onClick = { showDeleteDialog = true }, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Default.Delete, contentDescription = "삭제", tint = Color(0xFFDDDDDD), modifier = Modifier.size(18.dp))
        }
        // 드래그 핸들
        Box(
            modifier = Modifier
                .size(36.dp)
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
private fun EmptyPackingList() {
    Column(
        modifier = Modifier.fillMaxSize().padding(top = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = "🎒", fontSize = 40.sp)
        Spacer(Modifier.height(12.dp))
        Text("준비물이 없어요", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color(0xFF555555))
        Spacer(Modifier.height(4.dp))
        Text("+ 버튼으로 챙길 것들을 추가해보세요", fontSize = 12.sp, color = Color(0xFF888888))
    }
}
