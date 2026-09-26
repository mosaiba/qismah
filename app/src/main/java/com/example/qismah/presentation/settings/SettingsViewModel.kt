package com.example.qismah.presentation.settings

import androidx.lifecycle.viewModelScope
import com.example.qismah.domain.common.AppResult
import com.example.qismah.domain.common.UiState
import com.example.qismah.domain.model.ThemeMode
import com.example.qismah.domain.model.User
import com.example.qismah.domain.repository.AuthRepository
import com.example.qismah.domain.usecase.account.GetBlockingGroupsUseCase
import com.example.qismah.domain.usecase.auth.LogoutUseCase
import com.example.qismah.domain.usecase.auth.ObserveAuthStateUseCase
import com.example.qismah.domain.usecase.settings.ObserveThemeModeUseCase
import com.example.qismah.domain.usecase.settings.SetThemeModeUseCase
import com.example.qismah.presentation.common.BaseViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    observeTheme: ObserveThemeModeUseCase,
    observeAuth: ObserveAuthStateUseCase,
    private val setTheme: SetThemeModeUseCase,
    private val logoutUseCase: LogoutUseCase,
    private val blockingGroups: GetBlockingGroupsUseCase,
    private val authRepo: AuthRepository
) : BaseViewModel() {

    val themeMode: StateFlow<ThemeMode> = observeTheme()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ThemeMode.SYSTEM
        )

    val currentUser: StateFlow<User?> = observeAuth()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    fun setThemeMode(mode: ThemeMode) = launchOp { setTheme(mode) }

    /** تسجيل الخروج — الجذر ينتقل للمصادقة تلقائياً عبر sessionState. */
    fun logout() = launchOp { logoutUseCase() }

    /**
     * فحص الحذف: Success(empty) = مسموح ويعرض التأكيد،
     * Success(أسماء) = ممنوع مع ذكر المجموعات العائقة.
     */
    private val _deleteCheck = MutableStateFlow<UiState<List<String>>>(UiState.Idle)
    val deleteCheck: StateFlow<UiState<List<String>>> = _deleteCheck.asStateFlow()

    private val _deleteState = MutableStateFlow<UiState<Unit>>(UiState.Idle)
    val deleteState: StateFlow<UiState<Unit>> = _deleteState.asStateFlow()

    fun prepareDeleteAccount() = launchOp {
        val uid = currentUser.value?.id ?: return@launchOp
        _deleteCheck.value = UiState.Loading
        _deleteCheck.value = when (val r = blockingGroups(uid)) {
            is AppResult.Success -> UiState.Success(r.data)
            is AppResult.Error -> UiState.Error(r.message)
            AppResult.Loading -> UiState.Loading
        }
    }

    fun confirmDeleteAccount() = launchOp {
        _deleteState.value = UiState.Loading
        _deleteState.value = when (val r = authRepo.deleteAccount()) {
            is AppResult.Success -> UiState.Success(Unit)
            is AppResult.Error -> UiState.Error(r.message)
            AppResult.Loading -> UiState.Loading
        }
        // عند النجاح: الجلسة تصبح null والجذر ينتقل للمصادقة تلقائياً.
    }

    fun resetDelete() {
        _deleteCheck.value = UiState.Idle
        _deleteState.value = UiState.Idle
    }
}
