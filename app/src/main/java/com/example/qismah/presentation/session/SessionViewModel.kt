package com.example.qismah.presentation.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.qismah.domain.common.UiState
import com.example.qismah.domain.model.User
import com.example.qismah.domain.usecase.auth.ObserveAuthStateUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * جلسة المستخدم العامة: تُستخدم في MainActivity/NavGraph لتحديد
 * الوجهة الابتدائية (مصادقة × مجموعات) — Loading تعني جاري فحص الجلسة.
 */
@HiltViewModel
class SessionViewModel @Inject constructor(
    observeAuthState: ObserveAuthStateUseCase
) : ViewModel() {

    val sessionState: StateFlow<UiState<User?>> = observeAuthState()
        .map<User?, UiState<User?>> { UiState.Success(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UiState.Loading
        )
}
