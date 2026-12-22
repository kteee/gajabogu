package com.kteee.triply.feature.trip.presentation.create

import android.app.DatePickerDialog
import android.content.DialogInterface
import android.view.View
import com.kteee.triply.R
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateTripScreen(
    onBack: () -> Unit,
    onTripCreated: () -> Unit = onBack,
    viewModel: CreateTripViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val formatter = DateTimeFormatter.ofPattern("yyyy.MM.dd")

    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }

    val destinationFocus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) viewModel.onCoverImageSelected(uri)
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                CreateTripEvent.NavigateBack -> onTripCreated()
            }
        }
    }

    if (showStartDatePicker) {
        NativeDatePickerLauncher(
            initialDate = uiState.startDate,
            onDateSelected = {
                viewModel.onStartDateChange(it)
                showStartDatePicker = false
            },
            onDismiss = { showStartDatePicker = false },
        )
    }

    if (showEndDatePicker) {
        NativeDatePickerLauncher(
            initialDate = uiState.endDate ?: uiState.startDate,
            minDate = uiState.startDate,
            onDateSelected = {
                viewModel.onEndDateChange(it)
                showEndDatePicker = false
            },
            onDismiss = { showEndDatePicker = false },
        )
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        if (uiState.isEditMode) "여행 수정" else "새 여행 만들기",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 17.sp,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "뒤로")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White,
                    scrolledContainerColor = Color.Unspecified,
                    navigationIconContentColor = Color.Unspecified,
                    titleContentColor = Color.Unspecified,
                    actionIconContentColor = Color.Unspecified
                ),
            )
        },
        bottomBar = {
            
            Surface(
                modifier = Modifier.windowInsetsPadding(
                    WindowInsets.ime.union(WindowInsets.navigationBars),
                ),
                color = Color.White,
            ) {
                Button(
                    onClick = viewModel::createTrip,
                    enabled = uiState.isValid && !uiState.isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp)
                        .height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF3CC8A1),
                        disabledContainerColor = Color(0xFFCCCCCC),
                        disabledContentColor = Color.White,
                    ),
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text(
                            "저장하기",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                        )
                    }
                }
            }
        },
        containerColor = Color.White,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        ) {
            // 커버 이미지 영역
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
                    .background(Color(0xFFEFEFEF))
                    .clickable {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                val coverModel = uiState.displayCoverModel
                if (coverModel != null) {
                    AsyncImage(
                        model = coverModel,
                        contentDescription = "커버 사진",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                    // X 버튼 (사진 삭제) - 우상단
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .size(32.dp)
                            .background(
                                Color.Black.copy(alpha = 0.55f),
                                RoundedCornerShape(16.dp),
                            )
                            .clickable { viewModel.onCoverImageRemoved() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "사진 삭제",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .background(
                                    Color.White.copy(alpha = 0.85f),
                                    RoundedCornerShape(30.dp),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = "커버 사진 추가",
                                tint = Color(0xFF777777),
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Text(
                            text = "커버 사진 추가",
                            fontSize = 14.sp,
                            color = Color(0xFF777777),
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }

            // 입력 필드 영역
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(19.dp),
            ) {
                TripInputCard(
                    label = "여행 이름",
                    value = uiState.tripName,
                    onValueChange = viewModel::onTripNameChange,
                    placeholder = "예) 도쿄 벚꽃 여행",
                    imeAction = ImeAction.Next,
                    onImeAction = { destinationFocus.requestFocus() },
                    errorMessage = uiState.tripNameError,
                )

                TripInputCard(
                    label = "목적지",
                    value = uiState.destination,
                    onValueChange = viewModel::onDestinationChange,
                    placeholder = "예) 일본 도쿄",
                    imeAction = ImeAction.Done,
                    onImeAction = { focusManager.clearFocus() },
                    focusRequester = destinationFocus,
                    errorMessage = uiState.destinationError,
                )

                val dateCardFocused = showStartDatePicker || showEndDatePicker
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {

                    Text(
                        text = "여행 기간",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (dateCardFocused) Color(0xFF3CC8A1) else Color(0xFF555555),
                        modifier = Modifier.padding(start = 4.dp),
                    )
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        border = BorderStroke(
                            width = if (dateCardFocused) 1.dp else 0.7.dp,
                            color = if (dateCardFocused) Color(0xFF3CC8A1) else Color(0xFFE0E0E0),
                        ),
                    ) {
                    Column {
                        DateRow(
                            label = "시작일",
                            value = uiState.startDate?.format(formatter) ?: "날짜 선택",
                            hasValue = uiState.startDate != null,
                            onClick = {
                                focusManager.clearFocus()
                                showStartDatePicker = true
                            },
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = Color(0xFFF0F0F0),
                        )
                        DateRow(
                            label = "종료일",
                            value = uiState.endDate?.format(formatter) ?: "날짜 선택",
                            hasValue = uiState.endDate != null,
                            onClick = {
                                focusManager.clearFocus()
                                showEndDatePicker = true
                            },
                        )
                    }
                    }
                    uiState.dateOrderError?.let { err ->
                        Text(
                            text = err,
                            fontSize = 11.sp,
                            color = Color(0xFFE03A3A),
                            modifier = Modifier.padding(start = 4.dp),
                        )
                    }
                }

                TripInputCard(
                    label = "여행 소개 (선택)",
                    value = uiState.description,
                    onValueChange = viewModel::onDescriptionChange,
                    placeholder = "여행에 대한 메모를 남겨보세요",
                    imeAction = ImeAction.Default,
                    onImeAction = { focusManager.clearFocus() },
                    singleLine = false,
                )

                uiState.error?.let { error ->
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun NativeDatePickerLauncher(
    initialDate: LocalDate?,
    onDateSelected: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    minDate: LocalDate? = null,
) {
    val context = LocalContext.current
    DisposableEffect(Unit) {
        val today = initialDate ?: LocalDate.now()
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
            today.year,
            today.monthValue - 1,
            today.dayOfMonth,
        )
        if (minDate != null) {
            dialog.datePicker.minDate = minDate
                .atStartOfDay(java.time.ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
        }
        // 날짜 탭 → 확인 없이 즉시 적용 + 닫힘
        dialog.datePicker.init(
            today.year,
            today.monthValue - 1,
            today.dayOfMonth,
        ) { _, year, month, day ->
            handled = true
            onDateSelected(LocalDate.of(year, month + 1, day))
            dialog.dismiss()
        }
        dialog.setOnDismissListener { if (!handled) onDismiss() }
        dialog.show()
        // 확인/취소 버튼 숨김 (날짜 탭 시 즉시 적용되므로 불필요)
        dialog.getButton(DialogInterface.BUTTON_POSITIVE)?.visibility = View.GONE
        dialog.getButton(DialogInterface.BUTTON_NEGATIVE)?.visibility = View.GONE
        onDispose { dialog.dismiss() }
    }
}

@Composable
private fun TripInputCard(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    imeAction: ImeAction = ImeAction.Default,
    onImeAction: () -> Unit = {},
    focusRequester: FocusRequester? = null,
    errorMessage: String? = null,
    singleLine: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val hasError = errorMessage != null
    val inputStyle = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        color = Color(0xFF1A1A1A),
    )

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = when {
                hasError -> Color(0xFFE03A3A)
                isFocused -> Color(0xFF3CC8A1)
                else -> Color(0xFF555555)
            },
            modifier = Modifier.padding(start = 4.dp),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (singleLine) 52.dp else 100.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White)
                .border(
                    width = if (isFocused || hasError) 1.dp else 0.7.dp,
                    color = when {
                        hasError -> Color(0xFFE03A3A)
                        isFocused -> Color(0xFF3CC8A1)
                        else -> Color(0xFFE0E0E0)
                    },
                    shape = RoundedCornerShape(10.dp),
                )
                .padding(horizontal = 15.dp, vertical = 15.dp),
            contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart,
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .let { if (focusRequester != null) it.focusRequester(focusRequester) else it },
                singleLine = singleLine,
                textStyle = inputStyle,
                cursorBrush = SolidColor(Color(0xFF3CC8A1)),
                interactionSource = interactionSource,
                keyboardOptions = KeyboardOptions(imeAction = imeAction),
                keyboardActions = KeyboardActions(
                    onNext = { onImeAction() },
                    onDone = { onImeAction() },
                ),
                decorationBox = { innerTextField ->
                    Box {
                        if (value.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = inputStyle.copy(color = Color(0xFFCCCCCC)),
                            )
                        }
                        innerTextField()
                    }
                },
            )
        }
        if (errorMessage != null) {
            Text(
                text = errorMessage,
                fontSize = 11.sp,
                color = Color(0xFFE03A3A),
                modifier = Modifier.padding(start = 4.dp),
            )
        }
    }
}

@Composable
private fun DateRow(
    label: String,
    value: String,
    hasValue: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            color = Color(0xFF1A1A1A),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = value,
                fontSize = 15.sp,
                color = if (hasValue) Color(0xFF3D5166) else Color(0xFFCCCCCC),
                fontWeight = if (hasValue) FontWeight.Medium else FontWeight.Normal,
            )
            Icon(
                imageVector = Icons.Default.DateRange,
                contentDescription = null,
                tint = if (hasValue) Color(0xFF3D5166) else Color(0xFFCCCCCC),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
