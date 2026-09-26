package com.example.qismah

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ThemedRoot()
        }
    }
}

@Composable
private fun ThemedRoot(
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
            QismaRoot()
        }
    }
}

@Composable
private fun QismaRoot(
    sessionVm: SessionViewModel = hiltViewModel()
) {
    val session by sessionVm.sessionState.collectAsStateWithLifecycle()
    RequestNotificationsPermission()
    when (val s = session) {
        is UiState.Idle, UiState.Loading -> LoadingView()
        is UiState.Error -> LoadingView() // خطأ الجلسة نادر — نعرض تحميلاً ونعيد المحاولة ضمنياً
        is UiState.Success -> key(s.data?.id) {
            val user = s.data
            // بوابة الهاتف الإجبارية: بلا رقم لا دخول (يُرفع عند الحفظ ويُرفع القيد تلقائياً).
            if (user != null && user.phone.isBlank()) {
                EditProfileScreen(onBack = {}, mandatory = true)
            } else {
                QismaNavGraph(startLoggedIn = user != null)
            }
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
