package com.example.qismah.presentation.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.qismah.R
import com.example.qismah.domain.common.UiState
import com.example.qismah.presentation.common.CountryCodeDropdown
import com.example.qismah.presentation.common.UserAvatar
import com.example.qismah.presentation.common.rememberDecodedImage
import com.example.qismah.presentation.common.rememberImagePicker

/**
 * تعديل الملف الشخصي: الاسم + الهاتف.
 * الصورة تأتي تلقائياً من حساب Google (أو الأحرف الأولى) — بلا رفع مدفوع.
 * @param mandatory بوابة إجبارية (لمستخدمي Google والحسابات بلا هاتف):
 *   بلا زر رجوع، ولا حفظ قبل إدخال هاتف صالح.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    mandatory: Boolean = false,
    vm: EditProfileViewModel = hiltViewModel()
) {
    val user by vm.user.collectAsStateWithLifecycle()
    val name by vm.name.collectAsStateWithLifecycle()
    val phone by vm.phone.collectAsStateWithLifecycle()
    val region by vm.region.collectAsStateWithLifecycle()
    val saveState by vm.saveState.collectAsStateWithLifecycle()
    val avatarBytes by vm.avatarBytes.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var phoneGateError by remember(mandatory) { mutableStateOf(false) }
    val context = LocalContext.current
    val pickAvatar = rememberImagePicker { vm.avatarBytes.value = it }
    val avatarPreview = rememberDecodedImage(avatarBytes)

    // دولة الرقم الافتراضية من الشريحة (مرة واحدة ما لم يختر المستخدم).
    LaunchedEffect(Unit) {
        if (vm.region.value.isBlank()) {
            vm.region.value =
                com.example.qismah.core.phone.PhoneUtils.detectRegion(context)
        }
    }

    LaunchedEffect(Unit) {
        vm.events.collect { snackbar.showSnackbar(it) }
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.edit_profile)) },
                navigationIcon = {
                    if (!mandatory) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (mandatory) {
                Text(
                    text = stringResource(R.string.phone_required_gate),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
            UserAvatar(
                name = name.ifBlank { user?.name.orEmpty() },
                avatarUrl = user?.avatarUrl.orEmpty(),
                preview = avatarPreview,
                size = 120.dp,
                modifier = Modifier.clickable { pickAvatar() }
            )
            TextButton(onClick = { pickAvatar() }) {
                Text(stringResource(R.string.avatar_change))
            }
            OutlinedTextField(
                value = name,
                onValueChange = { vm.name.value = it },
                label = { Text(stringResource(R.string.name)) },
                placeholder = { Text(stringResource(R.string.name_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CountryCodeDropdown(
                    region = region,
                    onSelect = { vm.region.value = it },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { vm.phone.value = it },
                    label = { Text(stringResource(R.string.phone)) },
                    placeholder = { Text(stringResource(R.string.phone_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.weight(2f)
                )
            }
            if (phoneGateError) {
                Text(
                    text = stringResource(R.string.phone_required_error),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            if (saveState is UiState.Error) {
                Text(
                    text = (saveState as UiState.Error).message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Spacer(Modifier.weight(1f))
            Button(
                onClick = {
                    if (mandatory && phone.isBlank()) {
                        phoneGateError = true
                    } else {
                        phoneGateError = false
                        vm.save()
                    }
                },
                enabled = saveState !is UiState.Loading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                if (saveState is UiState.Loading) CircularProgressIndicator()
                else Text(stringResource(R.string.save))
            }
        }
    }
}
