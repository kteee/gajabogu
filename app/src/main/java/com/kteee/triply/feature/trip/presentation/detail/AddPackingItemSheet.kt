package com.kteee.triply.feature.trip.presentation.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider

private val DEFAULT_CATEGORIES = listOf("공통", "의류", "세면도구", "전자기기", "서류")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddPackingItemSheet(
    existingCategories: List<String>,
    onDismiss: () -> Unit,
    onSave: (category: String, name: String) -> Unit,
) {
    var itemName by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("공통") }
    var showCustomInput by remember { mutableStateOf(false) }
    var customCategory by remember { mutableStateOf("") }

    val allCategories = remember(existingCategories) {
        (DEFAULT_CATEGORIES + existingCategories).distinct()
    }

    val finalCategory = if (showCustomInput) customCategory.trim() else selectedCategory
    val canSave = itemName.isNotBlank() && finalCategory.isNotBlank()
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        val dialogWindowProvider = LocalView.current.parent as? DialogWindowProvider
        SideEffect { dialogWindowProvider?.window?.setDimAmount(0.32f) }

        Box(
            modifier = Modifier.fillMaxSize().clickable(indication = null, interactionSource = remember { MutableInteractionSource() }, onClick = onDismiss),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .background(Color.White)
                    .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {},
            ) {
                // 스크롤 가능한 폼
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp)
                        .padding(top = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        text = "준비물 추가",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF1A1A1A),
                    )

                    // 카테고리 선택
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "카테고리",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF555555),
                            modifier = Modifier.padding(start = 4.dp),
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            allCategories.forEach { cat ->
                                val isSelected = !showCustomInput && selectedCategory == cat
                                CategoryChip(
                                    label = cat,
                                    selected = isSelected,
                                    onClick = {
                                        selectedCategory = cat
                                        showCustomInput = false
                                    },
                                )
                            }
                            CategoryChip(
                                label = "+ 직접 입력",
                                selected = showCustomInput,
                                onClick = { showCustomInput = true },
                            )
                        }

                        if (showCustomInput) {
                            BasicTextField(
                                value = customCategory,
                                onValueChange = { customCategory = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White)
                                    .border(0.7.dp, Color(0xFF3CC8A1), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 15.dp, vertical = 13.dp),
                                textStyle = TextStyle(fontSize = 15.sp, color = Color(0xFF1A1A1A)),
                                cursorBrush = SolidColor(Color(0xFF3CC8A1)),
                                singleLine = true,
                                decorationBox = { inner ->
                                    Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.fillMaxSize()) {
                                        if (customCategory.isEmpty()) {
                                            Text("카테고리 이름 입력", fontSize = 15.sp, color = Color(0xFFCCCCCC))
                                        }
                                        inner()
                                    }
                                },
                            )
                        }
                    }

                    // 아이템 이름
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "이름",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF555555),
                            modifier = Modifier.padding(start = 4.dp),
                        )
                        BasicTextField(
                            value = itemName,
                            onValueChange = { itemName = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White)
                                .border(0.7.dp, Color(0xFFE0E0E0), RoundedCornerShape(10.dp))
                                .padding(horizontal = 15.dp, vertical = 13.dp),
                            textStyle = TextStyle(fontSize = 15.sp, color = Color(0xFF1A1A1A)),
                            cursorBrush = SolidColor(Color(0xFF3CC8A1)),
                            singleLine = true,
                            decorationBox = { inner ->
                                Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.fillMaxSize()) {
                                    if (itemName.isEmpty()) {
                                        Text("예: 여권, 충전기, 우산", fontSize = 15.sp, color = Color(0xFFCCCCCC))
                                    }
                                    inner()
                                }
                            },
                        )
                    }
                }

                // 하단 고정 저장 버튼
                Surface(
                    modifier = Modifier.windowInsetsPadding(
                        WindowInsets.ime.union(WindowInsets.navigationBars)
                    ),
                    color = Color.White,
                ) {
                    Button(
                        onClick = { onSave(finalCategory, itemName.trim()); onDismiss() },
                        enabled = canSave,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF3CC8A1),
                            disabledContainerColor = Color(0xFFCCCCCC),
                            disabledContentColor = Color.White,
                        ),
                    ) {
                        Text("저장", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) Color(0xFF3CC8A1) else Color(0xFFF2F2F2))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) Color.White else Color(0xFF555555),
        )
    }
}
