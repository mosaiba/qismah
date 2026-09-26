package com.example.qismah.presentation.groups.addmember

import androidx.lifecycle.viewModelScope
import com.example.qismah.data.contacts.ContactsDataSource
import com.example.qismah.data.contacts.DeviceContact
import com.example.qismah.domain.common.AppResult
import com.example.qismah.domain.common.UiState
import com.example.qismah.domain.model.User
import com.example.qismah.domain.repository.FriendRepository
import com.example.qismah.domain.repository.UserRepository
import com.example.qismah.domain.usecase.auth.GetCurrentUserUseCase
import com.example.qismah.presentation.common.BaseViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** نتيجة مطابقة جهات الاتصال مع المسجلين. */
data class ContactsMatch(
    val matched: List<User> = emptyList(),
    /** جهات غير مسجلة — تُعرض مع زر دعوة */
    val invite: List<DeviceContact> = emptyList(),
    /** عدد جهات الاتصال الكلي */
    val totalContacts: Int = 0
)

/**
 * منطق إضافة الأعضاء بالطرق الثلاث: بريد / QR / جهات اتصال.
 * الاختيار النهائي ملك الشاشة الأب عبر onPick — هنا بحث وحل فقط.
 */
@HiltViewModel
class AddMemberViewModel @Inject constructor(
    private val users: UserRepository,
    private val friendsRepo: FriendRepository,
    private val contacts: ContactsDataSource,
    getCurrentUser: GetCurrentUserUseCase
) : BaseViewModel() {

    private val _currentUid = MutableStateFlow<String?>(null)
    val currentUid: StateFlow<String?> = _currentUid.asStateFlow()

    /** أصدقائي للاختيار السريع في تبويب الأصدقاء. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val friends: StateFlow<List<User>> = _currentUid
        .filterNotNull()
        .flatMapLatest { uid: String -> friendsRepo.observeFriends(uid) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val _emailResults = MutableStateFlow<UiState<List<User>>>(UiState.Idle)
    val emailResults: StateFlow<UiState<List<User>>> = _emailResults.asStateFlow()

    private val _contactsState = MutableStateFlow<UiState<ContactsMatch>>(UiState.Idle)
    val contactsState: StateFlow<UiState<ContactsMatch>> = _contactsState.asStateFlow()

    /** نتيجة حل (بريد دقيق أو QR) لعضو واحد. */
    private val _resolveState = MutableStateFlow<UiState<User>>(UiState.Idle)
    val resolveState: StateFlow<UiState<User>> = _resolveState.asStateFlow()

    private var searchJob: Job? = null

    init {
        launchOp { _currentUid.value = getCurrentUser()?.id }
    }

    /** بحث تدريجي بالبريد مع debounce. */
    fun searchEmail(query: String) {
        searchJob?.cancel()
        val q = query.trim()
        if (q.length < 2) {
            _emailResults.value = UiState.Idle
            return
        }
        searchJob = launchOp {
            delay(350)
            _emailResults.value = UiState.Loading
            _emailResults.value = when (
                val result = users.searchByEmailPrefix(q, limit = 10)
            ) {
                is AppResult.Success -> UiState.Success(result.data)
                is AppResult.Error -> UiState.Error(result.message)
                AppResult.Loading -> UiState.Loading
            }
        }
    }

    /** حل بريد دقيق (زر الإضافة المباشرة). */
    fun resolveExactEmail(email: String) = launchOp {
        _resolveState.value = UiState.Loading
        _resolveState.value = when (
            val result = users.findByEmail(email.trim())
        ) {
            is AppResult.Success -> UiState.Success(result.data)
            is AppResult.Error -> UiState.Error(result.message)
            AppResult.Loading -> UiState.Loading
        }
    }

    /** حل userId قادم من مسح QR. */
    fun resolveUid(uid: String) = launchOp {
        _resolveState.value = UiState.Loading
        _resolveState.value = try {
            val user = users.getUser(uid)
            if (user != null) UiState.Success(user)
            else UiState.Error("تعذر العثور على هذا المستخدم")
        } catch (e: Exception) {
            UiState.Error("فشل البحث — تحقق من الاتصال")
        }
    }

    /**
     * تحميل جهات الاتصال ومطابقتها **بالهاتف فقط** (البريد لا يُحفظ في الدفاتر عادة).
     */
    fun loadContacts() = launchOp {
        _contactsState.value = UiState.Loading
        _contactsState.value = try {
            val entries = contacts.loadContacts()
            val normalizedPhones = entries.flatMap { it.phonesE164 }.distinct()
            val matched = users.findByPhones(normalizedPhones).distinctBy { it.id }
            val matchedPhones = matched.mapNotNull { it.phone.ifBlank { null } }.toSet()
            val invite = entries.filter { entry ->
                entry.phonesE164.isNotEmpty() &&
                    entry.phonesE164.none { it in matchedPhones }
            }
            UiState.Success(
                ContactsMatch(
                    matched = matched,
                    invite = invite,
                    totalContacts = entries.size
                )
            )
        } catch (e: Exception) {
            UiState.Error("فشل قراءة جهات الاتصال")
        }
    }

    fun resetResolve() {
        _resolveState.value = UiState.Idle
    }
}
