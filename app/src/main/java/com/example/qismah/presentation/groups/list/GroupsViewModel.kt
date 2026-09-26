package com.example.qismah.presentation.groups.list

import androidx.lifecycle.viewModelScope
import androidx.compose.runtime.Immutable
import com.example.qismah.domain.common.UiState
import com.example.qismah.domain.model.Expense
import com.example.qismah.domain.model.Group
import com.example.qismah.domain.model.Settlement
import com.example.qismah.domain.usecase.auth.GetCurrentUserUseCase
import com.example.qismah.domain.usecase.balance.CalculateBalancesUseCase
import com.example.qismah.domain.usecase.expense.GetGroupExpensesUseCase
import com.example.qismah.domain.usecase.group.GetUserGroupsUseCase
import com.example.qismah.domain.usecase.settlement.GetGroupSettlementsUseCase
import com.example.qismah.presentation.common.BaseViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** بطاقة مجموعة واحدة في اللوحة: المجموعة + إجماليها + رصيدي فيها. */
@Immutable
data class GroupCardUi(
    val group: Group,
    val totalSpent: Double,
    val myNet: Double
)

/** اللوحة الكاملة: البطاقات + صافي الرصيد الكلي. */
@Immutable
data class DashboardUi(
    val cards: List<GroupCardUi> = emptyList(),
    val overallNet: Double = 0.0,
    val overallSpent: Double = 0.0
)

@HiltViewModel
class GroupsViewModel @Inject constructor(
    private val getUserGroups: GetUserGroupsUseCase,
    private val getExpenses: GetGroupExpensesUseCase,
    private val getSettlements: GetGroupSettlementsUseCase,
    private val balancesCalc: CalculateBalancesUseCase,
    private val getCurrentUser: GetCurrentUserUseCase
) : BaseViewModel() {

    private val _uid = MutableStateFlow<String?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val dashboardState: StateFlow<UiState<DashboardUi>> = _uid
        .filterNotNull()
        .flatMapLatest { uid: String ->
            getUserGroups(uid).flatMapLatest { list: List<Group> ->
                // فلتر دفاعي: المغادر لا يرى المجموعة أبداً حتى مع بيانات كاش قديمة.
                dashboardFlow(uid, list.filter { uid in it.members })
            }
        }
        .catch { emit(UiState.Error("فشل تحميل المجموعات")) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UiState.Loading
        )

    init {
        launchOp { _uid.value = getCurrentUser()?.id }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun dashboardFlow(
        uid: String,
        list: List<Group>
    ): Flow<UiState<DashboardUi>> {
        if (list.isEmpty()) {
            return flowOf(UiState.Success(DashboardUi()))
        }
        val perGroup: List<Flow<GroupCardUi>> = list.map { g: Group ->
            combine(
                getExpenses(g.id),
                getSettlements(g.id)
            ) { exps: List<Expense>, stls: List<Settlement> ->
                val bal = balancesCalc(exps, stls, g.members)
                GroupCardUi(
                    group = g,
                    totalSpent = exps.sumOf { it.amount },
                    myNet = bal[uid] ?: 0.0
                )
            }
        }
        return combine(perGroup) { arr: Array<GroupCardUi> ->
            val cards = arr.toList()
            UiState.Success(
                DashboardUi(
                    cards = cards,
                    overallNet = cards.sumOf { it.myNet },
                    overallSpent = cards.sumOf { it.totalSpent }
                )
            ) as UiState<DashboardUi>
        }
    }
}
