package com.example.qismah.presentation.expenses.add

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.qismah.R
import com.example.qismah.domain.common.AppResult
import com.example.qismah.domain.model.ExpenseCategory
import com.example.qismah.domain.model.SplitType
import com.example.qismah.presentation.common.currencyLabel
import com.example.qismah.presentation.common.currencySymbol
import com.example.qismah.presentation.common.formatDate
import com.example.qismah.presentation.common.formatMoney
import com.example.qismah.ui.theme.Credit
import com.example.qismah.ui.theme.Debt

/** أيقونة كل تصنيف. */
fun categoryIcon(category: ExpenseCategory): ImageVector = when (category) {
    ExpenseCategory.FOOD -> Icons.Filled.Restaurant
    ExpenseCategory.TRANSPORT -> Icons.Filled.DirectionsCar
    ExpenseCategory.HOUSING -> Icons.Filled.Home
    ExpenseCategory.ENTERTAINMENT -> Icons.Filled.Movie
    ExpenseCategory.SHOPPING -> Icons.Filled.ShoppingCart
    ExpenseCategory.HEALTH -> Icons.Filled.Favorite
    ExpenseCategory.TRAVEL -> Icons.Filled.Flight
    ExpenseCategory.UTILITIES -> Icons.Filled.Receipt
    ExpenseCategory.OTHER -> Icons.Filled.Category
}

@Composable
fun categoryLabel(category: ExpenseCategory): String = stringResource(
    when (category) {
        ExpenseCategory.FOOD -> R.string.cat_food
        ExpenseCategory.TRANSPORT -> R.string.cat_transport
        ExpenseCategory.HOUSING -> R.string.cat_housing
        ExpenseCategory.ENTERTAINMENT -> R.string.cat_entertainment
        ExpenseCategory.SHOPPING -> R.string.cat_shopping
        ExpenseCategory.HEALTH -> R.string.cat_health
        ExpenseCategory.TRAVEL -> R.string.cat_travel
        ExpenseCategory.UTILITIES -> R.string.cat_utilities
        ExpenseCategory.OTHER -> R.string.cat_other
    }
)

@Composable
fun splitTypeLabel(type: SplitType): String = stringResource(
    when (type) {
        SplitType.EQUAL -> R.string.split_equal
        SplitType.EXACT -> R.string.split_exact
        SplitType.PERCENTAGE -> R.string.split_percentage
        SplitType.SHARES -> R.string.split_shares
    }
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddExpenseScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
    vm: AddExpenseViewModel = hiltViewModel()
) {
    val title by vm.title.collectAsStateWithLifecycle()
    val amountText by vm.amountText.collectAsStateWithLifecycle()
    val dateMillis by vm.dateMillis.collectAsStateWithLifecycle()
    val category by vm.category.collectAsStateWithLifecycle()
    val currency by vm.currency.collectAsStateWithLifecycle()
    val payerInputs by vm.payerInputs.collectAsStateWithLifecycle()
    val payers by vm.payersPreview.collectAsStateWithLifecycle()
    val splitType by vm.splitType.collectAsStateWithLifecycle()
    val participants by vm.participantIds.collectAsStateWithLifecycle()
    val members by vm.members.collectAsStateWithLifecycle()
    val preview by vm.splitPreview.collectAsStateWithLifecycle()
    val saveState by vm.saveState.collectAsStateWithLifecycle()
    // Hoisted once: avoids collectAsStateWithLifecycle().value inside composition args (was subscribing per recomposition).
    val exactInputs by vm.exactInputs.collectAsStateWithLifecycle()
    val percentInputs by vm.percentInputs.collectAsStateWithLifecycle()
    val sharesInputs by vm.sharesInputs.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var showDatePicker by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        vm.events.collect { if (it is AddExpenseEvent.Saved) onSaved() }
    }

    // Derived math: recompute only when inputs change, not on every keystroke/dialog recomposition.
    val amount by remember(amountText) {
        derivedStateOf { amountText.replace(',', '.').toDoubleOrNull() ?: 0.0 }
    }
    val splits by remember(preview) {
        derivedStateOf { (preview as? AppResult.Success)?.data.orEmpty() }
    }
    val splitsSum by remember(splits) { derivedStateOf { splits.sumOf { it.owedAmount } } }
    val paidSum by remember(payers) { derivedStateOf { payers.sumOf { it.paidAmount } } }
    val remaining by remember(amount, splitsSum) { derivedStateOf { amount - splitsSum } }
    val payersBalanced by remember(paidSum, amount, payers) {
        derivedStateOf { kotlin.math.abs(paidSum - amount) < 0.01 && payers.isNotEmpty() }
    }
    val canSave by remember(title, amount, payersBalanced, preview, saveState) {
        derivedStateOf {
            title.isNotBlank() && amount > 0 && payersBalanced &&
                preview is AppResult.Success && saveState !is com.example.qismah.domain.common.UiState.Loading
        }
    }
    // Stabilize VM callbacks once — avoids new lambdas invalidating children.
    val setExact: (String, String) -> Unit = remember(vm) { vm::setExact }
    val setPercent: (String, String) -> Unit = remember(vm) { vm::setPercent }
    val setShares: (String, String) -> Unit = remember(vm) { vm::setShares }
    val userNameOf: (String) -> String = remember(vm) { vm::userName }
    val dateText = remember(dateMillis) { formatDate(dateMillis) }
    // سبب المنع الأول — يُعرض فوق زر الحفظ بدل التعطيل الصامت.
    val blockerReason: String? = when {
        saveState is com.example.qismah.domain.common.UiState.Loading -> null
        title.isBlank() -> stringResource(R.string.save_blocker_title)
        amount <= 0 -> stringResource(R.string.save_blocker_amount)
        !payersBalanced -> stringResource(R.string.save_blocker_payers)
        preview !is AppResult.Success -> stringResource(R.string.save_blocker_split)
        else -> null
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            if (vm.isEditMode) R.string.edit_expense else R.string.add_expense
                        )
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        },
        bottomBar = {
            Column(Modifier.padding(16.dp).imePadding()) {
                if (preview is AppResult.Error) {
                    Text(
                        text = (preview as AppResult.Error).message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.height(6.dp))
                }
                SummaryRow(
                    total = amount,
                    sum = splitsSum,
                    remaining = remaining,
                    paidSum = paidSum,
                    currency = currency
                )
                Spacer(Modifier.height(8.dp))
                if (blockerReason != null) {
                    Text(
                        text = blockerReason,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                }
                Button(
                    onClick = { vm.save() },
                    enabled = canSave,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    if (saveState is com.example.qismah.domain.common.UiState.Loading) {
                        CircularProgressIndicator()
                    } else {
                        Text(
                            stringResource(
                                if (vm.isEditMode) R.string.update else R.string.save
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ── العنوان والمبلغ ──
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
                colors = androidx.compose.material3.CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { vm.title.value = it },
                        label = { Text(stringResource(R.string.expense_title)) },
                        placeholder = { Text(stringResource(R.string.expense_title_hint)) },
                        singleLine = true,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                        isError = title.isBlank(),
                        supportingText = if (title.isBlank()) {
                            { Text(stringResource(R.string.save_blocker_title)) }
                        } else null,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { vm.amountText.value = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                            label = { Text(stringResource(R.string.amount)) },
                            singleLine = true,
                            suffix = { Text(currencySymbol(currency)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                            isError = amount <= 0,
                            supportingText = if (amount <= 0) {
                                { Text(stringResource(R.string.save_blocker_amount)) }
                            } else null,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = currencyLabel(currency),
                            onValueChange = {},
                            readOnly = true,
                            enabled = false,
                            label = { Text(stringResource(R.string.group_currency_note)) },
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                            modifier = Modifier.width(140.dp)
                        )
                    }
                    // اختصارات مبالغ سريعة
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("50", "100", "500").forEach { quick ->
                            androidx.compose.material3.FilterChip(
                                selected = amountText == quick,
                                onClick = { vm.amountText.value = quick },
                                label = { Text("$quick ${currencySymbol(currency)}") }
                            )
                        }
                    }
                }
            }

            // ── التاريخ والتصنيف ──
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = dateText,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.date)) },
                    trailingIcon = {
                        IconButton(onClick = { showDatePicker = true }) {
                            Icon(Icons.Filled.CalendarMonth, contentDescription = null)
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                CategoryDropdown(
                    category = category,
                    onSelect = { vm.category.value = it },
                    modifier = Modifier.weight(1f)
                )
            }

            // ── الدافعون (متعددون) ──
            Text(
                "${stringResource(R.string.payers)} (${payers.size})",
                style = MaterialTheme.typography.titleSmall,
                color = if (!payersBalanced) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.primary
            )
            Text(
                text = if (!payersBalanced) stringResource(R.string.save_blocker_payers)
                else stringResource(R.string.payers_hint),
                style = MaterialTheme.typography.bodySmall,
                color = if (!payersBalanced) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                members.forEach { user ->
                    androidx.compose.runtime.key(user.id) {
                    val checked = user.id in payerInputs
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = checked,
                            onClick = { vm.togglePayer(user.id) },
                            label = { Text(user.name) }
                        )
                        if (checked) {
                            OutlinedTextField(
                                value = payerInputs[user.id].orEmpty(),
                                onValueChange = {
                                    vm.setPayerAmount(
                                        user.id,
                                        it.filter { c -> c.isDigit() || c == '.' || c == ',' }
                                    )
                                },
                                singleLine = true,
                                suffix = { Text(currencySymbol(currency)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    }
                }
            }

            // ── طريقة التقسيم ──
            Text(
                stringResource(R.string.split_type),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            TabRow(selectedTabIndex = SplitType.entries.indexOf(splitType)) {
                SplitType.entries.forEach { type ->
                    Tab(
                        selected = splitType == type,
                        onClick = { vm.splitType.value = type },
                        text = {
                            Text(
                                splitTypeLabel(type),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    )
                }
            }

            // ── المشاركون ──
            Text(
                "${stringResource(R.string.participants)} (${participants.size})",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                members.forEach { user ->
                    androidx.compose.runtime.key(user.id) {
                    FilterChip(
                        selected = user.id in participants,
                        onClick = { vm.toggleParticipant(user.id) },
                        label = { Text(user.name) }
                    )
                    }
                }
            }

            // ── مدخلات الطريقة + المعاينة ──
            when (splitType) {
                SplitType.EQUAL -> Text(
                    stringResource(R.string.equal_preview_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SplitType.EXACT -> SplitInputsPane(
                    participants = participants,
                    values = exactInputs,
                    suffix = currencyLabel(currency),
                    keyboard = KeyboardType.Decimal,
                    onChange = setExact,
                    nameOf = userNameOf
                )
                SplitType.PERCENTAGE -> SplitInputsPane(
                    participants = participants,
                    values = percentInputs,
                    suffix = "%",
                    keyboard = KeyboardType.Decimal,
                    onChange = setPercent,
                    nameOf = userNameOf
                )
                SplitType.SHARES -> {
                    Text(
                        stringResource(R.string.shares_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SplitInputsPane(
                        participants = participants,
                        values = sharesInputs,
                        suffix = null,
                        keyboard = KeyboardType.Number,
                        onChange = setShares,
                        nameOf = userNameOf
                    )
                }
            }

            if (splits.isNotEmpty()) {
                Text(
                    stringResource(R.string.total_split),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                splits.forEach { split ->
                    androidx.compose.runtime.key(split.userId) {
                    SplitPreviewRow(
                        name = remember(split.userId, members) { userNameOf(split.userId) },
                        amountText = remember(split.owedAmount, currency) {
                            formatMoney(split.owedAmount, currency)
                        }
                    )
                    }
                }
            }
            Spacer(Modifier.height(80.dp)) // مساحة فوق زر الحفظ الثابت
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = dateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { vm.dateMillis.value = it }
                    showDatePicker = false
                }) {
                    Text(stringResource(R.string.ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

// ── ملخص المجاميع فوق زر الحفظ ──────────────────────────────

@Composable
private fun SummaryRow(total: Double, sum: Double, remaining: Double, paidSum: Double, currency: String) {
    // Cache formatted strings — formatMoney allocates NumberFormat result per recomposition otherwise.
    val sumText = remember(sum, currency) { formatMoney(sum, currency) }
    val paidText = remember(paidSum, currency) { formatMoney(paidSum, currency) }
    val remainingText = remember(remaining, currency) { formatMoney(kotlin.math.abs(remaining), currency) }
    val totalText = remember(total, currency) { formatMoney(total, currency) }
    Card(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "${stringResource(R.string.total_split)}: $sumText",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "${stringResource(R.string.paid_sum)}: $paidText",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (kotlin.math.abs(paidSum - total) < 0.01 && paidSum > 0) Credit else Debt
                )
                Text(
                    "${stringResource(R.string.remaining)}: $remainingText",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (kotlin.math.abs(remaining) < 0.01) Credit else Debt
                )
            }
            Text(
                totalText,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun SplitPreviewRow(name: String, amountText: String) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            name,
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            amountText,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

// ── مدخلات الأعضاء (دقيق / نسب / حصص) ───────────────────────

@Composable
private fun SplitInputsPane(
    participants: List<String>,
    values: Map<String, String>,
    suffix: String?,
    keyboard: KeyboardType,
    onChange: (String, String) -> Unit,
    nameOf: (String) -> String
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        participants.forEach { id ->
            androidx.compose.runtime.key(id) {
            val label = remember(id, nameOf) { nameOf(id) }
            OutlinedTextField(
                value = values[id].orEmpty(),
                onValueChange = {
                    onChange(id, it.filter { c -> c.isDigit() || c == '.' || c == ',' })
                },
                label = { Text(label) },
                singleLine = true,
                suffix = suffix?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(keyboardType = keyboard),
                modifier = Modifier.fillMaxWidth()
            )
            }
        }
    }
}

// ── قوائم منسدلة ────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryDropdown(
    category: ExpenseCategory,
    onSelect: (ExpenseCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = categoryLabel(category),
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(R.string.category)) },
            leadingIcon = { Icon(categoryIcon(category), contentDescription = null) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            ExpenseCategory.entries.forEach { c ->
                DropdownMenuItem(
                    text = { Text(categoryLabel(c)) },
                    leadingIcon = { Icon(categoryIcon(c), contentDescription = null) },
                    onClick = {
                        onSelect(c)
                        expanded = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MemberDropdown(
    label: String,
    members: List<com.example.qismah.domain.model.User>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = members.firstOrNull { it.id == selectedId }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selected?.name ?: stringResource(R.string.pick_payer_hint),
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            members.forEach { user ->
                DropdownMenuItem(
                    text = { Text(user.name) },
                    onClick = {
                        onSelect(user.id)
                        expanded = false
                    }
                )
            }
        }
    }
}
