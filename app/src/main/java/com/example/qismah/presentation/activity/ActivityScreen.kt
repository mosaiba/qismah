package com.example.qismah.presentation.activity

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.qismah.R
import com.example.qismah.domain.common.UiState
import com.example.qismah.presentation.common.EmptyView
import com.example.qismah.presentation.common.ErrorView
import com.example.qismah.presentation.common.LoadingView
import com.example.qismah.presentation.common.formatMoney
import com.example.qismah.presentation.common.relativeDayLabel
import com.example.qismah.presentation.expenses.add.categoryIcon
import com.example.qismah.ui.theme.Credit

/**
 * سجل النشاط: كل المصاريف والتسويات في كل مجموعاتي مرتبة بالأحدث.
 */
@Composable
fun ActivityFeedPane(
    onGroupClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    vm: ActivityViewModel = hiltViewModel()
) {
    val state by vm.feedState.collectAsStateWithLifecycle()

    when (val s = state) {
        is UiState.Idle, UiState.Loading -> LoadingView(modifier)
        is UiState.Error -> ErrorView(s.message, modifier)
        is UiState.Success -> {
            if (s.data.isEmpty()) {
                EmptyView(
                    title = stringResource(R.string.no_activity),
                    subtitle = stringResource(R.string.no_activity_hint),
                    icon = Icons.Filled.Timeline,
                    modifier = modifier
                )
            } else {
                LazyColumn(
                    modifier = modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        s.data,
                        key = { it.id },
                        contentType = { if (it is ExpenseFeedItem) "expense" else "settlement" }
                    ) { item ->
                        when (item) {
                            is ExpenseFeedItem -> ExpenseActivityRow(
                                item = item,
                                onClick = { onGroupClick(item.groupId) }
                            )
                            is SettlementFeedItem -> SettlementActivityRow(
                                item = item,
                                onClick = { onGroupClick(item.groupId) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpenseActivityRow(item: ExpenseFeedItem, onClick: () -> Unit) {
    // Cache per-row formatting: was formatMoney + relativeDayLabel on every recomposition.
    val dateLabel = remember(item.expense.date) { relativeDayLabel(item.expense.date) }
    val amountText = remember(item.expense.amount, item.expense.currency) {
        formatMoney(item.expense.amount, item.expense.currency)
    }
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(42.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    categoryIcon(item.expense.category),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(item.expense.title, style = MaterialTheme.typography.titleSmall)
                Text(
                    "${item.groupName} • ${item.payerNames} • $dateLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                amountText,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun SettlementActivityRow(item: SettlementFeedItem, onClick: () -> Unit) {
    val dateLabel = remember(item.settlement.date) { relativeDayLabel(item.settlement.date) }
    val amountText = remember(item.settlement.amount) { formatMoney(item.settlement.amount) }
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(42.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.tertiaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.SwapHoriz,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(
                        R.string.owes_template, item.fromName, item.toName
                    ),
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    "${item.groupName} • $dateLabel",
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
