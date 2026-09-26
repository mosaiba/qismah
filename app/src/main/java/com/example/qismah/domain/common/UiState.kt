package com.example.qismah.domain.common

/**
 * حالة الشاشة العامة للـ ViewModels (Loading / Success / Error).
 * تُستهلك في Compose عبر StateFlow.
 */
sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
