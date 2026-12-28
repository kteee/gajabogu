package com.kteee.triply.feature.trip.presentation.detail

import android.content.Intent
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.core.content.FileProvider
import kotlinx.coroutines.launch
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.kteee.triply.feature.trip.domain.model.Attachment
import com.kteee.triply.feature.trip.domain.model.Expense
import com.kteee.triply.feature.trip.domain.model.MemberProfile
import com.kteee.triply.feature.trip.domain.model.PackingItem
import com.kteee.triply.feature.trip.domain.model.RouteSegment
import com.kteee.triply.feature.trip.domain.model.ScheduleItem
import com.kteee.triply.feature.trip.domain.model.Trip

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripDetailScreen(
    onBack: () -> Unit,
    onEditTrip: (String) -> Unit = {},
    refreshSignal: Boolean = false,
    onRefreshConsumed: () -> Unit = {},
    viewModel: TripDetailViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val members by viewModel.members.collectAsState()
    val currentUserId = viewModel.currentUserId
    val scheduleItems by viewModel.scheduleItems.collectAsState()
    val scheduleLoading by viewModel.scheduleLoading.collectAsState()
    val schedulePhotoUrl by viewModel.schedulePhotoUrl.collectAsState()
    val schedulePhotoUploading by viewModel.schedulePhotoUploading.collectAsState()
    val placePredictions by viewModel.placePredictions.collectAsState()
    val selectedPlace by viewModel.selectedPlace.collectAsState()
    val packingItems by viewModel.packingItems.collectAsState()
    val packingLoading by viewModel.packingLoading.collectAsState()
    val expenses by viewModel.expenses.collectAsState()
    val expenseLoading by viewModel.expenseLoading.collectAsState()
    val attachments by viewModel.attachments.collectAsState()
    val attachmentLoading by viewModel.attachmentLoading.collectAsState()
    val uploading by viewModel.uploading.collectAsState()
    val routeSegments by viewModel.routeSegments.collectAsState()
    var showAddScheduleSheet by remember { mutableStateOf(false) }
    var editingScheduleItem by remember { mutableStateOf<ScheduleItem?>(null) }

    var showMenu by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    var showAddPackingSheet by remember { mutableStateOf(false) }
    var showAddExpenseSheet by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<Expense?>(null) }
    var showAddAttachmentSheet by remember { mutableStateOf(false) }
    var pendingCategory by remember { mutableStateOf("기타") }
    var viewingAttachment by remember { mutableStateOf<Attachment?>(null) }

    val fileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            val cr = context.contentResolver
            val mimeType = cr.getType(uri) ?: "application/octet-stream"
            var name = "파일"
            var size = 0L
            cr.query(uri, null, null, null, null)?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (cursor.moveToFirst()) {
                    if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: "파일"
                    if (sizeIdx >= 0) size = cursor.getLong(sizeIdx)
                }
            }
            viewModel.uploadAttachment(uri, name, size, mimeType, pendingCategory)
        }
    }

    LaunchedEffect(refreshSignal) {
        if (refreshSignal) {
            viewModel.loadTrip()
            onRefreshConsumed()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is TripDetailEvent.ShareInvite -> shareInviteLink(context, event.tripName, event.token)
                is TripDetailEvent.ShowMessage ->
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    val title = (uiState as? TripDetailUiState.Success)?.trip?.name ?: "여행 상세"
                    Text(title, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "뒤로")
                    }
                },
                actions = {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "더보기")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White,
                    scrolledContainerColor = Color.Unspecified,
                    navigationIconContentColor = Color.Unspecified,
                    titleContentColor = Color.Unspecified,
                    actionIconContentColor = Color.Unspecified
                ))
        },
        floatingActionButton = {
            val state = uiState
            if (state is TripDetailUiState.Success) {
                val fabAttrs: Triple<() -> Unit, String, ImageVector> =
                    when (state.selectedTab) {
                        DetailTab.OVERVIEW -> Triple({ onEditTrip(state.trip.id) }, "수정", Icons.Default.Edit)
                        DetailTab.SCHEDULE -> Triple({ showAddScheduleSheet = true }, "일정 추가", Icons.Default.Add)
                        DetailTab.EXPENSE -> Triple({ showAddExpenseSheet = true }, "경비 추가", Icons.Default.Add)
                        DetailTab.ITEMS -> Triple({ showAddPackingSheet = true }, "준비물 추가", Icons.Default.Add)
                        DetailTab.ATTACHMENTS -> Triple({ showAddAttachmentSheet = true }, "파일 추가", Icons.Default.Add)
                    }
                val (onClick, desc, icon) = fabAttrs
                FloatingActionButton(
                    onClick = onClick,
                    containerColor = Color(0xFF3CC8A1),
                    contentColor = Color.White,
                    shape = CircleShape,
                    elevation = FloatingActionButtonDefaults.elevation(
                        defaultElevation = 4.dp,
                        pressedElevation = 6.dp,
                    ),
                    modifier = Modifier.size(56.dp),
                ) {
                    Icon(imageVector = icon, contentDescription = desc, modifier = Modifier.size(24.dp))
                }
            }
        },
        containerColor = Color.White,
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (val state = uiState) {
                is TripDetailUiState.Loading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = Color(0xFF3CC8A1),
                    )
                }
                is TripDetailUiState.Error -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(state.message, fontSize = 14.sp, color = Color(0xFF888888))
                        Spacer(Modifier.height(12.dp))
                        TextButton(onClick = viewModel::loadTrip) {
                            Text("다시 시도", color = Color(0xFF3CC8A1), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                is TripDetailUiState.Success -> {
                    DetailContent(
                        trip = state.trip,
                        selectedTab = state.selectedTab,
                        selectedDayIndex = state.selectedDayIndex,
                        members = members,
                        currentUserId = currentUserId,
                        scheduleItems = scheduleItems,
                        scheduleLoading = scheduleLoading,
                        routeSegments = routeSegments,
                        packingItems = packingItems,
                        packingLoading = packingLoading,
                        expenses = expenses,
                        expenseLoading = expenseLoading,
                        onTabSelected = viewModel::onTabSelected,
                        onDaySelected = viewModel::onDaySelected,
                        onInvite = viewModel::createInviteLink,
                        onRemoveMember = viewModel::removeMember,
                        onEditScheduleItem = { editingScheduleItem = it },
                        onDeleteScheduleItem = viewModel::deleteScheduleItem,
                        onReorderScheduleItems = viewModel::reorderScheduleItems,
                        onMoveModeChange = viewModel::updateMoveMode,
                        onTogglePackingItem = viewModel::togglePackingItem,
                        onDeletePackingItem = viewModel::deletePackingItem,
                        onEditExpense = { editingExpense = it },
                        onDeleteExpense = viewModel::deleteExpense,
                        attachments = attachments,
                        attachmentLoading = attachmentLoading,
                        uploading = uploading,
                        onDeleteAttachment = viewModel::deleteAttachment,
                        onReorderAttachments = viewModel::reorderAttachments,
                        onReorderPackingItems = viewModel::reorderPackingItems,
                        onOpenAttachment = { attachment ->
                            when {
                                attachment.mimeType.startsWith("image/") ||
                                attachment.mimeType == "application/pdf" ->
                                    viewingAttachment = attachment
                                else -> {
                                    val intent = Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(
                                            android.net.Uri.parse(attachment.url),
                                            attachment.mimeType.ifBlank { "*/*" },
                                        )
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(intent, attachment.name))
                                }
                            }
                        },
                    )
                }
            }
            if (isExporting) {
                Box(
                    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = Color(0xFF3CC8A1))
                }
            }
        }
    }

    // 경비 추가 시트
    if (showAddExpenseSheet) {
        AddExpenseSheet(
            members = members,
            onDismiss = { showAddExpenseSheet = false },
            onSave = { title, amount, category, paidBy, paidByName, date, memo ->
                viewModel.addExpense(title, amount, category, paidBy, paidByName, date, memo)
            },
        )
    }

    // 경비 수정 시트
    editingExpense?.let { expense ->
        AddExpenseSheet(
            members = members,
            initialExpense = expense,
            onDismiss = { editingExpense = null },
            onSave = { title, amount, category, paidBy, paidByName, date, memo ->
                viewModel.updateExpense(expense, title, amount, category, paidBy, paidByName, date, memo)
            },
        )
    }

    // 내보내기 시트
    if (showMenu) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showMenu = false },
            sheetState = sheetState,
            containerColor = Color.White,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    "내보내기",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF1C1C1E),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFF7F7F7))
                        .clickable {
                            showMenu = false
                            coroutineScope.launch {
                                isExporting = true
                                try {
                                    val trip = (uiState as? TripDetailUiState.Success)?.trip ?: return@launch
                                    val days = computeDays(trip.startDate, trip.endDate)
                                    val allSchedules = mutableMapOf<Int, List<ScheduleItem>>()
                                    days.forEachIndexed { index, _ ->
                                        allSchedules[index] = viewModel.getScheduleItemsForExport(index)
                                    }
                                    val file = SchedulePdfGenerator.generate(context, trip, days, allSchedules)
                                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
                                    val intent = Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(uri, "application/pdf")
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "PDF 열기"))
                                } catch (_: Exception) {
                                    Toast.makeText(context, "PDF 생성에 실패했어요", Toast.LENGTH_SHORT).show()
                                } finally {
                                    isExporting = false
                                }
                            }
                        }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF3CC8A1)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Default.Description,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("PDF로 저장", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1C1C1E))
                        Text("여행 일정을 PDF 파일로 저장해요", fontSize = 12.sp, color = Color(0xFF888888))
                    }
                }
            }
        }
    }

    // 준비물 추가 시트
    if (showAddPackingSheet) {
        AddPackingItemSheet(
            existingCategories = packingItems.map { it.category }.distinct(),
            onDismiss = { showAddPackingSheet = false },
            onSave = { category, name ->
                viewModel.addPackingItem(category, name)
            },
        )
    }

    // 첨부파일 카테고리 선택 시트
    if (showAddAttachmentSheet) {
        AddAttachmentSheet(
            onDismiss = { showAddAttachmentSheet = false },
            onPickFile = { category ->
                pendingCategory = category
                showAddAttachmentSheet = false
                fileLauncher.launch("*/*")
            },
        )
    }

    // 첨부파일 미리보기 (이미지 / PDF)
    viewingAttachment?.let { attachment ->
        AttachmentViewer(
            attachment = attachment,
            onDismiss = { viewingAttachment = null },
        )
    }

    // 일정 추가/수정 시트
    if (showAddScheduleSheet || editingScheduleItem != null) {
        LaunchedEffect(editingScheduleItem) {
            viewModel.initSchedulePhoto(editingScheduleItem?.photoUrl)
        }
        AddEditScheduleSheet(
            editItem = editingScheduleItem,
            placePredictions = placePredictions,
            selectedPlace = selectedPlace,
            photoUrl = schedulePhotoUrl,
            photoUploading = schedulePhotoUploading,
            onSelectPhoto = viewModel::uploadSchedulePhoto,
            onDismiss = {
                showAddScheduleSheet = false
                editingScheduleItem = null
                viewModel.clearPlacePredictions()
                viewModel.clearSelectedPlace()
                viewModel.clearSchedulePhoto()
            },
            onSave = { t, pName, pPlaceId, pPlaceSyncedAt, pLat, pLng, pStartTime, pEndTime, pContent, pPhotoUrl ->
                val editing = editingScheduleItem
                if (editing != null) {
                    viewModel.updateScheduleItem(
                        editing.copy(
                            title = t,
                            placeName = pName, placeId = pPlaceId, placeSyncedAt = pPlaceSyncedAt,
                            latitude = pLat, longitude = pLng,
                            startTime = pStartTime, endTime = pEndTime,
                            content = pContent, photoUrl = pPhotoUrl,
                        )
                    )
                } else {
                    viewModel.addScheduleItem(t, pName, pPlaceId, pPlaceSyncedAt, pLat, pLng, pStartTime, pEndTime, pContent, pPhotoUrl)
                }
                showAddScheduleSheet = false
                editingScheduleItem = null
                viewModel.clearPlacePredictions()
                viewModel.clearSelectedPlace()
                viewModel.clearSchedulePhoto()
            },
            onDelete = if (editingScheduleItem != null) {
                { viewModel.deleteScheduleItem(editingScheduleItem!!.id) }
            } else null,
            onSearchPlaces = viewModel::searchPlaces,
            onSelectPlace = viewModel::selectPlace,
            onClearPredictions = viewModel::clearPlacePredictions,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DetailContent(
    trip: Trip,
    selectedTab: DetailTab,
    selectedDayIndex: Int,
    members: List<MemberProfile>,
    currentUserId: String?,
    scheduleItems: List<ScheduleItem>,
    scheduleLoading: Boolean,
    routeSegments: Map<String, RouteSegment>,
    packingItems: List<PackingItem>,
    packingLoading: Boolean,
    expenses: List<Expense>,
    expenseLoading: Boolean,
    onTabSelected: (DetailTab) -> Unit,
    onDaySelected: (Int) -> Unit,
    onInvite: () -> Unit,
    onRemoveMember: (String) -> Unit,
    onEditScheduleItem: (ScheduleItem) -> Unit,
    onDeleteScheduleItem: (String) -> Unit,
    onReorderScheduleItems: (List<ScheduleItem>) -> Unit,
    onMoveModeChange: (toItemId: String, mode: String) -> Unit,
    onTogglePackingItem: (String, Boolean) -> Unit,
    onDeletePackingItem: (String) -> Unit,
    onEditExpense: (Expense) -> Unit,
    onDeleteExpense: (String) -> Unit,
    attachments: List<Attachment>,
    attachmentLoading: Boolean,
    uploading: Boolean,
    onDeleteAttachment: (Attachment) -> Unit,
    onOpenAttachment: (Attachment) -> Unit,
    onReorderAttachments: (List<Attachment>) -> Unit,
    onReorderPackingItems: (List<PackingItem>) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        SecondaryTabRow(
            selectedTabIndex = selectedTab.ordinal,
            containerColor = Color.White,
            contentColor = Color(0xFF3CC8A1),
            indicator = {
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(
                        selectedTabIndex = selectedTab.ordinal,
                        matchContentSize = false,
                    ),
                    height = 2.dp,
                    color = Color(0xFF3CC8A1),
                )
            },
            divider = {
                HorizontalDivider(thickness = 1.dp, color = Color(0xFFE5E5E5))
            },
        ) {
            DetailTab.entries.forEach { tab ->
                val selected = tab == selectedTab
                Tab(
                    selected = selected,
                    onClick = { onTabSelected(tab) },
                    modifier = Modifier.height(40.dp),
                    selectedContentColor = Color(0xFF3CC8A1),
                    unselectedContentColor = Color(0xFF888888),
                ) {
                    Text(
                        text = tab.label,
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        modifier = Modifier.padding(vertical = 9.dp),
                    )
                }
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            when (selectedTab) {
                DetailTab.OVERVIEW -> OverviewTab(
                    trip = trip,
                    members = members,
                    currentUserId = currentUserId,
                    onInvite = onInvite,
                    onRemoveMember = onRemoveMember,
                )
                DetailTab.SCHEDULE -> ScheduleTab(
                    trip = trip,
                    selectedDayIndex = selectedDayIndex,
                    scheduleItems = scheduleItems,
                    scheduleLoading = scheduleLoading,
                    routeSegments = routeSegments,
                    onDaySelected = onDaySelected,
                    onEditItem = onEditScheduleItem,
                    onDeleteItem = onDeleteScheduleItem,
                    onReorder = onReorderScheduleItems,
                    onMoveModeChange = onMoveModeChange,
                )
                DetailTab.EXPENSE -> ExpenseTab(
                    expenses = expenses,
                    expenseLoading = expenseLoading,
                    members = members,
                    onEdit = onEditExpense,
                    onDelete = onDeleteExpense,
                )
                DetailTab.ITEMS -> ItemsTab(
                    packingItems = packingItems,
                    packingLoading = packingLoading,
                    onToggle = onTogglePackingItem,
                    onDelete = onDeletePackingItem,
                    onReorder = onReorderPackingItems,
                )
                DetailTab.ATTACHMENTS -> AttachmentsTab(
                    attachments = attachments,
                    loading = attachmentLoading,
                    uploading = uploading,
                    onDelete = onDeleteAttachment,
                    onOpen = onOpenAttachment,
                    onReorder = onReorderAttachments,
                )
            }
        }
    }
}


private fun shareInviteLink(
    context: android.content.Context,
    tripName: String,
    token: String,
) {
    val link = "https://triply-fcbb8.web.app/join?token=$token"
    val text = buildString {
        append("'$tripName' 여행에 초대받으셨어요 🛫\n")
        append("가자보구 앱에서 열기: $link")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "가자보구 여행 초대")
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "초대 링크 공유"))
}


@Composable
private fun PlaceholderTab(emoji: String, title: String, subtitle: String) {
    Column(
        modifier = Modifier.fillMaxSize().padding(top = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = emoji, fontSize = 40.sp)
        Spacer(Modifier.height(12.dp))
        Text(text = title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color(0xFF555555))
        Spacer(Modifier.height(4.dp))
        Text(text = subtitle, fontSize = 12.sp, color = Color(0xFF888888))
    }
}

