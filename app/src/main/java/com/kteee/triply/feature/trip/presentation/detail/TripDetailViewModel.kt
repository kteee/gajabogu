package com.kteee.triply.feature.trip.presentation.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kteee.triply.core.navigation.Screen
import com.kteee.triply.feature.auth.domain.AuthRepository
import com.kteee.triply.feature.profile.domain.usecase.EnsureUserUseCase
import com.kteee.triply.feature.profile.domain.usecase.GetAvatarColorUseCase
import com.kteee.triply.feature.profile.domain.usecase.GetCachedAvatarColorUseCase
import com.kteee.triply.feature.profile.domain.usecase.GetProfileUseCase
import android.net.Uri
import com.google.android.gms.maps.model.LatLng
import com.kteee.triply.feature.trip.domain.RouteRepository
import com.kteee.triply.feature.trip.domain.model.RouteSegment
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import com.kteee.triply.feature.trip.domain.model.Attachment
import com.kteee.triply.feature.trip.domain.model.Expense
import com.kteee.triply.feature.trip.domain.model.MemberProfile
import com.kteee.triply.feature.trip.domain.model.PackingItem
import com.kteee.triply.feature.trip.domain.model.PlaceDetail
import com.kteee.triply.feature.trip.domain.model.PlacePrediction
import com.kteee.triply.feature.trip.domain.model.ScheduleItem
import com.kteee.triply.feature.trip.domain.usecase.AddExpenseUseCase
import com.kteee.triply.feature.trip.domain.usecase.UpdateExpenseUseCase
import com.kteee.triply.feature.trip.domain.usecase.AddPackingItemUseCase
import com.kteee.triply.feature.trip.domain.usecase.AddScheduleItemUseCase
import com.kteee.triply.feature.trip.domain.usecase.DeleteAttachmentUseCase
import com.kteee.triply.feature.trip.domain.usecase.DeleteExpenseUseCase
import com.kteee.triply.feature.trip.domain.usecase.DeletePackingItemUseCase
import com.kteee.triply.feature.trip.domain.usecase.CreateInviteUseCase
import com.kteee.triply.feature.trip.domain.usecase.GetAttachmentsUseCase
import com.kteee.triply.feature.trip.domain.usecase.GetExpensesUseCase
import com.kteee.triply.feature.trip.domain.usecase.ReorderAttachmentsUseCase
import com.kteee.triply.feature.trip.domain.usecase.UploadAttachmentUseCase
import com.kteee.triply.feature.trip.domain.usecase.DeleteScheduleItemUseCase
import com.kteee.triply.feature.trip.domain.usecase.FetchPlaceDetailUseCase
import com.kteee.triply.feature.trip.domain.usecase.GetPackingItemsUseCase
import com.kteee.triply.feature.trip.domain.usecase.ReorderPackingItemsUseCase
import com.kteee.triply.feature.trip.domain.usecase.GetMemberProfilesUseCase
import com.kteee.triply.feature.trip.domain.usecase.GetScheduleItemsUseCase
import com.kteee.triply.feature.trip.domain.usecase.GetTripByIdUseCase
import com.kteee.triply.feature.trip.domain.usecase.RemoveMemberUseCase
import com.kteee.triply.feature.trip.domain.usecase.ReorderScheduleItemsUseCase
import com.kteee.triply.feature.trip.domain.usecase.SearchPlacesUseCase
import com.kteee.triply.feature.trip.domain.usecase.TogglePackingItemUseCase
import com.kteee.triply.feature.trip.domain.usecase.UpdateScheduleItemUseCase
import com.kteee.triply.feature.trip.domain.usecase.UploadSchedulePhotoUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface TripDetailEvent {
    data class ShareInvite(val tripName: String, val token: String) : TripDetailEvent
    data class ShowMessage(val message: String) : TripDetailEvent
}

@HiltViewModel
class TripDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getTripByIdUseCase: GetTripByIdUseCase,
    private val getProfileUseCase: GetProfileUseCase,
    private val getAvatarColorUseCase: GetAvatarColorUseCase,
    getCachedAvatarColorUseCase: GetCachedAvatarColorUseCase,
    private val authRepository: AuthRepository,
    private val createInviteUseCase: CreateInviteUseCase,
    private val getMemberProfilesUseCase: GetMemberProfilesUseCase,
    private val removeMemberUseCase: RemoveMemberUseCase,
    private val ensureUserUseCase: EnsureUserUseCase,
    private val getScheduleItemsUseCase: GetScheduleItemsUseCase,
    private val addScheduleItemUseCase: AddScheduleItemUseCase,
    private val updateScheduleItemUseCase: UpdateScheduleItemUseCase,
    private val deleteScheduleItemUseCase: DeleteScheduleItemUseCase,
    private val reorderScheduleItemsUseCase: ReorderScheduleItemsUseCase,
    private val searchPlacesUseCase: SearchPlacesUseCase,
    private val fetchPlaceDetailUseCase: FetchPlaceDetailUseCase,
    private val getPackingItemsUseCase: GetPackingItemsUseCase,
    private val addPackingItemUseCase: AddPackingItemUseCase,
    private val togglePackingItemUseCase: TogglePackingItemUseCase,
    private val deletePackingItemUseCase: DeletePackingItemUseCase,
    private val reorderPackingItemsUseCase: ReorderPackingItemsUseCase,
    private val getAttachmentsUseCase: GetAttachmentsUseCase,
    private val uploadAttachmentUseCase: UploadAttachmentUseCase,
    private val deleteAttachmentUseCase: DeleteAttachmentUseCase,
    private val reorderAttachmentsUseCase: ReorderAttachmentsUseCase,
    private val uploadSchedulePhotoUseCase: UploadSchedulePhotoUseCase,
    private val routeRepository: RouteRepository,
    private val getExpensesUseCase: GetExpensesUseCase,
    private val addExpenseUseCase: AddExpenseUseCase,
    private val updateExpenseUseCase: UpdateExpenseUseCase,
    private val deleteExpenseUseCase: DeleteExpenseUseCase,
) : ViewModel() {

    private val _events = Channel<TripDetailEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var lastRouteKey: List<String> = emptyList()

    // 화면이 들고 있는 각 구간(출발 일정 id 기준)이 어떤 출발·도착·이동수단으로 조회된 것인지
    private val routeSignatures = mutableMapOf<String, String>()

    private fun routeSignature(from: ScheduleItem, to: ScheduleItem): String =
        "${from.latitude},${from.longitude}>${to.latitude},${to.longitude}:${to.moveMode ?: "driving"}"

    private companion object {
        const val PLACE_REFRESH_MS = 30L * 24 * 60 * 60 * 1000 // 30일
    }

    private val tripId: String = savedStateHandle.toRoute<Screen.TripDetail>().tripId

    private val _uiState = MutableStateFlow<TripDetailUiState>(TripDetailUiState.Loading)
    val uiState: StateFlow<TripDetailUiState> = _uiState.asStateFlow()

    private val _members = MutableStateFlow<List<MemberProfile>>(emptyList())
    val members: StateFlow<List<MemberProfile>> = _members.asStateFlow()

    val currentUserId: String? = getProfileUseCase()?.uid

    private val _currentUserName = MutableStateFlow(
        getProfileUseCase()?.displayName?.takeIf { it.isNotBlank() }
            ?: authRepository.currentUserName
            ?: "나"
    )
    val currentUserName: StateFlow<String> = _currentUserName.asStateFlow()

    private val _avatarColor = MutableStateFlow(getCachedAvatarColorUseCase())
    val avatarColor: StateFlow<String?> = _avatarColor.asStateFlow()

    private val _photoUrl = MutableStateFlow(computePhotoUrl())
    val photoUrl: StateFlow<String?> = _photoUrl.asStateFlow()

    // 일정 관련 상태
    private val _scheduleItems = MutableStateFlow<List<ScheduleItem>>(emptyList())
    val scheduleItems: StateFlow<List<ScheduleItem>> = _scheduleItems.asStateFlow()

    private val _routeSegments = MutableStateFlow<Map<String, RouteSegment>>(emptyMap())
    val routeSegments: StateFlow<Map<String, RouteSegment>> = _routeSegments.asStateFlow()

    private val _scheduleLoading = MutableStateFlow(false)
    val scheduleLoading: StateFlow<Boolean> = _scheduleLoading.asStateFlow()

    private val _placePredictions = MutableStateFlow<List<PlacePrediction>>(emptyList())
    val placePredictions: StateFlow<List<PlacePrediction>> = _placePredictions.asStateFlow()

    private val _selectedPlace = MutableStateFlow<PlaceDetail?>(null)
    val selectedPlace: StateFlow<PlaceDetail?> = _selectedPlace.asStateFlow()

    // 준비물 관련 상태
    private val _packingItems = MutableStateFlow<List<PackingItem>>(emptyList())
    val packingItems: StateFlow<List<PackingItem>> = _packingItems.asStateFlow()

    private val _packingLoading = MutableStateFlow(false)
    val packingLoading: StateFlow<Boolean> = _packingLoading.asStateFlow()

    // 첨부파일 관련 상태
    private val _attachments = MutableStateFlow<List<Attachment>>(emptyList())
    val attachments: StateFlow<List<Attachment>> = _attachments.asStateFlow()

    private val _attachmentLoading = MutableStateFlow(false)
    val attachmentLoading: StateFlow<Boolean> = _attachmentLoading.asStateFlow()

    private val _uploading = MutableStateFlow(false)
    val uploading: StateFlow<Boolean> = _uploading.asStateFlow()

    // 일정 사진 업로드 상태
    private val _schedulePhotoUrl = MutableStateFlow<String?>(null)
    val schedulePhotoUrl: StateFlow<String?> = _schedulePhotoUrl.asStateFlow()

    private val _schedulePhotoUploading = MutableStateFlow(false)
    val schedulePhotoUploading: StateFlow<Boolean> = _schedulePhotoUploading.asStateFlow()

    // 경비 관련 상태
    private val _expenses = MutableStateFlow<List<Expense>>(emptyList())
    val expenses: StateFlow<List<Expense>> = _expenses.asStateFlow()

    private val _expenseLoading = MutableStateFlow(false)
    val expenseLoading: StateFlow<Boolean> = _expenseLoading.asStateFlow()

    init {
        loadTrip()
        viewModelScope.launch {
            if (_avatarColor.value == null) {
                _avatarColor.value = getAvatarColorUseCase()
            }
            ensureUserUseCase()
        }
        viewModelScope.launch {
            scheduleItems.collectLatest { items ->
                try {
                    val itemsWithCoords = items.filter { it.latitude != null && it.longitude != null }
                    val pairs = itemsWithCoords.zipWithNext()

                    val newRouteKey = itemsWithCoords.map { "${it.id}:${it.latitude}:${it.longitude}:${it.moveMode}" }
                    if (newRouteKey == lastRouteKey) return@collectLatest
                    lastRouteKey = newRouteKey

                    if (pairs.isEmpty()) {
                        _routeSegments.value = emptyMap()
                        routeSignatures.clear()
                        return@collectLatest
                    }
                    // 출발·도착 좌표와 이동수단이 그대로인 구간은 skip → 변경된 구간만 fetch
                    // (순서를 바꾸거나 장소를 고치면 도착지가 달라지므로 그 구간은 다시 조회한다)
                    val pairsToFetch = pairs.filter { (from, to) ->
                        _routeSegments.value[from.id] == null ||
                            routeSignatures[from.id] != routeSignature(from, to)
                    }
                    if (pairsToFetch.isEmpty()) return@collectLatest
                    // 달라진 구간의 예전 경로는 새 결과가 오기 전에 화면에서 먼저 내린다
                    val current = _routeSegments.value - pairsToFetch.map { it.first.id }.toSet()
                    _routeSegments.value = current
                    val newSegments = coroutineScope {
                        pairsToFetch.map { (from, to) ->
                            async {
                                from.id to routeRepository.getRouteSegment(
                                    LatLng(from.latitude!!, from.longitude!!),
                                    LatLng(to.latitude!!, to.longitude!!),
                                    to.moveMode ?: "driving",
                                )
                            }
                        }.awaitAll().toMap()
                    }
                    // 소요 시간은 화면에만 쓰고 일정 문서에는 저장하지 않는다 (Google Maps Platform 약관).
                    pairsToFetch.forEach { (from, to) -> routeSignatures[from.id] = routeSignature(from, to) }
                    _routeSegments.value = current + newSegments
                } catch (e: kotlinx.coroutines.CancellationException) {
                    // 일정이 다시 바뀌어 취소된 경우: 다음 수집에서 처음부터 다시 판단하도록 한다
                    lastRouteKey = emptyList()
                    throw e
                } catch (e: Exception) {
                    _routeSegments.value = emptyMap()
                    routeSignatures.clear()
                }
            }
        }
    }

    private fun computePhotoUrl(): String? =
        getProfileUseCase()?.photoUrl?.takeUnless { url ->
            url.contains("googleusercontent.com") || url.contains("googleapis.com/oauth")
        }

    fun loadTrip() {
        viewModelScope.launch {
            _uiState.value = TripDetailUiState.Loading
            getTripByIdUseCase(tripId)
                .onSuccess { trip ->
                    _uiState.value = TripDetailUiState.Success(trip)
                    _members.value = getMemberProfilesUseCase(trip.members)
                        .sortedWith(compareByDescending { it.uid == currentUserId })
                    loadSchedule(0)
                }
                .onFailure { e -> _uiState.value = TripDetailUiState.Error(e.message ?: "오류가 발생했어요") }
        }
    }

    fun onTabSelected(tab: DetailTab) {
        _uiState.update { state ->
            if (state is TripDetailUiState.Success) state.copy(selectedTab = tab) else state
        }
        if (tab == DetailTab.SCHEDULE) {
            val dayIndex = (_uiState.value as? TripDetailUiState.Success)?.selectedDayIndex ?: 0
            loadSchedule(dayIndex)
        }
        if (tab == DetailTab.EXPENSE) {
            loadExpenses()
        }
        if (tab == DetailTab.ITEMS) {
            loadPackingItems()
        }
        if (tab == DetailTab.ATTACHMENTS) {
            loadAttachments()
        }
    }

    fun onDaySelected(index: Int) {
        _uiState.update { state ->
            if (state is TripDetailUiState.Success) state.copy(selectedDayIndex = index) else state
        }
        val state = _uiState.value as? TripDetailUiState.Success ?: return
        if (state.selectedTab == DetailTab.SCHEDULE) {
            loadSchedule(index)
        }
    }

    fun loadSchedule(dayIndex: Int) {
        val state = _uiState.value as? TripDetailUiState.Success ?: return
        viewModelScope.launch {
            _scheduleLoading.value = true
            getScheduleItemsUseCase(state.trip.id, dayIndex)
                .onSuccess { items ->
                    _scheduleItems.value = items
                    refreshStalePlaces(items)
                }
                .onFailure { e ->
                    _events.send(TripDetailEvent.ShowMessage(e.message ?: "일정을 불러오지 못했어요"))
                }
            _scheduleLoading.value = false
        }
    }

    /**
     * Google 장소 검색으로 받은 좌표는 30일까지만 보관할 수 있다.
     * 장소 ID(기한 없이 보관 가능)로 좌표를 다시 받아 와 교체한다.
     */
    private fun refreshStalePlaces(items: List<ScheduleItem>) {
        val now = System.currentTimeMillis()
        val stale = items.filter { item ->
            item.placeId != null && (item.placeSyncedAt == null || now - item.placeSyncedAt > PLACE_REFRESH_MS)
        }
        if (stale.isEmpty()) return
        viewModelScope.launch {
            stale.forEach { item ->
                val detail = fetchPlaceDetailUseCase(item.placeId!!) ?: return@forEach
                val refreshed = item.copy(
                    latitude = detail.latitude,
                    longitude = detail.longitude,
                    placeSyncedAt = System.currentTimeMillis(),
                )
                updateScheduleItemUseCase(refreshed).onSuccess {
                    // 그사이 사용자가 바꾼 내용을 덮어쓰지 않도록 좌표 관련 값만 반영
                    _scheduleItems.value = _scheduleItems.value.map { current ->
                        if (current.id == item.id && current.placeId == item.placeId) {
                            current.copy(
                                latitude = refreshed.latitude,
                                longitude = refreshed.longitude,
                                placeSyncedAt = refreshed.placeSyncedAt,
                            )
                        } else current
                    }
                }
            }
        }
    }

    fun initSchedulePhoto(url: String?) { _schedulePhotoUrl.value = url }
    fun clearSchedulePhoto() { _schedulePhotoUrl.value = null }

    fun uploadSchedulePhoto(uri: Uri) {
        val state = _uiState.value as? TripDetailUiState.Success ?: return
        viewModelScope.launch {
            _schedulePhotoUploading.value = true
            uploadSchedulePhotoUseCase(state.trip.id, uri)
                .onSuccess { url -> _schedulePhotoUrl.value = url }
                .onFailure { _events.send(TripDetailEvent.ShowMessage("사진 업로드에 실패했어요")) }
            _schedulePhotoUploading.value = false
        }
    }

    fun addScheduleItem(
        title: String,
        placeName: String?,
        placeId: String?,
        placeSyncedAt: Long?,
        lat: Double?,
        lng: Double?,
        startTime: String?,
        endTime: String?,
        content: String?,
        photoUrl: String?,
    ) {
        val state = _uiState.value as? TripDetailUiState.Success ?: return
        val dayIndex = state.selectedDayIndex
        viewModelScope.launch {
            val newItem = ScheduleItem(
                tripId = state.trip.id,
                dayIndex = dayIndex,
                order = _scheduleItems.value.size,
                title = title,
                placeName = placeName,
                placeId = placeId,
                placeSyncedAt = placeSyncedAt,
                latitude = lat,
                longitude = lng,
                startTime = startTime,
                endTime = endTime,
                content = content,
                photoUrl = photoUrl,
            )
            addScheduleItemUseCase(newItem)
                .onSuccess { id ->
                    _scheduleItems.value = _scheduleItems.value + newItem.copy(id = id)
                }
                .onFailure { e ->
                    _events.send(TripDetailEvent.ShowMessage(e.message ?: "일정 추가에 실패했어요"))
                }
        }
    }

    fun updateScheduleItem(item: ScheduleItem) {
        viewModelScope.launch {
            updateScheduleItemUseCase(item)
                .onSuccess {
                    _scheduleItems.value = _scheduleItems.value.map { if (it.id == item.id) item else it }
                }
                .onFailure { e ->
                    _events.send(TripDetailEvent.ShowMessage(e.message ?: "일정 수정에 실패했어요"))
                }
        }
    }

    fun deleteScheduleItem(itemId: String) {
        val state = _uiState.value as? TripDetailUiState.Success ?: return
        viewModelScope.launch {
            deleteScheduleItemUseCase(state.trip.id, itemId)
                .onSuccess {
                    _scheduleItems.value = _scheduleItems.value.filter { it.id != itemId }
                }
                .onFailure { e ->
                    _events.send(TripDetailEvent.ShowMessage(e.message ?: "일정 삭제에 실패했어요"))
                }
        }
    }

    fun reorderScheduleItems(items: List<ScheduleItem>) {
        val state = _uiState.value as? TripDetailUiState.Success ?: return
        val latest = _scheduleItems.value.associateBy { it.id }
        val reordered = items.mapIndexed { index, item ->
            (latest[item.id] ?: item).copy(order = index)
        }
        _scheduleItems.value = reordered
        viewModelScope.launch {
            reorderScheduleItemsUseCase(state.trip.id, reordered)
                .onFailure { e ->
                    _events.send(TripDetailEvent.ShowMessage(e.message ?: "순서 변경에 실패했어요"))
                }
        }
    }

    fun searchPlaces(query: String) {
        viewModelScope.launch {
            _placePredictions.value = searchPlacesUseCase(query)
        }
    }

    fun selectPlace(placeId: String) {
        viewModelScope.launch {
            _selectedPlace.value = fetchPlaceDetailUseCase(placeId)
        }
    }

    fun clearPlacePredictions() {
        _placePredictions.value = emptyList()
    }

    fun clearSelectedPlace() {
        _selectedPlace.value = null
    }

    suspend fun getScheduleItemsForExport(dayIndex: Int): List<ScheduleItem> {
        val state = _uiState.value as? TripDetailUiState.Success ?: return emptyList()
        return getScheduleItemsUseCase(state.trip.id, dayIndex).getOrElse { emptyList() }
    }

    fun refreshRoutes() {
        lastRouteKey = emptyList()
        routeSignatures.clear()
        _routeSegments.value = emptyMap()
    }

    fun updateMoveMode(toItemId: String, mode: String) {
        val item = _scheduleItems.value.find { it.id == toItemId } ?: return
        val updated = item.copy(moveMode = mode)
        _scheduleItems.value = _scheduleItems.value.map { if (it.id == toItemId) updated else it }
        viewModelScope.launch {
            updateScheduleItemUseCase(updated)
                .onFailure { e ->
                    _events.send(TripDetailEvent.ShowMessage(e.message ?: "이동수단 변경에 실패했어요"))
                }
        }
        // 바뀐 구간의 경로는 일정 변화를 지켜보는 쪽(init의 수집)에서 그 구간만 다시 조회한다.
    }

    fun loadPackingItems() {
        val state = _uiState.value as? TripDetailUiState.Success ?: return
        viewModelScope.launch {
            _packingLoading.value = true
            getPackingItemsUseCase(state.trip.id)
                .onSuccess { items -> _packingItems.value = items }
                .onFailure { e ->
                    _events.send(TripDetailEvent.ShowMessage(e.message ?: "준비물을 불러오지 못했어요"))
                }
            _packingLoading.value = false
        }
    }

    fun addPackingItem(category: String, name: String) {
        val state = _uiState.value as? TripDetailUiState.Success ?: return
        val sameCategory = _packingItems.value.count { it.category == category }
        val newItem = PackingItem(
            tripId = state.trip.id,
            category = category,
            name = name,
            order = sameCategory,
        )
        viewModelScope.launch {
            addPackingItemUseCase(newItem)
                .onSuccess { id ->
                    _packingItems.value = (_packingItems.value + newItem.copy(id = id))
                        .sortedWith(compareBy({ it.category }, { it.order }))
                }
                .onFailure { e ->
                    _events.send(TripDetailEvent.ShowMessage(e.message ?: "준비물 추가에 실패했어요"))
                }
        }
    }

    fun togglePackingItem(itemId: String, isChecked: Boolean) {
        val state = _uiState.value as? TripDetailUiState.Success ?: return
        _packingItems.value = _packingItems.value.map { if (it.id == itemId) it.copy(isChecked = isChecked) else it }
        viewModelScope.launch {
            togglePackingItemUseCase(state.trip.id, itemId, isChecked)
                .onFailure { e ->
                    _packingItems.value = _packingItems.value.map { if (it.id == itemId) it.copy(isChecked = !isChecked) else it }
                    _events.send(TripDetailEvent.ShowMessage(e.message ?: "체크 상태 변경에 실패했어요"))
                }
        }
    }

    fun reorderPackingItems(items: List<PackingItem>) {
        val state = _uiState.value as? TripDetailUiState.Success ?: return
        _packingItems.value = items
        viewModelScope.launch {
            reorderPackingItemsUseCase(state.trip.id, items)
                .onFailure { e ->
                    _events.send(TripDetailEvent.ShowMessage(e.message ?: "순서 변경에 실패했어요"))
                }
        }
    }

    fun deletePackingItem(itemId: String) {
        val state = _uiState.value as? TripDetailUiState.Success ?: return
        _packingItems.value = _packingItems.value.filter { it.id != itemId }
        viewModelScope.launch {
            deletePackingItemUseCase(state.trip.id, itemId)
                .onFailure { e ->
                    _events.send(TripDetailEvent.ShowMessage(e.message ?: "준비물 삭제에 실패했어요"))
                }
        }
    }

    fun loadAttachments() {
        val state = _uiState.value as? TripDetailUiState.Success ?: return
        viewModelScope.launch {
            _attachmentLoading.value = true
            getAttachmentsUseCase(state.trip.id)
                .onSuccess { list -> _attachments.value = list }
                .onFailure { e ->
                    _events.send(TripDetailEvent.ShowMessage(e.message ?: "첨부파일을 불러오지 못했어요"))
                }
            _attachmentLoading.value = false
        }
    }

    fun uploadAttachment(uri: Uri, name: String, size: Long, mimeType: String, category: String) {
        val state = _uiState.value as? TripDetailUiState.Success ?: return
        viewModelScope.launch {
            _uploading.value = true
            uploadAttachmentUseCase(state.trip.id, uri, name, size, mimeType, category)
                .onSuccess { attachment ->
                    _attachments.value = listOf(attachment) + _attachments.value
                }
                .onFailure { e ->
                    _events.send(TripDetailEvent.ShowMessage(e.message ?: "파일 업로드에 실패했어요"))
                }
            _uploading.value = false
        }
    }

    fun reorderAttachments(items: List<Attachment>) {
        val state = _uiState.value as? TripDetailUiState.Success ?: return
        _attachments.value = items
        viewModelScope.launch {
            reorderAttachmentsUseCase(state.trip.id, items)
                .onFailure { e ->
                    _events.send(TripDetailEvent.ShowMessage(e.message ?: "순서 변경에 실패했어요"))
                }
        }
    }

    fun deleteAttachment(attachment: Attachment) {
        _attachments.value = _attachments.value.filter { it.id != attachment.id }
        viewModelScope.launch {
            deleteAttachmentUseCase(attachment)
                .onFailure { e ->
                    _attachments.value = listOf(attachment) + _attachments.value
                    _events.send(TripDetailEvent.ShowMessage(e.message ?: "파일 삭제에 실패했어요"))
                }
        }
    }

    fun createInviteLink() {
        val current = _uiState.value as? TripDetailUiState.Success ?: return
        viewModelScope.launch {
            createInviteUseCase(tripId)
                .onSuccess { token ->
                    _events.send(TripDetailEvent.ShareInvite(current.trip.name, token))
                }
                .onFailure { e ->
                    _events.send(TripDetailEvent.ShowMessage(e.message ?: "초대 링크를 만들지 못했어요"))
                }
        }
    }

    fun removeMember(memberId: String) {
        viewModelScope.launch {
            removeMemberUseCase(tripId, memberId)
                .onSuccess {
                    _members.value = _members.value.filter { it.uid != memberId }
                    _uiState.update { state ->
                        if (state is TripDetailUiState.Success) {
                            state.copy(
                                trip = state.trip.copy(
                                    members = state.trip.members.filter { it != memberId }
                                )
                            )
                        } else state
                    }
                }
                .onFailure { e ->
                    _events.send(TripDetailEvent.ShowMessage(e.message ?: "참여자를 제거하지 못했어요"))
                }
        }
    }

    fun loadExpenses() {
        val state = _uiState.value as? TripDetailUiState.Success ?: return
        viewModelScope.launch {
            _expenseLoading.value = true
            getExpensesUseCase(state.trip.id)
                .onSuccess { list -> _expenses.value = list }
                .onFailure { e ->
                    _events.send(TripDetailEvent.ShowMessage(e.message ?: "경비를 불러오지 못했어요"))
                }
            _expenseLoading.value = false
        }
    }

    fun addExpense(
        title: String,
        amount: Long,
        category: String,
        paidBy: String,
        paidByName: String,
        date: String,
        memo: String?,
    ) {
        val state = _uiState.value as? TripDetailUiState.Success ?: return
        val newExpense = Expense(
            tripId = state.trip.id,
            title = title,
            amount = amount,
            category = category,
            paidBy = paidBy,
            paidByName = paidByName,
            date = date,
            memo = memo,
        )
        viewModelScope.launch {
            addExpenseUseCase(newExpense)
                .onSuccess { id ->
                    _expenses.value = (_expenses.value + newExpense.copy(id = id))
                        .sortedByDescending { it.date }
                }
                .onFailure { e ->
                    _events.send(TripDetailEvent.ShowMessage(e.message ?: "경비 추가에 실패했어요"))
                }
        }
    }

    fun updateExpense(
        expense: Expense,
        title: String,
        amount: Long,
        category: String,
        paidBy: String,
        paidByName: String,
        date: String,
        memo: String?,
    ) {
        val updated = expense.copy(
            title = title,
            amount = amount,
            category = category,
            paidBy = paidBy,
            paidByName = paidByName,
            date = date,
            memo = memo,
        )
        _expenses.value = _expenses.value.map { if (it.id == updated.id) updated else it }
            .sortedByDescending { it.date }
        viewModelScope.launch {
            updateExpenseUseCase(updated)
                .onFailure { e ->
                    _events.send(TripDetailEvent.ShowMessage(e.message ?: "경비 수정에 실패했어요"))
                }
        }
    }

    fun deleteExpense(expenseId: String) {
        val state = _uiState.value as? TripDetailUiState.Success ?: return
        _expenses.value = _expenses.value.filter { it.id != expenseId }
        viewModelScope.launch {
            deleteExpenseUseCase(state.trip.id, expenseId)
                .onFailure { e ->
                    _events.send(TripDetailEvent.ShowMessage(e.message ?: "경비 삭제에 실패했어요"))
                }
        }
    }
}
