package com.kteee.triply.feature.trip.presentation.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kteee.triply.feature.trip.domain.model.Expense
import com.kteee.triply.feature.trip.domain.model.MemberProfile

private val CATEGORY_COLORS = mapOf(
    "식비" to Color(0xFFF4A261),
    "교통" to Color(0xFF4A90E2),
    "숙박" to Color(0xFF9B59B6),
    "관광" to Color(0xFF27AE60),
    "쇼핑" to Color(0xFFE91E8C),
    "기타" to Color(0xFF888888),
)

private fun categoryColor(category: String) = CATEGORY_COLORS[category] ?: Color(0xFF888888)

@Composable
fun ExpenseTab(
    expenses: List<Expense>,
    expenseLoading: Boolean,
    members: List<MemberProfile>,
    onEdit: (Expense) -> Unit,
    onDelete: (String) -> Unit,
) {
    when {
        expenseLoading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color(0xFF3CC8A1), modifier = Modifier.size(32.dp))
            }
        }
        expenses.isEmpty() -> EmptyExpenseList()
        else -> {
            val memberCount = members.size.coerceAtLeast(1)
            val totalAmount = expenses.sumOf { it.amount }
            val perPerson = totalAmount / memberCount

            var selectedSubTab by remember { mutableIntStateOf(0) }

            Column(modifier = Modifier.fillMaxSize()) {
                // 상단 요약 카드
                SummaryCard(
                    totalAmount = totalAmount,
                    perPerson = perPerson,
                    memberCount = memberCount,
                )

                // 서브탭
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    listOf("지출 내역", "정산").forEachIndexed { index, label ->
                        val selected = selectedSubTab == index
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (selected) Color(0xFF3CC8A1) else Color(0xFFF2F2F2))
                                .clickable { selectedSubTab = index }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = label,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) Color.White else Color(0xFF555555),
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                }

                when (selectedSubTab) {
                    0 -> ExpenseListSubTab(expenses = expenses, onEdit = onEdit, onDelete = onDelete)
                    1 -> SettlementSubTab(
                        expenses = expenses,
                        members = members,
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(totalAmount: Long, perPerson: Long, memberCount: Int) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .clip(RoundedCornerShape(16.dp))
            .border(0.7.dp, Color(0xFFE0E0E0), RoundedCornerShape(16.dp))
            .background(Color.White)
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "총 지출",
                fontSize = 12.sp,
                color = Color(0xFF888888),
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = "%,d원".format(totalAmount),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1A1A1A),
            )
            Text(
                text = "인당 %,d원 (%d명)".format(perPerson, memberCount),
                fontSize = 13.sp,
                color = Color(0xFF555555),
            )
        }
    }
}

@Composable
private fun ExpenseListSubTab(expenses: List<Expense>, onEdit: (Expense) -> Unit, onDelete: (String) -> Unit) {
    val grouped = expenses.sortedByDescending { it.date }.groupBy { it.date }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 80.dp),
    ) {
        grouped.forEach { (date, items) ->
            item(key = "date_$date") {
                Text(
                    text = date,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF888888),
                    modifier = Modifier.padding(top = 16.dp, bottom = 6.dp),
                )
            }
            items(items, key = { it.id }) { expense ->
                ExpenseItemRow(
                    expense = expense,
                    onEdit = { onEdit(expense) },
                    onDelete = { onDelete(expense.id) },
                )
            }
        }
    }
}

@Composable
private fun ExpenseItemRow(expense: Expense, onEdit: () -> Unit, onDelete: () -> Unit) {
    var showDeleteDialog by remember { mutableStateOf(false) }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = Color.White,
            title = {
                Text(
                    "경비 삭제",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF1A1A1A),
                )
            },
            text = {
                Text(
                    "'${expense.title}'을(를) 삭제하시겠습니까?",
                    fontSize = 14.sp,
                    color = Color(0xFF555555),
                )
            },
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
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 카테고리 원
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(categoryColor(expense.category).copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = expense.category.take(2),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = categoryColor(expense.category),
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = expense.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF1A1A1A),
            )
            Text(
                text = expense.paidByName,
                fontSize = 12.sp,
                color = Color(0xFF888888),
            )
            if (!expense.memo.isNullOrBlank()) {
                Text(
                    text = expense.memo,
                    fontSize = 12.sp,
                    color = Color(0xFFAAAAAA),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "%,d원".format(expense.amount),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF1A1A1A),
            )
            Row {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = "수정",
                        tint = Color(0xFFCCCCCC),
                        modifier = Modifier.size(15.dp),
                    )
                }
                IconButton(
                    onClick = { showDeleteDialog = true },
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "삭제",
                        tint = Color(0xFFDDDDDD),
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SettlementSubTab(
    expenses: List<Expense>,
    members: List<MemberProfile>,
) {
    val totalAmount = expenses.sumOf { it.amount }
    val memberCount = members.size.coerceAtLeast(1)
    val fairShare = totalAmount / memberCount

    // 멤버별 낸 금액 집계
    val paidMap = mutableMapOf<String, Long>()
    expenses.forEach { expense ->
        paidMap[expense.paidBy] = (paidMap[expense.paidBy] ?: 0L) + expense.amount
    }

    // 정산 계산: 차액 = 낸 금액 - fairShare
    // 양수: 받을 사람, 음수: 보낼 사람
    data class Balance(val uid: String, val name: String, val balance: Long)

    val balances = members.map { member ->
        val paid = paidMap[member.uid] ?: 0L
        Balance(uid = member.uid, name = member.name, balance = paid - fairShare)
    }

    // 정산 안내 계산 (greedy)
    val creditors = balances.filter { it.balance > 0 }.sortedByDescending { it.balance }.toMutableList()
    val debtors = balances.filter { it.balance < 0 }.sortedBy { it.balance }.toMutableList()

    data class Transfer(val fromName: String, val toName: String, val amount: Long)
    val transfers = mutableListOf<Transfer>()
    var ci = 0; var di = 0
    val creditorAmounts = creditors.map { it.balance }.toLongArray()
    val debtorAmounts = debtors.map { -it.balance }.toLongArray()
    while (ci < creditors.size && di < debtors.size) {
        val send = minOf(creditorAmounts[ci], debtorAmounts[di])
        if (send > 0) {
            transfers.add(Transfer(fromName = debtors[di].name, toName = creditors[ci].name, amount = send))
        }
        creditorAmounts[ci] -= send
        debtorAmounts[di] -= send
        if (creditorAmounts[ci] == 0L) ci++
        if (debtorAmounts[di] == 0L) di++
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 80.dp),
    ) {
        // 멤버별 요약
        item {
            Text(
                "멤버별 현황",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF555555),
                modifier = Modifier.padding(top = 8.dp, bottom = 8.dp),
            )
        }
        items(balances, key = { it.uid }) { balance ->
            val paid = paidMap[balance.uid] ?: 0L
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(balance.name, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color(0xFF1A1A1A))
                    Text(
                        "낸 금액: %,d원".format(paid),
                        fontSize = 12.sp,
                        color = Color(0xFF888888),
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "내야 할 금액: %,d원".format(fairShare),
                        fontSize = 12.sp,
                        color = Color(0xFF555555),
                    )
                    val diff = balance.balance
                    Text(
                        text = if (diff >= 0) "+%,d원 받을 예정".format(diff) else "%,d원 보낼 예정".format(-diff),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (diff >= 0) Color(0xFF27AE60) else Color(0xFFE53935),
                    )
                }
            }
            HorizontalDivider(color = Color(0xFFF0F0F0), thickness = 0.7.dp)
        }

        // 정산 안내
        if (transfers.isNotEmpty()) {
            item {
                Text(
                    "정산 안내",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF555555),
                    modifier = Modifier.padding(top = 20.dp, bottom = 8.dp),
                )
            }
            items(transfers, key = { "${it.fromName}_${it.toName}_${it.amount}" }) { transfer ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFF0FBF7))
                            .border(0.7.dp, Color(0xFF3CC8A1).copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .fillMaxWidth(),
                    ) {
                        Text(
                            text = "${transfer.fromName}가 ${transfer.toName}에게 %,d원".format(transfer.amount),
                            fontSize = 14.sp,
                            color = Color(0xFF1A1A1A),
                        )
                    }
                }
            }
        } else {
            item {
                Text(
                    "정산이 필요하지 않아요",
                    fontSize = 13.sp,
                    color = Color(0xFF888888),
                    modifier = Modifier.padding(top = 20.dp),
                )
            }
        }

    }
}

@Composable
private fun EmptyExpenseList() {
    Column(
        modifier = Modifier.fillMaxSize().padding(top = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = "💰", fontSize = 40.sp)
        Spacer(Modifier.height(12.dp))
        Text("여행 경비가 없어요", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color(0xFF555555))
        Spacer(Modifier.height(4.dp))
        Text("+ 버튼으로 경비를 기록해보세요", fontSize = 12.sp, color = Color(0xFF888888))
    }
}
