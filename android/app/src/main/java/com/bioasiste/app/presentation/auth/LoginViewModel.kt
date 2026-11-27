package com.bioasiste.app.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bioasiste.app.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel que gestiona el estado y la lógica de inicio de sesión y vinculación.
 */
class LoginViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<LoginUiState>(LoginUiState.Idle)
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    init {
        checkDeviceCompatibility()
    }

    fun checkDeviceCompatibility() {
        if (!authRepository.isDeviceCompatible()) {
            _uiState.value = LoginUiState.DeviceIncompatible(
                "Este teléfono no cuenta con lector de huella dactilar de hardware. BioAsiste requiere sensor biométrico para operar."
            )
        }
    }

    fun login(email: String, pass: String) {
        if (_uiState.value is LoginUiState.DeviceIncompatible) return

        _uiState.value = LoginUiState.Loading

        viewModelScope.launch {
            val result = authRepository.login(email, pass)
            result.fold(
                onSuccess = { user ->
                    _uiState.value = LoginUiState.Success(user)
                },
                onFailure = { error ->
                    _uiState.value = LoginUiState.Error(error.localizedMessage ?: "Error al iniciar sesión")
                }
            )
        }
    }

    fun resetError() {
        if (_uiState.value is LoginUiState.Error) {
            _uiState.value = LoginUiState.Idle
        }
    }
}
