package com.example.qismah.presentation.notifications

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.MarkChatRead
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PriceCheck
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.qismah.R
import com.example.qismah.domain.model.FriendEvent
import com.example.qismah.presentation.activity.ActivityFeedPane
import com.example.qismah.presentation.common.EmptyView
import com.example.qismah.presentation.common.formatMoney
import com.example.qismah.presentation.common.relativeDayLabel

/**
 * شاشة الإشعارات: صندوق دائم لكل الوارد (مقروء/غير مقروء) + تبويب الأنشطة.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    onGroupClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    vm: NotificationsViewModel = hiltViewModel()
) {
    val inbox by vm.inbox.collectAsStateWithLifecycle()
    val unread by vm.unreadCount.collectAsStateWithLifecycle()
    var tab by remember { mutableIntStateOf(0) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.notifications)) },
                actions = {
                    if (unread > 0) {
                        IconButton(onClick = { vm.markAllRead() }) {
                            Icon(
                                Icons.Filled.DoneAll,
                                contentDescription = stringResource(R.string.mark_all_read)
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding)) {
            ScrollableTabRow(selectedTabIndex = tab, edgePadding = 16.dp) {
                Tab(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    text = {
                        Text(
                            if (unread > 0) "${stringResource(R.string.notifications)} ($unread)"
                            else stringResource(R.string.notifications)
                        )
                    }
                )
                Tab(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    text = { Text(stringResource(R.string.activity)) }
                )
            }
            if (tab == 0) {
                InboxPane(
                    inbox = inbox,
                    onDelete = remember(vm) { { id: String -> vm.deleteEvent(id) } },
                    modifier = Modifier.weight(1f)
                )
            } else {
                ActivityFeedPane(
                    onGroupClick = onGroupClick,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun InboxPane(
    inbox: List<FriendEvent>,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (inbox.isEmpty()) {
        EmptyView(
            title = stringResource(R.string.no_notifications),
            subtitle = stringResource(R.string.no_notifications_hint),
            icon = Icons.Filled.MarkChatRead,
            modifier = modifier
        )
        return
    }
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(
            inbox,
            key = { it.id },
            contentType = { "event" }
        ) { event ->
            EventRow(
                event = event,
                onDelete = remember(event.id, onDelete) { { onDelete(event.id) } },
                modifier = Modifier.animateItem()
            )
        }
        item(key = "spacer") {
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun EventRow(
    event: FriendEvent,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Cache per-row date label: relativeDayLabel allocates Calendar otherwise.
    val dateLabel = androidx.compose.runtime.remember(event.createdAt) {
        relativeDayLabel(event.createdAt)
    }
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
        colors = if (!event.read) CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ) else CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(42.dp).clip(CircleShape)
                    .background(
                        if (!event.read) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.secondaryContainer
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    eventIcon(event.type),
                    contentDescription = null,
                    tint = if (!event.read) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(eventTitle(event), style = MaterialTheme.typography.titleSmall)
                Text(
                    eventBody(event),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    dateLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = stringResource(R.string.delete),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun eventIcon(type: String): ImageVector = when (type) {
    "settlement_done" -> Icons.Filled.DoneAll
    "expense_updated" -> Icons.Filled.Edit
    "expense_deleted" -> Icons.Filled.Delete
    "mention" -> Icons.Filled.AlternateEmail
    "expense_created" -> Icons.Filled.ReceiptLong
    "settlement" -> Icons.Filled.PriceCheck
    "group_added" -> Icons.Filled.GroupAdd
    else -> Icons.Filled.PersonAdd
}

/**
 * Inbox text: the three legacy structured kinds keep their field-based
 * templates (old vague rows stay readable); EVERYTHING else renders the
 * stored title/body verbatim (Notify v2 writes rich per-kind texts —
 * money/mention/group_added). Falling back to friend_added text here was
 * the bug that painted the whole inbox identically.
 */
@Composable
private fun eventTitle(event: FriendEvent): String = when (event.type) {
    "settlement_done" -> stringResource(R.string.settlement_done_title)
    "expense_updated" -> stringResource(R.string.expense_updated_title)
    "expense_deleted" -> stringResource(R.string.expense_deleted_title)
    else -> event.fromName.ifBlank { stringResource(R.string.notifications) }
}

@Composable
private fun eventBody(event: FriendEvent): String = when (event.type) {
    "settlement_done" -> stringResource(
        R.string.settlement_done_body,
        event.fromName, formatMoney(event.amount, event.currency), event.groupName
    )
    "expense_updated" -> stringResource(
        R.string.expense_updated_body, event.fromName, event.detail, event.groupName
    )
    "expense_deleted" -> stringResource(
        R.string.expense_deleted_body, event.fromName, event.detail, event.groupName
    )
    else -> event.detail
}
