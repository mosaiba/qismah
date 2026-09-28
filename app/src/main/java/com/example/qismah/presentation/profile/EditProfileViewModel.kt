package com.example.qismah.presentation.profile

import com.example.qismah.data.remote.supabase.SupabaseStorageDataSource
import com.example.qismah.core.media.ImagePolicy
import com.example.qismah.domain.common.AppResult
import com.example.qismah.domain.common.UiState
import com.example.qismah.domain.model.User
import com.example.qismah.domain.usecase.auth.GetCurrentUserUseCase
import com.example.qismah.domain.usecase.user.UpdateProfileUseCase
import com.example.qismah.presentation.common.BaseViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class EditProfileViewModel @Inject constructor(
    getCurrentUser: GetCurrentUserUseCase,
    private val updateProfile: UpdateProfileUseCase,
    private val storage: SupabaseStorageDataSource
) : BaseViewModel() {

    private val _user = MutableStateFlow<User?>(null)
    val user: StateFlow<User?> = _user.asStateFlow()

    val name = MutableStateFlow("")
    val phone = MutableStateFlow("")

    /** Raw picked avatar bytes (null = keep current). Compressed on save. */
    val avatarBytes = MutableStateFlow<ByteArray?>(null)
    /** دولة الرقم المفضلة (من المنتقي) — فارغ = تلقائي */
    val region = MutableStateFlow("")

    private val _saveState = MutableStateFlow<UiState<Unit>>(UiState.Idle)
    val saveState: StateFlow<UiState<Unit>> = _saveState.asStateFlow()

    private val _events = MutableSharedFlow<String>()
    val events: SharedFlow<String> = _events.asSharedFlow()

    init {
        launchOp {
            val me = getCurrentUser()
            _user.value = me
            if (name.value.isBlank()) name.value = me?.name.orEmpty()
            if (phone.value.isBlank()) phone.value = me?.phone.orEmpty()
        }
    }

    fun save() = launchOp {
        val me = _user.value ?: run {
            _saveState.value = UiState.Error("يجب تسجيل الدخول أولاً")
            return@launchOp
        }
        if (name.value.isBlank()) {
            _saveState.value = UiState.Error("الاسم مطلوب")
            return@launchOp
        }
        _saveState.value = UiState.Loading
        // Avatar first (Spec §7): square-crop + WebP <=80KB, upsert upload.
        var avatarUrl = me.avatarUrl
        val raw = avatarBytes.value
        if (raw != null) {
            val webp = ImagePolicy.prepareAvatar(raw)
            if (webp == null) {
                _saveState.value = UiState.Error("تعذر قراءة الصورة — جرّب صورة أخرى")
                return@launchOp
            }
            val uploaded = storage.uploadAvatar(me.id, webp)
            if (uploaded == null) {
                _saveState.value = UiState.Error("فشل رفع الصورة — تحقق من الاتصال")
                return@launchOp
            }
            avatarUrl = uploaded
        }
        when (
            val r = updateProfile(me.id, name.value.trim(), avatarUrl, phone.value.trim(), region.value)
        ) {
            is AppResult.Success -> {
                _user.value = r.data
                avatarBytes.value = null
                _saveState.value = UiState.Success(Unit)
                _events.emit("تم حفظ الملف الشخصي")
            }
            is AppResult.Error -> _saveState.value = UiState.Error(r.message)
            AppResult.Loading -> Unit
        }
    }
}
