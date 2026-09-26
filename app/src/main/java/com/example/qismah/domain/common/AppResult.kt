package com.example.qismah.domain.common

/**
 * غلاف موحد لنتائج العمليات في طبقة Domain/Data.
 * يُستخدم مع Coroutines لمعالجة robust للأخطاء دون رمي Exceptions للـ UI.
 */
sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Error(
        val message: String,
        val throwable: Throwable? = null
    ) : AppResult<Nothing>

    object Loading : AppResult<Nothing>
}

/** Helper للتحويل السريع من try/catch إلى [AppResult]. */
suspend fun <T> runCatchingResult(
    errorMessage: String = "حدث خطأ غير متوقع",
    block: suspend () -> T
): AppResult<T> {
    return try {
        AppResult.Success(block())
    } catch (e: Exception) {
        AppResult.Error(e.localizedMessage ?: errorMessage, e)
    }
}
