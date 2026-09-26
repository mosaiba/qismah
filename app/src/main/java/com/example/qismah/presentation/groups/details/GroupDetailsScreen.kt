package com.example.qismah.presentation.groups.details

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.qismah.R
import com.example.qismah.domain.model.Expense
import com.example.qismah.domain.model.SimplifiedDebt
import com.example.qismah.presentation.common.BalancePill
import com.example.qismah.presentation.common.CategoryIconBadge
import com.example.qismah.presentation.common.EmptyView
import com.example.qismah.presentation.common.CurrencyDropdown
import com.example.qismah.presentation.common.GroupAvatar
import com.example.qismah.presentation.common.SkeletonList
import com.example.qismah.presentation.common.SummaryHeroCard
import com.example.qismah.presentation.common.formatMoney
import com.example.qismah.presentation.common.relativeDayLabel
import com.example.qismah.presentation.expenses.add.categoryIcon
import com.example.qismah.presentation.groups.addmember.AddMemberSheet
import com.example.qismah.ui.theme.Credit
import com.example.qismah.ui.theme.Debt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupDetailsScreen(
    onBack: () -> Unit,
    onAddExpense: (String) -> Unit,
    onEditExpense: (String, String) -> Unit,
    modifier: Modifier = Modifier,
    vm: GroupDetailsViewModel = hiltViewModel()
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val myId by vm.myId.collectAsStateWithLifecycle()
    // Derive balance only when balances/myId change — avoids recomputing on tab/dialog state changes.
    val myBalance by remember(ui.balances, myId) {
        derivedStateOf { myId?.let { ui.balances[it] } ?: 0.0 }
    }
    val isCreator = myId != null && ui.group?.createdBy == myId
    var tab by remember { mutableIntStateOf(0) }
    var showAddMember by remember { mutableStateOf(false) }
    var debtToSettle by remember { mutableStateOf<SimplifiedDebt?>(null) }
    var showMenu by remember { mutableStateOf(false) }
    var showEditGroup by remember { mutableStateOf(false) }
    var showMembers by remember { mutableStateOf(false) }
    var confirmDeleteGroup by remember { mutableStateOf(false) }
    var confirmLeave by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        vm.messages.collect { snackbar.showSnackbar(it) }
    }

    // سناك الحذف مع زر التراجع.
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        vm.deletedNotice.collect { title ->
            val result = snackbar.showSnackbar(
                message = context.getString(R.string.deleted_expense_title, title),
                actionLabel = context.getString(R.string.undo),
                duration = androidx.compose.material3.SnackbarDuration.Long
            )
            if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                vm.undoDeleteExpense()
            }
        }
    }

    // خروج تلقائي عند حذف المجموعة أو إزالتي/مغادرتي (بعد تحميلها أولاً).
    // إمهال ثانية ونصف لقراءة رسالة التأكيد (تم الحذف/غادرت) قبل الخروج.
    var wasLoaded by remember { mutableStateOf(false) }
    // Stabilize callbacks once per vm — avoids new function objects every recomposition.
    val nameOf: (String) -> String = remember(vm) { vm::nameOf }
    val onDeleteExpense: (Expense) -> Unit = remember(vm) { { e: Expense -> vm.deleteExpense(e) } }
    val balanceOfFn: (String) -> Double = remember(vm) { vm::balanceOf }
    // Cache hero formatting + member set — recompute only when inputs change.
    val totalSpentText = remember(ui.totalSpent, ui.group?.currency) {
        formatMoney(ui.totalSpent, ui.group?.currency ?: "EGP")
    }
    val heroCurrency = ui.group?.currency ?: "EGP"
    val excludeIds = remember(ui.group?.members) { ui.group?.members?.toSet().orEmpty() }
    LaunchedEffect(ui.group?.id, ui.group?.members, myId) {
        val group = ui.group
        if (group != null) {
            wasLoaded = true
            if (myId != null && myId !in group.members) {
                kotlinx.coroutines.delay(1500)
                onBack()
            }
        } else if (wasLoaded) {
            kotlinx.coroutines.delay(1500)
            onBack()
        }
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(ui.group?.name.orEmpty()) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    IconButton(onClick = { showAddMember = true }) {
                        Icon(Icons.Filled.PersonAdd, contentDescription = stringResource(R.string.add_member))
                    }
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = null)
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            if (isCreator) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.edit_group)) },
                                    leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        showEditGroup = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.group_members)) },
                                    leadingIcon = { Icon(Icons.Filled.PersonAdd, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        showMembers = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.delete_group)) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Filled.Delete, contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        confirmDeleteGroup = true
                                    }
                                )
                            } else {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.leave_group)) },
                                    onClick = {
                                        showMenu = false
                                        confirmLeave = true
                                    }
                                )
                            }
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { onAddExpense(vm.groupId) }) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.add_expense))
            }
        }
    ) { padding ->
        // أثناء الجلب الأول (قبل وصول المجموعة) هيكل ثابت بدل وميض "لا مصاريف".
        if (ui.group == null && !wasLoaded) {
            SkeletonList(Modifier.padding(padding))
        } else {
        Column(Modifier.padding(padding)) {
            // بطاقة ملخص المجموعة — Hero بتدرج العلامة + شارة الرصيد.
            SummaryHeroCard(
                totalLabel = stringResource(R.string.total_spent),
                totalValue = totalSpentText,
                balanceLabel = stringResource(R.string.your_balance),
                balanceAmount = myBalance,
                currency = heroCurrency,
                membersLabel = "${ui.group?.members?.size ?: 0} ${stringResource(R.string.members)}",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            ScrollableTabRow(
                selectedTabIndex = tab,
                edgePadding = 16.dp
            ) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(stringResource(R.string.expenses)) })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(stringResource(R.string.balances)) })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text(stringResource(R.string.debts)) })
                Tab(selected = tab == 3, onClick = { tab = 3 }, text = { Text(stringResource(R.string.settle_history)) })
            }

            when (tab) {
                0 -> ExpensesPane(
                    ui = ui,
                    nameOf = nameOf,
                    isCreator = isCreator,
                    onDelete = onDeleteExpense,
                    onEdit = { onEditExpense(vm.groupId, it.id) },
                    onAdd = { onAddExpense(vm.groupId) }
                )
                1 -> BalancesPane(ui = ui)
                2 -> DebtsPane(
                    ui = ui,
                    nameOf = nameOf,
                    myId = myId,
                    onSettle = { debtToSettle = it }
                )
                3 -> SettlementsPane(ui = ui)
            }
        }
        }
    }

    if (showAddMember) {
        AddMemberSheet(
            onDismiss = { showAddMember = false },
            onPick = { user, _ -> vm.addMember(user) },
            excludeIds = excludeIds,
            friendsOnly = true
        )
    }

    debtToSettle?.let { debt ->
        // Cache names for dialog — avoids vm.nameOf() read on every recomposition.
        val fromName = remember(debt.fromUserId, ui.users) { vm.nameOf(debt.fromUserId) }
        val toName = remember(debt.toUserId, ui.users) { vm.nameOf(debt.toUserId) }
        SettleUpDialog(
            debt = debt,
            fromName = fromName,
            toName = toName,
            onDismiss = { debtToSettle = null },
            onConfirm = { amount ->
                vm.settle(debt.fromUserId, debt.toUserId, amount)
                debtToSettle = null
            }
        )
    }

    if (showEditGroup) {
        EditGroupDialog(
            initialName = ui.group?.name.orEmpty(),
            initialCurrency = ui.group?.currency ?: "EGP",
            onDismiss = { showEditGroup = false },
            onConfirm = { name, currency ->
                vm.updateGroup(name, currency)
                showEditGroup = false
            }
        )
    }

    if (showMembers) {
        MembersDialog(
            ui = ui,
            myId = myId,
            balanceOf = balanceOfFn,
            onRemove = { vm.removeMember(it) },
            onDismiss = { showMembers = false }
        )
    }

    if (confirmDeleteGroup) {
        AlertDialog(
            onDismissRequest = { confirmDeleteGroup = false },
            title = { Text(stringResource(R.string.delete_group)) },
            text = { Text(stringResource(R.string.delete_group_confirm)) },
            confirmButton = {
                Button(
                    onClick = {
                        vm.deleteGroup()
                        confirmDeleteGroup = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteGroup = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (confirmLeave) {
        AlertDialog(
            onDismissRequest = { confirmLeave = false },
            title = { Text(stringResource(R.string.leave_group)) },
            text = { Text(stringResource(R.string.leave_confirm)) },
            confirmButton = {
                Button(onClick = {
                    vm.leaveGroup()
                    confirmLeave = false
                }) {
                    Text(stringResource(R.string.leave_group))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmLeave = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

// ── المصاريف ────────────────────────────────────────────────

@Composable
private fun ExpensesPane(
    ui: GroupDetailsUi,
    nameOf: (String) -> String,
    isCreator: Boolean,
    onDelete: (Expense) -> Unit,
    onEdit: (Expense) -> Unit,
    onAdd: () -> Unit
) {
    if (ui.expenses.isEmpty()) {
        EmptyView(
            title = stringResource(R.string.no_expenses),
            subtitle = stringResource(R.string.no_expenses_hint),
            icon = Icons.Filled.Receipt,
            actionLabel = stringResource(R.string.add_expense),
            onAction = onAdd
        )
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(
            ui.expenses,
            key = { it.id },
            contentType = { "expense" }
        ) { expense ->
            // Hoist per-row work to keyed child: payers + names recompute only when expense changes.
            ExpenseRow(
                expense = expense,
                nameOf = nameOf,
                showEdit = isCreator,
                showDelete = isCreator,
                onEdit = onEdit,
                onDelete = onDelete,
                modifier = Modifier.animateItem()
            )
        }
        item(key = "spacer") { Spacer(Modifier.height(80.dp)) }
    }
}

@Composable
private fun ExpenseRow(
    expense: Expense,
    nameOf: (String) -> String,
    showEdit: Boolean,
    showDelete: Boolean,
    onEdit: (Expense) -> Unit,
    onDelete: (Expense) -> Unit,
    modifier: Modifier = Modifier
) {
    // Remember join: effectivePayers() allocates list; join recomputes on every recomposition otherwise.
    val payersText = remember(expense, nameOf) {
        expense.effectivePayers().joinToString(" + ") { nameOf(it.userId) }
    }
    // Remember per-row lambdas: avoids new instances invalidating ExpenseCard.
    val onEditClick: () -> Unit = remember(expense, onEdit) { { onEdit(expense) } }
    val onDeleteClick: () -> Unit = remember(expense, onDelete) { { onDelete(expense) } }
    ExpenseCard(
        expense = expense,
        payersText = payersText,
        showEdit = showEdit,
        showDelete = showDelete,
        onEdit = onEditClick,
        onDelete = onDeleteClick,
        modifier = modifier
    )
}

@Composable
private fun ExpenseCard(
    expense: Expense,
    payersText: String,
    showEdit: Boolean,
    onEdit: () -> Unit,
    showDelete: Boolean = false,
    onDelete: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    // Cache formatted strings per expense: formatMoney/relativeDayLabel allocate per recomposition otherwise.
    val dateLabel = remember(expense.date) { relativeDayLabel(expense.date) }
    val amountText = remember(expense.amount, expense.currency) {
        formatMoney(expense.amount, expense.currency)
    }
    Card(
        modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryIconBadge(icon = categoryIcon(expense.category))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    expense.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                Text(
                    "$payersText • $dateLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    amountText,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1
                )
            }
            if (showEdit) {
                IconButton(onClick = onEdit) {
                    Icon(
                        Icons.Filled.Edit,
                        contentDescription = stringResource(R.string.edit_expense),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            if (showDelete) {
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = stringResource(R.string.delete),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

// ── الأرصدة ─────────────────────────────────────────────────

@Composable
private fun BalancesPane(ui: GroupDetailsUi) {
    val members = ui.group?.members.orEmpty()
    val currency = ui.group?.currency ?: "EGP"
    if (members.isEmpty()) {
        EmptyView(title = stringResource(R.string.settled))
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(
            members,
            key = { it },
            contentType = { "balance" }
        ) { id ->
            BalanceRow(
                id = id,
                balance = ui.balances[id] ?: 0.0,
                name = ui.users[id]?.name ?: "…",
                currency = currency,
                modifier = Modifier.animateItem()
            )
        }
        item(key = "spacer") { Spacer(Modifier.height(80.dp)) }
    }
}

@Composable
private fun BalanceRow(
    id: String,
    balance: Double,
    name: String,
    currency: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier
            .fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GroupAvatar(name = name, size = 40.dp)
            Spacer(Modifier.width(12.dp))
            Text(
                name,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            BalancePill(amount = balance, currency = currency)
        }
    }
}

// ── الديون المبسطة ──────────────────────────────────────────

// ── احتفاء التصفية: تأكيد نجاح دائم عند تصفير كل الديون ────
@Composable
private fun SettledCelebration(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.tertiaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.TaskAlt,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(44.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.settled),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.settled_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun DebtsPane(
    ui: GroupDetailsUi,
    nameOf: (String) -> String,
    myId: String?,
    onSettle: (SimplifiedDebt) -> Unit
) {
    if (ui.debts.isEmpty()) {
        SettledCelebration()
        return
    }
    val currency = ui.group?.currency ?: "EGP"
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(
            ui.debts,
            // Stable unique key: include amount to avoid collision when same pair has multiple debts.
            key = { "${it.fromUserId}-${it.toUserId}-${it.amount}" },
            contentType = { "debt" }
        ) { debt ->
            DebtRow(
                debt = debt,
                fromName = remember(debt.fromUserId, ui.users) { nameOf(debt.fromUserId) },
                toName = remember(debt.toUserId, ui.users) { nameOf(debt.toUserId) },
                amountText = remember(debt.amount, currency) { formatMoney(debt.amount, currency) },
                showSettle = myId != null && myId == debt.toUserId,
                onSettle = onSettle,
                modifier = Modifier.animateItem()
            )
        }
    }
}

@Composable
private fun DebtRow(
    debt: SimplifiedDebt,
    fromName: String,
    toName: String,
    amountText: String,
    showSettle: Boolean,
    onSettle: (SimplifiedDebt) -> Unit,
    modifier: Modifier = Modifier
) {
    val onSettleClick: () -> Unit = remember(debt, onSettle) { { onSettle(debt) } }
    Card(
        modifier
            .fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    fromName,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    toName,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    amountText,
                    style = MaterialTheme.typography.titleMedium,
                    color = Debt
                )
                // زر التصفية للدائن فقط (من له المبلغ).
                if (showSettle) {
                    Button(onClick = onSettleClick) {
                        Text(stringResource(R.string.settle_up))
                    }
                }
            }
        }
    }
}

// ── سجل التسويات ───────────────────────────────────────────

@Composable
private fun SettlementsPane(ui: GroupDetailsUi) {
    if (ui.settlements.isEmpty()) {
        EmptyView(title = stringResource(R.string.settled))
        return
    }
    val currency = ui.group?.currency ?: "EGP"
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(
            ui.settlements,
            key = { it.id },
            contentType = { "settlement" }
        ) { s ->
            SettlementRow(
                title = "${ui.users[s.paidBy]?.name ?: "…"} → ${ui.users[s.paidTo]?.name ?: "…"}",
                dateLabel = remember(s.date) { relativeDayLabel(s.date) },
                amountText = remember(s.amount, currency) { formatMoney(s.amount, currency) },
                modifier = Modifier.animateItem()
            )
        }
    }
}

@Composable
private fun SettlementRow(
    title: String,
    dateLabel: String,
    amountText: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier
            .fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    dateLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                amountText,
                style = MaterialTheme.typography.titleMedium,
                color = Credit
            )
        }
    }
}

// ── حوار التسوية ────────────────────────────────────────────

@Composable
private fun SettleUpDialog(
    debt: SimplifiedDebt,
    fromName: String,
    toName: String,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    var amount by remember(debt) { mutableStateOf(debt.amount.toString()) }
    val parsed = amount.toDoubleOrNull() ?: 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settle_up_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.owes_template, fromName, toName),
                    style = MaterialTheme.typography.bodyLarge
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it.replace(',', '.') },
                    label = { Text(stringResource(R.string.settle_amount)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(parsed) },
                enabled = parsed > 0
            ) {
                Text(stringResource(R.string.settle_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

// ── حوار تعديل المجموعة (المنشئ) ─────────────────────────────

@Composable
private fun EditGroupDialog(
    initialName: String,
    initialCurrency: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    var currency by remember(initialCurrency) { mutableStateOf(initialCurrency) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.edit_group)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.group_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                CurrencyDropdown(
                    currency = currency,
                    onSelect = { currency = it },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, currency) },
                enabled = name.isNotBlank()
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

// ── حوار الأعضاء مع الإزالة (المنشئ) ─────────────────────────

@Composable
private fun MembersDialog(
    ui: GroupDetailsUi,
    myId: String?,
    balanceOf: (String) -> Double,
    onRemove: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var confirmRemove by remember { mutableStateOf<String?>(null) }
    val members = remember(ui.group?.members) { ui.group?.members.orEmpty() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.group_members)) },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(
                    members,
                    key = { it },
                    contentType = { "member" }
                ) { id ->
                    MemberBalanceRow(
                        name = ui.users[id]?.name ?: "…",
                        balance = remember(id, ui.balances) { balanceOf(id) },
                        isSelf = id == myId,
                        onRemoveClick = remember(id, onRemove) { { onRemove(id) } },
                        onConfirmRemove = { confirmRemove = id }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.ok))
            }
        }
    )

    confirmRemove?.let { id ->
        AlertDialog(
            onDismissRequest = { confirmRemove = null },
            title = { Text(stringResource(R.string.delete)) },
            text = { Text(ui.users[id]?.name ?: "…") },
            confirmButton = {
                Button(
                    onClick = {
                        onRemove(id)
                        confirmRemove = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmRemove = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun MemberBalanceRow(
    name: String,
    balance: Double,
    isSelf: Boolean,
    onRemoveClick: () -> Unit,
    onConfirmRemove: () -> Unit
) {
    val blocked = kotlin.math.abs(balance) > 0.009
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                name,
                style = MaterialTheme.typography.titleSmall
            )
            if (blocked) {
                Text(
                    stringResource(R.string.has_balance_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = Debt
                )
            }
        }
        if (!isSelf) {
            TextButton(
                onClick = onConfirmRemove,
                enabled = !blocked
            ) {
                Text(
                    stringResource(R.string.delete),
                    color = if (blocked) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
