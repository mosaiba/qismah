package com.example.qismah.presentation.friends

import androidx.lifecycle.viewModelScope
import com.example.qismah.domain.common.AppResult
import com.example.qismah.domain.model.User
import com.example.qismah.domain.usecase.auth.GetCurrentUserUseCase
import com.example.qismah.domain.usecase.friend.AddFriendUseCase
import com.example.qismah.domain.usecase.friend.GetFriendsUseCase
import com.example.qismah.domain.usecase.friend.RemoveFriendUseCase
import com.example.qismah.domain.repository.FriendRepository
import com.example.qismah.presentation.common.BaseViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class FriendsViewModel @Inject constructor(
    getFriends: GetFriendsUseCase,
    getCurrentUser: GetCurrentUserUseCase,
    private val addFriendUseCase: AddFriendUseCase,
    private val removeFriendUseCase: RemoveFriendUseCase,
    private val friendsRepo: FriendRepository
) : BaseViewModel() {

    private val _uid = MutableStateFlow<String?>(null)
    val currentUid: StateFlow<String?> = _uid.asStateFlow()

    private val _messages = MutableSharedFlow<String>()
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    /** أحداث صامتة عُرضت (لمنع التكرار ضمن عمر الشاشة). */
    private val shownEvents = mutableSetOf<String>()

    @OptIn(ExperimentalCoroutinesApi::class)
    val friends: StateFlow<List<User>> = _uid
        .filterNotNull()
        .flatMapLatest { uid: String -> getFriends(uid) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    init {
        launchOp { _uid.value = getCurrentUser()?.id }
        // الأحداث الصامتة (QR حضوري): رسالة داخل التطبيق عند فتح شاشة الأصدقاء.
                // (غير الصامتة تصل push من دالة notify وقت الإنشاء)
        launchOp {
            _uid.filterNotNull().flatMapLatest { uid: String ->
                friendsRepo.observeIncomingEvents(uid)
            }.collect { events ->
                events.filter {
                    it.silent && it.type == "friend_added" && it.id !in shownEvents
                }.forEach { event ->
                    shownEvents += event.id
                    _messages.emit("${event.fromName} أضافك إلى أصدقائه")
                    friendsRepo.consumeEvent(event.id)
                }
            }
        }
    }

    fun addFriend(friend: User, source: String) = launchOp {
        val uid = _uid.value ?: return@launchOp
        when (val r = addFriendUseCase(uid, friend.id, source)) {
            is AppResult.Success -> _messages.emit("تمت إضافة ${friend.name} إلى الأصدقاء")
            is AppResult.Error -> _messages.emit(r.message)
            AppResult.Loading -> Unit
        }
    }

    fun removeFriend(friend: User) = launchOp {
        val uid = _uid.value ?: return@launchOp
        when (val r = removeFriendUseCase(uid, friend.id)) {
            is AppResult.Success -> _messages.emit("تمت إزالة ${friend.name} من الأصدقاء")
            is AppResult.Error -> _messages.emit(r.message)
            AppResult.Loading -> Unit
        }
    }
}
