package com.example.qismah.presentation.groups.create

import com.example.qismah.data.remote.supabase.SupabaseStorageDataSource
import com.example.qismah.core.media.ImagePolicy
import com.example.qismah.domain.common.UiState
import com.example.qismah.domain.model.User
import com.example.qismah.domain.repository.GroupRepository
import com.example.qismah.domain.usecase.auth.GetCurrentUserUseCase
import com.example.qismah.domain.usecase.group.CreateGroupUseCase
import com.example.qismah.presentation.common.BaseViewModel
import com.example.qismah.presentation.common.toUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

sealed interface CreateGroupEvent {
    data class Created(val groupId: String) : CreateGroupEvent
}

@HiltViewModel
class CreateGroupViewModel @Inject constructor(
    private val createGroup: CreateGroupUseCase,
    private val groups: GroupRepository,
    private val storage: SupabaseStorageDataSource,
    getCurrentUser: GetCurrentUserUseCase
) : BaseViewModel() {

    val name = MutableStateFlow("")

    /** عملة المجموعة — تُحدد عند الإنشاء وتلزم كل مصاريفها */
    val currency = MutableStateFlow("EGP")

    private val _selected = MutableStateFlow<List<User>>(emptyList())
    val selected: StateFlow<List<User>> = _selected.asStateFlow()

    /** Raw picked cover bytes (null = no cover). Uploaded after creation. */
    val coverBytes = MutableStateFlow<ByteArray?>(null)

    private val _state = MutableStateFlow<UiState<Unit>>(UiState.Idle)
    val state: StateFlow<UiState<Unit>> = _state.asStateFlow()

    private val _events = MutableSharedFlow<CreateGroupEvent>()
    val events: SharedFlow<CreateGroupEvent> = _events.asSharedFlow()

    private var currentUid: String? = null

    init {
        launchOp {
            val me = getCurrentUser()
            currentUid = me?.id
            if (me != null) _selected.value = listOf(me)
        }
    }

    fun addUser(user: User) {
        if (_selected.value.none { it.id == user.id }) {
            _selected.value = _selected.value + user
        }
    }

    fun removeUser(userId: String) {
        if (userId == currentUid) return // المنشئ عضو إجباري
        _selected.value = _selected.value.filterNot { it.id == userId }
    }

    fun create() = launchOp {
        _state.value = UiState.Loading
        val uid = currentUid ?: run {
            _state.value = UiState.Error("يجب تسجيل الدخول أولاً")
            return@launchOp
        }
        val result = createGroup(
            name = name.value,
            createdBy = uid,
            memberIds = _selected.value.map { it.id },
            currency = currency.value
        )
        when (result) {
            is com.example.qismah.domain.common.AppResult.Success -> {
                val gid = result.data.id
                // Cover second (needs the groupId path): 2:1 WebP, upsert.
                // Upload failure never fails creation — retryable from edit.
                coverBytes.value?.let { raw ->
                    runCatching {
                        val webp = ImagePolicy.prepareGroupCover(raw) ?: return@runCatching
                        val url = storage.uploadGroupCover(gid, webp) ?: return@runCatching
                        groups.updateGroup(result.data.copy(coverUrl = url))
                    }.onFailure {
                        android.util.Log.w("QismaCover", "create cover upload failed", it)
                    }
                }
                _state.value = UiState.Success(Unit)
                _events.emit(CreateGroupEvent.Created(gid))
            }
            is com.example.qismah.domain.common.AppResult.Error ->
                _state.value = UiState.Error(result.message)
            com.example.qismah.domain.common.AppResult.Loading -> Unit
        }
    }
}
