package com.example.qismah.presentation.groups.create

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.qismah.R
import com.example.qismah.domain.common.UiState
import com.example.qismah.presentation.common.CurrencyDropdown
import com.example.qismah.presentation.common.rememberDecodedImage
import com.example.qismah.presentation.common.rememberImagePicker
import com.example.qismah.presentation.groups.addmember.AddMemberSheet

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateGroupScreen(
    onBack: () -> Unit,
    onCreated: (String) -> Unit,
    modifier: Modifier = Modifier,
    vm: CreateGroupViewModel = hiltViewModel()
) {
    val name by vm.name.collectAsStateWithLifecycle()
    val currency by vm.currency.collectAsStateWithLifecycle()
    val selected by vm.selected.collectAsStateWithLifecycle()
    val state by vm.state.collectAsStateWithLifecycle()
    val coverBytes by vm.coverBytes.collectAsStateWithLifecycle()
    var showAddMember by remember { mutableStateOf(false) }
    val pickCover = rememberImagePicker { vm.coverBytes.value = it }
    val coverPreview = rememberDecodedImage(coverBytes)

    LaunchedEffect(Unit) {
        vm.events.collect { event ->
            if (event is CreateGroupEvent.Created) onCreated(event.groupId)
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.create_group)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .padding(16.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { vm.name.value = it },
                label = { Text(stringResource(R.string.group_name)) },
                placeholder = { Text(stringResource(R.string.group_name_hint)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            CurrencyDropdown(
                currency = currency,
                onSelect = { vm.currency.value = it },
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = stringResource(R.string.group_cover),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2f)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { pickCover() }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (coverPreview != null) {
                        Image(
                            bitmap = coverPreview,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null)
                            Text(
                                text = stringResource(R.string.cover_change),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
            if (coverBytes != null) {
                OutlinedButton(onClick = { vm.coverBytes.value = null }) {
                    Text(stringResource(R.string.cover_remove))
                }
            }

            Text(
                text = "${stringResource(R.string.selected_members)} (${selected.size})",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                selected.forEach { user ->
                    FilterChip(
                        selected = false,
                        onClick = { vm.removeUser(user.id) },
                        label = { Text(user.name) },
                        trailingIcon = {
                            Icon(Icons.Filled.Close, contentDescription = null)
                        }
                    )
                }
            }

            OutlinedButton(
                onClick = { showAddMember = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.PersonAdd, contentDescription = null)
                Spacer(Modifier.padding(horizontal = 4.dp))
                Text(stringResource(R.string.add_member))
            }

            Spacer(Modifier.weight(1f))

            if (state is UiState.Error) {
                Text(
                    text = (state as UiState.Error).message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Button(
                onClick = { vm.create() },
                enabled = state !is UiState.Loading && name.isNotBlank(),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .imePadding()
            ) {
                if (state is UiState.Loading) CircularProgressIndicator() else Text(stringResource(R.string.create))
            }
        }
    }

    if (showAddMember) {
        AddMemberSheet(
            onDismiss = { showAddMember = false },
            onPick = { user, _ -> vm.addUser(user) },
            excludeIds = selected.map { it.id }.toSet(),
            friendsOnly = true
        )
    }
}
