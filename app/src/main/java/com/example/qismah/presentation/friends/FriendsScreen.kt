package com.example.qismah.presentation.friends

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.qismah.R
import com.example.qismah.domain.model.User
import com.example.qismah.presentation.common.EmptyView
import com.example.qismah.presentation.groups.addmember.AddMemberSheet
import com.example.qismah.presentation.groups.addmember.SwipeableMemberRow

/**
 * شاشة الأصدقاء: قائمتك الخاصة للاختيار السريع عند إنشاء المجموعات.
 * الإضافة عبر نفس طرق المجموعة (بريد / QR / جهات اتصال).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FriendsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    showBack: Boolean = true,
    vm: FriendsViewModel = hiltViewModel()
) {
    val friends by vm.friends.collectAsStateWithLifecycle()
    val myId by vm.currentUid.collectAsStateWithLifecycle()
    var showAdd by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var confirmRemove by remember { mutableStateOf<User?>(null) }
    val snackbar = remember { SnackbarHostState() }
    // Hoisted: recompute only when friends/myId change, visible to dialog below.
    val excludeIds = remember(friends, myId) {
        friends.map { it.id }.toSet() + (myId ?: "")
    }

    LaunchedEffect(Unit) {
        vm.messages.collect { snackbar.showSnackbar(it) }
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.friends)) },
                navigationIcon = {
                    if (showBack) {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.ok)
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAdd = true },
                icon = {
                    Icon(
                        Icons.Filled.PersonAdd,
                        contentDescription = null
                    )
                },
                text = { Text(stringResource(R.string.add_friend)) }
            )
        }
    ) { padding ->
        if (friends.isEmpty()) {
            EmptyView(
                title = stringResource(R.string.no_friends),
                subtitle = stringResource(R.string.no_friends_hint),
                icon = Icons.Filled.People,
                actionLabel = stringResource(R.string.add_friend),
                onAction = { showAdd = true },
                modifier = Modifier.padding(padding)
            )
        } else {
            val filtered by remember(friends, query) {
                derivedStateOf {
                    val q = query.trim()
                    if (q.isEmpty()) friends
                    else friends.filter { f ->
                        f.name.contains(q, ignoreCase = true) ||
                            f.email.contains(q, ignoreCase = true)
                    }
                }
            }
            androidx.compose.foundation.layout.Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
            ) {
                if (friends.size > 2) {
                    com.example.qismah.presentation.common.QismaSearchField(
                        value = query,
                        onValueChange = { query = it },
                        hint = stringResource(R.string.search_friends_hint),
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
                            key = { it.id },
                            contentType = { "friend_row" }
                        ) { friend ->
                            SwipeableMemberRow(
                                user = friend,
                                onRemove = { confirmRemove = friend }
                            )
                        }
                        item(key = "spacer") {
                            Spacer(Modifier.height(80.dp))
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        AddMemberSheet(
            onDismiss = { showAdd = false },
            onPick = { user, source -> vm.addFriend(user, source) },
            excludeIds = excludeIds,
            dismissOnPick = true,
            title = stringResource(R.string.add_friend)
        )
    }

    confirmRemove?.let { friend ->
        AlertDialog(
            onDismissRequest = { confirmRemove = null },
            title = { Text(stringResource(R.string.remove_friend_title)) },
            text = { Text(friend.name) },
            confirmButton = {
                TextButton(onClick = {
                    vm.removeFriend(friend)
                    confirmRemove = null
                }) {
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
