package com.kteee.triply.feature.profile.presentation

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.kteee.triply.core.util.AppConstants
import com.kteee.triply.core.util.AvatarColors
import com.kteee.triply.feature.auth.presentation.AuthViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileEditScreen(
    onBack: () -> Unit,
    onProfileSaved: () -> Unit = onBack,
    onAccountDeleted: () -> Unit,
    onSignedOut: () -> Unit,
    viewModel: ProfileEditViewModel = hiltViewModel(),
    authViewModel: AuthViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showSignOutDialog by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri -> if (uri != null) viewModel.onPhotoSelected(uri) }

    val launchReauthAndDelete: () -> Unit = {
        coroutineScope.launch {
            try {
                val credentialManager = CredentialManager.create(context)
                val googleIdOption = GetGoogleIdOption.Builder()
                    .setServerClientId(AppConstants.GOOGLE_WEB_CLIENT_ID)
                    .setFilterByAuthorizedAccounts(false)
                    .build()
                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()
                val result = credentialManager.getCredential(context, request)
                val credential = result.credential
                if (credential is CustomCredential &&
                    credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {
                    val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                    viewModel.deleteAccountAfterReauth(idToken)
                } else {
                    viewModel.onReauthFailed("Google 인증 정보를 가져오지 못했어요")
                }
            } catch (e: GetCredentialCancellationException) {
                viewModel.onReauthCancelled()
            } catch (e: GetCredentialException) {
                viewModel.onReauthFailed(e.message)
            }
        }
        Unit
    }

    val confirmDelete: () -> Unit = {
        showDeleteDialog = false
        viewModel.deleteAccount()
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                ProfileEditEvent.Saved -> onProfileSaved()
                ProfileEditEvent.Deleted -> onAccountDeleted()
                ProfileEditEvent.RequireReauth -> launchReauthAndDelete()
            }
        }
    }

    if (showDeleteDialog) {
        DeleteAccountDialog(
            onConfirm = confirmDelete,
            onDismiss = { showDeleteDialog = false },
        )
    }

    if (showSignOutDialog) {
        SignOutDialog(
            onConfirm = {
                showSignOutDialog = false
                authViewModel.signOut()
                onSignedOut()
            },
            onDismiss = { showSignOutDialog = false },
        )
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        "마이프로필",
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
                    actionIconContentColor = Color.Unspecified,
                ),
            )
        },
        bottomBar = {
            Surface(
                modifier = Modifier.navigationBarsPadding(),
                color = Color.White,
            ) {
                Button(
                    onClick = viewModel::save,
                    enabled = uiState.isValid && !uiState.isSaving && !uiState.isDeleting,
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
                    if (uiState.isSaving) {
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
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(24.dp))

            ProfileAvatar(
                photoUri = uiState.newPhotoUri,
                photoUrl = uiState.existingPhotoUrl,
                fallbackColor = AvatarColors.parse(uiState.avatarColor),
                initial = uiState.nickname.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                onClick = {
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
            )

            Spacer(Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "사진 변경",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF3CC8A1),
                    modifier = Modifier.clickable {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                )
                if (uiState.hasPhoto) {
                    Text(
                        text = "사진 삭제",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF888888),
                        modifier = Modifier.clickable { viewModel.onPhotoCleared() },
                    )
                }
            }

            Spacer(Modifier.height(28.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(19.dp),
            ) {
                ProfileInputCard(
                    label = "닉네임",
                    value = uiState.nickname,
                    onValueChange = viewModel::onNicknameChange,
                    placeholder = "닉네임을 입력해 주세요",
                    imeAction = ImeAction.Done,
                    onImeAction = { focusManager.clearFocus() },
                )

                if (!uiState.email.isNullOrBlank()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "이메일",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF555555),
                            modifier = Modifier.padding(start = 4.dp),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFF5F5F5))
                                .padding(horizontal = 15.dp, vertical = 15.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Text(
                                text = uiState.email!!,
                                fontSize = 16.sp,
                                color = Color(0xFF888888),
                            )
                        }
                    }
                }

                uiState.error?.let { error ->
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }

            Spacer(Modifier.height(40.dp))

            HorizontalDivider(thickness = 1.dp, color = Color(0xFFF0F0F0))
            MenuRow(
                label = "로그아웃",
                enabled = !uiState.isDeleting && !uiState.isSaving,
                onClick = { showSignOutDialog = true },
            )
            HorizontalDivider(thickness = 1.dp, color = Color(0xFFF0F0F0))
            MenuRow(
                label = "회원탈퇴",
                enabled = !uiState.isDeleting && !uiState.isSaving,
                trailing = if (uiState.isDeleting) {
                    {
                        CircularProgressIndicator(
                            color = Color(0xFF888888),
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                        )
                    }
                } else null,
                onClick = { showDeleteDialog = true },
            )
            HorizontalDivider(thickness = 1.dp, color = Color(0xFFF0F0F0))

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun MenuRow(
    label: String,
    enabled: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            color = Color(0xFF1A1A1A),
            fontWeight = FontWeight.Medium,
        )
        Spacer(Modifier.weight(1f))
        if (trailing != null) trailing()
    }
}

@Composable
private fun ProfileAvatar(
    photoUri: android.net.Uri?,
    photoUrl: String?,
    fallbackColor: Color,
    initial: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(110.dp)
            .clip(CircleShape)
            .background(fallbackColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        // 1. 색+이니셜 placeholder — 사진 로딩 동안에도 보이게
        Text(
            text = initial,
            fontSize = 44.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
        )
        // 2. 사진이 있으면 로드 후 그 위를 덮음
        when {
            photoUri != null -> AsyncImage(
                model = photoUri,
                contentDescription = "프로필 사진",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
            !photoUrl.isNullOrBlank() -> AsyncImage(
                model = photoUrl,
                contentDescription = "프로필 사진",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
    }
}

@Composable
private fun ProfileInputCard(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    imeAction: ImeAction = ImeAction.Default,
    onImeAction: () -> Unit = {},
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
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
            color = if (isFocused) Color(0xFF3CC8A1) else Color(0xFF555555),
            modifier = Modifier.padding(start = 4.dp),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White)
                .border(
                    width = if (isFocused) 1.dp else 0.7.dp,
                    color = if (isFocused) Color(0xFF3CC8A1) else Color(0xFFE0E0E0),
                    shape = RoundedCornerShape(10.dp),
                )
                .padding(horizontal = 15.dp, vertical = 15.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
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
    }
}

@Composable
private fun SignOutDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Text(
                "로그아웃",
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF1A1A1A),
            )
        },
        text = {
            Text(
                "로그아웃 하시겠습니까?",
                fontSize = 14.sp,
                color = Color(0xFF555555),
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    "로그아웃",
                    color = Color(0xFF3CC8A1),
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
private fun DeleteAccountDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Text(
                "회원탈퇴",
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF1A1A1A),
            )
        },
        text = {
            Text(
                "정말 탈퇴하시겠습니까?\n계정과 관련된 정보가 삭제되며 되돌릴 수 없습니다.",
                fontSize = 14.sp,
                color = Color(0xFF555555),
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    "탈퇴",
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
