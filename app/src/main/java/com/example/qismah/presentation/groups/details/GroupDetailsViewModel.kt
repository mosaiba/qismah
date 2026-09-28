package com.example.qismah.presentation.groups.details

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.compose.runtime.Immutable
import com.example.qismah.data.remote.supabase.SupabaseStorageDataSource
import com.example.qismah.domain.common.AppResult
import com.example.qismah.domain.model.Expense
import com.example.qismah.domain.model.Group
import com.example.qismah.domain.model.Settlement
import com.example.qismah.domain.model.SimplifiedDebt
import com.example.qismah.domain.model.User
import com.example.qismah.domain.repository.GroupRepository
import com.example.qismah.domain.repository.FriendRepository
import com.example.qismah.domain.repository.UserRepository
import com.example.qismah.domain.usecase.balance.CalculateBalancesUseCase
import com.example.qismah.domain.usecase.balance.SimplifyDebtsUseCase
import com.example.qismah.domain.usecase.auth.GetCurrentUserUseCase
import com.example.qismah.domain.usecase.expense.AddExpenseUseCase
import com.example.qismah.domain.usecase.expense.DeleteExpenseUseCase
import com.example.qismah.domain.usecase.expense.GetGroupExpensesUseCase
import com.example.qismah.domain.usecase.group.GetGroupByIdUseCase
import com.example.qismah.domain.usecase.settlement.GetGroupSettlementsUseCase
import com.example.qismah.domain.usecase.settlement.SettleUpUseCase
import com.example.qismah.presentation.common.BaseViewModel
import com.example.qismah.presentation.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** كل البيانات المحسوبة لشاشة التفاصيل. */
@Immutable
data class GroupDetailsUi(
    val group: Group? = null,
    val users: Map<String, User> = emptyMap(),
    val expenses: List<Expense> = emptyList(),
    val settlements: List<Settlement> = emptyList(),
    val totalSpent: Double = 0.0,
    val balances: Map<String, Double> = emptyMap(),
    val debts: List<SimplifiedDebt> = emptyList()
)

@HiltViewModel
class GroupDetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    getGroup: GetGroupByIdUseCase,
    getExpenses: GetGroupExpensesUseCase,
    getSettlements: GetGroupSettlementsUseCase,
    private val users: UserRepository,
    private val groups: GroupRepository,
    private val balances: CalculateBalancesUseCase,
    private val simplify: SimplifyDebtsUseCase,
    private val settleUp: SettleUpUseCase,
    private val deleteExpense: DeleteExpenseUseCase,
    private val addExpenseUseCase: AddExpenseUseCase,
    private val friendsRepo: FriendRepository,
    private val storage: SupabaseStorageDataSource,
    getCurrentUser: GetCurrentUserUseCase
) : BaseViewModel() {

    val groupId: String = savedStateHandle.get<String>(Routes.ARG_GROUP_ID).orEmpty()

    private val _messages = MutableSharedFlow<String>()
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    /** عنوان آخر مصروف محذوف — لعرض سناك التراجع في الشاشة. */
    private val _deletedNotice = MutableSharedFlow<String>()
    val deletedNotice: SharedFlow<String> = _deletedNotice.asSharedFlow()

    /** نسخة آخر مصروف محذوف لاستعادته عند التراجع (بهوية جديدة). */
    private var lastDeleted: Expense? = null

    /** هويتي لعرض رصيدي في البانر. */
    private val _myId = MutableStateFlow<String?>(null)
    val myId: StateFlow<String?> = _myId

    private val usersMap = MutableStateFlow<Map<String, User>>(emptyMap())

    val ui: StateFlow<GroupDetailsUi> = combine(
        getGroup(groupId),
        getExpenses(groupId),
        getSettlements(groupId),
        usersMap
    ) { group, expenses, settlements, usersById ->
        val memberIds = group?.members.orEmpty()
        val bal = balances(expenses, settlements, memberIds)
        GroupDetailsUi(
            group = group,
            users = usersById,
            expenses = expenses,
            settlements = settlements,
            totalSpent = expenses.sumOf { it.amount },
            balances = bal,
            debts = simplify(bal)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GroupDetailsUi()
    )

    init {
        // جلب بيانات الأعضاء مرة واحدة لكل تغيير في عضوية المجموعة.
        getGroup(groupId).collectToUsers()
        launchOp { _myId.value = getCurrentUser()?.id }
    }

    private fun kotlinx.coroutines.flow.Flow<Group?>.collectToUsers() = launchOp {
        var lastIds: List<String> = emptyList()
        collect { group ->
            val ids = group?.members.orEmpty()
            if (ids != lastIds) {
                lastIds = ids
                val map = ids.associateWith { users.getUser(it) }
                    .mapNotNull { (id, u) -> u?.let { id to it } }
                    .toMap()
                usersMap.value = map
            }
        }
    }

    fun nameOf(userId: String): String = usersMap.value[userId]?.name ?: "…"

    fun isCreator(): Boolean {
        val id = _myId.value ?: return false
        return ui.value.group?.createdBy == id
    }

    /** رصيد عضو (0 إن غاب). القاعدة: لا إزالة/مغادرة مع رصيد غير صفري. */
    fun balanceOf(userId: String): Double = ui.value.balances[userId] ?: 0.0

    fun hasUnsettledDebts(): Boolean = ui.value.debts.isNotEmpty()

    fun settle(fromId: String, toId: String, amount: Double) = launchOp {
        // التصفية للدائن فقط (من له المبلغ) — يُخفى الزر لغيره في الواجهة أيضاً.
        if (_myId.value != toId) {
            _messages.emit("التسوية متاحة لمن له المبلغ فقط")
            return@launchOp
        }
        when (val r = settleUp(groupId, fromId, toId, amount)) {
            is AppResult.Success -> {
                _messages.emit("تم تسجيل التسوية بنجاح")
                // إشعار الدافع بأن الدائن أكد الاستلام.
                val group = ui.value.group
                val creditor = usersMap.value[toId]
                if (group != null && creditor != null) {
                    friendsRepo.sendEvent(
                        com.example.qismah.domain.model.FriendEvent(
                            toUserId = fromId,
                            fromUserId = toId,
                            fromName = creditor.name,
                            type = "settlement_done",
                            amount = amount,
                            currency = group.currency,
                            groupName = group.name,
                            createdAt = System.currentTimeMillis()
                        )
                    )
                }
            }
            is AppResult.Error -> _messages.emit(r.message)
            AppResult.Loading -> Unit
        }
    }

    fun addMember(user: User) = launchOp {
        when (val r = groups.addMember(groupId, user.id)) {
            is AppResult.Success -> _messages.emit("تمت إضافة ${user.name} إلى المجموعة")
            is AppResult.Error -> _messages.emit(r.message)
            AppResult.Loading -> Unit
        }
    }

    fun deleteExpense(expense: Expense) = launchOp {
        if (!isCreator()) {
            _messages.emit("حذف المصاريف متاح لمنشئ المجموعة فقط")
            return@launchOp
        }
        when (val r = deleteExpense(expense.id)) {
            is AppResult.Success -> {
                lastDeleted = expense
                _deletedNotice.emit(expense.title)
                notifyMembers(
                    type = "expense_deleted",
                    detail = expense.title,
                    excludeId = _myId.value
                )
            }
            is AppResult.Error -> _messages.emit(r.message)
            AppResult.Loading -> Unit
        }
    }

    /** التراجع عن حذف المصروف — يعيده كهوية جديدة (التسويات لا تشير للهويات). */
    fun undoDeleteExpense() = launchOp {
        val deleted = lastDeleted ?: return@launchOp
        lastDeleted = null
        when (val r = addExpenseUseCase(deleted.copy(id = ""))) {
            is AppResult.Success -> _messages.emit("تمت استعادة المصروف")
            is AppResult.Error -> _messages.emit(r.message)
            AppResult.Loading -> Unit
        }
    }

    /** تعديل اسم/عملة/غلاف المجموعة — للمنشئ فقط. */
    fun updateGroup(
        name: String,
        currency: String,
        coverBytes: ByteArray? = null,
        removeCover: Boolean = false
    ) = launchOp {
        val group = ui.value.group ?: return@launchOp
        if (!isCreator()) {
            _messages.emit("تعديل المجموعة متاح لمنشئها فقط")
            return@launchOp
        }
        if (name.isBlank()) {
            _messages.emit("اسم المجموعة مطلوب")
            return@launchOp
        }
        var coverUrl = if (removeCover) "" else group.coverUrl
        if (coverBytes != null) {
            val webp = com.example.qismah.core.media.ImagePolicy.prepareGroupCover(coverBytes)
            if (webp == null) {
                _messages.emit("تعذر قراءة الصورة — جرّب صورة أخرى")
                return@launchOp
            }
            val uploaded = storage.uploadGroupCover(group.id, webp)
            if (uploaded == null) {
                _messages.emit("فشل رفع الصورة — تحقق من الاتصال")
                return@launchOp
            }
            coverUrl = uploaded
        }
        when (
            val r = groups.updateGroup(
                group.copy(name = name.trim(), currency = currency, coverUrl = coverUrl)
            )
        ) {
            is AppResult.Success -> _messages.emit("تم حفظ بيانات المجموعة")
            is AppResult.Error -> _messages.emit(r.message)
            AppResult.Loading -> Unit
        }
    }

    /** حذف المجموعة — للمنشئ فقط وفقط عند تصفير كل الديون. */
    fun deleteGroup() = launchOp {
        if (!isCreator()) {
            _messages.emit("حذف المجموعة متاح لمنشئها فقط")
            return@launchOp
        }
        if (hasUnsettledDebts()) {
            _messages.emit("لا يمكن حذف المجموعة — توجد ديون غير مصفاة")
            return@launchOp
        }
        when (val r = groups.deleteGroup(groupId)) {
            is AppResult.Success -> _messages.emit("تم حذف المجموعة")
            is AppResult.Error -> _messages.emit(r.message)
            AppResult.Loading -> Unit
        }
    }

    /** إزالة عضو — للمنشئ فقط وفقط إن كان رصيده صفراً. */
    fun removeMember(memberId: String) = launchOp {
        if (!isCreator()) {
            _messages.emit("إزالة الأعضاء متاحة لمنشئ المجموعة فقط")
            return@launchOp
        }
        if (kotlin.math.abs(balanceOf(memberId)) > 0.009) {
            _messages.emit("لا يمكن إزالة ${nameOf(memberId)} — له أو عليه مبالغ غير مصفاة")
            return@launchOp
        }
        when (val r = groups.removeMember(groupId, memberId)) {
            is AppResult.Success -> _messages.emit("تمت إزالة ${nameOf(memberId)}")
            is AppResult.Error -> _messages.emit(r.message)
            AppResult.Loading -> Unit
        }
    }

    /** مغادرة العضو لمجموعته — فقط إن كان رصيده صفراً. المنشئ لا يغادر (يحذف). */
    fun leaveGroup() = launchOp {
        val me = _myId.value ?: return@launchOp
        val group = ui.value.group ?: return@launchOp
        if (group.createdBy == me) {
            _messages.emit("المنشئ لا يغادر — احذف المجموعة بعد تصفية الديون")
            return@launchOp
        }
        if (kotlin.math.abs(balanceOf(me)) > 0.009) {
            _messages.emit("لا يمكنك المغادرة — لك أو عليك مبالغ غير مصفاة")
            return@launchOp
        }
        when (val r = groups.removeMember(groupId, me)) {
            is AppResult.Success -> _messages.emit("غادرت المجموعة")
            is AppResult.Error -> _messages.emit(r.message)
            AppResult.Loading -> Unit
        }
    }

    /** إشعار كل الأعضاء (عدا الفاعل) بحدث — للتعديل/الحذف. */
    private suspend fun notifyMembers(type: String, detail: String, excludeId: String?) {
        val group = ui.value.group ?: return
        val meName = _myId.value?.let { nameOf(it) } ?: ""
        for (memberId in group.members) {
            if (memberId == excludeId) continue
            friendsRepo.sendEvent(
                com.example.qismah.domain.model.FriendEvent(
                    toUserId = memberId,
                    fromUserId = _myId.value.orEmpty(),
                    fromName = meName,
                    type = type,
                    groupName = group.name,
                    detail = detail,
                    createdAt = System.currentTimeMillis()
                )
            )
        }
    }
}
