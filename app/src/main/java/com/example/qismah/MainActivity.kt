package com.example.qismah

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.qismah.R
import com.example.qismah.data.remote.supabase.SupabaseDiagnostics
import com.example.qismah.domain.common.UiState
import com.example.qismah.domain.model.ThemeMode
import com.example.qismah.notifications.RequestNotificationsPermission
import com.example.qismah.presentation.common.LoadingView
import com.example.qismah.presentation.navigation.QismaNavGraph
import com.example.qismah.presentation.profile.EditProfileScreen
import com.example.qismah.presentation.session.SessionViewModel
import com.example.qismah.presentation.settings.SettingsViewModel
import com.example.qismah.ui.theme.QismaAppRoot
import dagger.hilt.android.AndroidEntryPoint

/**
 * نقطة الدخول: تعرض تحميلاً أثناء فحص الجلسة، ثم مخطط التنقل
 * المناسب (مصادقة × مجموعات) — يُعاد إنشاؤه عند تغير حالة الدخول.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    companion object {
        /** Deep-link extras written by [NotificationChannels.show]. */
        const val EXTRA_KIND = "qisma_kind"
        const val EXTRA_GROUP_ID = "qisma_group_id"
        const val EXTRA_TAB = "qisma_tab"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ThemedRoot(
                startGroupId = intent.getStringExtra(EXTRA_GROUP_ID).orEmpty(),
                startTab = intent.getIntExtra(EXTRA_TAB, 0),
            )
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // Recompose with the new deep link (singleTop keeps one instance).
        recreate()
    }
}

@Composable
private fun ThemedRoot(
    startGroupId: String = "",
    startTab: Int = 0,
    settingsVm: SettingsViewModel = hiltViewModel()
) {
    val mode by settingsVm.themeMode.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (mode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDark
    }
    QismaAppRoot(darkTheme = darkTheme) {
        Surface(modifier = Modifier.fillMaxSize()) {
            QismaRoot(startGroupId = startGroupId, startTab = startTab)
        }
    }
}

@Composable
private fun QismaRoot(
    startGroupId: String = "",
    startTab: Int = 0,
    sessionVm: SessionViewModel = hiltViewModel()
) {
    val session by sessionVm.sessionState.collectAsStateWithLifecycle()
    val backendError by sessionVm.backendError.collectAsStateWithLifecycle()
    val overrideUser by sessionVm.overrideUser.collectAsStateWithLifecycle()
    RequestNotificationsPermission()
    when (val s = session) {
        is UiState.Idle, UiState.Loading -> LoadingView()
        is UiState.Error -> LoadingView() // خطأ الجلسة نادر — نعرض تحميلاً ونعيد المحاولة ضمنياً
        is UiState.Success -> key(s.data?.id) {
            val user = overrideUser ?: s.data
            // بوابة الهاتف الإجبارية: بلا رقم لا دخول (يُرفع عند الحفظ ويُرفع القيد تلقائياً).
            if (user != null && user.phone.isBlank()) {
                val failure = backendError
                if (failure != null) {
                    // الملف لم يُحمّل لعطل في الخلفية — بوابة الهاتف هنا مضللة،
                    // نعرض السبب الحقيقي مع إعادة المحاولة بدل حلقة "غير موجود".
                    BackendErrorScreen(
                        failure = failure,
                        onRetry = sessionVm::retry,
                        onLogout = sessionVm::logout,
                    )
                } else {
                    EditProfileScreen(onBack = {}, mandatory = true)
                }
            } else {
                QismaNavGraph(
                    startLoggedIn = user != null,
                    startGroupId = startGroupId,
                    startTab = startTab,
                )
            }
        }
    }
}

@Composable
private fun BackendErrorScreen(
    failure: SupabaseDiagnostics.ProfileFailure,
    onRetry: () -> Unit,
    onLogout: () -> Unit,
) {
    val message = when {
        failure.isAuthConfig -> stringResource(R.string.backend_error_auth, failure.code)
        failure.code == -1 -> stringResource(R.string.backend_error_keys)
        else -> stringResource(R.string.backend_error_network)
    }
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            Icons.Filled.CloudOff, contentDescription = null,
            modifier = Modifier.size(72.dp),
            tint = MaterialTheme.colorScheme.error,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            stringResource(R.string.backend_error_title),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(message, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        Button(onClick = onRetry, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.retry))
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.logout))
        }
    }
}

@Preview(showBackground = true, locale = "ar")
@Composable
private fun RootPreview() {
    QismaAppRoot {
        LoadingView()
    }
}
