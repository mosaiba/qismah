package com.example.qismah.presentation.auth

import com.example.qismah.domain.common.AppResult
import com.example.qismah.domain.common.UiState
import com.example.qismah.domain.model.User
import com.example.qismah.domain.usecase.auth.LoginUseCase
import com.example.qismah.domain.usecase.auth.RegisterUseCase
import com.example.qismah.domain.usecase.auth.SignInWithGoogleUseCase
import com.example.qismah.presentation.common.BaseViewModel
import com.example.qismah.presentation.common.toUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

/**
 * مصادقة الدخول وإنشاء الحساب. عند Success يتنقل الـ NavGraph
 * تلقائياً عبر sessionState (لا حاجة لأحداث تنقل هنا).
 */
@HiltViewModel
class AuthViewModel @Inject constructor(
    private val loginUseCase: LoginUseCase,
    private val registerUseCase: RegisterUseCase,
    private val googleUseCase: SignInWithGoogleUseCase
) : BaseViewModel() {

    private val _loginState = MutableStateFlow<UiState<Unit>>(UiState.Idle)
    val loginState: StateFlow<UiState<Unit>> = _loginState.asStateFlow()

    private val _signupState = MutableStateFlow<UiState<Unit>>(UiState.Idle)
    val signupState: StateFlow<UiState<Unit>> = _signupState.asStateFlow()

    private val _googleState = MutableStateFlow<UiState<Unit>>(UiState.Idle)
    val googleState: StateFlow<UiState<Unit>> = _googleState.asStateFlow()

    fun login(email: String, password: String) = launchOp {
        _loginState.value = UiState.Loading
        val result: AppResult<User> = loginUseCase(email, password)
        _loginState.value = result.toUiState().mapUnit()
    }

    fun signup(
        name: String,
        email: String,
        password: String,
        phone: String = "",
        region: String = ""
    ) = launchOp {
        _signupState.value = UiState.Loading
        val result: AppResult<User> = registerUseCase(name, email, password, phone, region)
        _signupState.value = result.toUiState().mapUnit()
    }

    fun resetLogin() {
        _loginState.value = UiState.Idle
    }

    fun resetSignup() {
        _signupState.value = UiState.Idle
    }

    fun signInWithGoogle(idToken: String?) = launchOp {
        _googleState.value = UiState.Loading
        val result: AppResult<User> = googleUseCase(idToken.orEmpty())
        _googleState.value = result.toUiState().mapUnit()
    }

    fun resetGoogle() {
        _googleState.value = UiState.Idle
    }

    private fun UiState<User>.mapUnit(): UiState<Unit> = when (this) {
        is UiState.Success -> UiState.Success(Unit)
        is UiState.Error -> this
        UiState.Loading -> UiState.Loading
        UiState.Idle -> UiState.Idle
    }
}
