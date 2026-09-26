package com.example.qismah.presentation.activity

import androidx.lifecycle.viewModelScope
import com.example.qismah.domain.common.UiState
import com.example.qismah.domain.model.Expense
import com.example.qismah.domain.model.Group
import com.example.qismah.domain.model.Settlement
import com.example.qismah.domain.repository.UserRepository
import com.example.qismah.domain.usecase.auth.GetCurrentUserUseCase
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

@HiltViewModel
class ActivityViewModel @Inject constructor(
    private val getUserGroups: GetUserGroupsUseCase,
    private val getExpenses: GetGroupExpensesUseCase,
    private val getSettlements: GetGroupSettlementsUseCase,
    private val userRepo: UserRepository,
    getCurrentUser: GetCurrentUserUseCase
) : BaseViewModel() {

    private val _uid = MutableStateFlow<String?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val feedState: StateFlow<UiState<List<FeedItem>>> = _uid
        .filterNotNull()
        .flatMapLatest { uid: String ->
            getUserGroups(uid).flatMapLatest { list: List<Group> ->
                // فلتر دفاعي: المغادر لا يرى نشاط مجموعة غادرها.
                activityFlow(list.filter { uid in it.members })
            }
        }
        .catch { emit(UiState.Error("فشل تحميل النشاط")) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UiState.Loading
        )

    init {
        launchOp { _uid.value = getCurrentUser()?.id }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun activityFlow(list: List<Group>): Flow<UiState<List<FeedItem>>> {
        if (list.isEmpty()) {
            return flowOf(UiState.Success(emptyList()))
        }
        val perGroup: List<Flow<List<FeedItem>>> = list.map { g: Group ->
            combine(
                getExpenses(g.id),
                getSettlements(g.id)
            ) { exps: List<Expense>, stls: List<Settlement> ->
                val names: Map<String, String> = g.members
                    .map { id -> id to (userRepo.getUser(id)?.name ?: "…") }
                    .toMap()
                val eItems = exps.map { e ->
                    ExpenseFeedItem(
                        groupId = g.id,
                        groupName = g.name,
                        expense = e,
                        payerNames = e.effectivePayers()
                            .joinToString(" + ") { names[it.userId] ?: "…" }
                    )
                }
                val sItems = stls.map { s ->
                    SettlementFeedItem(
                        groupId = g.id,
                        groupName = g.name,
                        settlement = s,
                        fromName = names[s.paidBy] ?: "…",
                        toName = names[s.paidTo] ?: "…"
                    )
                }
                eItems + sItems
            }
        }
        return combine(perGroup) { arr: Array<List<FeedItem>> ->
            UiState.Success(
                arr.toList().flatten().sortedByDescending { it.date }
            ) as UiState<List<FeedItem>>
        }
    }
}
