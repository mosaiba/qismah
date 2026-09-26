package com.example.qismah.presentation.notifications

import com.example.qismah.domain.model.FriendEvent
import com.example.qismah.domain.repository.FriendRepository
import com.example.qismah.domain.usecase.auth.GetCurrentUserUseCase
import com.example.qismah.presentation.common.BaseViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import androidx.lifecycle.viewModelScope

/**
 * صندوق الإشعارات الدائم: كل الوارد مرتباً بالأحدث + عداد غير المقروء.
 */
@HiltViewModel
class NotificationsViewModel @Inject constructor(
    private val friendsRepo: FriendRepository,
    getCurrentUser: GetCurrentUserUseCase
) : BaseViewModel() {

    private val _uid = MutableStateFlow<String?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val inbox: StateFlow<List<FriendEvent>> = _uid
        .filterNotNull()
        .flatMapLatest { uid: String -> friendsRepo.observeIncomingEvents(uid) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val unreadCount: StateFlow<Int> = inbox
        .map { list -> list.count { !it.read } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 0
        )

    init {
        launchOp { _uid.value = getCurrentUser()?.id }
    }

    fun markAllRead() = launchOp {
        _uid.value?.let { friendsRepo.markAllRead(it) }
    }

    fun deleteEvent(eventId: String) = launchOp {
        friendsRepo.deleteEvent(eventId)
    }
}
