package com.example.qismah.presentation.expenses.add

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.qismah.domain.common.AppResult
import com.example.qismah.domain.common.UiState
import com.example.qismah.domain.model.Expense
import com.example.qismah.domain.model.ExpenseCategory
import com.example.qismah.domain.model.ExpensePayment
import com.example.qismah.domain.model.ExpenseSplit
import com.example.qismah.domain.model.FriendEvent
import com.example.qismah.domain.model.SplitType
import com.example.qismah.domain.model.User
import com.example.qismah.domain.repository.FriendRepository
import com.example.qismah.domain.repository.UserRepository
import com.example.qismah.domain.usecase.auth.GetCurrentUserUseCase
import com.example.qismah.domain.usecase.expense.AddExpenseUseCase
import com.example.qismah.domain.usecase.expense.GetGroupExpensesUseCase
import com.example.qismah.domain.usecase.expense.UpdateExpenseUseCase
import com.example.qismah.domain.usecase.group.GetGroupByIdUseCase
import com.example.qismah.domain.usecase.split.CalculateSplitUseCase
import com.example.qismah.presentation.common.BaseViewModel
import com.example.qismah.presentation.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import kotlin.math.roundToInt

sealed interface AddExpenseEvent {
    data object Saved : AddExpenseEvent
}

/**
 * نموذج شاشة إضافة مصروف: حقول النموذج + معاينة حية للحصص
 * تُحسب عبر [CalculateSplitUseCase] مع كل تغيير.
 */
@HiltViewModel
class AddExpenseViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    getGroup: GetGroupByIdUseCase,
    private val userRepo: UserRepository,
    private val splitCalculator: CalculateSplitUseCase,
    private val addExpenseUseCase: AddExpenseUseCase,
    private val updateExpenseUseCase: UpdateExpenseUseCase,
    private val getExpenses: GetGroupExpensesUseCase,
    private val friendsRepo: FriendRepository,
    getCurrentUser: GetCurrentUserUseCase
) : BaseViewModel() {

    val groupId: String = savedStateHandle.get<String>(Routes.ARG_GROUP_ID).orEmpty()

    /** وضع التعديل (للمنشئ فقط — يُفرض في شاشة التفاصيل) */
    val editingExpenseId: String = savedStateHandle.get<String>(Routes.ARG_EXPENSE_ID).orEmpty()
    val isEditMode: Boolean = editingExpenseId.isNotBlank()

    private var originalCreatedAt: Long = System.currentTimeMillis()
    private var myId: String? = null
    private var myName: String = ""
    private var groupNameSnapshot: String = ""

    // ── حقول النموذج ──
    val title = MutableStateFlow("")
    val amountText = MutableStateFlow("")
    val dateMillis = MutableStateFlow(System.currentTimeMillis())
    val category = MutableStateFlow(ExpenseCategory.FOOD)
    val currency = MutableStateFlow("EGP")
    /**
     * الدافعون: userId → نص المبلغ المدفوع.
     * وجود المفتاح يعني اختيار العضو كدافع.
     */
    val payerInputs = MutableStateFlow<Map<String, String>>(emptyMap())
    val splitType = MutableStateFlow(SplitType.EQUAL)

    /** نصوص المدخلات لكل عضو (مبالغ دقيقة / نسب / حصص) */
    val exactInputs = MutableStateFlow<Map<String, String>>(emptyMap())
    val percentInputs = MutableStateFlow<Map<String, String>>(emptyMap())
    val sharesInputs = MutableStateFlow<Map<String, String>>(emptyMap())

    private val _participantIds = MutableStateFlow<List<String>>(emptyList())
    val participantIds: StateFlow<List<String>> = _participantIds.asStateFlow()

    private val _members = MutableStateFlow<List<User>>(emptyList())
    val members: StateFlow<List<User>> = _members.asStateFlow()

    private val _groupName = MutableStateFlow("")
    val groupName: StateFlow<String> = _groupName.asStateFlow()

    private val _saveState = MutableStateFlow<UiState<Unit>>(UiState.Idle)
    val saveState: StateFlow<UiState<Unit>> = _saveState.asStateFlow()

    private val _events = MutableSharedFlow<AddExpenseEvent>()
    val events: SharedFlow<AddExpenseEvent> = _events.asSharedFlow()

    init {
        launchOp {
            val me = getCurrentUser()
            myId = me?.id
            myName = me?.name.orEmpty()
            var lastIds: List<String> = emptyList()
            getGroup(groupId).collect { group ->
                _groupName.value = group?.name.orEmpty()
                groupNameSnapshot = group?.name.orEmpty()
                group?.currency?.takeIf { it.isNotBlank() }?.let { currency.value = it }
                val ids = group?.members.orEmpty()
                if (ids != lastIds) {
                    lastIds = ids
                    _members.value = ids.mapNotNull { userRepo.getUser(it) }
                    // الدافع الافتراضي: المستخدم الحالي (وضع الإضافة فقط)
                    if (!isEditMode && payerInputs.value.isEmpty() && me != null && me.id in ids) {
                        payerInputs.value = mapOf(me.id to "")
                    }
                    // المشاركون الافتراضيون: كل الأعضاء (مع الحفاظ على اختيارات المستخدم)
                    if (!isEditMode) {
                        _participantIds.value =
                            _participantIds.value.filter { it in ids }.ifEmpty { ids }
                    }
                }
            }
        }
        // تعبئة النموذج من المصروف الأصلي في وضع التعديل.
        if (isEditMode) {
            launchOp {
                val original = getExpenses(groupId).first()
                    .firstOrNull { it.id == editingExpenseId }
                if (original != null) prefill(original)
            }
        }
    }

    private fun prefill(e: Expense) {
        title.value = e.title
        amountText.value = e.amount.toString()
        dateMillis.value = e.date
        category.value = e.category
        currency.value = e.currency
        originalCreatedAt = e.createdAt
        splitType.value = e.splitType
        val payers = e.effectivePayers()
        payerInputs.value = payers.associate { it.userId to it.paidAmount.toString() }
        _participantIds.value = e.splits.map { it.userId }.distinct()
        when (e.splitType) {
            SplitType.EXACT -> exactInputs.value =
                e.splits.associate { it.userId to it.owedAmount.toString() }
            SplitType.PERCENTAGE -> percentInputs.value = e.splits.associate { s ->
                val pct = if (e.amount > 0) (s.owedAmount * 10000 / e.amount).roundToInt() / 100.0 else 0.0
                s.userId to pct.toString()
            }
            // الحصص لا تُخزن — يعيد المنشئ إدخالها.
            else -> Unit
        }
    }

    /** الدافعون بمبالغ مرقمة (> 0 فقط). */
    val payersPreview: StateFlow<List<ExpensePayment>> = payerInputs
        .map { inputs ->
            inputs.mapNotNull { (id, raw) ->
                val v = raw.replace(',', '.').toDoubleOrNull() ?: 0.0
                if (v > 0) ExpensePayment(id, v) else null
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    // ── المعاينة الحية ──
    private data class SplitHead(
        val amount: String,
        val type: SplitType,
        val participants: List<String>
    )

    private data class SplitInputs(
        val exact: Map<String, String>,
        val percent: Map<String, String>,
        val shares: Map<String, String>
    )

    val splitPreview: StateFlow<AppResult<List<ExpenseSplit>>> = combine(
        amountText, splitType, _participantIds
    ) { amount: String, type: SplitType, participants: List<String> ->
        SplitHead(amount, type, participants)
    }.combine(
        combine(
            exactInputs, percentInputs, sharesInputs
        ) { exact: Map<String, String>, percent: Map<String, String>, shares: Map<String, String> ->
            SplitInputs(exact, percent, shares)
        }
    ) { head: SplitHead, inputs: SplitInputs ->
        computePreview(
            head.amount, head.type, head.participants,
            inputs.exact, inputs.percent, inputs.shares
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppResult.Error("أدخل المبلغ أولاً")
    )

    private fun computePreview(
        amountRaw: String,
        type: SplitType,
        participants: List<String>,
        exact: Map<String, String>,
        percent: Map<String, String>,
        shares: Map<String, String>
    ): AppResult<List<ExpenseSplit>> {
        val amount = amountRaw.replace(',', '.').toDoubleOrNull()
            ?: return AppResult.Error("أدخل مبلغاً صالحاً")
        return splitCalculator(
            amount = amount,
            participantIds = participants,
            splitType = type,
            exactAmounts = exact.mapValues { it.value.replace(',', '.').toDoubleOrNull() ?: Double.NaN }
                .filterValues { !it.isNaN() },
            percentages = percent.mapValues { it.value.replace(',', '.').toDoubleOrNull() ?: Double.NaN }
                .filterValues { !it.isNaN() },
            shares = shares.mapValues { it.value.toIntOrNull() ?: -1 }
                .filterValues { it > 0 }
        )
    }

    // ── عمليات النموذج ──
    fun toggleParticipant(userId: String) {
        val current = _participantIds.value
        _participantIds.value = if (userId in current) {
            if (current.size == 1) current else current - userId
        } else {
            current + userId
        }
    }

    fun setExact(userId: String, value: String) {
        exactInputs.value = exactInputs.value + (userId to value)
    }

    fun setPercent(userId: String, value: String) {
        percentInputs.value = percentInputs.value + (userId to value)
    }

    fun setShares(userId: String, value: String) {
        sharesInputs.value = sharesInputs.value + (userId to value)
    }

    /** تبديل اختيار عضو كدافع (يُمنع إلغاء آخر دافع). */
    fun togglePayer(userId: String) {
        val current = payerInputs.value
        payerInputs.value = if (userId in current) {
            if (current.size == 1) current else current - userId
        } else {
            current + (userId to "")
        }
    }

    fun setPayerAmount(userId: String, value: String) {
        if (userId in payerInputs.value) {
            payerInputs.value = payerInputs.value + (userId to value)
        }
    }

    fun save() = launchOp {
        _saveState.value = UiState.Loading
        val preview = splitPreview.value
        val splits = (preview as? AppResult.Success)?.data
        if (splits == null) {
            _saveState.value = UiState.Error(
                (preview as? AppResult.Error)?.message ?: "أكمل بيانات التقسيم أولاً"
            )
            return@launchOp
        }
        val amount = amountText.value.replace(',', '.').toDoubleOrNull()
        val payers = payersPreview.value
        if (title.value.isBlank() || amount == null || payers.isEmpty()) {
            _saveState.value = UiState.Error("أكمل العنوان والمبلغ والدافعين أولاً")
            return@launchOp
        }
        when (
            val result = if (isEditMode) {
                updateExpenseUseCase(
                    Expense(
                        id = editingExpenseId,
                        groupId = groupId,
                        title = title.value.trim(),
                        amount = amount,
                        currency = currency.value,
                        paidBy = payers.first().userId,
                        payments = payers,
                        date = dateMillis.value,
                        createdAt = originalCreatedAt,
                        category = category.value,
                        splitType = splitType.value,
                        splits = splits
                    )
                )
            } else {
                addExpenseUseCase(
                    Expense(
                        groupId = groupId,
                        title = title.value.trim(),
                        amount = amount,
                        currency = currency.value,
                        paidBy = payers.first().userId,
                        payments = payers,
                        date = dateMillis.value,
                        category = category.value,
                        splitType = splitType.value,
                        splits = splits
                    )
                )
            }
        ) {
            is AppResult.Success -> {
                _saveState.value = UiState.Success(Unit)
                if (isEditMode) {
                    // إشعار الأعضاء (عدا المنشئ) بتعديل المصروف.
                    notifyMembers(
                        type = "expense_updated",
                        detail = title.value.trim()
                    )
                }
                _events.emit(AddExpenseEvent.Saved)
            }
            is AppResult.Error -> _saveState.value = UiState.Error(result.message)
            AppResult.Loading -> Unit
        }
    }

    private suspend fun notifyMembers(type: String, detail: String) {
        val me = myId ?: return
        for (member in _members.value) {
            if (member.id == me) continue
            friendsRepo.sendEvent(
                FriendEvent(
                    toUserId = member.id,
                    fromUserId = me,
                    fromName = myName,
                    type = type,
                    groupName = groupNameSnapshot,
                    detail = detail,
                    createdAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun userName(userId: String): String =
        _members.value.firstOrNull { it.id == userId }?.name ?: "…"
}
