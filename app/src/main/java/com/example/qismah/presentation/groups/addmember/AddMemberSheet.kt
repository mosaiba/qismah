package com.example.qismah.presentation.groups.addmember

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.qismah.R
import com.example.qismah.core.qr.buildUserQrContent
import com.example.qismah.core.qr.parseUserQrContent
import com.example.qismah.core.qr.rememberQrImage
import com.example.qismah.domain.common.UiState
import com.example.qismah.domain.model.User
import com.example.qismah.domain.repository.FriendRepository
import com.example.qismah.presentation.common.ErrorView
import com.example.qismah.presentation.common.LoadingView
import com.example.qismah.presentation.common.UserAvatar
import com.example.qismah.presentation.common.avatarInitials

/**
 * شاشة إضافة عضو (حوار ملء الشاشة).
 * @param excludeIds أعضاء موجودون مسبقاً (يُعرضون "تمت الإضافة" ويُمنع تكرارهم)
 * @param onPick يُستدعى عند اختيار عضو جديد صالح (مع مصدر التبويب)
 * @param friendsOnly للمجموعات: الأصدقاء فقط (البريد/QR/جهات الاتصال لإضافة الأصدقاء فقط)
 * @param title عنوان النافذة (إضافة عضو / إضافة صديق حسب السياق)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddMemberSheet(
    onDismiss: () -> Unit,
    onPick: (User, String) -> Unit,
    excludeIds: Set<String> = emptySet(),
    /**
     * إغلاق النافذة فور اختيار عضو (شاشة الأصدقاء: إضافة واحدة ثم عودة).
     * للمجموعات يبقى false للسماح بإضافات متعددة متتالية.
     */
    dismissOnPick: Boolean = false,
    friendsOnly: Boolean = false,
    title: String = stringResource(R.string.add_member),
    vm: AddMemberViewModel = hiltViewModel()
) {
    var tab by remember { mutableIntStateOf(0) }
    val tabs = if (friendsOnly) {
        listOf(R.string.tab_friends)
    } else {
        listOf(R.string.tab_email, R.string.tab_qr, R.string.tab_contacts)
    }
    // تغليف الاختيار: إشعار الأب (مع مصدر التبويب) + إغلاق اختياري.
    // المصدر يحدد للطرف الثاني: رسالة داخل التطبيق (QR) أم إشعار نظام.
    // Remembered to avoid recreating lambda on every recomposition (tab/query changes).
    val handlePick: (User, String) -> Unit = remember(onPick, onDismiss, dismissOnPick) {
        { user, source ->
            onPick(user, source)
            if (dismissOnPick) onDismiss()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                TopAppBar(
                    title = { Text(title) },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Filled.Close, contentDescription = null)
                        }
                    }
                )
            }
        ) { padding ->
            Column(Modifier.padding(padding)) {
                TabRow(selectedTabIndex = tab) {
                    tabs.forEachIndexed { i, titleRes ->
                        Tab(
                            selected = tab == i,
                            onClick = { tab = i },
                            text = { Text(stringResource(titleRes)) }
                        )
                    }
                }
                if (friendsOnly) {
                    FriendsTab(
                        onPick = { handlePick(it, FriendRepository.SOURCE_FRIENDS) },
                        excludeIds = excludeIds, vm = vm
                    )
                } else {
                    when (tab) {
                        0 -> EmailTab(
                            onPick = { handlePick(it, FriendRepository.SOURCE_EMAIL) },
                            excludeIds = excludeIds, vm = vm
                        )
                        1 -> QrTab(
                            onPick = { handlePick(it, FriendRepository.SOURCE_QR) },
                            excludeIds = excludeIds, vm = vm
                        )
                        else -> ContactsTab(
                            onPick = { handlePick(it, FriendRepository.SOURCE_CONTACTS) },
                            excludeIds = excludeIds, vm = vm
                        )
                    }
                }
            }
        }
    }
}

// ── تبويب البريد ──────────────────────────────────────────────

@Composable
private fun EmailTab(
    onPick: (User) -> Unit,
    excludeIds: Set<String>,
    vm: AddMemberViewModel
) {
    var query by remember { mutableStateOf("") }
    val results by vm.emailResults.collectAsStateWithLifecycle()

    Column(Modifier.padding(16.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = {
                query = it
                vm.searchEmail(it)
            },
            label = { Text(stringResource(R.string.search_email_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        when (val r = results) {
            is UiState.Idle -> {}
            is UiState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
            is UiState.Success -> {
                if (r.data.isEmpty()) {
                    Text(
                        text = stringResource(R.string.user_not_registered),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(r.data, key = { it.id }, contentType = { "email_result" }) { user ->
                            MemberRow(
                                user = user,
                                isAdded = user.id in excludeIds,
                                onAdd = { onPick(user) }
                            )
                        }
                    }
                }
            }
            is UiState.Error -> Text(
                text = r.message,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        }
        // زر الإضافة المباشرة متاح دائماً عند كتابة بريد (وليس أثناء التحميل).
        if (query.contains("@") && results !is UiState.Loading) {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { vm.resolveExactEmail(query) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.add_exact_email))
            }
        }
        ResolveWatcher(onPick = onPick, excludeIds = excludeIds, vm = vm)
    }
}

/** يراقب نتيجة الحل (بريد دقيق / QR): نجاح → pick، خطأ → رسالة. */
@Composable
private fun ResolveWatcher(
    onPick: (User) -> Unit,
    excludeIds: Set<String>,
    vm: AddMemberViewModel
) {
    val resolve by vm.resolveState.collectAsStateWithLifecycle()
    LaunchedEffect(resolve) {
        val r = resolve
        if (r is UiState.Success && r.data.id !in excludeIds) {
            onPick(r.data)
            vm.resetResolve()
        }
    }
    val r = resolve
    if (r is UiState.Error) {
        Spacer(Modifier.height(8.dp))
        Text(
            text = r.message,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
    if (r is UiState.Loading) {
        Spacer(Modifier.height(8.dp))
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    }
}

// ── تبويب QR ─────────────────────────────────────────────────

@Composable
private fun QrTab(
    onPick: (User) -> Unit,
    excludeIds: Set<String>,
    vm: AddMemberViewModel
) {
    var mode by remember { mutableIntStateOf(0) } // 0 عرض رمزي، 1 مسح
    val uid by vm.currentUid.collectAsStateWithLifecycle()

    Column(
        Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = mode == 0,
                onClick = { mode = 0 },
                label = { Text(stringResource(R.string.show_my_code)) }
            )
            FilterChip(
                selected = mode == 1,
                onClick = { mode = 1 },
                label = { Text(stringResource(R.string.scan_code)) }
            )
        }
        Spacer(Modifier.height(16.dp))
        if (mode == 0) {
            if (uid != null) {
                // Cache QR content string: avoid new String alloc per recomposition.
                val qrContent = remember(uid) { buildUserQrContent(uid!!) }
                val qr = rememberQrImage(qrContent)
                if (qr != null) {
                    Image(
                        bitmap = qr,
                        contentDescription = null,
                        modifier = Modifier
                            .size(240.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White)
                            .padding(12.dp)
                    )
                } else {
                    CircularProgressIndicator()
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.my_code_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            } else {
                CircularProgressIndicator()
            }
        } else {
            QrScanPane(onPick = onPick, excludeIds = excludeIds, vm = vm)
        }
    }
}

@Composable
private fun QrScanPane(
    onPick: (User) -> Unit,
    excludeIds: Set<String>,
    vm: AddMemberViewModel
) {
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var scanKey by remember { mutableIntStateOf(0) }
    var scanError by remember { mutableStateOf<String?>(null) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted = it }

    if (!granted) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(R.string.camera_permission_title),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyLarge
            )
            Spacer(Modifier.height(12.dp))
            Button(onClick = { launcher.launch(Manifest.permission.CAMERA) }) {
                Text(stringResource(R.string.grant_permission))
            }
        }
        return
    }

    Text(
        text = stringResource(R.string.scan_hint),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
    Spacer(Modifier.height(8.dp))
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(320.dp)
            .clip(RoundedCornerShape(16.dp))
    ) {
        androidx.compose.runtime.key(scanKey) {
            QrScannerView(onCode = { raw ->
                val uid = parseUserQrContent(raw)
                if (uid == null) {
                    scanError = context.getString(R.string.invalid_qr)
                } else {
                    scanError = null
                    vm.resolveUid(uid)
                    scanKey++ // إعادة التفعيل للمسح التالي بعد المعالجة
                }
            })
        }
    }
    if (scanError != null) {
        Spacer(Modifier.height(8.dp))
        Text(
            text = scanError!!,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
    ResolveWatcher(onPick = onPick, excludeIds = excludeIds, vm = vm)
}

// ── تبويب جهات الاتصال ────────────────────────────────────────

@Composable
private fun ContactsTab(
    onPick: (User) -> Unit,
    excludeIds: Set<String>,
    vm: AddMemberViewModel
) {
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { ok ->
        granted = ok
        if (ok) vm.loadContacts()
    }
    val state by vm.contactsState.collectAsStateWithLifecycle()
    var contactQuery by remember { mutableStateOf("") }

    LaunchedEffect(granted) {
        if (granted && state is UiState.Idle) vm.loadContacts()
    }

    Column(Modifier.padding(16.dp)) {
        if (!granted) {
            Text(
                text = stringResource(R.string.contacts_permission_title),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { launcher.launch(Manifest.permission.READ_CONTACTS) },
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(stringResource(R.string.load_contacts))
            }
            return
        }
        when (val s = state) {
            is UiState.Idle, UiState.Loading -> LoadingView()
            is UiState.Error -> ErrorView(s.message, onRetry = { vm.loadContacts() })
            is UiState.Success -> {
                val match = s.data
                if (match.matched.isEmpty() && match.invite.isEmpty()) {
                    Text(
                        text = stringResource(R.string.no_contacts_found),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    // بحث فوري بالاسم أو الرقم (بلا بريد).
                    OutlinedTextField(
                        value = contactQuery,
                        onValueChange = { contactQuery = it },
                        placeholder = { Text(stringResource(R.string.search_contacts_hint)) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    // Cache filtering: recompute only when query or source lists change.
                    val matchedFiltered by remember(match.matched, contactQuery) {
                        derivedStateOf {
                            val q = contactQuery.trim()
                            val digits = q.filter { it.isDigit() }
                            match.matched.filter { user ->
                                q.isEmpty() || user.name.contains(q, ignoreCase = true) ||
                                    (digits.isNotEmpty() && user.phone.contains(digits))
                            }
                        }
                    }
                    val inviteFiltered by remember(match.invite, contactQuery) {
                        derivedStateOf {
                            val q = contactQuery.trim()
                            val digits = q.filter { it.isDigit() }
                            match.invite.filter { contact ->
                                q.isEmpty() || contact.name.contains(q, ignoreCase = true) ||
                                    (digits.isNotEmpty() && contact.phones.any { it.contains(digits) })
                            }
                        }
                    }
                    // قائمة افتراضية (LazyColumn) — لا تهنيج مهما كبر الدفتر.
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (matchedFiltered.isEmpty() && inviteFiltered.isEmpty()) {
                            item(key = "no_results") {
                                Text(
                                    text = stringResource(R.string.no_results),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        if (matchedFiltered.isNotEmpty()) {
                            item(key = "matched_header") {
                                Text(
                                    text = stringResource(R.string.contacts_on_qisma),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            items(
                                matchedFiltered,
                                key = { "m_${it.id}" },
                                contentType = { "matched" }
                            ) { user ->
                                MemberRow(
                                    user = user,
                                    isAdded = user.id in excludeIds,
                                    onAdd = { onPick(user) }
                                )
                            }
                        }
                        if (inviteFiltered.isNotEmpty()) {
                            item(key = "invite_header") {
                                Text(
                                    text = stringResource(R.string.invite_to_qisma),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            items(
                                inviteFiltered,
                                // Stable unique key: full name + all phones + emails (avoids collision on same first phone).
                                key = { "${it.name}|${it.phones.joinToString(",")}|${it.emails.joinToString(",")}" },
                                contentType = { "invite" }
                            ) { contact ->
                                InviteRow(
                                    name = contact.name,
                                    detail = contact.phones.firstOrNull().orEmpty(),
                                    onInvite = {
                                        shareInvite(
                                            context,
                                            context.getString(
                                                R.string.invite_text, contact.name
                                            )
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── تبويب الأصدقاء ──────────────────────────────────────────

@Composable
private fun FriendsTab(
    onPick: (User) -> Unit,
    excludeIds: Set<String>,
    vm: AddMemberViewModel
) {
    val friends by vm.friends.collectAsStateWithLifecycle()

    Column(Modifier.padding(16.dp)) {
        if (friends.isEmpty()) {
            Text(
                text = stringResource(R.string.no_friends_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(friends, key = { it.id }, contentType = { "friend" }) { user ->
                    MemberRow(
                        user = user,
                        isAdded = user.id in excludeIds,
                        onAdd = { onPick(user) }
                    )
                }
            }
        }
    }
}

// ── صف دعوة لجهة غير مسجلة ────────────────────────────────────

@Composable
private fun InviteRow(
    name: String,
    detail: String,
    onInvite: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = avatarInitials(name),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleSmall)
                if (detail.isNotBlank()) {
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            OutlinedButton(onClick = onInvite) {
                Icon(
                    Icons.Filled.Share,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.invite))
            }
        }
    }
}

/** مشاركة دعوة عبر واتساب/SMS/أي تطبيق (يختار المستخدم). */
private fun shareInvite(context: android.content.Context, text: String) {
    val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(android.content.Intent.EXTRA_TEXT, text)
    }
    context.startActivity(
        android.content.Intent.createChooser(
            intent, context.getString(R.string.invite)
        )
    )
}

// ── صف عضو مشترك ─────────────────────────────────────────────

@Composable
fun MemberRow(
    user: User,
    isAdded: Boolean,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            UserAvatar(
                name = user.name,
                avatarUrl = user.avatarUrl,
                size = 44.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(user.name, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = user.email,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (isAdded) {
                Text(
                    text = stringResource(R.string.added),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                OutlinedButton(onClick = onAdd) {
                    Icon(
                        Icons.Filled.PersonAdd,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.add))
                }
            }
        }
    }
}

/**
 * صف عضو مع زر إزالة (يُستخدم في شاشة الأصدقاء).
 */
@Composable
fun SwipeableMemberRow(
    user: User,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            UserAvatar(
                name = user.name,
                avatarUrl = user.avatarUrl,
                size = 44.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(user.name, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = user.email,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onRemove) {
                Icon(
                    Icons.Filled.PersonRemove,
                    contentDescription = stringResource(R.string.remove_friend),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
