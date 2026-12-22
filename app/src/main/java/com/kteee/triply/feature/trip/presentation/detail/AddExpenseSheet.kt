package com.kteee.triply.feature.trip.presentation.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import android.app.DatePickerDialog
import android.content.DialogInterface
import android.view.View
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.kteee.triply.R
import com.kteee.triply.feature.trip.domain.model.Expense
import com.kteee.triply.feature.trip.domain.model.MemberProfile
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val EXPENSE_CATEGORIES = listOf("교통", "숙박", "관광", "식비", "쇼핑", "기타")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddExpenseSheet(
    members: List<MemberProfile>,
    onDismiss: () -> Unit,
    onSave: (title: String, amount: Long, category: String, paidBy: String, paidByName: String, date: String, memo: String?) -> Unit,
    initialExpense: Expense? = null,
) {
    val isEditMode = initialExpense != null
    var title by remember { mutableStateOf(initialExpense?.title ?: "") }
    var amountValue by remember {
        val initial = if (initialExpense != null && initialExpense.amount > 0)
            "%,d".format(initialExpense.amount) else ""
        mutableStateOf(TextFieldValue(initial, selection = TextRange(initial.length)))
    }
    var selectedCategory by remember { mutableStateOf(initialExpense?.category ?: "교통") }
    var selectedMember by remember {
        mutableStateOf(
            if (initialExpense != null) members.find { it.uid == initialExpense.paidBy } ?: members.firstOrNull()
            else members.firstOrNull()
        )
    }
    var dateText by remember {
        mutableStateOf(
            initialExpense?.date ?: LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy.MM.dd"))
        )
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var memo by remember { mutableStateOf(initialExpense?.memo ?: "") }

    val parsedAmount = amountValue.text.filter { it.isDigit() }.toLongOrNull() ?: 0L
    val canSave = title.isNotBlank() && parsedAmount > 0 && dateText.isNotBlank() && selectedMember != null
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
                    .fillMaxHeight(0.92f)
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .background(Color.White)
                    .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {},
            ) {
                // 스크롤 가능한 폼
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp)
                        .padding(top = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        text = if (isEditMode) "경비 수정" else "경비 추가",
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
                            EXPENSE_CATEGORIES.forEach { cat ->
                                ExpenseChip(
                                    label = cat,
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                )
                            }
                        }
                    }

                    // 결제자 선택
                    if (members.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "결제자",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF555555),
                                modifier = Modifier.padding(start = 4.dp),
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                members.forEach { member ->
                                    ExpenseChip(
                                        label = member.name,
                                        selected = selectedMember?.uid == member.uid,
                                        onClick = { selectedMember = member },
                                    )
                                }
                            }
                        }
                    }

                    // 제목 입력
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "제목",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF555555),
                            modifier = Modifier.padding(start = 4.dp),
                        )
                        BasicTextField(
                            value = title,
                            onValueChange = { title = it },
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
                                    if (title.isEmpty()) {
                                        Text("예: 저녁 식사, 버스 요금", fontSize = 15.sp, color = Color(0xFFCCCCCC))
                                    }
                                    inner()
                                }
                            },
                        )
                    }

                    // 금액 입력
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "금액",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF555555),
                            modifier = Modifier.padding(start = 4.dp),
                        )
                        BasicTextField(
                            value = amountValue,
                            onValueChange = { newValue ->
                                val digits = newValue.text.filter { it.isDigit() }
                                val formatted = if (digits.isEmpty()) "" else "%,d".format(digits.toLongOrNull() ?: 0L)
                                amountValue = TextFieldValue(text = formatted, selection = TextRange(formatted.length))
                            },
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
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            decorationBox = { inner ->
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxSize()) {
                                    Box(modifier = Modifier.weight(1f)) {
                                        if (amountValue.text.isEmpty()) {
                                            Text("0", fontSize = 15.sp, color = Color(0xFFCCCCCC))
                                        }
                                        inner()
                                    }
                                    Text("원", fontSize = 15.sp, color = Color(0xFF888888))
                                }
                            },
                        )
                    }

                    // 결제일자 선택
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "결제일자",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF555555),
                            modifier = Modifier.padding(start = 4.dp),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White)
                                .border(0.7.dp, Color(0xFFE0E0E0), RoundedCornerShape(10.dp))
                                .clickable { showDatePicker = true }
                                .padding(horizontal = 15.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(text = dateText, fontSize = 15.sp, color = Color(0xFF1A1A1A))
                            Icon(
                                Icons.Default.CalendarToday,
                                contentDescription = null,
                                tint = Color(0xFFAAAAAA),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }

                    if (showDatePicker) {
                        ExpenseDatePickerLauncher(
                            initialDateText = dateText,
                            onDateSelected = { selected ->
                                dateText = selected.format(DateTimeFormatter.ofPattern("yyyy.MM.dd"))
                                showDatePicker = false
                            },
                            onDismiss = { showDatePicker = false },
                        )
                    }

                    // 메모 입력 (선택)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "메모 (선택)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF555555),
                            modifier = Modifier.padding(start = 4.dp),
                        )
                        BasicTextField(
                            value = memo,
                            onValueChange = { memo = it },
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
                                    if (memo.isEmpty()) {
                                        Text("메모를 입력하세요", fontSize = 15.sp, color = Color(0xFFCCCCCC))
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
                        onClick = {
                            val member = selectedMember ?: return@Button
                            onSave(
                                title.trim(),
                                parsedAmount,
                                selectedCategory,
                                member.uid,
                                member.name,
                                dateText.trim(),
                                memo.trim().ifBlank { null },
                            )
                            onDismiss()
                        },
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
                        Text(if (isEditMode) "수정" else "저장", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpenseDatePickerLauncher(
    initialDateText: String,
    onDateSelected: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val formatter = DateTimeFormatter.ofPattern("yyyy.MM.dd")
    DisposableEffect(Unit) {
        val initial = try {
            LocalDate.parse(initialDateText, formatter)
        } catch (_: Exception) {
            LocalDate.now()
        }
        var handled = false
        val dialog = DatePickerDialog(
            context,
            R.style.Triply_DatePickerDialog,
            { _, year, month, day ->
                if (!handled) {
                    handled = true
                    onDateSelected(LocalDate.of(year, month + 1, day))
                }
            },
            initial.year,
            initial.monthValue - 1,
            initial.dayOfMonth,
        )
        dialog.datePicker.init(
            initial.year,
            initial.monthValue - 1,
            initial.dayOfMonth,
        ) { _, year, month, day ->
            handled = true
            onDateSelected(LocalDate.of(year, month + 1, day))
            dialog.dismiss()
        }
        dialog.setOnDismissListener { if (!handled) onDismiss() }
        dialog.show()
        dialog.getButton(DialogInterface.BUTTON_POSITIVE)?.visibility = View.GONE
        dialog.getButton(DialogInterface.BUTTON_NEGATIVE)?.visibility = View.GONE
        onDispose { dialog.dismiss() }
    }
}

@Composable
private fun ExpenseChip(label: String, selected: Boolean, onClick: () -> Unit) {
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
