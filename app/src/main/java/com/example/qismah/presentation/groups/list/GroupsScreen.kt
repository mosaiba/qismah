package com.example.qismah.presentation.groups.list

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Group
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.qismah.R
import com.example.qismah.domain.common.UiState
import com.example.qismah.presentation.common.BalancePill
import com.example.qismah.presentation.common.EmptyView
import com.example.qismah.presentation.common.ErrorView
import com.example.qismah.presentation.common.GroupAvatar
import com.example.qismah.presentation.common.QismaSearchField
import com.example.qismah.presentation.common.SkeletonList
import com.example.qismah.presentation.common.formatMoney

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupsScreen(
    onCreateGroup: () -> Unit,
    onGroupClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    vm: GroupsViewModel = hiltViewModel()
) {
    val state by vm.dashboardState.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(R.string.my_groups))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onCreateGroup,
                icon = {
                    Icon(
                        Icons.Filled.Add,
                        contentDescription = null
                    )
                },
                text = { Text(stringResource(R.string.create_group)) }
            )
        }
    ) { padding ->
        when (val s = state) {
            is UiState.Idle, UiState.Loading -> SkeletonList(Modifier.padding(padding))
            is UiState.Error -> ErrorView(s.message, Modifier.padding(padding))
            is UiState.Success -> {
                val dashboard = s.data
                if (dashboard.cards.isEmpty()) {
                    EmptyView(
                        title = stringResource(R.string.no_groups),
                        subtitle = stringResource(R.string.no_groups_hint),
                        icon = Icons.Filled.Group,
                        actionLabel = stringResource(R.string.create_group),
                        onAction = onCreateGroup,
                        modifier = Modifier.padding(padding)
                    )
                } else {
                    // Cache filter: recompute only when query or cards change, not on every recomposition.
                    val filtered by remember(query, dashboard.cards) {
                        derivedStateOf {
                            val q = query.trim()
                            if (q.isEmpty()) dashboard.cards
                            else dashboard.cards.filter {
                                it.group.name.contains(q, ignoreCase = true)
                            }
                        }
                    }
                    Column(
                        modifier = Modifier
                            .padding(padding)
                            .fillMaxSize()
                    ) {
                        if (dashboard.cards.size > 2) {
                            QismaSearchField(
                                value = query,
                                onValueChange = { query = it },
                                hint = stringResource(R.string.search_groups_hint),
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                            )
                        }
                        if (filtered.isEmpty()) {
                            EmptyView(title = stringResource(R.string.no_results))
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(
                                    filtered,
                                    key = { it.group.id },
                                    contentType = { "group_card" }
                                ) { card ->
                                    GroupRow(
                                        card = card,
                                        onClick = { onGroupClick(card.group.id) },
                                        modifier = Modifier.animateItem(
                                            fadeInSpec = tween(250, easing = FastOutSlowInEasing),
                                            fadeOutSpec = tween(200),
                                            placementSpec = tween(250, easing = FastOutSlowInEasing)
                                        )
                                    )
                                }
                                item(key = "bottom_space") {
                                    Spacer(Modifier.height(80.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GroupRow(card: GroupCardUi, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val group = card.group
    val membersLabel = stringResource(R.string.members)
    // Cache subtitle formatting per card: formatMoney allocates per recomposition otherwise.
    val subtitle = remember(card.totalSpent, group.currency, group.members.size, membersLabel) {
        "${group.members.size} $membersLabel • ${formatMoney(card.totalSpent, group.currency)}"
    }
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GroupAvatar(name = group.name, coverUrl = group.coverUrl, size = 48.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    group.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            BalancePill(amount = card.myNet, currency = group.currency)
        }
    }
}
