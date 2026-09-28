package com.example.qismah.presentation.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.qismah.data.remote.supabase.SupabaseDiagnostics
import com.example.qismah.data.remote.supabase.SupabaseUserSync
import com.example.qismah.domain.common.UiState
import com.example.qismah.domain.model.User
import com.example.qismah.domain.usecase.auth.GetCurrentUserUseCase
import com.example.qismah.domain.usecase.auth.LogoutUseCase
import com.example.qismah.domain.usecase.auth.ObserveAuthStateUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * جلسة المستخدم العامة: تُستخدم في MainActivity/NavGraph لتحديد
 * الوجهة الابتدائية (مصادقة × مجموعات) — Loading تعني جاري فحص الجلسة.
 *
 * يحمل أيضاً تشخيص فشل تحميل الملف من Supabase ([backendError]) وآلية
 * إعادة المحاولة ([retry]) وتجاوزاً يدوياً ([overrideUser]) حتى لا يعلق
 * المستخدم في بوابة الهاتف عندما تكون المشكلة في الخلفية لا في بياناته.
 */
@HiltViewModel
class SessionViewModel @Inject constructor(
    observeAuthState: ObserveAuthStateUseCase,
    private val getCurrentUser: GetCurrentUserUseCase,
    private val logoutUseCase: LogoutUseCase,
    private val diagnostics: SupabaseDiagnostics,
    private val userSync: SupabaseUserSync,
) : ViewModel() {

    val sessionState: StateFlow<UiState<User?>> = observeAuthState()
        .map<User?, UiState<User?>> { UiState.Success(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UiState.Loading
        )

    val backendError: StateFlow<SupabaseDiagnostics.ProfileFailure?> =
        diagnostics.profileFailure

    private val _overrideUser = MutableStateFlow<User?>(null)
    val overrideUser: StateFlow<User?> = _overrideUser.asStateFlow()

    init {
        // خروج = مسح التشخيص والتجاوز (صفحة الدخول هي الصحيحة هنا).
        // دخول (طازج أو مسترجع) = إصلاح التوكن مرة واحدة: معظم الدخولات
        // استرجاع جلسة لا يمر بمسار التسجيل، والمزامنة هنا تصلح الصف والتوكن.
        var repaired = false
        viewModelScope.launch {
            observeAuthState().collect { user ->
                if (user == null) {
                    diagnostics.clearProfileFailure()
                    _overrideUser.value = null
                    repaired = false
                } else if (!repaired) {
                    // معظم الدخولات استرجاع جلسة لا تمر بمسار التسجيل:
                    // المزامنة هنا تصلح صف المستخدم وتوكن جهازه معاً.
                    repaired = true
                    launch {
                        runCatching {
                            userSync.syncCurrentUser(user.name, user.email, user.phone, user.avatarUrl)
                        }
                    }
                }
            }
        }
        // حفظ الملف من أي شاشة (بوابة الهاتف خصوصاً) يحدّث الجلسة فوراً.
        viewModelScope.launch {
            diagnostics.profileUpdated.collect { _overrideUser.value = it }
        }
    }

    /** إعادة جلب الملف من Supabase (يُعيد التبليغ عن الفشل تلقائياً). */
    fun retry() {
        viewModelScope.launch {
            diagnostics.clearProfileFailure()
            val fresh = getCurrentUser()
            if (fresh != null) _overrideUser.value = fresh
        }
    }

    fun logout() {
        viewModelScope.launch {
            diagnostics.clearProfileFailure()
            _overrideUser.value = null
            logoutUseCase()
        }
    }
}
