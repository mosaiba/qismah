package com.example.qismah.presentation.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.qismah.domain.common.AppResult
import com.example.qismah.domain.common.UiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/**
 * أساس كل ViewModels: اختصارات إطلاق Coroutines وجمع الـ Flows.
 */
abstract class BaseViewModel : ViewModel() {

    protected fun launchOp(block: suspend CoroutineScope.() -> Unit): Job =
        viewModelScope.launch(block = block)

    protected fun <T> Flow<T>.collectTo(state: MutableStateFlow<T>): Job =
        viewModelScope.launch { collect { state.value = it } }
}

/** تحويل نتيجة Domain إلى حالة شاشة. */
fun <T> AppResult<T>.toUiState(): UiState<T> = when (this) {
    is AppResult.Success -> UiState.Success(data)
    is AppResult.Error -> UiState.Error(message)
    AppResult.Loading -> UiState.Loading
}
